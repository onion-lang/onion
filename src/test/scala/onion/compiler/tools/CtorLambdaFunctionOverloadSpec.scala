package onion.compiler.tools

import onion.tools.Shell

/** An untyped lambda picks the Onion function type over a SAM interface for a constructor,
 *  as it does for a method (#3092). */
class CtorLambdaFunctionOverloadSpec extends AbstractShellSpec {
  describe("constructor overloaded on Function1 and java.util.function.Function") {
    it("takes the Onion function type for an untyped lambda") {
      val r = shell.run(
        """import { java.util.function.Function }
          |class A {
          |public:
          |  val tag: Int
          |  def this(f: onion.Function1[String, String]) { this.tag = 1 }
          |  def this(f: Function[String, String]) { this.tag = 2 }
          |}
          |def main(args: String[]): Int {
          |  return new A((s) -> s + "!").tag
          |}""".stripMargin, "None", Array())
      assert(Shell.Success(1) == r)
    }
  }
}
