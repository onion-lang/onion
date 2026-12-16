package onion.compiler.tools

import onion.tools.Shell

// #3043: `k()` on a function-valued static field (a top-level val, or a
// `static var`) was E0005 inside a top-level `def` or `static def`.
class StaticContextCallableValueSpec extends AbstractShellSpec {
  it("calls a top-level function-valued val from a top-level def") {
    val src =
      """
        |val k: () -> Int = () -> 5
        |def h(): Int { return k() }
        |def main(args: String[]): Int { return h() }
        |""".stripMargin
    assert(Shell.Success(5) == shell.run(src, "None", Array()))
  }

  it("calls a static function-valued var from a static def") {
    val src =
      """
        |class C {
        |public:
        |  static var g: (Int) -> Int = (x: Int) -> x + 1
        |  static def run(): Int = g(41)
        |}
        |def main(args: String[]): Int { return C::run() }
        |""".stripMargin
    assert(Shell.Success(42) == shell.run(src, "None", Array()))
  }

  it("still rejects an instance function-valued field from a static def") {
    val src =
      """
        |class C {
        |public:
        |  var g: (Int) -> Int = (x: Int) -> x + 1
        |  static def run(): Int = g(41)
        |}
        |def main(args: String[]): Int { return C::run() }
        |""".stripMargin
    assert(Shell.Failure(-1) == shell.run(src, "None", Array()))
  }
}
