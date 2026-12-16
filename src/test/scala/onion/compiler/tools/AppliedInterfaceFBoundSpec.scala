package onion.compiler.tools

import onion.tools.Shell

/** #2861: an applied interface as a type argument meets an F-bound by its type arguments,
  * not by erasure: `Comparable[String]` is no `Comparable[Comparable[String]]`. */
class AppliedInterfaceFBoundSpec extends AbstractShellSpec {
  private def run(body: String) = shell.run(body, "None", Array())

  describe("an explicit applied type argument against an F-bound") {
    it("is rejected when its view of the bound's class names another type") {
      assert(Shell.Failure(-1) == run(
        """class H[A extends Comparable[A]] { public: def this {} }
          |def main(args: String[]): Int { val h = new H[Comparable[String]](); return 1 }
          |""".stripMargin))
    }

    it("is accepted when the argument is its own bound's type argument") {
      assert(Shell.Success(1) == run(
        """interface Node[A] { def me(): A }
          |class Leaf conforms Node[Leaf] { public: def me(): Leaf = this }
          |class H[A extends Node[A]] { public: def this {} }
          |def main(args: String[]): Int { val h = new H[Leaf](); return 1 }
          |""".stripMargin))
    }

    it("still accepts a class that is a Comparable of itself") {
      assert(Shell.Success(1) == run(
        """class H[A extends Comparable[A]] { public: def this {} }
          |def main(args: String[]): Int { val h = new H[String](); return 1 }
          |""".stripMargin))
    }
  }
}
