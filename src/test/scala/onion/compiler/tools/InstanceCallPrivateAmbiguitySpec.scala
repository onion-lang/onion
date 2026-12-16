package onion.compiler.tools

import onion.tools.Shell

/** A private overload does not make `p.f(..)` ambiguous from outside the class (#2981). */
class InstanceCallPrivateAmbiguitySpec extends AbstractShellSpec {
  describe("p.f(\"a\", \"b\") with private f(String, Object), public f(Object, String) and f(Object, Object)") {
    it("calls the most specific accessible overload") {
      val r = shell.run(
        """class P {
          |private:
          |  def f(a: String, b: Object): Int = 1
          |public:
          |  def this {}
          |  def f(a: Object, b: String): Int = 2
          |  def f(a: Object, b: Object): Int = 3
          |}
          |def main(args: String[]): Int = new P().f("a", "b")""".stripMargin, "None", Array())
      assert(Shell.Success(2) == r)
    }
  }
}
