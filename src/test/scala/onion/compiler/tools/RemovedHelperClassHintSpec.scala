package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource, CompilationOutcome}

import java.io.StringReader

/**
 * `Iterables::`, `Sets::` and `Maps::` were removed; their functions are methods on the
 * value now (#3426). A call through the old class is still E0003, but the message says the
 * class was removed and how to call it, instead of "add an import" and a name-similarity
 * guess (`Int` for `Sets`, the script class for `Maps`).
 */
class RemovedHelperClassHintSpec extends AbstractShellSpec {
  private def compile(code: String) =
    new OnionCompiler(CompilerConfig(Seq("."), null, "UTF-8", "", 10))
      .compile(Seq(new StreamInputSource(() => new StringReader(code), "aMain.on")))

  private val src =
    """import { java.util.HashSet }
      |val s = new HashSet[Int]()
      |println(Iterables::foldl([1, 2], 0, (a: Int, x: Int) -> a + x))
      |println(Sets::union(s, s))
      |println(Maps::invert(["a": 1]))
      |""".stripMargin

  describe("a call through a removed helper class") {
    it("is E0003 naming the removal and the value-method form, with no did-you-mean") {
      compile(src) match {
        case CompileFailed(errors) =>
          assert(errors.flatMap(_.errorCode).count(_ == "E0003") == 3, errors.map(_.message))
          for (cls <- Seq("Iterables", "Sets", "Maps")) {
            val m = errors.map(_.message).find(_.contains(cls)).getOrElse(fail(s"no error names $cls"))
            assert(m.contains(s"$cls::"), m)
            assert(m.contains("xs.foldl(0, f)"), m)
            assert(!m.contains("import"), m)
            assert(!m.contains("did you mean"), m)
          }
        case other => fail(s"expected a compile failure, got: $other")
      }
    }
  }
}
