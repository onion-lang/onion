package onion.compiler.tools

import onion.tools.Shell

/** #3530: an empty `[]` passed to a Java method's bounded type variable takes the bound, not `Object`. */
class EmptyLiteralBoundedJavaTypeVariableSpec extends AbstractShellSpec {
  private def runMain(body: String): Shell.Result =
    shell.run(
      s"""
        |class EmptyBound {
        |public:
        |  static def main(args: String[]): String {
        |    $body
        |  }
        |}
        |""".stripMargin,
      "EmptyBound.on",
      Array()
    )

  describe("an empty list literal passed to a bounded Java type variable") {
    it("compiles Stats::median([]) and returns the documented 0.0") {
      assert(runMain("""return "" + Stats::median([])""") == Shell.Success("0.0"))
    }

    it("compiles Stats::average([]) too") {
      assert(runMain("""return "" + Stats::average([])""") == Shell.Success("0.0"))
    }

    it("still infers from a non-empty literal") {
      assert(runMain("""return "" + Stats::median([1, 3, 5])""") == Shell.Success("3.0"))
    }

    it("still accepts an unbounded Java type variable") {
      assert(runMain("""return "" + Collections::unmodifiableList([]).size""") == Shell.Success("0"))
    }

    it("lets a later argument fix the type variable") {
      assert(runMain("""val xs: List[String] = Collections::nCopies(2, "a"); return "" + Collections::disjoint([], xs)""") == Shell.Success("true"))
    }
  }
}
