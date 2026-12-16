package onion.compiler.tools

import onion.tools.Shell

/** Overloads over function types erase alike; their default helpers must not collide (#3168). */
class DefaultHelperErasureSpec extends AbstractShellSpec {
  private def run(src: String): Shell.Result = shell.run(src.stripMargin, "None", Array())

  describe("two overloads whose leading parameters erase alike, both defaulting a later one") {
    it("compiles and calls the arity that matches (methods)") {
      val result = run(
        """
          |class B {
          |public:
          |  def g(f: Int -> Int, k: Int = 1): String = "fn" + f(k)
          |  def g(f: String -> Int, k: Int = 1, j: Int = 2): String = "sfn" + j
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val b = new B()
          |    return b.g((x: Int) -> 2) + "," + b.g((s: String) -> 3)
          |  }
          |}
          |""")
      assert(Shell.Success("fn2,sfn2") == result)
    }

    it("compiles for constructors") {
      val result = run(
        """
          |class A {
          |public:
          |  val tag: String
          |  def this(f: Int -> Int, k: Int = 1) { this.tag = "a" + f(k) }
          |  def this(f: String -> Int, k: Int = 1, j: Int = 2) { this.tag = "b" + j }
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): String = new A((x: Int) -> 2).tag + new A((s: String) -> 3).tag
          |}
          |""")
      assert(Shell.Success("a2b2") == result)
    }
  }
}
