package onion.compiler.tools

import onion.tools.Shell

/** A trailing-lambda call never lets an inherited private overload beat a public one (#3160). */
class LambdaInheritedPrivateSpec extends AbstractShellSpec {
  describe("foo { v -> v } with a private and a public overload in the superclass") {
    it("calls the public overload") {
      val r = shell.run(
        """class A {
          |private:
          |  def foo(f: Function1[Int, Int]): Int = 1
          |public:
          |  def foo(f: java.util.function.UnaryOperator[Object]): Int = 2
          |}
          |class B extends A {
          |public:
          |  def go(): Int = foo { v -> v }
          |}
          |def main(args: String[]): Int = new B().go()""".stripMargin, "None", Array())
      assert(Shell.Success(2) == r)
    }
  }
}
