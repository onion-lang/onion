package onion.compiler

import collection.mutable.ArrayBuffer

import _root_.onion.compiler.exceptions.CompilationException

/**
 * Parsing phase of the Onion compiler.
 *
 * Each file is parsed by `OnionSourceParsing.on` (docs/design/self-hosting-parsing.md): the
 * handwritten parser, its error-recovery pass when it gives up, or JavaCC with
 * `-Donion.parser.javacc=true`. Up to `maxErrorReports` syntax errors are collected per file.
 */
class Parsing(config: CompilerConfig) extends AnyRef
  with Processor[Seq[InputSource], Seq[AST.CompilationUnit]] {

  /** Maximum number of syntax errors to collect per file before stopping */
  private val maxErrorsPerFile = config.maxErrorReports

  private val fileParsing: SourceFileParsing = SourceFileParsing.create(maxErrorsPerFile)

  type Environment = Null

  def newEnvironment(source: Seq[InputSource]): Null = null

  def processBody(source: Seq[InputSource], environment: Null): Seq[AST.CompilationUnit] = {
    val units = new java.util.ArrayList[AST.CompilationUnit]()
    val problems = new java.util.ArrayList[CompileError]()
    source.foreach(fileParsing.parseFile(_, units, problems))
    if (!problems.isEmpty) {
      val errors = new ArrayBuffer[CompileError]()
      problems.forEach(errors += _)
      throw new CompilationException(errors.toSeq)
    }
    val result = new ArrayBuffer[AST.CompilationUnit]()
    units.forEach(result += _)
    result.toSeq
  }
}

/**
 * One source file parsed, its syntax errors rendered. `OnionSourceParsing.on` implements it
 * (`-Donion.parser.javacc=true` there disables the handwritten fast path); [[Parsing]] calls it.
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
  def create(maxErrorsPerFile: Int): SourceFileParsing =
    implementation.getConstructor(Integer.TYPE).newInstance(Integer.valueOf(maxErrorsPerFile)).asInstanceOf[SourceFileParsing]
}
