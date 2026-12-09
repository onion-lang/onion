package onion.compiler.tools

import onion.tools.Shell

/** `new W("a", "b")` with `W(String...)` and `W(Object...)` takes the more specific one (#2868). */
class CtorVarargsMostSpecificSpec extends AbstractShellSpec {
  describe("overloaded varargs constructors") {
    it("picks String... over Object... for string arguments") {
      val r = shell.run(
        """class W {
          |public:
          |  val tag: Int
          |  def this(xs: String...) { this.tag = 1 }
          |  def this(xs: Object...) { this.tag = 2 }
          |}
          |def main(args: String[]): Int { return new W("a", "b").tag }""".stripMargin, "None", Array())
      assert(Shell.Success(1) == r)
    }
    it("still picks Object... when an argument is not a String") {
      val r = shell.run(
        """class W {
          |public:
          |  val tag: Int
          |  def this(xs: String...) { this.tag = 1 }
          |  def this(xs: Object...) { this.tag = 2 }
          |}
          |def main(args: String[]): Int { return new W("a", 1).tag }""".stripMargin, "None", Array())
      assert(Shell.Success(2) == r)
    }
  }
}
