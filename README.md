# rss4s

[![Maven Central](https://maven-badges.sml.io/maven-central/dev.capslock/rss4s_3/badge.svg)](https://maven-badges.sml.io/maven-central/dev.capslock/rss4s_3/)

rss4s parses RSS 2.0 and Atom feeds into a common `Feed` model for Scala 3.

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
    feed.items.foreach(item => println(s"${item.title} ${item.link}"))
  case Left(error) =>
    println(s"failed to parse: $error")
```

`parseFeed` detects the format from the document. It returns a `Feed` with the following fields.

| Field         | RSS 2.0                    | Atom                       |
| ------------- | -------------------------- | -------------------------- |
| `title`       | `channel/title`            | `title`                    |
| `link`        | `channel/link`             | `href` of the first `link` |
| `description` | `channel/description`      | `subtitle`                 |
| `items`       | `channel/item`             | `entry`                    |

Each `Item` has `title`, `link`, `description` (`description` / `summary`), and `publishedAt` (`pubDate` / `published`). `publishedAt` is `None` when the date is missing or is not in RFC 1123 (RSS 2.0) or ISO 8601 offset date-time (Atom) format.

## License

BSD 2-Clause. See [LICENSE](LICENSE).
