package onion.compiler.diagnostics

import onion.compiler.CompilerTestApi.*

import onion.compiler.{CompileError, CompileWarning, WarningCategory}
import onion.compiler.exceptions.{CompilationException, ScriptException}
import org.scalatest.funsuite.AnyFunSuite

class DiagnosticBagSpec extends AnyFunSuite:
  test("phase snapshots retain warnings and append internal errors after source errors"):
    val source = new CompileError("Example.on", null, "source")
    val internal = new CompileError("", null, "internal")
    val warning = new CompileWarning("Example.on", null, WarningCategory.UnusedVariable, "unused")
    val warnings = DiagnosticBag.empty().addWarnings(Seq(warning))
    val combined = warnings.addInternals(Seq(internal)).addErrors(Seq(source))
    assert(!warnings.hasErrors())
    assert(combined.hasErrors())
    assert(combined.warnings().toVector == Vector(warning))
    assert(combined.allErrors().toVector == Vector(source, internal))
    assert(new DiagnosticException(combined).getMessage == "Compilation produced 2 diagnostic error(s)")

  test("collector snapshots stay immutable and exceptions expose the same ordered problems"):
    val first = new CompileError("One.on", null, "one")
    val second = new CompileError("Two.on", null, "two")
    val errors = new ErrorCollector()
    errors.add(first)
    val snapshot = errors.result()
    errors.addAll(List(second))
    assert(snapshot.toVector == Vector(first))
    val failure = new CompilationException(errors.result())
    assert(failure.size == 2)
    assert(failure.problems().toList == List(first, second))
    assert(failure.getMessage == "Compilation failed with 2 error(s)")
    assert(new CompilationException(Seq.empty).getMessage == "Compilation failed")
    val script = new ScriptException(failure)
    assert(script.getCause eq failure)
    assert(script.getMessage == failure.getMessage)
    assert(new ScriptException(null).getMessage == "Script execution failed")
