package onion.compiler.tools

import onion.tools.Shell

/** A static method through `?.` without parentheses is a compile error, not an
 *  IncompatibleClassChangeError at run time (#2298). */
class SafeStaticBareCallSpec extends AbstractShellSpec {
  describe("c?.staticMethod without parentheses") {
    it("is rejected at compile time") {
      val r = shell.run(
        """class C {
          |public:
          |  static def greet(): String = "hi"
          |}
          |def main(args: String[]): void {
          |  val c: C? = new C()
          |  IO::println(c?.greet)
          |}""".stripMargin, "None", Array())
      assert(Shell.Failure(-1) == r)
    }
  }
}
