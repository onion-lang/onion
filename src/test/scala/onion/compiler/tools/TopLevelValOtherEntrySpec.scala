package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import java.io.StringReader
import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource}
import org.scalatest.funspec.AnyFunSpec

/** A class reading a non-constant top-level val warns W0032 when several files compile together (#3271). */
class TopLevelValOtherEntrySpec extends AnyFunSpec {
  private def warnings(files: (String, String)*): Seq[String] = {
    val config = new CompilerConfig(Seq("."), null, "UTF-8", "", 10)
    val result = new OnionCompiler(config).compileDetailed(
      files.map { case (n, s) => new StreamInputSource(() => new StringReader(s), n) })
    result.diagnostics.warnings.flatMap(_.code)
  }
  private val a = "val k = Math::abs(0 - 5)\nclass K { public: static def get(): Int = k }\n"
  private val b = "class Main { public: static def main(args: String[]): void { println(K::get()) } }\n"

  describe("a class that reads a non-constant top-level val") {
    it("warns when another file is compiled with it") {
      assert(warnings("A.on" -> a, "B.on" -> b).contains("W0032"))
    }
    it("does not warn in a single-file script") {
      assert(!warnings("A.on" -> a).contains("W0032"))
    }
    it("does not warn for a literal val (it is a class-file constant)") {
      val lit = "val k = 5\nclass K { public: static def get(): Int = k }\n"
      assert(!warnings("A.on" -> lit, "B.on" -> b).contains("W0032"))
    }
  }
}
