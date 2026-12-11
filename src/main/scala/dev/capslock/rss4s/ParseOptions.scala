package dev.capslock.rss4s

import java.time.ZoneOffset


/** Options for [[parseFeed]].
 *
 *  @param timeZoneNames
 *    time zone names for RSS 2.0 `pubDate`, in addition to `UT`, `GMT`, `Z`, `EST`, `EDT`, `CST`, `CDT`, `MST`,
 *    `MDT`, `PST`, `PDT` and `JST`. Names are matched case-insensitively, and a name given here replaces the built-in
 *    one. A name containing whitespace matches no date.
 *  @param includeContent
 *    whether to read the body of each item into [[Item.content]]. When `false`, `content` is always `None`.
 */
case class ParseOptions(
    timeZoneNames: Map[String, ZoneOffset] = Map.empty,
    includeContent: Boolean = true,
)
