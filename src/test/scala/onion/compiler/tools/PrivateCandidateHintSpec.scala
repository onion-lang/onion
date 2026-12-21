package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{OnionCompiler, CompilerConfig, StreamInputSource, CompilationOutcome}
import java.io.StringReader

/**
 * E0005's `available:` line listed private methods the call site cannot call
 * (`Db::open("x")` offered the private `open(String, Properties)`), #3564.
 */
class PrivateCandidateHintSpec extends AbstractShellSpec {
  private def messagesOf(src: String): String = {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "test.on"))) match {
      case CompileFailed(errs) => errs.map(e => e.code.getOrElse("") + " " + e.message).mkString("\n")
      case _ => ""
    }
  }

  describe("the available: hint of E0005") {
    it("omits a private method of a user class called from outside") {
      val msgs = messagesOf(
        """class Box {
          |private:
          |  static def secret(a: Int, b: Int): Int = a + b
          |public:
          |  static def shown(): Int = 1
          |}
          |println(Box::secret(1))
          |""".stripMargin)
      assert(msgs.contains("E0005") && !msgs.contains("secret(Int, Int)"), msgs)
    }
    it("omits a private helper of the standard library") {
      val msgs = messagesOf("""val c = Db::open("jdbc:x")""")
      assert(msgs.contains("E0005") && !msgs.contains("Properties"), msgs)
    }
    it("still lists a private method inside its own class") {
      val msgs = messagesOf(
        """class Box {
          |private:
          |  static def secret(a: Int, b: Int): Int = a + b
          |public:
          |  static def shown(): Int = secret(1)
          |}
          |""".stripMargin)
      assert(msgs.contains("E0005") && msgs.contains("secret(Int, Int)"), msgs)
    }
    it("still lists public overloads") {
      val msgs = messagesOf("""println(Csv::stringify(42))""")
      assert(msgs.contains("E0005") && msgs.contains("stringify(List"), msgs)
    }
  }
}
