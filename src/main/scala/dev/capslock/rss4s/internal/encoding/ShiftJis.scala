package dev.capslock.rss4s.internal.encoding

import Decoder.*


/** The Shift_JIS decoder of the WHATWG Encoding Standard. Its state is the Shift_JIS leading byte. */
private[encoding] object ShiftJis extends Decoder[Int]:
  def initial: Int = 0x00

  def handle(leading: Int, byte: Int): Step[Int] =
    if byte == EndOfQueue && leading != 0x00 then Step(0x00, Result.Error)
    else if byte == EndOfQueue then Step(0x00, Result.Finished)
    else if leading != 0x00 then
      val offset = if byte < 0x7f then 0x40 else 0x41
      val leadingOffset = if leading < 0xa0 then 0x81 else 0xc1
      val pointer = Option.when(inRange(byte, 0x40, 0x7e) || inRange(byte, 0x80, 0xfc)):
        (leading - leadingOffset) * 188 + byte - offset
      // Pointers 8836 to 10715 are the end-user-defined characters of Windows, mapped to the Private Use Area.
      val codePoint = pointer.flatMap: p =>
        if inRange(p, 8836, 10715) then Some(0xe000 - 8836 + p) else JisIndexes.jis0208(p)
      codePoint match
        case Some(value) => Step(0x00, Result.CodePoint(value))
        case None        => Step(0x00, Result.Error, if isAscii(byte) then List(byte) else Nil)
    else if isAscii(byte) || byte == 0x80 then Step(0x00, Result.CodePoint(byte))
    else if inRange(byte, 0xa1, 0xdf) then Step(0x00, Result.CodePoint(0xff61 - 0xa1 + byte))
    else if inRange(byte, 0x81, 0x9f) || inRange(byte, 0xe0, 0xfc) then Step(byte, Result.Continue)
    else Step(0x00, Result.Error)
end ShiftJis
