package onion.compiler.tools

import onion.tools.Shell

/** `m[1]` on a `Map[Long, V]` widens the index to the key type (#2825). */
class MapLongKeyIndexSpec extends AbstractShellSpec {
  describe("map index widening") {
    it("finds a Long key with an Int index") {
      val r = shell.run(
        """def main(args: String[]): Int {
          |  val m: Map[Long, Int] = [1L: 7]
          |  return m[1]
          |}""".stripMargin, "None", Array())
      assert(Shell.Success(7) == r)
    }
    it("finds a Long? key written as an Int literal") {
      val r = shell.run(
        """def main(args: String[]): Int {
          |  val m: Map[Long?, Int] = [1: 5]
          |  return m[1]
          |}""".stripMargin, "None", Array())
      assert(Shell.Success(5) == r)
    }
    it("leaves an Int-keyed map alone") {
      val r = shell.run(
        """def main(args: String[]): Int {
          |  val m: Map[Int, Int] = [1: 3]
          |  return m[1]
          |}""".stripMargin, "None", Array())
      assert(Shell.Success(3) == r)
    }
  }
}
