package onion.compiler.tools

import onion.tools.Shell

/**
 * #3579: a tool's result was never shown. An `Int` result is the exit code (unchanged);
 * any other non-void result is now printed on stdout, and the tool exits 0.
 */
class ToolResultOutputSpec extends AbstractShellSpec {

  describe("a tool's result") {
    it("is printed when it is a String") {
      val (r, out) = run("tool name(): String {\n  return \"Ann\"\n}\n")
      assert(Shell.Success(0) == r, r.toString)
      assert(out.trim == "Ann", out)
    }
    it("is printed when it is a Long, Boolean or record") {
      val (r1, o1) = run("tool big(): Long {\n  return 5000000000L\n}\n")
      assert(Shell.Success(0) == r1, r1.toString); assert(o1.trim == "5000000000", o1)
      val (r2, o2) = run("tool yes(): Boolean {\n  return true\n}\n")
      assert(Shell.Success(0) == r2, r2.toString); assert(o2.trim == "true", o2)
      val (r3, o3) = run("record P(x: Int)\ntool p(): P {\n  return new P(3)\n}\n")
      assert(Shell.Success(0) == r3, r3.toString); assert(o3.trim == "P(x=3)", o3)
    }
    it("is still the exit code, and not printed, when it is an Int") {
      val (r, out) = run("tool three(): Int {\n  return 3\n}\n")
      assert(Shell.Success(3) == r, r.toString)
      assert(out.trim.isEmpty, out)
    }
    it("prints nothing for a void tool") {
      val (r, out) = run("tool quiet() {\n}\n")
      assert(Shell.Success(0) == r, r.toString)
      assert(out.trim.isEmpty, out)
    }
  }

  private def run(source: String, args: String*): (Shell.Result, String) = {
    val buf = new java.io.ByteArrayOutputStream()
    val ps = new java.io.PrintStream(buf, true, "UTF-8")
    val (savedOut, savedErr) = (System.out, System.err)
    val result =
      try {
        System.setOut(ps); System.setErr(ps)
        Console.withOut(ps) { Console.withErr(ps) {
          shell.run(source, "None", args.toArray)
        }}
      } finally { System.setOut(savedOut); System.setErr(savedErr) }
    (result, new String(buf.toByteArray, "UTF-8"))
  }
}
