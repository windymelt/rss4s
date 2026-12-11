package dev.capslock.rss4s.internal

import java.net.URI
import scala.util.Try


/** Total functions that pick values out of XML elements. None of them throws. */
private[rss4s] object Values:
  /** Returns `s` as a URI, or `None` when `s` is blank or not a valid URI. Surrounding whitespace is ignored. */
  def uri(s: String): Option[URI] = Some(s.trim)
    .filter(_.nonEmpty)
    .flatMap(t => Try(new URI(t)).toOption)
