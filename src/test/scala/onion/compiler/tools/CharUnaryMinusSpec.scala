package onion.compiler.tools

import onion.tools.Shell

/** `-c` and `+c` on a Char are Ints, as in Java (#2318). */
class CharUnaryMinusSpec extends AbstractShellSpec {
  describe("unary operators on Char") {
    it("negates to an Int that can be boxed") {
      val r = shell.run(
        """def main(args: String[]): Int {
          |  val c: Char = 'a'
          |  val o: Object = -c
          |  val s = "x" + -c
          |  if s == "x-97" { return (o as Int) }
          |  return 0
          |}""".stripMargin, "None", Array())
      assert(Shell.Success(-97) == r)
    }
    it("keeps +c an Int") {
      val r = shell.run(
        """def main(args: String[]): Int {
          |  val c: Char = 'a'
          |  val i: Int = +c
          |  return i
          |}""".stripMargin, "None", Array())
      assert(Shell.Success(97) == r)
    }
  }
}
