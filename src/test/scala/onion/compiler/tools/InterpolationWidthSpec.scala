package onion.compiler.tools

import onion.tools.Shell

/** `#{x,w}` pads right-aligned to w columns, `#{x,-w}` left-aligned (#3207). */
class InterpolationWidthSpec extends AbstractShellSpec {
  private def lengthOf(expr: String) = shell.run(
    s"""def main(args: String[]): Int {
       |  val x = 42
       |  val s = $expr
       |  return s.length
       |}""".stripMargin, "None", Array())
  private def textOf(expr: String) = shell.run(
    s"""def main(args: String[]): Int {
       |  val x = 42
       |  val s = $expr
       |  return if s == "[   42]" { 1 } else if s == "[42   ]" { 2 } else { 0 }
       |}""".stripMargin, "None", Array())
  describe("a width after the term in #{...}") {
    it("right-aligns with a positive width") { assert(Shell.Success(1) == textOf("\"[#{x,5}]\"")) }
    it("left-aligns with a negative width") { assert(Shell.Success(2) == textOf("\"[#{x,-5}]\"")) }
    it("leaves a wider value alone") { assert(Shell.Success(4) == lengthOf("\"#{x,1}!!\"")) }
    it("still rejects other leftovers") {
      assert(Shell.Failure(-1) == lengthOf("\"#{x,y}\""))
      assert(Shell.Failure(-1) == lengthOf("\"#{x 5}\""))
    }
  }
}
