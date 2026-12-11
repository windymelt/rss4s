package dev.capslock.rss4s.internal

import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.Locale
import scala.util.Try


/** Reads RFC 822 date-times such as `Tue, 10 Jun 2003 04:00:00 EST`, the format of RSS 2.0 `pubDate`. */
private[rss4s] object Rfc822DateTime:
  private val BuiltInTimeZoneNames: Map[String, ZoneOffset] = Map(
    "UT" -> 0,
    "GMT" -> 0,
    "Z" -> 0,
    "EST" -> -5,
    "EDT" -> -4,
    "CST" -> -6,
    "CDT" -> -5,
    "MST" -> -7,
    "MDT" -> -6,
    "PST" -> -8,
    "PDT" -> -7,
    "JST" -> 9,
  ).map((name, hours) => name -> ZoneOffset.ofHours(hours))

  private val Months =
    List("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")

  // An optional day of the week, then day, month, year, hour, minute, optional second and time zone.
  private val Format =
    """(?i)(?:(?:Mon|Tue|Wed|Thu|Fri|Sat|Sun),\s*)?(\d{1,2})\s+([a-z]{3})\s+(\d{4}|\d{2})\s+(\d{2}):(\d{2})(?::(\d{2}))?\s+(\S+)""".r

  private val NumericOffset = """([+-])(\d{2})(\d{2})""".r

  /** Returns the date-time of `s`, or `None` when it is not an RFC 822 date-time of an existing date. Surrounding
   *  whitespace is ignored. The day of the week is not checked against the date. A two-digit year from 00 to 49 is
   *  in the 2000s, and one from 50 to 99 in the 1900s. A time zone is a numeric offset, a built-in name or a name in
   *  `timeZoneNames`, which replaces the built-in name of the same spelling. Names are case-insensitive.
   */
  def parse(s: String, timeZoneNames: Map[String, ZoneOffset]): Option[OffsetDateTime] =
    s.trim match
      case Format(day, month, year, hour, minute, second, zone) =>
        for
          monthNumber <- Some(Months.indexOf(month.toLowerCase(Locale.ROOT)) + 1).filter(_ > 0)
          offset <- offset(zone, timeZoneNames)
          dateTime <- Try(
            OffsetDateTime.of(
              fullYear(year),
              monthNumber,
              day.toInt,
              hour.toInt,
              minute.toInt,
              Option(second).fold(0)(_.toInt),
              0,
              offset,
            )
          ).toOption
        yield dateTime
      case _ => None

  private def fullYear(year: String): Int =
    if year.length == 4 then year.toInt
    else if year.toInt < 50 then 2000 + year.toInt
    else 1900 + year.toInt

  private def offset(zone: String, timeZoneNames: Map[String, ZoneOffset]): Option[ZoneOffset] =
    zone match
      case NumericOffset(sign, hours, minutes) =>
        val direction = if sign == "-" then -1 else 1
        Try(ZoneOffset.ofHoursMinutes(direction * hours.toInt, direction * minutes.toInt)).toOption
      case name =>
        def normalized(names: Map[String, ZoneOffset]) = names.map((n, o) =>
          n.toUpperCase(Locale.ROOT) -> o
        )
        (normalized(BuiltInTimeZoneNames) ++ normalized(timeZoneNames)).get(
          name.toUpperCase(Locale.ROOT)
        )
end Rfc822DateTime
