package onion.compiler.tools

import onion.tools.Shell

/** `extends A(b = .., a = ..)` evaluates its named arguments in written order (#2801). */
class SuperNamedArgOrderSpec extends AbstractShellSpec {
  describe("a super-constructor call with named arguments") {
    it("runs the arguments in the order they are written") {
      val key = "onion.order2801"
      val previous = Option(System.clearProperty(key))
      try {
        val r = shell.run(
          """def t(s: String): String {
            |  System::setProperty("onion.order2801", System::getProperty("onion.order2801", "") + s)
            |  return s
            |}
            |class A(val a: String, val b: String)
            |class B extends A(b = t("B"), a = t("A"))
            |def main(args: String[]): Int {
            |  val x = new B()
            |  return if System::getProperty("onion.order2801") == "BA" && x.a == "A" && x.b == "B" { 1 } else { 0 }
            |}""".stripMargin, "None", Array())
        assert(Shell.Success(1) == r)
      } finally {
        previous match {
          case Some(value) => System.setProperty(key, value)
          case None => System.clearProperty(key)
        }
      }
    }
  }
}
