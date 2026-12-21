package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import java.io.StringReader
import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource}
import org.scalatest.funspec.AnyFunSpec

/** A top-level `def` of one source file is callable from another file of the build (#1931). */
class CrossFileTopLevelFunctionSpec extends AnyFunSpec {
  private def codes(files: (String, String)*): Seq[String] = {
    val config = new CompilerConfig(Seq("."), null, "UTF-8", "", 10)
    val result = new OnionCompiler(config).compileDetailed(
      files.map { case (n, s) => new StreamInputSource(() => new StringReader(s), n) })
    result.diagnostics.allErrors.flatMap(_.code)
  }
  private val main = "class Main { public: static def main(args: String[]): void { IO::println(twice(21)) } }\n"

  describe("an unqualified call to a function declared in another file") {
    it("resolves when exactly one file declares it") {
      assert(codes("helper.on" -> "def twice(x: Int): Int = x * 2\n", "Main.on" -> main).isEmpty)
    }
    it("is still E0005 when no file declares it") {
      assert(codes("helper.on" -> "def other(x: Int): Int = x\n", "Main.on" -> main).contains("E0005"))
    }
    it("prefers the file's own function over another file's") {
      val own = "def twice(x: Int): Int = x\nclass Main { public: static def main(args: String[]): void { IO::println(twice(1)) } }\n"
      assert(codes("helper.on" -> "def twice(x: Int): Int = x * 2\n", "Main.on" -> own).isEmpty)
    }
    it("stays unresolved when two other files declare it (no guess)") {
      assert(codes("a.on" -> "def twice(x: Int): Int = x\n", "b.on" -> "def twice(x: Int): Int = x + x\n", "Main.on" -> main).contains("E0005"))
    }
  }
}
