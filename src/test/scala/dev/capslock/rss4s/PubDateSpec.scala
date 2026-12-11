package dev.capslock.rss4s

import java.time.OffsetDateTime
import java.time.ZoneOffset
import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers


class PubDateSpec extends AnyFunSpec, Matchers:
  // Returns the publishedAt of the only item of an RSS 2.0 feed whose pubDate is `pubDate`.
  private def publishedAt(
      pubDate: String,
      options: ParseOptions = ParseOptions(),
  ): Option[OffsetDateTime] =
    val document = s"""<rss version="2.0"><channel><title>t</title><item><pubDate>$pubDate</pubDate></item></channel></rss>"""
    parseFeed(document, options).toOption.flatMap(_.items.headOption).flatMap(_.publishedAt)

  private def at(s: String): Option[OffsetDateTime] = Some(OffsetDateTime.parse(s))

  describe("given a pubDate in RFC 822 format"):
    val cases = List(
      "Tue, 10 Jun 2003 04:00:00 EST" -> "2003-06-10T04:00:00-05:00",
      "10 Jun 2003 04:00:00 GMT" -> "2003-06-10T04:00:00Z",
      "Mon, 10 Jun 2003 04:00:00 GMT" -> "2003-06-10T04:00:00Z",
      "Tue, 3 Jun 2003 04:00:00 GMT" -> "2003-06-03T04:00:00Z",
      "10 Jun 03 04:00:00 GMT" -> "2003-06-10T04:00:00Z",
      "10 Jun 49 04:00:00 GMT" -> "2049-06-10T04:00:00Z",
      "10 Jun 50 04:00:00 GMT" -> "1950-06-10T04:00:00Z",
      "10 Jun 99 04:00:00 GMT" -> "1999-06-10T04:00:00Z",
      "10 Jun 2003 04:00 GMT" -> "2003-06-10T04:00:00Z",
      "tue, 10 JUN 2003 04:00:00 gmt" -> "2003-06-10T04:00:00Z",
      "  Tue,  10   Jun 2003  04:00:00   +0900 " -> "2003-06-10T04:00:00+09:00",
      "10 Jun 2003 04:00:00 -0330" -> "2003-06-10T04:00:00-03:30",
      "10 Jun 2003 04:00:00 UT" -> "2003-06-10T04:00:00Z",
      "10 Jun 2003 04:00:00 Z" -> "2003-06-10T04:00:00Z",
      "10 Jun 2003 04:00:00 EDT" -> "2003-06-10T04:00:00-04:00",
      "10 Jun 2003 04:00:00 CST" -> "2003-06-10T04:00:00-06:00",
      "10 Jun 2003 04:00:00 CDT" -> "2003-06-10T04:00:00-05:00",
      "10 Jun 2003 04:00:00 MST" -> "2003-06-10T04:00:00-07:00",
      "10 Jun 2003 04:00:00 MDT" -> "2003-06-10T04:00:00-06:00",
      "10 Jun 2003 04:00:00 PST" -> "2003-06-10T04:00:00-08:00",
      "10 Jun 2003 04:00:00 PDT" -> "2003-06-10T04:00:00-07:00",
      "10 Jun 2003 04:00:00 JST" -> "2003-06-10T04:00:00+09:00",
    )
    for (pubDate, expected) <- cases do
      it(s"reads '$pubDate'"):
        publishedAt(pubDate) shouldBe at(expected)

  describe("given a pubDate that is not an RFC 822 date-time of an existing date"):
    val cases = List(
      "30 Feb 2003 04:00:00 GMT",
      "10 Jun 2003 24:00:00 GMT",
      "10 Jun 2003 04:00:00 IST",
      "10 Jun 2003 04:00:00 A",
      "Xyz, 10 Jun 2003 04:00:00 GMT",
      "10 Foo 2003 04:00:00 GMT",
      "10 Jun 2003 04:00:00",
      "2003-06-10T04:00:00Z",
    )
    for pubDate <- cases do
      it(s"returns None for '$pubDate'"):
        publishedAt(pubDate) shouldBe None

  describe("given time zone names in the options"):
    it("reads a name added by the options"):
      val options = ParseOptions(
        timeZoneNames = Map("KST" -> ZoneOffset.ofHours(9))
      )
      publishedAt("10 Jun 2003 04:00:00 KST", options) shouldBe at("2003-06-10T04:00:00+09:00")

    it("matches names case-insensitively"):
      val options = ParseOptions(
        timeZoneNames = Map("Kst" -> ZoneOffset.ofHours(9))
      )
      publishedAt("10 Jun 2003 04:00:00 kST", options) shouldBe at("2003-06-10T04:00:00+09:00")

    it("uses the offset of the options for a built-in name"):
      val options = ParseOptions(
        timeZoneNames = Map("cst" -> ZoneOffset.ofHours(8))
      )
      publishedAt("10 Jun 2003 04:00:00 CST", options) shouldBe at("2003-06-10T04:00:00+08:00")

    it("matches no date with a name containing whitespace"):
      val options = ParseOptions(
        timeZoneNames = Map("Korea Time" -> ZoneOffset.ofHours(9))
      )
      publishedAt("10 Jun 2003 04:00:00 Korea Time", options) shouldBe None
end PubDateSpec
