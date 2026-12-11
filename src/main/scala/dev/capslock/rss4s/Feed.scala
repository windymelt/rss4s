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
  /** The input is not well-formed XML, or it refers to an external entity. */
  case InvalidXml

  /** The input is well-formed XML, but its root element is not `rss` or `feed`. */
  case InvalidFeed
