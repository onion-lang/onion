package onion.compiler.tools

import onion.tools.Shell

/** One type spelled two ways is one extension receiver (#2294). */
class ExtensionSpellingDuplicateSpec extends AbstractShellSpec {
  describe("two extension blocks for one type") {
    it("List and java.util.List are a duplicate block") {
      val r = shell.run(
        """extension List { def t(): String = "A" }
          |extension java.util.List { def t(): String = "B" }
          |def main(args: String[]): Int {
          |  val xs: List[Int] = [1, 2, 3]
          |  IO::println(xs.t())
          |  return 0
          |}""".stripMargin, "None", Array())
      assert(Shell.Failure(-1) == r)
    }
    it("distinct instantiations stay allowed") {
      val r = shell.run(
        """extension List[Int] { def t(): String = "I" }
          |extension List[String] { def t(): String = "S" }
          |def main(args: String[]): Int {
          |  val xs: List[Int] = [1]
          |  return if xs.t() == "I" { 7 } else { 0 }
          |}""".stripMargin, "None", Array())
      assert(Shell.Success(7) == r)
    }
  }
}
