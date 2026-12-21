package onion.compiler.diagnostics

import onion.compiler.CompilerTestApi.*

import onion.compiler.*
import onion.compiler.exceptions.CompilationException
import org.scalatest.funsuite.AnyFunSuite

class DiagnosticStateSpec extends AnyFunSuite:
  test("only distinct retained errors count toward the cap, with their original context"):
    val reporter = new SemanticErrorReporter(2)
    def report(file: String): Unit =
      reporter.setSourceFile(file)
      reporter.report(SemanticError.BREAK_OUTSIDE_LOOP, Location(3, 4), Array.empty)

    reporter.enterClass("Example")
    reporter.enterMethod("run")
    report("a.on")
    reporter.leaveClass()
    report("a.on")
    assert(reporter.problemCount == 1)
    val failure = intercept[CompilationException](report("b.on"))
    val errors = failure.problems
    assert(errors.map(_.sourceFile) == Seq("a.on", "b.on"))
    assert(errors.forall(_.errorCode.contains("E0048")))
    assert(errors.head.fullMessage == errors.head.message + " (in class Example, method run)")
    assert(errors.last.context.isEmpty)

  test("a rejected overload can report the same warning again, even after a failed trial"):
    val reporter = new WarningReporter()
    def warn(): Unit = reporter.unusedVariable(Location(1, 2), "n")
    intercept[IllegalStateException]:
      reporter.discarding[String](() =>
        warn()
        throw new IllegalStateException("trial")
      )
    assert(!reporter.hasWarnings)
    warn()
    warn()
    assert(reporter.getWarnings.map(_.category) == Seq(WarningCategory.UnusedVariable))

  test("every warning can be suppressed by its code, name or alias"):
    for category <- WarningCategory.values() do
      for spelling <- Seq(category.code, category.name(), category.alias) do
        assert(Option(WarningCategory.fromStringOrNull(spelling)).contains(category))
    assert(Option(WarningCategory.fromStringOrNull("deprecated")).contains(WarningCategory.DeprecatedFeature))
    assert(Option(WarningCategory.fromStringOrNull("possible-null-deref")).contains(WarningCategory.PossibleNullDeref))
    assert(Option(WarningCategory.fromStringOrNull("W0029")).contains(WarningCategory.UnmarkedNullableOverload))
    assert(Option(WarningCategory.fromStringOrNull("unmarked-nullable-override")).contains(WarningCategory.UnmarkedNullableOverload))
