package dev.capslock.rss4s

import dev.capslock.rss4s.internal.encoding.DocumentText
import dev.capslock.rss4s.internal.Atom
import dev.capslock.rss4s.internal.Rss10
import dev.capslock.rss4s.internal.Rss20
import dev.capslock.rss4s.internal.XmlDocument

/** Returns the feed read from an RSS 1.0, RSS 2.0 or Atom document, with the default [[ParseOptions]].
 *
 *  The format is chosen by the root element: `rss` for RSS 2.0, `rdf:RDF` for RSS 1.0 and `feed` for Atom. This
 *  function does not throw for any input and writes nothing to standard output or standard error. It never reads
 *  external DTDs or external entities.
 */
def parseFeed(feedString: String): Either[ParseFeedError, Feed] =
  parseFeed(feedString, ParseOptions())

/** Returns the feed read from an RSS 1.0, RSS 2.0 or Atom document, as `parseFeed(feedString)` does, with
 *  `options`.
 */
def parseFeed(feedString: String, options: ParseOptions): Either[ParseFeedError, Feed] =
  XmlDocument.load(feedString).toRight(ParseFeedError.InvalidXml).flatMap: root =>
    root.label match
      case "rss"  => Right(Rss20.parse(root, options))
      case "RDF"  => Right(Rss10.parse(root, options))
      case "feed" => Right(Atom.parse(root, options))
      case _      => Left(ParseFeedError.InvalidFeed)

/** Returns the feed read from the bytes of an RSS 1.0, RSS 2.0 or Atom document, with the default [[ParseOptions]].
 *
 *  The encoding is the one a byte order mark shows; without one, the one the XML declaration names; without either,
 *  UTF-8. Shift_JIS, EUC-JP and ISO-2022-JP, under the names browsers accept for them, are decoded into the same
 *  characters as browsers decode them, and other encodings as the JVM decodes them. Bytes that are invalid in the
 *  encoding become U+FFFD. When the JVM does not support the declared encoding, the result is
 *  [[ParseFeedError.InvalidXml]]. Otherwise this function behaves as `parseFeed(feedString)` does.
 */
def parseFeed(feedBytes: Array[Byte]): Either[ParseFeedError, Feed] =
  parseFeed(feedBytes, ParseOptions())

/** Returns the feed read from the bytes of an RSS 1.0, RSS 2.0 or Atom document, as `parseFeed(feedBytes)` does,
 *  with `options`.
 */
def parseFeed(feedBytes: Array[Byte], options: ParseOptions): Either[ParseFeedError, Feed] =
  DocumentText.decode(feedBytes).toRight(ParseFeedError.InvalidXml).flatMap(parseFeed(_, options))
