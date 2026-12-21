package onion.compiler.diagnostics

import onion.compiler.{AST, CompileError, CompileWarning, TypedAST}
import onion.compiler.toolbox.Message
import java.io.PrintStream

object DiagnosticRenderer {
  def printErrors(errors: Seq[CompileError], out: PrintStream = Console.err): Unit = {
    if (errors.isEmpty) return
    formatErrors(errors).foreach(out.println)
    out.println(Message("error.count", errors.size))
  }

  def printWarnings(warnings: Seq[CompileWarning], out: PrintStream = Console.err): Unit = {
    if (warnings.isEmpty) return
    warnings.foreach(w => out.println(formatWarning(w)))
    out.println(s"${warnings.size} warning(s)")
  }

  def printDiagnostics(diagnostics: DiagnosticBag, out: PrintStream = Console.err): Unit = {
    printWarnings(diagnostics.warnings, out)
    printErrors(diagnostics.allErrors, out)
  }

  def formatErrors(errors: Seq[CompileError]): Seq[String] =
    errors.map(formatError)

  def formatError(error: CompileError): String =
    DiagnosticText.inOnion.formatError(error)

  def formatWarning(warning: CompileWarning): String =
    DiagnosticText.inOnion.formatWarning(warning)

  def dumpAst(units: Seq[AST.CompilationUnit], out: PrintStream = System.err): Unit =
    out.println(renderAst(units))

  def dumpTyped(classes: Seq[TypedAST.ClassDefinition], out: PrintStream = System.err): Unit =
    out.println(renderTyped(classes))

  def renderAst(units: Seq[AST.CompilationUnit]): String = {
    val lines = Vector.newBuilder[String]
    lines += "[AST]"
    units.foreach { unit =>
      val source = Option(unit.sourceFile).filter(_.nonEmpty).getOrElse("<memory>")
      lines += s"-- $source"
      lines += unit.toString
    }
    lines.result().mkString(System.lineSeparator())
  }

  def renderTyped(classes: Seq[TypedAST.ClassDefinition]): String = {
    val lines = Vector.newBuilder[String]
    lines += "[Typed AST]"
    classes.foreach { cls =>
      lines += DiagnosticText.inOnion.formatClass(cls)
    }
    lines.result().mkString(System.lineSeparator())
  }
}
