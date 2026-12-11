package dev.capslock.rss4s.internal

import dev.capslock.rss4s.Feed
import dev.capslock.rss4s.Item
import scala.xml.Elem
import scala.xml.Node

import Values.*


/** Reads RSS 2.0 documents, whose root element is `rss`. */
private[rss4s] object Rss20:
  /** Returns the feed of the RSS 2.0 document whose root element is `root`. */
  def parse(root: Elem): Feed =
    // RSS 2.0 elements have no namespace. Matching on it skips extension elements such as `atom:link`.
    val ns = Option(root.namespace)
    children(root, ns, "channel").headOption match
      case None          => Feed("")
      case Some(channel) =>
        Feed(
          title = childText(channel, ns, "title").getOrElse(""),
          link = childText(channel, ns, "link").flatMap(uri),
          description = childText(channel, ns, "description"),
          items = children(channel, ns, "item").map(parseItem(_, ns)),
        )

  private def parseItem(item: Node, ns: Option[String]): Item = Item(
    title = childText(item, ns, "title").getOrElse(""),
    link = childText(item, ns, "link").flatMap(uri),
    description = childText(item, ns, "description"),
    publishedAt = childText(item, ns, "pubDate").flatMap(rfc1123DateTime),
    id = childText(item, ns, "guid").flatMap(identifier),
  )
end Rss20
