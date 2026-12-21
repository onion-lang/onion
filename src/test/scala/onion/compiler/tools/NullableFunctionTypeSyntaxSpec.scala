package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource}
import onion.tools.Shell
import java.io.StringReader

/** `(A -> B)?` is a nullable function type, and diagnostics print function types as arrows (#3319). */
class NullableFunctionTypeSyntaxSpec extends AbstractShellSpec {
  private def messages(src: String): Seq[String] = {
    val config = new CompilerConfig(Seq("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compileDetailed(Seq(new StreamInputSource(() => new StringReader(src), "t.on")))
      .diagnostics.allErrors.map(_.message)
  }

  describe("a parenthesised function type with ?") {
    it("is a nullable function type") {
      val src = "def main(args: String[]): Int {\n  val f: (Int -> Int)? = (x: Int) -> x + 1\n  val g: Int -> Int = f ?: ((x: Int) -> 0)\n  return g(41)\n}"
      assert(Shell.Success(42) == shell.run(src, "None", Array()))
    }
    it("takes null") {
      assert(Shell.Success(1) == shell.run("def main(args: String[]): Int {\n  val f: (Int -> Int)? = null\n  return if f == null { 1 } else { 0 }\n}", "None", Array()))
    }
    it("still reads (Int -> Int) -> Int as a function of a function") {
      val src = "def main(args: String[]): Int {\n  val g: (Int -> Int) -> Int = (f: Int -> Int) -> f(2)\n  return g((x: Int) -> x * 5)\n}"
      assert(Shell.Success(10) == shell.run(src, "None", Array()))
    }
  }

  describe("a type mismatch on a function type") {
    it("names the arrow the user wrote") {
      val all = messages("val a: Int -> Int = \"x\"\nval b: (Int, String) -> Int = \"x\"\nval c: (Int -> Int)? = \"x\"\n").mkString("\n")
      assert(all.contains("Int -> Int"), all)
      assert(all.contains("(Int, String) -> Int"), all)
      assert(all.contains("(Int -> Int)?"), all)
      assert(!all.contains("Function1["), all)
    }
  }
}
