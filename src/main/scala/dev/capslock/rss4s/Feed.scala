package dev.capslock.rss4s

import java.net.URI
import java.time.OffsetDateTime


/** A feed read from an RSS 1.0, RSS 2.0 or Atom document.
 *
 *  @param link
 *    the web page the feed belongs to. `None` when the document has no link or the link is not a valid URI. A
 *    relative URI is returned as it is written.
 */
case class Feed(
    title: String,
    link: Option[URI] = None,
    description: Option[String] = None,
    items: List[Item] = List.empty,
)


/** An item (RSS) or entry (Atom) of a feed.
 *
 *  @param link
 *    the web page of the item. `None` when the item has no link or the link is not a valid URI. A relative URI is
 *    returned as it is written.
 *  @param id
 *    the identifier of the item: `guid` (RSS 2.0), `rdf:about` (RSS 1.0) or `id` (Atom).
 *  @param publishedAt
 *    `pubDate` (RSS 2.0), `dc:date` (RSS 1.0) or `published` (Atom). `None` when missing or not parseable. See
 *    [[ParseOptions.timeZoneNames]] for the time zone names `pubDate` may use.
 *  @param updatedAt
 *    `updated` (Atom). Always `None` for RSS.
 *  @param content
 *    the body of the item as an HTML fragment: `content:encoded` (RSS 1.0 and RSS 2.0) or `content` (Atom). An Atom
 *    `content` of type `text` is returned with `&`, `<` and `>` escaped, one of type `xhtml` as the markup inside its
 *    `div` with element prefixes removed, and one with a `src` attribute or a media type as `None`. `None` also when
 *    the body is missing or empty, or when [[ParseOptions.includeContent]] is `false`.
 */
case class Item(
    title: String,
    link: Option[URI] = None,
    description: Option[String] = None,
    publishedAt: Option[OffsetDateTime] = None,
    id: Option[String] = None,
    updatedAt: Option[OffsetDateTime] = None,
    content: Option[String] = None,
)


/** The reason [[parseFeed]] could not read a document. */
enum ParseFeedError:
  /** The input is not well-formed XML, refers to an external entity, or is bytes in an encoding that is not supported. */
  case InvalidXml

  /** The input is well-formed XML, but its root element is not `rss`, `rdf:RDF` or `feed`. */
  case InvalidFeed
