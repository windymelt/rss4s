# rss4s

[![Maven Central](https://maven-badges.sml.io/maven-central/dev.capslock/rss4s_3/badge.svg)](https://maven-badges.sml.io/maven-central/dev.capslock/rss4s_3/)

rss4s parses RSS 1.0, RSS 2.0 and Atom feeds into a common `Feed` model for Scala 3. It requires Java 11 or later.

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

`parseFeed` never throws and writes nothing to standard output or standard error. It returns:

- `Left(InvalidXml)` when the input is not well-formed XML or refers to an external entity. External DTDs and entities are never loaded.
- `Left(InvalidFeed)` when the root element is not `rss` (RSS 2.0), `rdf:RDF` (RSS 1.0) or `feed` (Atom).
- `Right(feed)` otherwise, even when optional elements are missing.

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

- A missing title is an empty string. Other missing values are `None`.
- Links are `java.net.URI`. A link that is not a valid URI is `None`, and a relative link is returned without being resolved.
- The alternate `link` of Atom is the first `link` whose `rel` is `alternate` or absent.
- Dates are `None` when they are not in RFC 1123 format (RSS 2.0) or ISO 8601 format with an offset (RSS 1.0, Atom).

## License

BSD 2-Clause. See [LICENSE](LICENSE).
