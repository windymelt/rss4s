package dev.capslock.rss4s.internal

import dev.capslock.rss4s.Feed
import dev.capslock.rss4s.Item
import java.net.URI
import scala.xml.Elem
import scala.xml.Node

import Values.*


/** Reads Atom documents, whose root element is `feed`. */
private[rss4s] object Atom:
  /** Returns the feed of the Atom document whose root element is `root`. */
  def parse(root: Elem): Feed =
    val ns = Option(root.namespace)
    Feed(
      title = childText(root, ns, "title").getOrElse(""),
      link = firstLink(root, ns),
      description = childText(root, ns, "subtitle"),
      items = children(root, ns, "entry").map(parseEntry(_, ns)),
    )

  private def parseEntry(entry: Node, ns: Option[String]): Item = Item(
    title = childText(entry, ns, "title").getOrElse(""),
    link = firstLink(entry, ns),
    description = childText(entry, ns, "summary"),
    publishedAt = childText(entry, ns, "published").flatMap(isoOffsetDateTime),
  )

  private def firstLink(parent: Node, ns: Option[String]): Option[URI] = children(
    parent,
    ns,
    "link",
  ).headOption
    .flatMap(link => attribute(link, None, "href"))
    .flatMap(uri)
end Atom
