package onion.compiler.tools

import onion.tools.Shell

/** `w2[B, T extends B]` accepts a caller's own `X` and `Y extends X` (#2987). */
class ChainedBoundCallerVariablesSpec extends AbstractShellSpec {
  describe("a chained-bound generic called with the caller's own type variables") {
    it("compiles and runs") {
      val r = shell.run(
        """def w2[B, T extends B](b: B, t: T): B = t
          |def outer[X, Y extends X](x: X, y: Y): X = w2(x, y)
          |def main(args: String[]): Int { val s: String = outer("q", "ab"); return s.length() }""".stripMargin,
        "None", Array())
      assert(Shell.Success(2) == r)
    }
    it("still rejects an unrelated argument for T") {
      val r = shell.run(
        """def w2[B, T extends B](b: B, t: T): B = t
          |def outer[X, Z](x: X, z: Z): X = w2(x, z)
          |def main(args: String[]): Int { return 0 }""".stripMargin, "None", Array())
      assert(Shell.Failure(-1) == r)
    }
  }
}
