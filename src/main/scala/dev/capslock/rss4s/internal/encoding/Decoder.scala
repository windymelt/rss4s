package dev.capslock.rss4s.internal.encoding

import scala.annotation.tailrec


/** A decoder of the WHATWG Encoding Standard: a handler that is given one byte at a time and keeps its state of type
 *  `S` between bytes.
 */
private[encoding] trait Decoder[S]:
  /** The state before the first byte. */
  def initial: S

  /** Returns what the handler does with `byte`, which is [[Decoder.EndOfQueue]] after the last byte. */
  def handle(state: S, byte: Int): Decoder.Step[S]


private[encoding] object Decoder:
  /** The byte given to a handler after the last byte of the input. */
  val EndOfQueue: Int = -1

  /** The result of a handler. */
  enum Result:
    case Continue
    case CodePoint(value: Int)
    case Error
    case Finished

  /** The next state, the result, and the bytes the handler restores to the front of the input. */
  final case class Step[S](state: S, result: Result, restore: List[Int] = Nil)

  /** Returns `bytes` decoded by `decoder`, with U+FFFD in place of each error. */
  def decode[S](decoder: Decoder[S], bytes: Array[Byte]): String =
    val out = new java.lang.StringBuilder

    @tailrec def run(state: S, position: Int, restored: List[Int]): Unit =
      val (byte, nextPosition, rest) =
        restored match
          case b :: tail                      => (b, position, tail)
          case Nil if position < bytes.length => (bytes(position) & 0xff, position + 1, Nil)
          case Nil                            => (EndOfQueue, position, Nil)
      val step = decoder.handle(state, byte)
      step.result match
        case Result.Finished         => ()
        case Result.Continue         => run(step.state, nextPosition, step.restore ++ rest)
        case Result.CodePoint(value) =>
          out.appendCodePoint(value)
          run(step.state, nextPosition, step.restore ++ rest)
        case Result.Error =>
          out.appendCodePoint(0xfffd)
          run(step.state, nextPosition, step.restore ++ rest)

    run(decoder.initial, 0, Nil)
    out.toString
  end decode

  /** Returns whether `byte` is in the range `from` to `to`, inclusive. */
  def inRange(byte: Int, from: Int, to: Int): Boolean = from <= byte && byte <= to

  /** Returns whether `byte` is an ASCII byte. */
  def isAscii(byte: Int): Boolean = inRange(byte, 0x00, 0x7f)
end Decoder
