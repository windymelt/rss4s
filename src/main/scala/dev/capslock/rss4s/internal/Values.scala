package dev.capslock.rss4s.internal

import java.net.URI
import java.time.format.DateTimeFormatter
import java.time.OffsetDateTime
import scala.util.Try
import scala.xml.Elem
import scala.xml.Node


/** Total functions that pick values out of XML elements. None of them throws. */
private[rss4s] object Values:
  /** Returns the child elements of `parent` named `label` in the namespace `ns` (`None` for no namespace). */
  def children(parent: Node, ns: Option[String], label: String): List[Elem] =
    parent.child.toList.collect:
      case e: Elem if e.label == label && Option(e.namespace) == ns => e

  /** Returns the text of the first such child element, or `None` when there is none or its text is empty. */
  def childText(parent: Node, ns: Option[String], label: String): Option[String] =
    children(parent, ns, label).headOption.map(_.text).filter(_.nonEmpty)

  /** Returns the value of the attribute `key` of `node` in the namespace `ns` (`None` for no namespace). */
  def attribute(node: Node, ns: Option[String], key: String): Option[String] =
    val values = ns match
      case Some(uri) => node.attribute(uri, key)
      case None      => node.attribute(key)
    values.map(_.text)

  /** Returns `s` as a URI, or `None` when `s` is blank or not a valid URI. Surrounding whitespace is ignored. */
  def uri(s: String): Option[URI] = Some(s.trim)
    .filter(_.nonEmpty)
    .flatMap(t => Try(new URI(t)).toOption)

  /** Returns `s` without surrounding whitespace, or `None` when it is blank. */
  def identifier(s: String): Option[String] = Some(s.trim).filter(_.nonEmpty)

  /** Returns the date-time of an RFC 1123 string such as `Mon, 02 Sep 2024 22:34:39 +0900`. */
  def rfc1123DateTime(s: String): Option[OffsetDateTime] =
    parseDateTime(s, DateTimeFormatter.RFC_1123_DATE_TIME)

  /** Returns the date-time of an ISO 8601 string with an offset, such as `2025-02-03T23:20:29+09:00`. */
  def isoOffsetDateTime(s: String): Option[OffsetDateTime] =
    parseDateTime(s, DateTimeFormatter.ISO_OFFSET_DATE_TIME)

  private def parseDateTime(s: String, format: DateTimeFormatter): Option[OffsetDateTime] =
    Try(OffsetDateTime.parse(s.trim, format)).toOption
end Values
