package dev.capslock.rss4s.internal

import dev.capslock.rss4s.Feed
import dev.capslock.rss4s.Item
import dev.capslock.rss4s.ParseOptions
import java.net.URI
import scala.xml.Elem
import scala.xml.Node
import scala.xml.TopScope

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
    content = if options.includeContent then content(entry, ns) else None,
  )

  // RFC 4287 4.1.3: `type` is text, html, xhtml or a media type, and `src` points to content outside the document.
  private def content(entry: Node, ns: Option[String]): Option[String] =
    children(entry, ns, "content").headOption
      .filter(content => attribute(content, None, "src").isEmpty)
      .flatMap: content =>
        attribute(content, None, "type") match
          case None | Some("text") => Some(escapeHtml(content.text))
          case Some("html")        => Some(content.text)
          case Some("xhtml")       => children(content, Some(Xhtml), "div").headOption.map(
            _.child.map(withoutPrefixes).mkString
          )
          case Some(_) => None
      .filter(_.nonEmpty)

  private val Xhtml = "http://www.w3.org/1999/xhtml"

  private def escapeHtml(text: String): String =
    text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

  // Drops element prefixes and namespace declarations, so that XHTML is written as plain HTML tags.
  private def withoutPrefixes(node: Node): Node =
    node match
      case e: Elem => e.copy(
        // scala-xml represents an element without a prefix by a null prefix.
        prefix = null, // scruff: ignore(no_null)
        scope = TopScope,
        child = e.child.map(withoutPrefixes),
      )
      case other => other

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
