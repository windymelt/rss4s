package dev.capslock.rss4s.internal.encoding


/** An index of the WHATWG Encoding Standard: the code point of each pointer, written as one string per row. U+0000
 *  marks a pointer the index does not map.
 */
private[encoding] final class JisIndex(rows: List[String]):
  private val codePoints = rows.mkString

  /** Returns the index code point for `pointer`, or `None` when the index does not map it. */
  def apply(pointer: Int): Option[Int] = Option
    .when(pointer >= 0 && pointer < codePoints.length)(codePoints.charAt(pointer).toInt)
    .filter(_ != 0)
