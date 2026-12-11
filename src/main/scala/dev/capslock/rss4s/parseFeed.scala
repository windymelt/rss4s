package dev.capslock.rss4s

import dev.capslock.rss4s.internal.Atom
import dev.capslock.rss4s.internal.Rss20
import dev.capslock.rss4s.internal.XmlDocument

/** Returns the feed read from an RSS 2.0 or Atom document.
 *
 *  The format is chosen by the root element: `rss` for RSS 2.0 and `feed` for Atom. Input that is not well-formed XML
 *  is reported as [[ParseFeedError.InvalidXml]], and nothing is written to standard output or standard error. External
 *  DTDs and external entities are never read.
 */
def parseFeed(feedString: String): Either[ParseFeedError, Feed] =
  XmlDocument.load(feedString).toRight(ParseFeedError.InvalidXml).flatMap: root =>
    root.label match
      case "rss"  => Right(Rss20.parse(root))
      case "feed" => Right(Atom.parse(root))
      case _      => Left(ParseFeedError.InvalidFeed)
