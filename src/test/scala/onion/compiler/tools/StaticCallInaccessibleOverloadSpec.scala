package onion.compiler.tools

import onion.tools.Shell

/** #2981: `C::m(..)` resolves among the overloads the caller may name, as Java does. */
class StaticCallInaccessibleOverloadSpec extends AbstractShellSpec {
  private def run(body: String) = shell.run(body, "None", Array())

  describe("a static call from outside the class") {
    it("skips a more specific private overload for an accessible one") {
      assert(Shell.Success(1) == run(
        """class P {
          |  static def f(s: String): String = "priv-String"
          |public:
          |  static def f(o: Object): String = "public-Object"
          |}
          |def main(args: String[]): Int { return if P::f("x") == "public-Object" { 1 } else { 0 } }
          |""".stripMargin))
    }

    it("is still E0013 when only a private overload applies") {
      assert(Shell.Failure(-1) == run(
        """class P {
          |  static def f(s: String): String = "priv-String"
          |public:
          |  static def g(o: Object): String = "g"
          |}
          |def main(args: String[]): Int { return if P::f("x") == "priv-String" { 1 } else { 0 } }
          |""".stripMargin))
    }
  }
}
