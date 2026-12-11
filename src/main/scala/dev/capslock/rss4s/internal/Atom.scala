package dev.capslock.rss4s.internal

import dev.capslock.rss4s.Feed
import dev.capslock.rss4s.Item
import java.time.OffsetDateTime
import scala.xml.Node
import scala.xml.NodeSeq

import Values.*


/** Reads Atom documents. */
private[rss4s] object Atom:
  def parse(tree: NodeSeq): Feed =
    import cats.syntax.option.*

    val title = (tree \ "title").text
    val link = (tree \ "link").headOption.flatMap(_.attribute("href")).map(_.text).flatMap(uri)

    val description = (tree \ "subtitle").text.some.filter(_.nonEmpty)

    Feed(title, link, description, (tree \ "entry").map(parseAtomItem).toList)

  private def parseAtomItem(item: Node): Item =
    import cats.syntax.option.*

    val title = (item \ "title").text
    val link = (item \ "link").headOption.flatMap(_.attribute("href")).map(_.text).flatMap(uri)
    val description = (item \ "summary").text.some.filter(_.nonEmpty)
    val publishedAt = (item \ "published").text.some.filter(_.nonEmpty)
    val parsedPublishedAt = publishedAt.flatMap(parseAtomDateTime)

    Item(title, link, description, parsedPublishedAt)

  private def parseAtomDateTime(s: String): Option[OffsetDateTime] =
    import java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME
    import scala.util.control.Exception.allCatch

    // https://www.ietf.org/rfc/rfc4287.txt
    // 3.3. Date Constructs
    // > A Date construct is an element whose content MUST conform to the
    // > "date-time" production in [RFC3339].
    // ISO 8601 is a profile of RFC 3339.
    // Hence we sometimes fail to parse RFC 3339 dates with this implementation.

    allCatch.opt(OffsetDateTime.parse(s, ISO_OFFSET_DATE_TIME))
end Atom
