package onion.compiler.tools

import onion.tools.Shell

/** `a?.append(b)` resolves among accessible overloads, as `a.append(b)` does (#2981). */
class SafeCallAccessibleOverloadSpec extends AbstractShellSpec {
  describe("a safe call whose most specific overload is not accessible") {
    it("takes the public overload") {
      val r = shell.run(
        """def main(args: String[]): Int {
          |  val a: StringBuilder? = new StringBuilder("x")
          |  val b = new StringBuilder("y")
          |  a?.append(b)
          |  return a!!.length()
          |}""".stripMargin, "None", Array())
      assert(Shell.Success(2) == r)
    }
  }
}
