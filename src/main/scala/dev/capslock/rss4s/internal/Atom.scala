package dev.capslock.rss4s.internal

import dev.capslock.rss4s.Feed
import dev.capslock.rss4s.Item
import dev.capslock.rss4s.ParseOptions
import java.net.URI
import scala.xml.Elem
import scala.xml.Node

import Values.*


/** Reads Atom documents, whose root element is `feed`. */
private[rss4s] object Atom:
  /** Returns the feed of the Atom document whose root element is `root`, read with `options`. */
  def parse(root: Elem, options: ParseOptions): Feed =
    val ns = Option(root.namespace)
    Feed(
      title = childText(root, ns, "title").getOrElse(""),
      link = alternateLink(root, ns),
      description = childText(root, ns, "subtitle"),
      items = children(root, ns, "entry").map(parseEntry(_, ns, options)),
    )

  private def parseEntry(entry: Node, ns: Option[String], options: ParseOptions): Item = Item(
    title = childText(entry, ns, "title").getOrElse(""),
    link = alternateLink(entry, ns),
    description = childText(entry, ns, "summary"),
    publishedAt = childText(entry, ns, "published").flatMap(isoOffsetDateTime),
    id = childText(entry, ns, "id").flatMap(identifier),
    updatedAt = childText(entry, ns, "updated").flatMap(isoOffsetDateTime),
  )

  // RFC 4287 4.2.7.2: a link without `rel` is an alternate link.
  private def alternateLink(parent: Node, ns: Option[String]): Option[URI] = children(
    parent,
    ns,
    "link",
  )
    .find(link => attribute(link, None, "rel").forall(_ == "alternate"))
    .flatMap(link => attribute(link, None, "href"))
    .flatMap(uri)
end Atom
