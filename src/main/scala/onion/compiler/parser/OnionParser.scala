package onion.compiler.parser

import onion.compiler.{AST, Location}

/**
 * The door to the handwritten recursive-descent parser, `OnionFastParser`, which is written
 * in Onion (`src/main/onion-late/onion/compiler/parser/OnionFastParser.on`).
 *
 * The build compiles that file after this one, so nothing here names its class: it is
 * loaded by name and used through [[FastParser]]. A compiler built without it (the one
 * that compiles it for the first time) parses with the JavaCC parser alone, which accepts
 * the same programs and builds the same AST.
 *
 * What both parsers share lives here: the give-up signal, the collected-error record and
 * the marker images that name a diagnostic of its own.
 */
object OnionParser {
  /** The width of `#{x,N}` / `#{x,-N}` as a signed Int: positive pads on the left (right-aligned). */
  def interpolationWidth(image: String, negative: Boolean): Int = {
    val n = try image.replace("_", "").toInt catch { case _: NumberFormatException => 0 }
    if (negative) -n else n
  }

  /** `#{x,w}` as `onion.Strings::padLeft("" + x, w)` (right-aligned), `#{x,-w}` as `padRight`. */
  def withWidth(expr: AST.Expression, width: Int): AST.Expression =
    if (width == 0) expr
    else {
      val loc = expr.location
      val strings = AST.TypeNode(loc, AST.ReferenceType("onion.Strings", true), false)
      val text = AST.Addition(loc, AST.StringLiteral(loc, ""), expr)
      AST.StaticMethodCall(loc, strings, if (width > 0) "padLeft" else "padRight", java.util.Arrays.asList(text, AST.IntegerLiteral(loc, math.abs(width), false)), java.util.Collections.emptyList())
    }


  /** Raised when the fast parser gives up; the caller falls back to the JavaCC parser. */
  class Fail(msg: String) extends RuntimeException(msg, null, false, false)

  /**
   * One syntax error collected during a recovery-mode parse: where, what was found, and the
   * token kinds (JJOnionParserConstants values, indexes into `tokenImage`) that would have been
   * accepted at the deepest point this failure reached. `expectedKinds` may be empty when the
   * failure site had no token expectation to record (a literal-overflow check, say).
   */
  final case class CollectedError(line: Int, column: Int, found: String, expectedKinds: List[Int])

  /** Sentinel `found` image for a `CollectedError`/`ParseException` raised for an unclosed
   *  `#{...}` string interpolation, so `Parsing.syntaxErrorMessage` can report it with its own
   *  message instead of the expected-kind set at the (unrelated) resync point. */
  val UnclosedInterpolationMarker: String = "#{"

  /** Sentinel `found` image for a `#{...}` interpolation whose body nests `{...}` more than
   *  `OnionLexer.MaxInterpBraceDepth` levels deep, so it is reported with its own message
   *  rather than (wrongly) as unclosed (issue #1966): the body IS balanced, just too deep. */
  val TooDeepInterpolationMarker: String = "#{..}"

  /** Sentinel `found` image for a `#{}` interpolation with nothing (or only blanks) between
   *  its braces, so it is reported at the `#` as empty instead of as an unexpected end of
   *  file somewhere else (issue #2429). The triple-quoted variant has its own marker because
   *  only an ordinary string can escape the `#` to mean a literal `#{}`. */
  val EmptyInterpolationMarker: String = "#{}"
  val EmptyMultiLineInterpolationMarker: String = "\"\"\"#{}"

  /** Sentinel `found` image for a STRING literal that failed to tokenize because of an
   *  escape sequence the `<STRING>` grammar doesn't support (e.g. `\d`), so it is reported
   *  with its own message instead of being mistaken for an unterminated string (issue
   *  #2023): a lone `"` token normally only comes from a string that never closed, but an
   *  unsupported escape produces that same lone `"` even when the closing quote is right
   *  there on the same line. */
  val InvalidStringEscapeMarker: String = "\\<esc>"

  /** Sentinel `found` images for an integer literal whose value overflows the range its
   *  suffix (or lack of one) selects (issue #2257): the range check threw the parser's bare
   *  give-up signal with no expected-token information, so error recovery fell back to
   *  whatever token followed the literal and reported a content-free "expecting valid
   *  token" instead of naming the type and the fix (add/drop a suffix). One marker per
   *  suffix, since each needs a different message. */
  val IntLiteralOutOfRangeMarker: String = "<int-lit-range>"
  val LongLiteralOutOfRangeMarker: String = "<long-lit-range>"
  val ByteLiteralOutOfRangeMarker: String = "<byte-lit-range>"
  val ShortLiteralOutOfRangeMarker: String = "<short-lit-range>"

  /** How many levels of `{...}` a `#{...}` interpolation body may nest. */
  val MaxInterpBraceDepth: Int = OnionLexer.MaxInterpBraceDepth

  private val implementation: Option[java.lang.reflect.Constructor[?]] =
    try Some(Class.forName("onion.compiler.parser.OnionFastParser").getConstructor(classOf[String]))
    catch { case _: ClassNotFoundException => None }

  /** Whether the handwritten parser is on the classpath; false only in the build step that compiles it. */
  def isAvailable: Boolean = implementation.isDefined

  /** A parser over `text`. */
  def create(text: String): FastParser = implementation match {
    case Some(constructor) =>
      try constructor.newInstance(text).asInstanceOf[FastParser]
      catch { case e: java.lang.reflect.InvocationTargetException => throw e.getCause }
    case None => throw new IllegalStateException("onion.compiler.parser.OnionFastParser is not on the classpath")
  }

  def parse(text: String): AST.CompilationUnit = create(text).unit()
}
