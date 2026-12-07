package onion.compiler.tools

import onion.tools.Shell

/** `Y += 1` narrows to Byte/Short/Char on an inherited static, as on the class's own (#3219). */
class InheritedStaticCompoundNarrowSpec extends AbstractShellSpec {
  private def run(src: String): Shell.Result = shell.run(src.stripMargin, "None", Array())

  describe("compound assignment to an inherited narrow static by its bare name") {
    for ((t, init) <- Seq("Byte" -> "5", "Short" -> "5", "Char" -> "'a'")) {
      it(s"narrows for $t") {
        val result = run(
          s"""
            |class A {
            |protected:
            |  static var Y: $t = $init
            |public:
            |  def this {}
            |}
            |class B extends A {
            |public:
            |  def this {}
            |  def run(): $t { Y += 1; return Y }
            |}
            |class Test {
            |public:
            |  static def main(args: String[]): String = "" + new B().run()
            |}
            |""")
        val expected = if (t == "Char") "b" else "6"
        assert(Shell.Success(expected) == result)
      }
    }
  }
}
