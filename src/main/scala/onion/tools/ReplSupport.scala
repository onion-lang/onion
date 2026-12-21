package onion.tools

import java.io.StringReader

import scala.jdk.CollectionConverters.*

import onion.compiler.*
import onion.compiler.CompilationOutcome.{Failure, Success}
import onion.compiler.diagnostics.DiagnosticRenderer

/**
 * What the REPL (written in Onion: `src/main/onion-late/onion/tools/Repl.on`) needs from the
 * compiler in a form Onion code can use: Java collections instead of Scala ones, a null instead
 * of an `Option`, and the case-class copy Onion cannot make.
 */
object ReplSupport {
  /** A compile or parse that either produced its result or failed with `errors`. */
  final class Attempt[A](val result: A, val errors: java.util.List[CompileError])

  /** A typed session: the rewritten units and the type each untyped node was given. */
  final class Analysis(
    val rewritten: Seq[AST.CompilationUnit],
    val typed: Seq[TypedAST.ClassDefinition],
    val bindings: Map[AST.Node, TypedAST.Node]
  )

  private def source(text: String, fileName: String): Seq[InputSource] =
    Seq(new StreamInputSource(() => new StringReader(text), fileName))

  /** Parses one snippet. */
  def parse(config: CompilerConfig, code: String, fileName: String): Attempt[AST.CompilationUnit] =
    try new Attempt(new Parsing(config).process(source(code, fileName)).head, java.util.List.of())
    catch {
      case e: onion.compiler.exceptions.CompilationException => new Attempt(null, e.problems.asJava)
    }

  /** `unit` without the class named `name` (the REPL's stand-in for a header-only input). */
  def withoutClass(unit: AST.CompilationUnit, name: String): AST.CompilationUnit =
    unit.copy(toplevels = unit.toplevels.filterNot {
      case decl: AST.ClassDeclaration if decl.name == name => true
      case _ => false
    })

  def toplevels(unit: AST.CompilationUnit): java.util.List[AST.Toplevel] = unit.toplevels.asJava

  /** The `import { ... }` entries of `unit` as (alias, path) pairs. */
  def imports(unit: AST.CompilationUnit): java.util.List[Array[String]] =
    unit.imports.mapping.map { case (alias, path) => Array(alias, path) }.asJava

  def moduleName(unit: AST.CompilationUnit): String | Null =
    if (unit.module == null) null else unit.module.name

  def hasImports(unit: AST.CompilationUnit): Boolean = unit.imports != null

  /** Compiles a session source to classes. */
  def compile(config: CompilerConfig, text: String, fileName: String): Attempt[java.util.List[CompiledClass]] =
    new OnionCompiler(config).compile(source(text, fileName)) match {
      case Success(classes) => new Attempt(classes.asJava, java.util.List.of())
      case Failure(errors) => new Attempt(null, errors.asJava)
    }

  /** Types a session source. */
  def analyze(config: CompilerConfig, text: String, fileName: String): Attempt[Analysis] = {
    val result = new OnionCompiler(config).compileDetailed(source(text, fileName))
    if (result.hasErrors) new Attempt(null, result.allErrors.asJava)
    else new Attempt(
      new Analysis(
        result.debugArtifacts.rewrittenUnits.getOrElse(Seq.empty),
        result.debugArtifacts.typedClasses.getOrElse(Seq.empty),
        result.debugArtifacts.typedBindings.getOrElse(Map.empty)
      ),
      java.util.List.of()
    )
  }

  /** The parsed AST of a session source, rendered; or the errors. */
  def renderAst(config: CompilerConfig, text: String, fileName: String): Attempt[String] = {
    val result = new OnionCompiler(config).compileDetailed(source(text, fileName))
    if (result.hasErrors) new Attempt(null, result.allErrors.asJava)
    else new Attempt(DiagnosticRenderer.renderAst(result.debugArtifacts.parsedUnits.getOrElse(Seq.empty)), java.util.List.of())
  }

  def renderTyped(analysis: Analysis): String = DiagnosticRenderer.renderTyped(analysis.typed)

  /** The static type of the session value `name` (`val name = { ... }`), or null. */
  def snippetType(analysis: Analysis, name: String): TypedAST.Type | Null =
    analysis.rewritten.iterator
      .flatMap(_.toplevels.iterator)
      .collect { case local: AST.LocalVariableDeclaration if local.name == name => local.init }
      .filter(_ != null)
      .toSeq
      .lastOption
      .flatMap(analysis.bindings.get)
      .collect { case term: TypedAST.Term => term.`type` }
      .orNull

  def formatErrors(errors: java.util.List[CompileError]): java.util.List[String] =
    CompilationReporter.formatErrors(errors.asScala.toSeq).asJava

  def errorCode(error: CompileError): String | Null = error.code.orNull

  /** Runs the classes of a session (their output goes to `System.out`). */
  def run(shell: Shell, classes: java.util.List[CompiledClass]): Unit = {
    shell.run(classes.asScala.toSeq, Array())
    ()
  }

  def newShell(classpath: java.util.List[String]): Shell = Shell(classpath.asScala.toSeq)

  def newConfig(classpath: java.util.List[String], encoding: String): CompilerConfig =
    new CompilerConfig(classpath.asScala.toSeq, null, encoding, "", 10)
}
