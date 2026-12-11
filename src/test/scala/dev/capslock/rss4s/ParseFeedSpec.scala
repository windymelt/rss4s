package dev.capslock.rss4s

import java.net.URL
import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers
import scala.io.Source


class ParseFeedSpec extends AnyFunSpec, Matchers:
  // Returns the content of a file in src/test/resources.
  private def resource(name: String): String =
    val source = Source.fromResource(name, getClass.getClassLoader)
    try source.mkString
    finally source.close()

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
          new URL("https://feed.example.com/"),
          Some("a feed"),
          List(Item("test item", new URL("https://example.com/item"), Some("an item"))),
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

  describe("given an Atom feed"):
    it("reads a feed published by Hatena Blog"):
      val feed = parseFeed(resource("hatena-atom.xml")).toOption.get
      feed.title shouldBe "Lambdaカクテル"
      feed.description shouldBe Some("京都在住Webエンジニアの日記です")
      feed.items should have size 3
end ParseFeedSpec
