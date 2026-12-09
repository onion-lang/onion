package onion.compiler.tools

import onion.tools.Shell

/** A lambda takes its parameter types from `F?` as it does from `F` (#3318). */
class NullableFunctionTypeLambdaSpec extends AbstractShellSpec {

  private def run(src: String, name: String): Shell.Result = shell.run(src, name, Array())

  describe("an untyped lambda against a nullable function type") {
    it("in a declaration and an assignment") {
      val src =
        """
          |class Test {
          |public:
          |  static def main(args: String[]): Int {
          |    val n: Function1[Int, Int]? = (x) -> x * 3
          |    var m: Function1[Int, Int]? = null
          |    m = (x) -> x + 1
          |    return (n?.call(2) ?: 0) * 10 + (m?.call(3) ?: 0)
          |  }
          |}
          |""".stripMargin
      assert(Shell.Success(64) == run(src, "NullableFnDecl.on"))
    }

    it("as an argument, and through a type alias") {
      val src =
        """
          |type F = (Int) -> Int
          |class Test {
          |public:
          |  static def f(g: Function1[Int, Int]?): Int = if g != null { g!!.call(4) } else { 0 }
          |  static def main(args: String[]): Int {
          |    var a: F? = null
          |    a = (x) -> x * 3
          |    return f((x) -> x + 1) * 100 + (a?.call(2) ?: 0)
          |  }
          |}
          |""".stripMargin
      assert(Shell.Success(506) == run(src, "NullableFnArg.on"))
    }

    it("written with the arrow, `(A -> B)?` (#3285)") {
      val src =
        """
          |class Test {
          |public:
          |  static def f(g: ((Int) -> Int)?): Int = if g != null { g!!.call(4) } else { 0 }
          |  static def main(args: String[]): Int {
          |    val n: (Int -> Int)? = (x) -> x * 3
          |    var m: (Int -> Int)? = null
          |    val fs: (Int -> Int)[]? = null
          |    val k = if fs == null { 30 } else { 0 }
          |    return f(null) + f((x) -> x + 1) * 100 + (n?.call(2) ?: 0) + (m?.call(1) ?: 0) * 1000 + k
          |  }
          |}
          |""".stripMargin
      assert(Shell.Success(536) == run(src, "NullableFnArrow.on"))
    }
  }
}
