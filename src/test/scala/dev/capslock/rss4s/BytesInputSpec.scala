package dev.capslock.rss4s

import java.nio.charset.StandardCharsets
import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers


class BytesInputSpec extends AnyFunSpec, Matchers:
  private def ascii(s: String): Array[Byte] = s.getBytes(StandardCharsets.US_ASCII)
  private def bytes(values: Int*): Array[Byte] = values.map(_.toByte).toArray

  // Returns an RSS 2.0 document whose channel title is `title`, after `prefix` (a byte order mark or nothing) and
  // an XML declaration naming `encoding`, if any.
  private def feed(
      title: Array[Byte],
      encoding: Option[String] = None,
      prefix: Array[Byte] = Array.empty,
  ): Array[Byte] =
    val declaration = encoding.fold("")(e => s"""<?xml version="1.0" encoding="$e"?>""")
    prefix ++ ascii(s"""$declaration<rss version="2.0"><channel><title>""") ++ title ++
      ascii("</title></channel></rss>")

  // Returns the string of `codePoints`, which tells apart characters that look alike, such as U+301C and U+FF5E.
  private def text(codePoints: Int*): String = String(codePoints.toArray, 0, codePoints.length)

  // Returns the channel title that parseFeed reads from `input`.
  private def title(input: Array[Byte]): Either[ParseFeedError, String] =
    parseFeed(input).map(_.title)

  describe("given bytes without a byte order mark or an XML declaration"):
    it("reads them as UTF-8"):
      title(feed(bytes(0xe3, 0x81, 0x82))) shouldBe Right(text(0x3042))

    it("replaces bytes that are invalid in UTF-8 with U+FFFD"):
      title(feed(bytes(0xc3, 0x28))) shouldBe Right(text(0xfffd, 0x0028))

  describe("given a byte order mark"):
    it("reads UTF-8 after a UTF-8 byte order mark"):
      title(
        feed(
          bytes(0xe3, 0x81, 0x82),
          prefix = bytes(0xef, 0xbb, 0xbf),
        )
      ) shouldBe Right(text(0x3042))

    it("reads UTF-16BE after a UTF-16BE byte order mark"):
      val document = s"""<rss version="2.0"><channel><title>${text(0x3042)}</title></channel></rss>"""
      title(bytes(0xfe, 0xff) ++ document.getBytes(StandardCharsets.UTF_16BE)) shouldBe Right(
        text(0x3042)
      )

    it("reads UTF-16LE after a UTF-16LE byte order mark"):
      val document = s"""<rss version="2.0"><channel><title>${text(0x3042)}</title></channel></rss>"""
      title(bytes(0xff, 0xfe) ++ document.getBytes(StandardCharsets.UTF_16LE)) shouldBe Right(
        text(0x3042)
      )

    it("follows the byte order mark when the XML declaration names another encoding"):
      title(
        feed(bytes(0xe3, 0x81, 0x82), Some("Shift_JIS"), bytes(0xef, 0xbb, 0xbf))
      ) shouldBe Right(text(0x3042))

  describe("given an XML declaration naming Shift_JIS"):
    it("decodes characters as browsers do, including Windows extensions"):
      val input = bytes(
        0x82, 0xa0, // HIRAGANA LETTER A
        0xb1, // HALFWIDTH KATAKANA LETTER A
        0x87, 0x40, // CIRCLED DIGIT ONE, a Windows extension
        0x81, 0x60, // FULLWIDTH TILDE, as browsers decode it
        0xf0, 0x40, // the first end-user-defined character
      )
      title(feed(input, Some("Shift_JIS"))) shouldBe Right(
        text(0x3042, 0xff71, 0x2460, 0xff5e, 0xe000)
      )

    for label <- List(
      "shift_jis",
      "SHIFT_JIS",
      "sjis",
      "x-sjis",
      "windows-31j",
      "ms932",
      "csshiftjis",
    ) do
      it(s"accepts the name $label"):
        title(feed(bytes(0x87, 0x40), Some(label))) shouldBe Right(text(0x2460))

    it("replaces bytes that are invalid in Shift_JIS with U+FFFD and reads the rest"):
      title(feed(bytes(0xa0, 0x82, 0xa0), Some("Shift_JIS"))) shouldBe Right(text(0xfffd, 0x3042))

    it("reads a declaration in single quotes"):
      val input = ascii(
        "<?xml version='1.0' encoding='Shift_JIS'?><rss version='2.0'><channel><title>"
      ) ++
        bytes(0x82, 0xa0) ++ ascii("</title></channel></rss>")
      title(input) shouldBe Right(text(0x3042))

  describe("given an XML declaration naming EUC-JP"):
    it("decodes characters as browsers do, including JIS X 0212 and Windows extensions"):
      val input = bytes(
        0xa4, 0xa2, // HIRAGANA LETTER A
        0x8e, 0xb1, // HALFWIDTH KATAKANA LETTER A
        0xad, 0xa1, // CIRCLED DIGIT ONE
        0x8f, 0xb0, 0xa1, // CJK UNIFIED IDEOGRAPH-4E02, from JIS X 0212
      )
      title(feed(input, Some("EUC-JP"))) shouldBe Right(text(0x3042, 0xff71, 0x2460, 0x4e02))

    for label <- List("euc-jp", "x-euc-jp", "cseucpkdfmtjapanese") do
      it(s"accepts the name $label"):
        title(feed(bytes(0xa4, 0xa2), Some(label))) shouldBe Right(text(0x3042))

  describe("given an XML declaration naming ISO-2022-JP"):
    it("decodes JIS X 0208 and half-width katakana between escape sequences"):
      val input = bytes(0x1b, 0x24, 0x42, 0x24, 0x22, 0x1b, 0x28, 0x49, 0x31, 0x1b, 0x28, 0x42)
      title(feed(input, Some("ISO-2022-JP"))) shouldBe Right(text(0x3042, 0xff71))

    it("returns U+FFFD for an escape sequence that directly follows another"):
      val input = bytes(0x1b, 0x28, 0x4a, 0x1b, 0x28, 0x42, 0x41)
      title(feed(input, Some("csiso2022jp"))) shouldBe Right(text(0xfffd, 0x0041))

  describe("given an XML declaration naming another encoding"):
    it("decodes ISO-8859-1 as the JVM does"):
      title(feed(bytes(0xe9), Some("ISO-8859-1"))) shouldBe Right(text(0x00e9))

    it("decodes windows-1252 as the JVM does"):
      title(feed(bytes(0x80), Some("windows-1252"))) shouldBe Right(text(0x20ac))

    it("returns InvalidXml for an encoding the JVM does not support"):
      parseFeed(feed(ascii("t"), Some("no-such-encoding"))) shouldBe Left(ParseFeedError.InvalidXml)

  describe("given bytes that are not a feed"):
    it("returns InvalidXml for bytes that are not well-formed XML"):
      parseFeed(ascii("<rss>")) shouldBe Left(ParseFeedError.InvalidXml)

    it("returns InvalidXml for no bytes"):
      parseFeed(Array.emptyByteArray) shouldBe Left(ParseFeedError.InvalidXml)
end BytesInputSpec
