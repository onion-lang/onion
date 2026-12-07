package onion.compiler.tools

import onion.compiler.{CompilationOutcome, CompilerConfig, OnionCompiler, StreamInputSource}
import java.io.StringReader

/** An inherited method that differs from an interface slot only by `?` is bridged (#3198). */
class InheritedQuestionImplementationSpec extends AbstractShellSpec {
  private def outcome(src: String): (Seq[String], String) = {
    val buf = new java.io.ByteArrayOutputStream()
    val ps = new java.io.PrintStream(buf, true, "UTF-8")
    val (o, e) = (System.out, System.err)
    var messages = ""
    val codes =
      try {
        System.setOut(ps); System.setErr(ps)
        Console.withOut(ps) { Console.withErr(ps) {
          val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
          new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "test.on"))) match {
            case CompilationOutcome.Failure(errs) =>
              messages = errs.map(_.message).mkString("\n")
              errs.flatMap(_.errorCode)
            case _ =>
              shell.run(src, "None", Array())
              Seq.empty
          }
        } }
      } finally { System.setOut(o); System.setErr(e) }
    (codes, messages + new String(buf.toByteArray, "UTF-8"))
  }

  // The hint names the method as written and the spelling that implements the contract.
  private def rejects(src: String, written: String, wanted: String): Unit = {
    val (codes, out) = outcome(src)
    assert(codes.contains("E0037"), s"expected E0037, got $codes\n$out")
    assert(out.contains(written) && out.contains(wanted), s"expected '$written' and '$wanted' in the hint, got:\n$out")
  }

  private def prints(src: String, expected: String): Unit = {
    val (codes, out) = outcome(src)
    assert(codes.isEmpty, s"expected no compile error, got $codes\n$out")
    assert(out.contains(expected), s"expected '$expected' in output, got:\n$out")
  }

  describe("an inherited method that differs only by ? implements an interface slot (#3198)") {
    it("runs the inherited n(Int?) through the interface's n(Int)") {
      prints(
        """interface I { def n(x: Int): String }
          |class B { public: def this {} def n(x: Int?): String = "nb " + x }
          |class C extends B conforms I { public: def this {} }
          |val i: I = new C
          |println(i.n(4))
          |""".stripMargin, "nb 4")
    }
  }
}
