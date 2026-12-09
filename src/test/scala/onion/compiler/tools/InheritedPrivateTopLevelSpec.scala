package onion.compiler.tools

import onion.tools.Shell

/** An inherited private method does not hide a top-level function of the same name (#3160). */
class InheritedPrivateTopLevelSpec extends AbstractShellSpec {
  private val classes =
    """class A {
      |private:
      |  def log(s: String): Int = 1
      |}
      |""".stripMargin
  describe("bare log(..) in a subclass of a class with a private log(..)") {
    it("calls the top-level function") {
      val r = shell.run(
        classes +
          """def log(s: String): Int = 2
            |class B extends A {
            |public:
            |  def go(): Int = log("x")
            |}
            |def main(args: String[]): Int = new B().go()""".stripMargin, "None", Array())
      assert(Shell.Success(2) == r)
    }
    it("is still E0013 with no top-level function") {
      val r = shell.run(
        classes +
          """class B extends A {
            |public:
            |  def go(): Int = log("x")
            |}
            |def main(args: String[]): Int = new B().go()""".stripMargin, "None", Array())
      assert(Shell.Failure(-1) == r)
    }
  }
}
