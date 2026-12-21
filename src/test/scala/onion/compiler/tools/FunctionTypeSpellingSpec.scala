package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import java.io.StringReader
import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource}
import org.scalatest.funspec.AnyFunSpec

/** `Function1[A, B]` in a type position warns W0033: the arrow form is the same type (RFC #3319). */
class FunctionTypeSpellingSpec extends AnyFunSpec {
  private def warnings(src: String): Seq[String] = {
    val config = new CompilerConfig(Seq("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compileDetailed(Seq(new StreamInputSource(() => new StringReader(src), "F.on")))
      .diagnostics.warnings.flatMap(_.code)
  }

  describe("FunctionN[...] spelling") {
    it("warns for a variable's declared type") {
      assert(warnings("val f: Function1[Int, Int] = (x: Int) -> x + 1\nprintln(f(1))\n").contains("W0033"))
    }
    it("warns inside another type") {
      assert(warnings("val xs: List[Function0[Int]] = [() -> 1]\nprintln(xs.size)\n").contains("W0033"))
    }
    it("does not warn for the arrow form") {
      assert(!warnings("val f: Int -> Int = (x: Int) -> x + 1\nprintln(f(1))\n").contains("W0033"))
    }
    it("does not warn for an unrelated generic type") {
      assert(!warnings("val xs: List[Int] = [1]\nprintln(xs.size)\n").contains("W0033"))
    }
  }
}
