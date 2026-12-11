package dev.capslock.rss4s.internal.encoding

import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import scala.util.Try


/** Turns the bytes of an XML document into its text. */
private[rss4s] object DocumentText:
  /** Returns the text of the XML document `bytes`, or `None` when its declared encoding is not supported. Bytes that
   *  are invalid in the encoding become U+FFFD.
   */
  def decode(bytes: Array[Byte]): Option[String] =
    // The encoding is decided in three steps:
    // 1. A byte order mark shows it, even when the XML declaration names another.
    // 2. Without a byte order mark, the XML declaration names it.
    // 3. Without either, it is UTF-8.
    val (encoding, content) = byteOrderMark(bytes) match
      case Some((encoding, length)) => (encoding, bytes.drop(length))
      case None                     => declaredEncoding(bytes) match
        case Some(encoding) => (encoding, bytes)
        case None           => ("UTF-8", bytes)
    decoderFor(encoding).map(decode => decode(content))

  /** Returns the encoding that a byte order mark at the start of `bytes` shows, with the length of the mark. */
  private def byteOrderMark(bytes: Array[Byte]): Option[(String, Int)] =
    def startsWith(mark: Int*) = bytes.length >= mark.length
      && mark.indices.forall(i => (bytes(i) & 0xff) == mark(i))
    if startsWith(0xef, 0xbb, 0xbf) then Some(("UTF-8", 3))
    else if startsWith(0xfe, 0xff) then Some(("UTF-16BE", 2))
    else if startsWith(0xff, 0xfe) then Some(("UTF-16LE", 2))
    else None

  private val XmlDeclaration =
    """<\?xml\s+version\s*=\s*(?:"[^"]*"|'[^']*')\s+encoding\s*=\s*(?:"([^"]*)"|'([^']*)')""".r

  /** Returns the encoding that the XML declaration at the start of `bytes` names. */
  private def declaredEncoding(bytes: Array[Byte]): Option[String] =
    // The declaration is read as ASCII. A document in UTF-16, whose declaration is not, must begin with a byte order
    // mark (XML 1.0, 4.3.3), so step 1 has decided its encoding before this.
    val declaration = new String(
      bytes.take(bytes.indexOf('>'.toByte) + 1),
      StandardCharsets.ISO_8859_1,
    )
    XmlDeclaration.findPrefixMatchOf(declaration).map(m => Option(m.group(1)).getOrElse(m.group(2)))

  /** Returns the function that decodes bytes in `encoding`, or `None` when `encoding` is not supported. */
  private def decoderFor(encoding: String): Option[Array[Byte] => String] =
    // Shift_JIS, EUC-JP and ISO-2022-JP are decoded as browsers do, and other encodings as the JVM does.
    japaneseDecoderFor(encoding).orElse(jvmDecoderFor(encoding))

  // The labels of the WHATWG Encoding Standard for its Japanese encodings.
  private val JapaneseDecoders: Map[String, Array[Byte] => String] =
    def labels(names: String*)(decoder: Decoder[?]) =
      names.map(_ -> ((b: Array[Byte]) => Decoder.decode(decoder, b)))
    (labels(
      "csshiftjis",
      "ms932",
      "ms_kanji",
      "shift-jis",
      "shift_jis",
      "sjis",
      "windows-31j",
      "x-sjis",
    )(ShiftJis) ++
      labels("cseucpkdfmtjapanese", "euc-jp", "x-euc-jp")(EucJp) ++
      labels("csiso2022jp", "iso-2022-jp")(Iso2022Jp)).toMap

  private def japaneseDecoderFor(encoding: String): Option[Array[Byte] => String] =
    JapaneseDecoders.get(encoding.trim.toLowerCase(java.util.Locale.ROOT))

  private def jvmDecoderFor(encoding: String): Option[Array[Byte] => String] = Try(
    Charset.forName(encoding.trim)
  ).toOption.map(charset => bytes => new String(bytes, charset))
end DocumentText
