package dev.capslock.rss4s

import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.net.URI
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
      parseFeed("""<?xml version="1.0"?><rss version="2.0"><channel>
        <title>test feed</title>
        <link>https://feed.example.com/</link>
        <description>a feed</description>
        <item>
          <title>test item</title>
          <link>https://example.com/item</link>
          <description>an item</description>
        </item>
      </channel></rss>""") shouldBe Right(
        Feed(
          "test feed",
          Some(URI("https://feed.example.com/")),
          Some("a feed"),
          List(Item("test item", Some(URI("https://example.com/item")), Some("an item"))),
        ),
      )

    it("reads a feed without a description"):
      parseFeed("""<rss version="2.0"><channel>
        <title>test feed</title>
        <link>https://feed.example.com/</link>
      </channel></rss>""").map(_.description) shouldBe Right(None)

    it("reads a feed published by Hatena Blog"):
      val feed = parseFeed(resource("hatena-rss20.xml")).toOption.get
      feed.title shouldBe "Lambdaカクテル"
      feed.items.map(_.title) shouldBe List(
        "なぜDBから引くときに1000件ずつchunkingするのか、説明できますか",
        "ヤモリくん",
        "Scala 3のsummonって何？",
      )

    it("reads a document that declares a DOCTYPE, without loading the external DTD"):
      val feed = parseFeed(
        """<?xml version="1.0"?>
        <!DOCTYPE rss SYSTEM "http://localhost:1/rss-0.91.dtd" [<!ENTITY name "test feed">]>
        <rss version="0.91"><channel><title>&name;</title></channel></rss>""",
      )
      feed.map(_.title) shouldBe Right("test feed")

    it("takes the channel link from `link`, not from an `atom:link` placed before it"):
      val feed = parseFeed(
        """<rss version="2.0" xmlns:atom="http://www.w3.org/2005/Atom"><channel>
          <title>t</title>
          <atom:link href="https://example.com/feed.xml" rel="self" type="application/rss+xml"/>
          <link>https://example.com/</link>
        </channel></rss>""",
      )
      feed.map(_.link) shouldBe Right(Some(URI("https://example.com/")))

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

  describe("given an Atom feed"):
    it("reads a feed published by Hatena Blog"):
      val feed = parseFeed(resource("hatena-atom.xml")).toOption.get
      feed.title shouldBe "Lambdaカクテル"
      feed.description shouldBe Some("京都在住Webエンジニアの日記です")
      feed.items should have size 3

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
