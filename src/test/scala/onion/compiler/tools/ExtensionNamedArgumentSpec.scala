package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{OnionCompiler, CompilerConfig, StreamInputSource, CompilationOutcome}
import onion.tools.Shell
import java.io.StringReader

// #3248: named arguments to an extension method were E0005 "a method applicable for
// String.f() is not found", in any order; a class method took them.
class ExtensionNamedArgumentSpec extends AbstractShellSpec {
  private def errorCodes(src: String): Seq[String] = {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "test.on"))) match {
      case CompileFailed(errors) => errors.flatMap(_.errorCode)
      case _ => Seq.empty
    }
  }

  private def run(decls: String, body: String, after: String = "") = shell.run(
    s"""$decls
       |class Main {
       |public:
       |  static def main(args: String[]): String {
       |    $body
       |  }
       |}
       |$after
       |""".stripMargin, "None", Array())

  private val f = "extension String { def f(x: Int, y: Int): Int = x * 10 + y }"

  describe("Named arguments to an extension method") {
    it("bind by name in any order") {
      assert(Shell.Success("41") == run(f, """return "" + "s".f(y = 1, x = 4)"""))
    }

    it("mix with positional arguments") {
      assert(Shell.Success("42") == run(f, """return "" + "s".f(4, y = 2)"""))
    }

    it("bind when the extension block is declared after the call") {
      assert(Shell.Success("30") == run("", "return \"\" + 5.twice(n = 3)",
        after = "extension Int { def twice(n: Int): Int = this * n * 2 }"))
    }

    it("leave a default out by name") {
      assert(Shell.Success("abdz") == run(
        """extension String { def h(x: String = "d", y: String): String = this + x + y }""",
        """return "ab".h(y = "z")"""))
    }

    it("evaluate in the order written") {
      assert(Shell.Success("YX41") == run(
        f + "\nclass G { public: static def g(sb: StringBuilder, t: String, v: Int): Int { sb.append(t); return v } }",
        """val sb = new StringBuilder()
          |    val r: Int = "s".f(y = G::g(sb, "Y", 1), x = G::g(sb, "X", 4))
          |    return sb.toString() + r""".stripMargin))
    }

    it("infer a block type parameter from the receiver") {
      assert(Shell.Success("z") == run(
        "extension[T] java.util.List[T] { def pick(i: Int, fallback: T): T = if i < this.size { this[i] } else { fallback } }",
        """return ["a", "b"].pick(fallback = "z", i = 5)"""))
    }

    it("bind by name through a safe call (#3405)") {
      assert(Shell.Success("41") == run(f, """val s: String? = "s"
          |    return "" + s?.f(y = 1, x = 4)""".stripMargin))
    }

    it("yield null through a safe call on null, running no argument (#3405)") {
      assert(Shell.Success("null:") == run(
        f + "\nclass G { public: static def g(sb: StringBuilder, t: String, v: Int): Int { sb.append(t); return v } }",
        """val sb = new StringBuilder()
          |    val s: String? = null
          |    return "" + s?.f(y = G::g(sb, "Y", 1), x = G::g(sb, "X", 4)) + ":" + sb""".stripMargin))
    }

    it("evaluate in the order written through a safe call (#3405)") {
      assert(Shell.Success("YX41") == run(
        f + "\nclass G { public: static def g(sb: StringBuilder, t: String, v: Int): Int { sb.append(t); return v } }",
        """val sb = new StringBuilder()
          |    val s: String? = "s"
          |    val r = s?.f(y = G::g(sb, "Y", 1), x = G::g(sb, "X", 4))
          |    return sb.toString() + r""".stripMargin))
    }

    it("report an unknown name as E0043") {
      assert(errorCodes(f + "\nval r: Int = \"s\".f(z = 1, x = 2)\n") == Seq("E0043"))
    }
  }
}
