package onion.compiler.tools

import onion.tools.Shell

/** `new Box(1, 2, 3)` infers T from the spread arguments of a `T...` constructor (#2868). */
class CtorVarargsInferSpec extends AbstractShellSpec {
  describe("a generic varargs constructor") {
    it("infers the class type argument from the spread arguments") {
      val r = shell.run(
        """class Box[T] {
          |public:
          |  val n: Int
          |  def this(xs: T...) { this.n = xs.length }
          |}
          |def main(args: String[]): Int = new Box(1, 2, 3).n""".stripMargin, "None", Array())
      assert(Shell.Success(3) == r)
    }
    it("still rejects a bare generic nothing pins") {
      val r = shell.run(
        """class Box[T] {
          |public:
          |  def this { }
          |}
          |def main(args: String[]): Int { val b = new Box(); return 0 }""".stripMargin, "None", Array())
      assert(Shell.Failure(-1) == r)
    }
  }
}
