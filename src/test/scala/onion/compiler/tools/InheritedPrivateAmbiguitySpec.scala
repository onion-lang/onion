package onion.compiler.tools

import onion.tools.Shell

/** A private overload that ties with a public one does not make the call ambiguous (#3160). */
class InheritedPrivateAmbiguitySpec extends AbstractShellSpec {
  describe("foo(1, 1) with private foo(Int, Object) and public foo(Object, Int) in the superclass") {
    it("calls the public overload") {
      val r = shell.run(
        """class A {
          |private:
          |  def foo(a: Int, b: Object): Int = 1
          |public:
          |  def foo(a: Object, b: Int): Int = 2
          |}
          |class B extends A {
          |public:
          |  def go(): Int = foo(1, 1)
          |}
          |def main(args: String[]): Int = new B().go()""".stripMargin, "None", Array())
      assert(Shell.Success(2) == r)
    }
  }
}
