package onion.compiler.tools

/** Issue #3424: `String` and `java.lang.String` are one type, so an instance declared with
  * one spelling is found by a `Trait[T]::m` call written with the other. */
class InstanceJavaLangSpellingSpec extends AbstractShellSpec {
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

  describe("an instance spelled java.lang.String or String") {
    it("is found by Show[String]::show when declared qualified") {
      val src = List(t, """instance Show[java.lang.String] { def show(x: String): String = "q" }""",
        """println(Show[String]::show("x"))""").mkString("\n")
      val out = runAndCapture(src); assert(out == "q\n", out)
    }

    it("is found by Show[java.lang.String]::show when declared simple") {
      val src = List(t, """instance Show[String] { def show(x: String): String = "s" }""",
        """println(Show[java.lang.String]::show("x"))""").mkString("\n")
      val out = runAndCapture(src); assert(out == "s\n", out)
    }

    it("is still found implicitly, and both spellings together are one duplicate") {
      val ok = List(t, """instance Show[java.lang.String] { def show(x: String): String = "q" }""",
        "def p[T: Show](x: T): String = Show[T]::show(x)", """println(p("x"))""").mkString("\n")
      assert(runAndCapture(ok) == "q\n")
      val dup = List(t, """instance Show[java.lang.String] { def show(x: String): String = "q" }""",
        """instance Show[String] { def show(x: String): String = "s" }""").mkString("\n")
      val out = runAndCapture(dup); assert(out.contains("FAILED"), out)
    }
  }
}
