package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{CompilationOutcome, CompilerConfig, OnionCompiler, StreamInputSource}
import java.io.StringReader

/** An inherited method that differs from an interface slot only by `?` is another method,
  * not an implementation: E0037 (RFC #3291; #3198 bridged it). */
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
            case CompileFailed(errs) =>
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

  describe("an inherited method that differs only by ? does not implement an interface slot (RFC #3291)") {
    it("reports E0037 for an inherited n(Int?) beside the interface's n(Int)") {
      rejects(
        """interface I { def n(x: Int): String }
          |class B { public: def this {} def n(x: Int?): String = "nb " + x }
          |class C extends B conforms I { public: def this {} }
          |val i: I = new C
          |println(i.n(4))
          |""".stripMargin, "n(Int?)", "n(Int)")
    }
  }
}
