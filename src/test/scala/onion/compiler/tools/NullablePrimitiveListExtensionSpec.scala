package onion.compiler.tools

import onion.tools.Shell

/** A generic extension (the prelude's `filter`/`map`, or a user's `extension[T] List[T]`)
 *  applies to a `List[Int?]` with `T = Int?`, as it does to a `List[String?]` (#3552). */
class NullablePrimitiveListExtensionSpec extends AbstractShellSpec {
  private def run(body: String, ret: String = "String"): Shell.Result =
    shell.run(
      s"""
         |extension[T] List[T] {
         |  def two(v: T): Int = 2
         |  def keep(p: T -> Boolean): Int = this.filter(p).size
         |}
         |class Test {
         |public:
         |  static def main(args: String[]): $ret {
         |$body
         |  }
         |}
         |""".stripMargin, "None", Array())

  describe("generic extensions on a List of a nullable primitive") {
    it("prelude filter and map on List[Int?]") {
      assert(Shell.Success("[30, 10]") == run(
        "    val xs: List[Int?] = [3, null, 1]\n    return xs.filter { x -> x != null }.map { x -> x!! * 10 }.toString()"))
    }
    it("count with a null check on List[Int?]") {
      assert(Shell.Success(1) == run(
        "    val xs: List[Int?] = [3, null, 1]\n    return xs.count { x -> x == null }", "Int"))
    }
    it("map with elvis on List[Long?]") {
      assert(Shell.Success("[5, 0]") == run(
        "    val ls: List[Long?] = [5L, null]\n    return ls.map { v -> v ?: 0L }.toString()"))
    }
    it("a user extension taking T and T -> Boolean on List[Int?]") {
      assert(Shell.Success(3) == run(
        "    val xs: List[Int?] = [1, null]\n    return xs.two(5) + xs.keep { x -> x != null }", "Int"))
    }
    it("a bounded T still rejects List[Int?]") {
      val r = shell.run(
        """
          |extension[T extends Comparable[T]] List[T] { def top(): Int = 1 }
          |val xs: List[Int?] = [1, null]
          |xs.top()
          |""".stripMargin, "None", Array())
      assert(r == Shell.Failure(-1))
    }
  }
}
