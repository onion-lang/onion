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

  describe("calling a nullable function value directly after a null check (#3493)") {
    it("a val local, a lambda argument, and a local copied from a field") {
      val src =
        """
          |class Holder {
          |public:
          |  var cb: (Int -> Int)? = null
          |  def this {}
          |  def fire(s: Int): Int { val c = cb; return if c != null { c(s) } else { -1 } }
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): Int {
          |    val g: (Int -> Int)? = (x) -> x + 1
          |    var r = 0
          |    if g != null { r = g(1) }
          |    val ap: ((Int -> Int) -> Int)? = (f) -> f.call(10)
          |    if ap != null { r = r + ap { x -> x * 2 } }
          |    val h = new Holder()
          |    r = r + h.fire(5) * 100
          |    h.cb = (x) -> x * 3
          |    return r + h.fire(5) * 1000
          |  }
          |}
          |""".stripMargin
      assert(Shell.Success(15000 - 100 + 22) == run(src, "NullableFnDirectCall.on"))
    }

    it("an unchecked call is still E0070") {
      val src =
        """
          |class Test {
          |public:
          |  static def main(args: String[]): Int {
          |    val g: (Int -> Int)? = (x) -> x + 1
          |    return g(1)
          |  }
          |}
          |""".stripMargin
      assert(Shell.Failure(-1) == run(src, "NullableFnUnchecked.on"))
    }
  }
}
