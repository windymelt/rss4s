package dev.capslock.rss4s

import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.net.URI
import java.time.OffsetDateTime
import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers
import scala.io.Source


class ParseFeedSpec extends AnyFunSpec, Matchers:
  // Returns the content of a file in src/test/resources.
  private def resource(name: String): String =
    val source = Source.fromResource(name, getClass.getClassLoader)
    try source.mkString
    finally source.close()

  private def rss20(channelBody: String): String =
    s"""<?xml version="1.0"?><rss version="2.0"><channel>$channelBody</channel></rss>"""

  private def atom(feedBody: String): String =
    s"""<feed xmlns="http://www.w3.org/2005/Atom">$feedBody</feed>"""

  describe("given an RSS 2.0 feed"):
    it("reads the channel and its items"):
      parseFeed(rss20("""
        <title>test feed</title>
        <link>https://feed.example.com/</link>
        <description>a feed</description>
        <item>
          <title>test item</title>
          <link>https://example.com/item</link>
          <description>an item</description>
          <pubDate>Mon, 02 Sep 2024 22:34:39 +0900</pubDate>
          <guid isPermaLink="false">tag:example.com,2024:1</guid>
        </item>
      """)) shouldBe Right(
        Feed(
          "test feed",
          Some(URI("https://feed.example.com/")),
          Some("a feed"),
          List(
            Item(
              "test item",
              Some(URI("https://example.com/item")),
              Some("an item"),
              Some(OffsetDateTime.parse("2024-09-02T22:34:39+09:00")),
              Some("tag:example.com,2024:1"),
            )
          ),
        ),
      )

    it("reads a feed without a description"):
      parseFeed(rss20("<title>test feed</title><link>https://feed.example.com/</link>")).map(
        _.description
      ) shouldBe
        Right(None)

    it("reads a feed published by Hatena Blog"):
      val feed = parseFeed(resource("hatena-rss20.xml")).toOption.get
      feed.title shouldBe "Lambdaカクテル"
      feed.link shouldBe Some(URI("https://blog.3qe.us/"))
      feed.items.map(_.title) shouldBe List(
        "なぜDBから引くときに1000件ずつchunkingするのか、説明できますか",
        "ヤモリくん",
        "Scala 3のsummonって何？",
      )
      feed.items.head.link shouldBe Some(URI("https://blog.3qe.us/entry/2024/09/02/223439"))
      feed.items.head.id shouldBe Some("hatenablog://entry/6802340630903361364")
      feed.items.head.publishedAt shouldBe Some(OffsetDateTime.parse("2024-09-02T22:34:39+09:00"))

    it("takes the channel link from `link`, not from an `atom:link` placed before it"):
      val feed = parseFeed(
        """<rss version="2.0" xmlns:atom="http://www.w3.org/2005/Atom"><channel>
          <title>t</title>
          <atom:link href="https://example.com/feed.xml" rel="self" type="application/rss+xml"/>
          <link>https://example.com/</link>
        </channel></rss>""",
      )
      feed.map(_.link) shouldBe Right(Some(URI("https://example.com/")))

    it("reads a document that declares a DOCTYPE, without loading the external DTD"):
      val feed = parseFeed(
        """<?xml version="1.0"?>
        <!DOCTYPE rss SYSTEM "http://localhost:1/rss-0.91.dtd" [<!ENTITY name "test feed">]>
        <rss version="0.91"><channel><title>&name;</title></channel></rss>""",
      )
      feed.map(_.title) shouldBe Right("test feed")

    it("ignores extension elements that share a name, such as `media:title`"):
      val feed = parseFeed(
        """<rss version="2.0" xmlns:media="http://search.yahoo.com/mrss/"><channel>
          <title>t</title>
          <item><title>item title</title><media:title>media title</media:title></item>
        </channel></rss>""",
      )
      feed.map(_.items.map(_.title)) shouldBe Right(List("item title"))

  describe("given an RSS 2.0 item whose link is missing or unusual"):
    def itemLink(item: String) =
      parseFeed(rss20(s"<title>t</title><item>$item</item>")).map(_.items.map(_.link))

    it("returns None for an item without a link"):
      itemLink("<title>i</title>") shouldBe Right(List(None))

    it("returns None for a link that is not a valid URI"):
      itemLink("<link>https://exa mple.com/</link>") shouldBe Right(List(None))

    it("returns a relative link as a relative URI"):
      itemLink("<link>/entry/1</link>") shouldBe Right(List(Some(URI("/entry/1"))))

    it("ignores whitespace around the link"):
      itemLink("<link>\n  https://example.com/1\n</link>") shouldBe Right(
        List(Some(URI("https://example.com/1")))
      )

  describe("given an RSS 1.0 feed"):
    it("reads the channel and the items, which are siblings of the channel"):
      parseFeed(
        """<?xml version="1.0"?>
        <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#"
                 xmlns="http://purl.org/rss/1.0/"
                 xmlns:dc="http://purl.org/dc/elements/1.1/">
          <channel rdf:about="https://example.com/rss">
            <title>test feed</title>
            <link>https://example.com/</link>
            <description>a feed</description>
          </channel>
          <item rdf:about="https://example.com/1">
            <title>test item</title>
            <link>https://example.com/1</link>
            <description>an item</description>
            <dc:title>not the title</dc:title>
            <dc:date>2025-02-03T23:20:29+09:00</dc:date>
          </item>
        </rdf:RDF>""",
      ) shouldBe Right(
        Feed(
          "test feed",
          Some(URI("https://example.com/")),
          Some("a feed"),
          List(
            Item(
              "test item",
              Some(URI("https://example.com/1")),
              Some("an item"),
              Some(OffsetDateTime.parse("2025-02-03T23:20:29+09:00")),
              Some("https://example.com/1"),
            )
          ),
        )
      )

  describe("given an Atom feed"):
    it("reads a feed published by Hatena Blog"):
      val feed = parseFeed(resource("hatena-atom.xml")).toOption.get
      feed.title shouldBe "Lambdaカクテル"
      feed.link shouldBe Some(URI("https://blog.3qe.us/"))
      feed.description shouldBe Some("京都在住Webエンジニアの日記です")
      feed.items should have size 3
      val entry = feed.items.head
      entry.title shouldBe "Scalaで空文字列をNoneにしたいときはfilterすると良い"
      entry.link shouldBe Some(URI("https://blog.3qe.us/entry/2025/02/03/232029"))
      entry.id shouldBe Some("hatenablog://entry/6802418398325722824")
      entry.publishedAt shouldBe Some(OffsetDateTime.parse("2025-02-03T23:20:29+09:00"))
      entry.updatedAt shouldBe Some(OffsetDateTime.parse("2025-02-03T23:20:29+09:00"))

    it("reads `updated` even when `published` is missing"):
      val items = parseFeed(
        atom("<title>t</title><entry><updated>2025-02-03T23:20:29Z</updated></entry>")
      )
        .map(_.items)
      items.map(_.map(i => (i.publishedAt, i.updatedAt))) shouldBe Right(
        List((None, Some(OffsetDateTime.parse("2025-02-03T23:20:29Z"))))
      )

  describe("given Atom links with various rel attributes"):
    def feedLink(links: String) = parseFeed(atom(s"<title>t</title>$links")).map(_.link)

    it("takes the alternate link even when a self link comes first"):
      feedLink(
        """<link rel="self" href="https://example.com/feed"/><link rel="alternate" href="https://example.com/"/>"""
      ) shouldBe
        Right(Some(URI("https://example.com/")))

    it("treats a link without rel as an alternate link"):
      feedLink(
        """<link rel="self" href="https://example.com/feed"/><link href="https://example.com/"/>"""
      ) shouldBe
        Right(Some(URI("https://example.com/")))

    it("returns None when there is no alternate link"):
      feedLink("""<link rel="self" href="https://example.com/feed"/>""") shouldBe Right(None)

    it("returns None when there is no link at all, for both the feed and its entries"):
      parseFeed(atom("<title>t</title><entry><title>e</title></entry>")) shouldBe
        Right(Feed("t", None, None, List(Item("e"))))

  describe("given input that is not well-formed XML"):
    val billionLaughs =
      val entities = (1 to 9).map(i => s"""<!ENTITY l$i "${s"&l${i - 1};" * 10}">""").mkString
      s"""<?xml version="1.0"?><!DOCTYPE rss [<!ENTITY l0 "lol">$entities]><rss><channel><title>&l9;</title></channel></rss>"""

    val inputs = List(
      "an empty string" -> "",
      "plain text" -> "hello",
      "an unclosed element" -> "<rss><channel><title>t</title>",
      "an undefined entity" -> rss20("<title>&nbsp;</title>"),
      "a reference to an external entity" ->
        """<?xml version="1.0"?><!DOCTYPE rss [<!ENTITY x SYSTEM "file:///etc/hostname">]><rss><channel><title>&x;</title></channel></rss>""",
      "exponential entity expansion" -> billionLaughs,
    )

    inputs.foreach: (description, input) =>
      it(s"returns InvalidXml for $description"):
        parseFeed(input) shouldBe Left(ParseFeedError.InvalidXml)

    it("writes nothing to standard error"):
      val captured = ByteArrayOutputStream()
      val original = System.err
      System.setErr(PrintStream(captured, true))
      try inputs.foreach((_, input) => parseFeed(input))
      finally System.setErr(original)
      captured.toString shouldBe ""

  describe("given well-formed XML whose root element is not a feed"):
    it("returns InvalidFeed for an HTML document"):
      parseFeed("<html><body><p>hello</p></body></html>") shouldBe Left(ParseFeedError.InvalidFeed)

    it("returns InvalidFeed even when an `rss` element is nested inside"):
      parseFeed("<html><rss><channel><title>t</title></channel></rss></html>") shouldBe
        Left(ParseFeedError.InvalidFeed)
end ParseFeedSpec
