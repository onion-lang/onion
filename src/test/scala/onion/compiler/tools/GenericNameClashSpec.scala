package onion.compiler.tools

import onion.tools.Shell

/** `n(Object)` beside `n(String)` in a `G[String]` is javac's name clash, not a silent wrong dispatch (#2681). */
class GenericNameClashSpec extends AbstractShellSpec {
  describe("a method with the erasure of an inherited generic method") {
    it("is rejected when a sibling is the real override") {
      val r = shell.run(
        """interface G[T] { def n(x: T): Int }
          |class C conforms G[String] {
          |public:
          |  def this {}
          |  def n(x: Object): Int = 1
          |  def n(x: String): Int = 2
          |}
          |def main(args: String[]): Int { val g: G[String] = new C; return g.n("a") }""".stripMargin, "None", Array())
      assert(Shell.Failure(-1) == r)
    }
    it("is fine on its own: it is then the override") {
      val r = shell.run(
        """interface G[T] { def n(x: T): Int }
          |class C conforms G[Object] {
          |public:
          |  def this {}
          |  def n(x: Object): Int = 1
          |  def n(x: String): Int = 2
          |}
          |def main(args: String[]): Int { val g: G[Object] = new C; return g.n("a") }""".stripMargin, "None", Array())
      assert(Shell.Success(1) == r)
    }
  }
}
