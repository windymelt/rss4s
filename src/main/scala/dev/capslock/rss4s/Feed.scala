package dev.capslock.rss4s

import java.net.URL
import java.time.OffsetDateTime


/** A feed read from an RSS 2.0 or Atom document. */
case class Feed(
    title: String,
    link: URL,
    description: Option[String] = None,
    items: List[Item] = List.empty,
)


/** An item (RSS) or entry (Atom) of a feed. */
case class Item(
    title: String,
    link: URL,
    description: Option[String] = None,
    publishedAt: Option[OffsetDateTime] = None,
)


/** The reason [[parseFeed]] could not read a document. */
enum ParseFeedError:
  case InvalidXml
  case InvalidFeed
  case Unknown
