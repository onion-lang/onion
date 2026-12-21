package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import java.io.StringReader
import onion.compiler.{CompilationOutcome, CompilerConfig, OnionCompiler, StreamInputSource}

/** Issue #3082: instances for two types that share a simple name (`java.util.Date`,
  * `java.sql.Date`) are two instances, in one file or in two. */
class InstanceSameSimpleNameSpec extends AbstractShellSpec {
  private def errors(sources: (String, String)*): String = {
    val config = new CompilerConfig(Seq("."), null, "UTF-8", "", 10)
    val inputs = sources.map { case (name, src) => new StreamInputSource(() => new StringReader(src), name) }
    new OnionCompiler(config).compile(inputs) match {
      case CompileSucceeded(_)    => ""
      case CompileFailed(errs) => errs.map(_.toString).mkString("\n")
    }
  }

  private def runAndCapture(source: String): String = {
    val buf = new java.io.ByteArrayOutputStream()
    val ps = new java.io.PrintStream(buf, true, "UTF-8")
    val savedOut = System.out; val savedErr = System.err
    val result =
      try {
        System.setOut(ps); System.setErr(ps)
        Console.withOut(ps) { Console.withErr(ps) { shell.run(source, "None", Array()) } }
      } finally { System.setOut(savedOut); System.setErr(savedErr) }
    new String(buf.toByteArray, "UTF-8").replace("\r\n", "\n") + (result match { case _: onion.tools.Shell.Success => ""; case _ => "FAILED" })
  }

  private val t = "trait Show[T] { def show(x: T): String }"
  private val u = """instance Show[java.util.Date] { def show(x: java.util.Date): String = "u" }"""
  private val s = """instance Show[java.sql.Date] { def show(x: java.sql.Date): String = "s" }"""

  describe("instances for java.util.Date and java.sql.Date") {
    it("compile in three files") {
      assert(errors("t.on" -> t, "a.on" -> u, "b.on" -> s) == "")
    }

    it("compile in one file") {
      assert(errors("t.on" -> List(t, u, s).mkString("\n")) == "")
    }

    it("each call reaches its own instance") {
      val src = List(
        t, u, s,
        "def both[T: Show](x: T): String = Show[T]::show(x)",
        "println(both(new java.util.Date(0L)) + both(new java.sql.Date(0L)))",
        "println(Show[java.util.Date]::show(new java.util.Date(0L)) + Show[java.sql.Date]::show(new java.sql.Date(0L)))"
      ).mkString("\n")
      val out = runAndCapture(src)
      assert(out == "us\nus\n", out)
    }

    it("an import of the type reaches the qualified instance") {
      val src = List(
        "import { java.sql.Date }", t, s,
        "def one[T: Show](x: T): String = Show[T]::show(x)",
        "println(one(new Date(0L)))"
      ).mkString("\n")
      assert(runAndCapture(src) == "s\n")
    }
  }

  it("the same type written two ways is still E0097") {
    val out = errors("t.on" -> List("import { java.util.* }", t,
      """instance Show[Date] { def show(x: Date): String = "a" }""", u).mkString("\n"))
    assert(out.contains("E0097"), out)
  }
}
