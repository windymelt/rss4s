package dev.capslock.rss4s

import dev.capslock.rss4s.internal.Atom
import dev.capslock.rss4s.internal.Rss20

/** Returns the feed read from an RSS 2.0 or Atom document. */
def parseFeed(feedString: String): Either[ParseFeedError, Feed] =
  val feed = scala.xml.parsing.XhtmlParser(scala.io.Source.fromString(feedString))

  if Rss20.seemsLike(feed) then Rss20.parse(feed)
  else if Atom.seemsLike(feed) then Atom.parse(feed)
  else Left(ParseFeedError.InvalidFeed)
