# rss4s

[![Maven Central](https://maven-badges.sml.io/maven-central/dev.capslock/rss4s_3/badge.svg)](https://maven-badges.sml.io/maven-central/dev.capslock/rss4s_3/)

rss4s parses RSS 1.0, RSS 2.0 and Atom feeds into a common `Feed` model for Scala 3. It requires Java 17 or later.

## Installation

```scala
libraryDependencies += "dev.capslock" %% "rss4s" % "<version>"
```

Replace `<version>` with the version shown in the badge above.

## Usage

```scala
import dev.capslock.rss4s.*

val xml: String = ??? // the feed document

parseFeed(xml) match
  case Right(feed) =>
    println(feed.title)
    feed.items.foreach(item => println(s"${item.title} ${item.link.getOrElse("")}"))
  case Left(ParseFeedError.InvalidXml)  => println("not well-formed XML")
  case Left(ParseFeedError.InvalidFeed) => println("not an RSS or Atom feed")
```

`parseFeed` takes the document as a `String` or as bytes (`Array[Byte]`). It never throws and writes nothing to standard output or standard error. It returns:

- `Left(InvalidXml)` when the input is not well-formed XML or refers to an external entity, or when bytes are in an encoding the JVM does not support. External DTDs and entities are never loaded.
- `Left(InvalidFeed)` when the root element is not `rss` (RSS 2.0), `rdf:RDF` (RSS 1.0) or `feed` (Atom).
- `Right(feed)` otherwise, even when optional elements are missing.

### Bytes and encodings

`parseFeed(bytes)` decodes the bytes in the encoding that a byte order mark shows; without one, in the encoding the XML declaration names; without either, in UTF-8.

- Shift_JIS, EUC-JP and ISO-2022-JP, under any name browsers accept for them (such as `sjis` and `windows-31j`), are decoded into the same characters as browsers decode them. Windows extensions such as `①` are read.
- Other encodings are decoded as the JVM decodes them.
- Bytes that are invalid in the encoding become U+FFFD.

To follow the charset of an HTTP `Content-Type` header instead, decode the bytes yourself and pass the `String`.

### Options

`parseFeed(input, options)` takes `ParseOptions`:

```scala
import java.time.ZoneOffset

parseFeed(xml, ParseOptions(
  timeZoneNames = Map("KST" -> ZoneOffset.ofHours(9)), // time zone names for RSS 2.0 pubDate
  includeContent = false,                              // leave Item.content as None
))
```

### Fields

| Field                | RSS 2.0               | RSS 1.0               | Atom                            |
| -------------------- | --------------------- | --------------------- | ------------------------------- |
| `Feed.title`         | `channel/title`       | `channel/title`       | `title`                         |
| `Feed.link`          | `channel/link`        | `channel/link`        | alternate `link`                |
| `Feed.description`   | `channel/description` | `channel/description` | `subtitle`                      |
| `Feed.items`         | `channel/item`        | `item`                | `entry`                         |
| `Item.title`         | `title`               | `title`               | `title`                         |
| `Item.link`          | `link`                | `link`                | alternate `link`                |
| `Item.description`   | `description`         | `description`         | `summary`                       |
| `Item.id`            | `guid`                | `rdf:about`           | `id`                            |
| `Item.publishedAt`   | `pubDate`             | `dc:date`             | `published`                     |
| `Item.updatedAt`     | (none)                | (none)                | `updated`                       |
| `Item.content`       | `content:encoded`     | `content:encoded`     | `content`                       |

- A missing title is an empty string. Other missing values are `None`.
- Links are `java.net.URI`. A link that is not a valid URI is `None`, and a relative link is returned without being resolved.
- The alternate `link` of Atom is the first `link` whose `rel` is `alternate` or absent.
- `Item.content` is an HTML fragment. Atom `content` of type `text` is escaped, that of type `xhtml` is the markup inside its `div` without element prefixes, and that with a `src` attribute or a media type is `None`.
- Dates are `None` when they cannot be read. RSS 2.0 dates are in RFC 822 format, such as `Tue, 10 Jun 2003 04:00:00 EST`:
  - The day of the week is optional and is not checked against the date.
  - A two-digit year from 00 to 49 is in the 2000s, and one from 50 to 99 in the 1900s.
  - The time zone is a numeric offset such as `+0900`, or one of `UT`, `GMT`, `Z`, `EST`, `EDT`, `CST`, `CDT`, `MST`, `MDT`, `PST`, `PDT` and `JST`, or a name given in `ParseOptions.timeZoneNames`. Names are case-insensitive.
- RSS 1.0 and Atom dates are in ISO 8601 format with an offset, such as `2025-02-03T23:20:29+09:00`.

## License

BSD 2-Clause. See [LICENSE](LICENSE).

The Shift_JIS, EUC-JP and ISO-2022-JP decoders use the index files of the [WHATWG Encoding Standard](https://encoding.spec.whatwg.org/), Copyright © WHATWG (Apple, Google, Mozilla, Microsoft), licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
