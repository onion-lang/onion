package onion.compiler.tools

import onion.tools.Shell

/** A named-argument call never lets an inherited private overload beat a public one (#3160). */
class NamedArgInheritedPrivateSpec extends AbstractShellSpec {
  describe("foo(x = 1) with a private foo(Int) and a public foo(Object) in the superclass") {
    it("calls the public overload") {
      val r = shell.run(
        """class A {
          |private:
          |  def foo(x: Int): Int = 1
          |public:
          |  def foo(x: Object): Int = 2
          |}
          |class B extends A {
          |public:
          |  def go(): Int = foo(x = 1)
          |}
          |def main(args: String[]): Int = new B().go()""".stripMargin, "None", Array())
      assert(Shell.Success(2) == r)
    }
    it("still reports E0013 when only the private overload exists") {
      val r = shell.run(
        """class A {
          |private:
          |  def foo(x: Int): Int = 1
          |}
          |class B extends A {
          |public:
          |  def go(): Int = foo(x = 1)
          |}
          |def main(args: String[]): Int = new B().go()""".stripMargin, "None", Array())
      assert(Shell.Failure(-1) == r)
    }
  }
}
