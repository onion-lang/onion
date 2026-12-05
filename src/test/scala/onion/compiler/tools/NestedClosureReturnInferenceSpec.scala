package onion.compiler.tools

import onion.tools.Shell

/**
 * An outer lambda's early `return`s keep their inferred type when its body
 * holds another lambda with early returns. The inner inference used to drop
 * the outer one's collected return types (#3235).
 */
class NestedClosureReturnInferenceSpec extends AbstractShellSpec {
  private def run(body: String): Shell.Result =
    shell.run(
      s"""
         |import { onion.Option; }
         |class Test {
         |public:
         |  static def ch2[U](f: () -> U): U = f()
         |  static def pick(b: Boolean): Option[Int] = ch2(() -> {
         |    val x = ch2(() -> { if b { return 1 } 2 })
         |    if b { return Option::some(x) }
         |    Option::none()
         |  })
         |  static def main(args: String[]): Int {
         |$body
         |  }
         |}
         |""".stripMargin,
      "None",
      Array()
    )

  describe("an outer lambda around an inner early-return lambda") {
    it("infers the outer return from its own returns (generic call)") {
      val result = run(
        """    val a = pick(true).getOrElse(0)
          |    val b = pick(false).getOrElse(-5)
          |    return a * 10 + b""".stripMargin)
      assert(Shell.Success(5) == result)
    }

    it("infers the outer return from its own returns (plain val)") {
      val result = run(
        """    val f = () -> { val g = () -> { return "a" }; return g() }
          |    val s: String = f()
          |    return s.length()""".stripMargin)
      assert(Shell.Success(1) == result)
    }
  }
}
