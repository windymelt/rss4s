package dev.capslock.rss4s.internal.encoding

import Decoder.*


/** The ISO-2022-JP decoder of the WHATWG Encoding Standard. */
private[encoding] object Iso2022Jp extends Decoder[Iso2022Jp.State]:
  enum Mode:
    case Ascii, Roman, Katakana, LeadingByte, TrailingByte, EscapeStart, Escape

  /** The ISO-2022-JP decoder state, decoder output state, leading byte and output flag. */
  final case class State(decoder: Mode, output: Mode, leading: Int, outputFlag: Boolean)

  def initial: State = State(
    Mode.Ascii,
    Mode.Ascii,
    0x00,
    outputFlag = false,
  )

  def handle(state: State, byte: Int): Step[State] =
    state.decoder match
      case Mode.Ascii => byte match
        case 0x1b                                      => escapeStart(state)
        case b if isAscii(b) && b != 0x0e && b != 0x0f => emit(state, b)
        case EndOfQueue                                => Step(state, Result.Finished)
        case _                                         => error(state)
      case Mode.Roman => byte match
        case 0x1b                                      => escapeStart(state)
        case 0x5c                                      => emit(state, 0x00a5)
        case 0x7e                                      => emit(state, 0x203e)
        case b if isAscii(b) && b != 0x0e && b != 0x0f => emit(state, b)
        case EndOfQueue                                => Step(state, Result.Finished)
        case _                                         => error(state)
      case Mode.Katakana => byte match
        case 0x1b                        => escapeStart(state)
        case b if inRange(b, 0x21, 0x5f) => emit(state, 0xff61 - 0x21 + b)
        case EndOfQueue                  => Step(state, Result.Finished)
        case _                           => error(state)
      case Mode.LeadingByte => byte match
        case 0x1b                        => escapeStart(state)
        case b if inRange(b, 0x21, 0x7e) =>
          Step(
            state.copy(
              decoder = Mode.TrailingByte,
              leading = b,
              outputFlag = false,
            ),
            Result.Continue,
          )
        case EndOfQueue => Step(state, Result.Finished)
        case _          => error(state)
      case Mode.TrailingByte => byte match
        case 0x1b =>
          Step(
            state.copy(
              decoder = Mode.EscapeStart
            ),
            Result.Error,
          )
        case b if inRange(b, 0x21, 0x7e) =>
          val next = state.copy(
            decoder = Mode.LeadingByte
          )
          JisIndexes.jis0208((state.leading - 0x21) * 94 + b - 0x21) match
            case Some(value) => Step(next, Result.CodePoint(value))
            case None        => Step(next, Result.Error)
        case _ =>
          Step(
            state.copy(
              decoder = Mode.LeadingByte
            ),
            Result.Error,
          )
      case Mode.EscapeStart =>
        if byte == 0x24 || byte == 0x28 then Step(
          state.copy(
            decoder = Mode.Escape,
            leading = byte,
          ),
          Result.Continue,
        )
        else
          Step(
            state.copy(
              decoder = state.output,
              outputFlag = false,
            ),
            Result.Error,
            if byte == EndOfQueue then Nil else List(byte),
          )
      case Mode.Escape =>
        val leading = state.leading
        val mode = (leading, byte) match
          case (0x28, 0x42)                => Some(Mode.Ascii)
          case (0x28, 0x4a)                => Some(Mode.Roman)
          case (0x28, 0x49)                => Some(Mode.Katakana)
          case (0x24, 0x40) | (0x24, 0x42) => Some(Mode.LeadingByte)
          case _                           => None
        mode match
          case Some(m) =>
            // Two escape sequences with nothing decoded between them are an error.
            Step(
              State(
                m,
                m,
                0x00,
                outputFlag = true,
              ),
              if state.outputFlag then Result.Error else Result.Continue,
            )
          case None =>
            Step(
              state.copy(
                decoder = state.output,
                leading = 0x00,
                outputFlag = false,
              ),
              Result.Error,
              if byte == EndOfQueue then List(leading) else List(leading, byte),
            )
        end match

  private def escapeStart(state: State): Step[State] = Step(
    state.copy(
      decoder = Mode.EscapeStart
    ),
    Result.Continue,
  )

  private def emit(state: State, codePoint: Int): Step[State] = Step(
    state.copy(
      outputFlag = false
    ),
    Result.CodePoint(codePoint),
  )

  private def error(state: State): Step[State] = Step(
    state.copy(
      outputFlag = false
    ),
    Result.Error,
  )
end Iso2022Jp
