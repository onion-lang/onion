package onion.compiler.parser

/**
 * The token manager the parsers read from: a drop-in for the JavaCC-generated
 * `JJOnionParserTokenManager`. It extends the generated class so the generated parser,
 * which holds a `JJOnionParserTokenManager`, accepts it unchanged.
 *
 * The scanning itself is `OnionScanner`, written in Onion
 * (`src/main/onion/onion/compiler/parser/OnionScanner.on`); it produces the same token
 * stream as the generated token manager. This class only holds the lexical state, which
 * the generated parser switches.
 *
 * Why a handwritten scanner exists: under the parser most of the source is lexed in
 * `IN_STATEMENT`, and the generated NFA for that state ran about five times slower than
 * the one for `DEFAULT`, which made lexing more than half of the parse time. The two
 * states differ only in whether a newline is skipped or becomes an `EOL` token, so one
 * scanner with a flag does the same work at the speed of a switch on the current character.
 */
final class OnionLexer(text: String)
  extends JJOnionParserTokenManager(OnionLexer.unusedStream):

  private val scanner = new OnionScanner(text, OnionParser.InvalidStringEscapeMarker)

  override def SwitchTo(lexState: Int): Unit =
    if lexState >= 2 || lexState < 0 then
      throw new TokenMgrError(
        "Error: Ignoring invalid lexical state : " + lexState + ". State unchanged.",
        TokenMgrError.INVALID_LEXICAL_STATE)
    curLexState = lexState

  override def getNextToken(): Token = scanner.nextToken(curLexState)

object OnionLexer:
  // The generated token manager wants a character stream, but this lexer never reads it (the
  // scanner reads `text` itself). One shared, never-advanced stream instead of an 8 KiB
  // buffer per lexer -- and a lexer is built per file and per interpolated expression.
  private val unusedStream: JavaCharStream = new JavaCharStream(new java.io.StringReader(""), 1, 1, 1)

  /**
   * How many levels of `{...}` a `#{...}` interpolation body may nest, enforced by
   * `OnionParser.interpolated` (a dedicated diagnostic, not the misleading "unclosed"
   * one -- issue #1966) once the STRING token itself has been correctly tokenized.
   * Mirrors the depth the `INTERP_BODY` token in `grammar/JJOnionParser.jj` unrolls to;
   * raise both together.
   */
  private[compiler] val MaxInterpBraceDepth = 4

  /** The keyword kind of `chars[start, end)`, or -1 when it is not a keyword. */
  private[parser] def keywordKind(chars: Array[Char], start: Int, end: Int): Int =
    OnionScanner.keywordKind(chars, start, end)
