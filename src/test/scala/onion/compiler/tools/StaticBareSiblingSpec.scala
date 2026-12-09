package onion.compiler.tools

import onion.tools.Shell

/** A bare name in a static method reaches a zero-arg static sibling, like `greet()` (#2299). */
class StaticBareSiblingSpec extends AbstractShellSpec {
  describe("a bare static sibling in a static method") {
    it("calls the zero-arg static method") {
      val r = shell.run(
        """class C {
          |public:
          |  static def seven(): Int = 7
          |  static def s(): Int = seven + 1
          |  static def main(args: String[]): Int = C::s()
          |}""".stripMargin, "None", Array())
      assert(Shell.Success(8) == r)
    }
    it("still reports an unknown name") {
      val r = shell.run(
        """class C {
          |public:
          |  static def s(): Int = nope
          |  static def main(args: String[]): Int = C::s()
          |}""".stripMargin, "None", Array())
      assert(Shell.Failure(-1) == r)
    }
  }
}
