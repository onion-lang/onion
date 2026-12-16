package onion.compiler.tools

import onion.tools.Shell

/** An inherited `n(x: JInteger)` implements a generic interface's `n(x: T)` at `G[JInteger]` (#3216). */
class InheritedExactGenericSlotSpec extends AbstractShellSpec {
  describe("a generic interface slot with no own method") {
    it("is run by the inherited exact method") {
      val r = shell.run(
        """interface G[T] { def n(x: T): JInteger }
          |class Base { public: def this {} def n(x: JInteger): JInteger = 2 }
          |class D extends Base conforms G[JInteger] { public: def this {} }
          |def main(args: String[]): Int {
          |  val g: G[JInteger] = new D
          |  return g.n(4)
          |}""".stripMargin, "None", Array())
      assert(Shell.Success(2) == r)
    }
  }
}
