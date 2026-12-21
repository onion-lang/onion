package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource, CompilationOutcome}

import java.io.StringReader

/**
 * A call that needs a type-class instance nobody declared (#3409) is still E0003,
 * but says an instance is missing and how to declare one, names it as written
 * (`Show[Double]`, never the internal `Show$$Double`), and drops the
 * "check spelling or add an import" advice. Assertions are locale-agnostic.
 */
class MissingInstanceMessageSpec extends AbstractShellSpec {
  private def newConfig: CompilerConfig = CompilerConfig(Seq("."), null, "UTF-8", "", 10)

  private def errorsOf(code: String) =
    new OnionCompiler(newConfig).compile(Seq(new StreamInputSource(() => new StringReader(code), "Test.on"))) match {
      case CompileFailed(errors) => errors
      case other => fail(s"expected a compile failure, got: $other")
    }

  private val prelude =
    """trait Show[T] { def show(x: T): String }
      |instance Show[Integer] { def show(x: Integer): String = "I" + x }
      |def f[T: Show](x: T): String = Show[T]::show(x)
      |""".stripMargin

  describe("a missing type-class instance") {
    it("through a [T: Show] call names the instance and how to declare it") {
      val errors = errorsOf(prelude + "IO::println(f(\"nope\"))\n")
      assert(errors.flatMap(_.errorCode).contains("E0003"))
      val m = errors.map(_.message).mkString("\n")
      assert(m.contains("instance Show[String] {"), m)
      assert(!m.contains("import"), m)
    }

    it("in a ground Show[Double]::show call is named as written, without $$") {
      val errors = errorsOf(prelude + "IO::println(Show[Double]::show(1.5))\n")
      assert(errors.flatMap(_.errorCode).contains("E0003"))
      val m = errors.map(_.message).mkString("\n")
      assert(m.contains("Show[Double]"), m)
      assert(m.contains("instance Show[Double] {"), m)
      assert(!m.contains("$$"), m)
    }
  }
}
