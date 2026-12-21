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

  private val fileParsing: SourceFileParsing = SourceFileParsing.create(new ParsingHost(maxErrorsPerFile))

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

object Parsing {
  /** `-Donion.parser.javacc=true` disables the handwritten fast path (for A/B tests and triage). */
  private[compiler] val forceJavaCC: Boolean = java.lang.Boolean.getBoolean("onion.parser.javacc")
}
