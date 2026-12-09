package onion.compiler.tools

import onion.tools.Shell

/** An exact override inherited from a generic superclass implements a generic slot (#3216). */
class InheritedGenericSuperExactSpec extends AbstractShellSpec {
  describe("class D extends Base[JInteger] conforms G[JInteger] with an own n(Int)") {
    it("runs the inherited n(x: U) through the interface, as Java does") {
      val r = shell.run(
        """interface G[T] { def n(x: T): JInteger }
          |class Base[U] {
          |public:
          |  def this {}
          |  def n(x: U): JInteger = 2
          |}
          |class D extends Base[JInteger] conforms G[JInteger] {
          |public:
          |  def this {}
          |  def n(x: Int): JInteger = 1
          |}
          |def main(args: String[]): Int {
          |  val g: G[JInteger] = new D
          |  return g.n(4) as Int
          |}""".stripMargin, "None", Array())
      assert(Shell.Success(2) == r)
    }
  }
}
