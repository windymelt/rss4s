package dev.capslock.rss4s.internal.encoding

import Decoder.*


/** The EUC-JP decoder of the WHATWG Encoding Standard. */
private[encoding] object EucJp extends Decoder[EucJp.State]:
  /** The EUC-JP leading byte, and whether the next code point comes from index jis0212. */
  final case class State(leading: Int, jis0212: Boolean)

  def initial: State = State(
    0x00,
    jis0212 = false,
  )

  def handle(state: State, byte: Int): Step[State] =
    val none = State(
      0x00,
      jis0212 = false,
    )
    if byte == EndOfQueue && state.leading != 0x00 then Step(none, Result.Error)
    else if byte == EndOfQueue then Step(none, Result.Finished)
    else if state.leading == 0x8e && inRange(byte, 0xa1, 0xdf) then
      Step(none, Result.CodePoint(0xff61 - 0xa1 + byte))
    else if state.leading == 0x8f && inRange(byte, 0xa1, 0xfe) then Step(
      State(
        byte,
        jis0212 = true,
      ),
      Result.Continue,
    )
    else if state.leading != 0x00 then
      val leading = state.leading
      val index = if state.jis0212 then JisIndexes.jis0212 else JisIndexes.jis0208
      val codePoint =
        if inRange(leading, 0xa1, 0xfe) && inRange(byte, 0xa1, 0xfe) then index(
          (leading - 0xa1) * 94 + byte - 0xa1
        )
        else None
      codePoint match
        case Some(value) => Step(none, Result.CodePoint(value))
        case None        => Step(none, Result.Error, if isAscii(byte) then List(byte) else Nil)
    else if isAscii(byte) then Step(none, Result.CodePoint(byte))
    else if byte == 0x8e || byte == 0x8f || inRange(byte, 0xa1, 0xfe) then Step(
      State(
        byte,
        jis0212 = false,
      ),
      Result.Continue,
    )
    else Step(none, Result.Error)
    end if
  end handle
end EucJp
