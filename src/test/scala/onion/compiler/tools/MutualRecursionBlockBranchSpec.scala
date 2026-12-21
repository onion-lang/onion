package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource, WarningLevel}
import onion.tools.Shell
import java.io.StringReader

/**
 * #3164: a @TailRecursive mutual group written `= if c { x } else { stmt; f(..) }`
 * overflowed the stack with no W0016, because a branch with a statement before
 * its value was not sunk into a `return`.
 */
class MutualRecursionBlockBranchSpec extends AbstractShellSpec {

  describe("@TailRecursive mutual recursion with a statement before the tail call") {

    it("does not overflow when a branch runs a statement first") {
      val script =
        """
          |class C {
          |private:
          |  static @TailRecursive def a(n: Int): Int = if n == 0 { 0 } else { n.toString(); b(n - 1) }
          |  static @TailRecursive def b(n: Int): Int = if n == 0 { 1 } else { a(n - 1) }
          |public:
          |  static def main(args: String[]): Int = a(1000000)
          |}
          |""".stripMargin
      assert(shell.run(script, "BlockBranch.on", Array()) == Shell.Success(0))
    }

    it("warns W0016 when a branch declares a local first, as the return form does") {
      val script =
        """
          |class D {
          |private:
          |  static @TailRecursive def a(n: Int, acc: Int): Int = if n == 0 { acc } else { val m = n - 1; b(m, acc + 1) }
          |  static @TailRecursive def b(n: Int, acc: Int): Int = if n == 0 { acc } else { a(n - 1, acc + 1) }
          |}
          |""".stripMargin
      val config = CompilerConfig(Seq("."), null, "UTF-8", "", 10).withWarningLevel(WarningLevel.On)
      val result = new OnionCompiler(config)
        .compileDetailed(Seq(new StreamInputSource(() => new StringReader(script), "D.on")))
      assert(!result.hasErrors, s"expected a clean compile, got: ${result.allErrors.map(_.message)}")
      val w16 = result.diagnostics.warnings.filter(_.category.code == "W0016")
      assert(w16.length == 2, s"expected 2 W0016, got: ${result.diagnostics.warnings.map(_.message)}")
    }

    it("runs the statement before the call in each step") {
      val script =
        """
          |class E {
          |private:
          |  static var count: Int = 0
          |  static @TailRecursive def a(n: Int): Int = if n == 0 { count } else { count = count + 1; b(n - 1) }
          |  static @TailRecursive def b(n: Int): Int = if n == 0 { -1 } else { a(n - 1) }
          |public:
          |  static def main(args: String[]): Int = a(1000000)
          |}
          |""".stripMargin
      assert(shell.run(script, "BlockBranchEffect.on", Array()) == Shell.Success(500000))
    }
  }
}
