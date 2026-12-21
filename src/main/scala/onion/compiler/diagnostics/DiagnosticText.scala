package onion.compiler.diagnostics

import onion.compiler.{CompileError, CompileWarning, TypedAST}

/**
 * How an error, a warning and a typed class read on the console, as the compiler calls the
 * part written in Onion (`src/main/onion-late/onion/compiler/diagnostics/OnionDiagnosticText.on`,
 * a late source loaded by name). [[DiagnosticRenderer]] keeps the printing.
 */
trait DiagnosticText {
  /** `file:line:col: [code] message`, then the source line and a marker under the span. */
  def formatError(error: CompileError): String
  /** `[code] file:line:col: warning: message`. */
  def formatWarning(warning: CompileWarning): String
  /** One class of `--dump-typed-ast`: its header, fields and methods. */
  def formatClass(cls: TypedAST.ClassDefinition): String
}

object DiagnosticText {
  /** The text written in Onion. */
  val inOnion: DiagnosticText =
    onion.compiler.typing.LateClass.load("onion.compiler.diagnostics.OnionDiagnosticText")
      .getConstructor().newInstance().asInstanceOf[DiagnosticText]

  // ---- What the Onion code asks of Scala values ----

  /** A diagnostic's code (`E0005`, `W0001`); null for none. */
  def codeOf(diagnostic: Diagnostic): String = diagnostic.code.orNull

  /** A type parameter's declared bound; null for none. */
  def boundOf(parameter: TypedAST.TypeParameter): TypedAST.Type = parameter.upperBound.orNull

  /** `NonNull`, `Nullable` or `Platform`. */
  def nullabilityOf(parameter: TypedAST.TypeParameter): String = parameter.nullability.toString

  /** A class's methods as a Java list, in the same order. */
  def methodList(cls: TypedAST.ClassDefinition): java.util.List[TypedAST.Method] =
    scala.jdk.javaapi.CollectionConverters.asJava(cls.methods.toSeq)

  /** A class's interfaces as a Java list; empty for none. */
  def interfaceList(cls: TypedAST.ClassDefinition): java.util.List[TypedAST.ClassType] =
    scala.jdk.javaapi.CollectionConverters.asJava(if (cls.interfaces == null) Seq.empty else cls.interfaces)
}
