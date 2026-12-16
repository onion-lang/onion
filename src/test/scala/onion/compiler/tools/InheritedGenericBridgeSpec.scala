package onion.compiler.tools

import onion.tools.Shell

/** An inherited generic `n(x: T)` from `B[JInteger]` implements an interface's
 *  `n(x: JInteger)` (#3182). */
class InheritedGenericBridgeSpec extends AbstractShellSpec {
  describe("an interface slot filled by an inherited generic method") {
    it("runs the inherited method instead of throwing AbstractMethodError") {
      val r = shell.run(
        """class B[T] { public: def this {} def n(x: T): String = "gen " + x }
          |interface I { def n(x: JInteger): String }
          |class C extends B[JInteger] conforms I {
          |public:
          |  def this {}
          |}
          |def main(args: String[]): Int {
          |  val i: I = new C
          |  return i.n(4).length()
          |}""".stripMargin, "None", Array())
      assert(Shell.Success(5) == r)
    }
  }
}
