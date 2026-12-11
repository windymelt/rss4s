package dev.capslock.rss4s.internal

import dev.capslock.rss4s.Feed
import dev.capslock.rss4s.Item
import dev.capslock.rss4s.ParseOptions
import scala.xml.Elem
import scala.xml.Node

import Values.*


/** Reads RSS 1.0 documents, whose root element is `rdf:RDF`. */
private[rss4s] object Rss10:
  private val Rss = Some("http://purl.org/rss/1.0/")
  private val Rdf = Some("http://www.w3.org/1999/02/22-rdf-syntax-ns#")
  private val DublinCore = Some("http://purl.org/dc/elements/1.1/")

  /** Returns the feed of the RSS 1.0 document whose root element is `root`, read with `options`. */
  def parse(root: Elem, options: ParseOptions): Feed =
    // Unlike RSS 2.0, items are children of the root element, not of `channel`.
    val items = children(root, Rss, "item").map(parseItem(_, options))
    children(root, Rss, "channel").headOption match
      case None => Feed(
        "",
        items = items,
      )
      case Some(channel) =>
        Feed(
          title = childText(channel, Rss, "title").getOrElse(""),
          link = childText(channel, Rss, "link").flatMap(uri),
          description = childText(channel, Rss, "description"),
          items = items,
        )

  private def parseItem(item: Node, options: ParseOptions): Item = Item(
    title = childText(item, Rss, "title").getOrElse(""),
    link = childText(item, Rss, "link").flatMap(uri),
    description = childText(item, Rss, "description"),
    publishedAt = childText(item, DublinCore, "date").flatMap(isoOffsetDateTime),
    id = attribute(item, Rdf, "about").flatMap(identifier),
    content = if options.includeContent then encodedContent(item) else None,
  )
end Rss10
