package onion.compiler.tools

import onion.tools.Shell

/** `n?.m { x -> .. }` on a nullable primitive receiver infers the lambda's parameter, as on an object (#3150). */
class SafeCallPrimitiveUntypedLambdaSpec extends AbstractShellSpec {
  private def run(body: String): Shell.Result = shell.run(
    s"""
       |extension Int { def ap(f: (Int) -> Int): Int = f(this) }
       |class Main {
       |public:
       |  static def main(args: String[]): String {
       |$body
       |  }
       |}
       |""".stripMargin, "None", Array())

  describe("A safe call on an Int? receiver with an untyped lambda (#3150)") {
    it("infers the lambda's parameter") {
      assert(run(
        """    val n: Int? = 3
          |    return "" + n?.ap { x -> x + 1 }""".stripMargin) == Shell.Success("4"))
    }

    it("is null for a null receiver, without running the lambda") {
      assert(run(
        """    val n: Int? = null
          |    return "" + n?.ap { x -> x + 1 }""".stripMargin) == Shell.Success("null"))
    }

    it("works with ?: as the fallback") {
      assert(run(
        """    val n: Int? = null
          |    val r: Int = n?.ap { x -> x + 1 } ?: -1
          |    return "" + r""".stripMargin) == Shell.Success("-1"))
    }

    it("still accepts an explicitly typed lambda") {
      assert(run(
        """    val n: Int? = 3
          |    return "" + n?.ap((x: Int) -> x + 1)""".stripMargin) == Shell.Success("4"))
    }
  }
}
