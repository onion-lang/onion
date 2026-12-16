package onion.compiler.tools

import onion.tools.Shell

/** `override def f(k: Int, ...)` over a generic base's `f(k: Int?, ...)` is E0068, as for a
 *  non-generic base, and an unmarked own `f(k: Int, ...)` stays an overload (#3229). */
class GenericBaseNullableParamOverrideSpec extends AbstractShellSpec {
  private val base =
    """class Base[T] {
      |public:
      |  def this {}
      |  def f(k: Int?, t: T): String = "Base"
      |}
      |""".stripMargin

  describe("an own Int parameter over a generic base's Int? parameter") {
    it("is rejected when marked override") {
      val r = shell.run(base +
        """class Up extends Base[String] {
          |public:
          |  def this {}
          |  override def f(k: Int, t: String): String = "Up"
          |}
          |def main(args: String[]): Int { return 0 }""".stripMargin, "None", Array())
      assert(Shell.Failure(-1) == r)
    }
    it("runs the base method for a null through the base when not marked override") {
      val r = shell.run(base +
        """class Up extends Base[String] {
          |public:
          |  def this {}
          |  def f(k: Int, t: String): String = "Up"
          |}
          |def main(args: String[]): Int {
          |  val b: Base[String] = new Up()
          |  return b.f(null, "x").length()
          |}""".stripMargin, "None", Array())
      assert(Shell.Success(4) == r)
    }
  }
}
