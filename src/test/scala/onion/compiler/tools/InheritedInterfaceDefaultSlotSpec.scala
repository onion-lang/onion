package onion.compiler.tools

import onion.tools.Shell

/** An inherited interface default implements a generic slot beside an own boxing overload (#3454). */
class InheritedInterfaceDefaultSlotSpec extends AbstractShellSpec {
  describe("class D conforms G[JInteger], H with an own n(Int)") {
    it("runs H's default n(JInteger) through G, as Java does") {
      val r = shell.run(
        """interface G[T] { def n(x: T): JInteger }
          |interface H { def n(x: JInteger): JInteger { return 2 } }
          |class D conforms G[JInteger], H {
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
