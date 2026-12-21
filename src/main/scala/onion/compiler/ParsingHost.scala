package onion.compiler

import onion.compiler.parser.{
  ExpectedTokenFormatter,
  FastParser,
  JJOnionParser,
  JJOnionParserConstants,
  OnionLexer,
  OnionParser,
  ParseException,
  SourceContext
}
import onion.compiler.toolbox.Message

/**
 * One source file parsed, its syntax errors rendered. `OnionSourceParsing.on` implements it;
 * [[Parsing]] calls it.
 */
trait SourceFileParsing {
  /** Parses `source`: its unit goes to `units`, or its syntax errors to `problems`. */
  def parseFile(source: InputSource, units: java.util.List[AST.CompilationUnit], problems: java.util.List[CompileError]): Unit
}

object SourceFileParsing {
  private lazy val implementation: Class[?] =
    try Class.forName("onion.compiler.OnionSourceParsing")
    catch {
      case e: ClassNotFoundException =>
        throw new IllegalStateException("internal error: the file parsing (OnionSourceParsing) is missing from this build", e)
    }
  def create(host: ParsingHost): SourceFileParsing =
    implementation.getConstructor(classOf[ParsingHost]).newInstance(host).asInstanceOf[SourceFileParsing]
}

/**
 * What the file parsing written in Onion reaches: the two parsers, the token formatter, and the
 * Scala-only shapes they answer with (sequences, `copy`, the parser object's exception).
 */
final class ParsingHost(val maxErrorsPerFile: Int) {
  def forceJavaCC: Boolean = Parsing.forceJavaCC
  def fastParserAvailable: Boolean = OnionParser.isAvailable
  /** The handwritten parser's unit; null when it gives up. */
  def tryFastParse(text: String): AST.CompilationUnit =
    try OnionParser.parse(text) catch { case _: OnionParser.Fail => null }
  def createFastParser(text: String): FastParser = OnionParser.create(text)
  def fastErrors(parser: FastParser): Array[OnionParser.CollectedError] = parser.getCollectedErrors().toArray
  def expectedKinds(error: OnionParser.CollectedError): String =
    ExpectedTokenFormatter.formatKinds(error.expectedKinds, JJOnionParserConstants.tokenImage)
  def allExpectedKinds(error: OnionParser.CollectedError): String =
    ExpectedTokenFormatter.formatAllKinds(error.expectedKinds, JJOnionParserConstants.tokenImage)
  def javaccParser(text: String): JJOnionParser = new JJOnionParser(new OnionLexer(text))
  def expected(e: ParseException): String = ExpectedTokenFormatter.format(e.expectedTokenSequences, e.tokenImage)
  def allExpected(e: ParseException): String = ExpectedTokenFormatter.formatAll(e.expectedTokenSequences, e.tokenImage)
  /** The unit with the file it was read from. */
  def named(unit: AST.CompilationUnit, sourceFile: String): AST.CompilationUnit = unit.copy(sourceFile = sourceFile)
  def sourceContext(text: String, line: Int, column: Int): SourceContext = SourceContext.at(text, line, column)
  def error(sourceFile: String, location: Location, message: String): CompileError = CompileError(sourceFile, location, message)
  /** A file that cannot be read: reported with no file and no location. */
  def readError(name: String): CompileError = CompileError(null, null, Message("error.parsing.read_error", name))
  def message(key: String): String = Message(key)
  def message(key: String, arguments: Array[AnyRef]): String = Message(key, arguments.map(a => a: Any))
  def maxInterpolationDepth: Int = OnionLexer.MaxInterpBraceDepth

  // What the parsers put where a token's image would be, for the errors they name themselves.
  def unclosedInterpolationMarker: String = OnionParser.UnclosedInterpolationMarker
  def emptyInterpolationMarker: String = OnionParser.EmptyInterpolationMarker
  def emptyMultiLineInterpolationMarker: String = OnionParser.EmptyMultiLineInterpolationMarker
  def tooDeepInterpolationMarker: String = OnionParser.TooDeepInterpolationMarker
  def invalidStringEscapeMarker: String = OnionParser.InvalidStringEscapeMarker
  def intLiteralOutOfRangeMarker: String = OnionParser.IntLiteralOutOfRangeMarker
  def longLiteralOutOfRangeMarker: String = OnionParser.LongLiteralOutOfRangeMarker
  def byteLiteralOutOfRangeMarker: String = OnionParser.ByteLiteralOutOfRangeMarker
  def shortLiteralOutOfRangeMarker: String = OnionParser.ShortLiteralOutOfRangeMarker
}
