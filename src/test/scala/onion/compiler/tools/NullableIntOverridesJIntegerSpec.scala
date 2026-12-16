package onion.compiler.tools

import onion.tools.Shell

/** `n(x: Int?)` overrides an inherited `n(x: JInteger)`; both are a nullable Integer (#3179). */
class NullableIntOverridesJIntegerSpec extends AbstractShellSpec {
  describe("an Int? parameter over a JInteger parameter") {
    it("overrides, and a call through the base runs the override") {
      val r = shell.run(
        """class A { public: def this {} def n(x: JInteger): String = "A" }
          |class C extends A { public: def this {} def n(x: Int?): String = "CC" }
          |def main(args: String[]): Int {
          |  val a: A = new C
          |  return a.n(4).length()
          |}""".stripMargin, "None", Array())
      assert(Shell.Success(2) == r)
    }
  }
}
