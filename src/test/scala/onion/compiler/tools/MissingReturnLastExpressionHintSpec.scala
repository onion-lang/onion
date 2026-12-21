package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{OnionCompiler, CompilerConfig, StreamInputSource, CompilationOutcome}
import java.io.StringReader

/**
 * #3605: a block-bodied method whose last line is a value of the declared
 * type is E0067. Lambdas and `if` blocks return their last expression, so
 * the error should point at that line and say to write `return`.
 */
class MissingReturnLastExpressionHintSpec extends AbstractShellSpec {
  private def messages(src: String): Seq[String] = {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "test.on"))) match {
      case CompileFailed(errors) => errors.map(e => s"${e.errorCode.getOrElse("")}: ${e.message}")
      case _ => Seq.empty
    }
  }

  // The hint names the last line: "line 3" (en) or "3 行目" (ja).
  private def names(m: String) = m.contains("line 3") || m.contains("3 行目")

  describe("E0067 on a method whose last statement is a value of the return type") {
    it("hints to write `return` before that value") {
      val msgs = messages(
        """def count(dir: String): Int {
          |  val r = 3
          |  r
          |}
          |println(count("x"))
          |""".stripMargin).mkString("\n")
      assert(msgs.contains("E0067"), msgs)
      assert(names(msgs), s"expected a hint naming line 3, got: $msgs")
    }

    it("gives no such hint when the last statement has another type") {
      val msgs = messages(
        """def count(dir: String): Int {
          |  val r = 3
          |  println(r)
          |}
          |println(count("x"))
          |""".stripMargin).mkString("\n")
      assert(msgs.contains("E0067"), msgs)
      assert(!names(msgs), s"unexpected hint: $msgs")
    }
  }
}
