package onion.compiler.tools

import onion.tools.Shell

/** `(k, v: Int?) -> ...` takes the null Java passes to `Map.compute`; an un-annotated parameter is unchanged (#3304). */
class LambdaNullableParamSpec extends AbstractShellSpec {
  describe("a lambda parameter annotated Int?") {
    it("counts with Map.compute, null for an absent key and the old value after") {
      val r = shell.run(
        """import { java.util.HashMap }
          |def main(args: String[]): String {
          |  val m: HashMap[String, Int] = new HashMap[String, Int]()
          |  m.compute("b", (k, v: Int?) -> if v == null { 1 } else { v + 1 })
          |  m.compute("b", (k, v: Int?) -> if v == null { 1 } else { v + 1 })
          |  return "" + m
          |}""".stripMargin, "None", Array())
      assert(Shell.Success("{b=2}") == r)
    }
    it("leaves an un-annotated parameter unboxed") {
      val r = shell.run(
        """import { java.util.ArrayList }
          |def main(args: String[]): Int {
          |  val xs = new ArrayList[Int]()
          |  xs.add(1); xs.add(5); xs.add(9)
          |  xs.removeIf(x -> x > 3)
          |  return xs.size
          |}""".stripMargin, "None", Array())
      assert(Shell.Success(1) == r)
    }
    it("is still an error against a primitive slot") {
      val r = shell.run(
        """import { java.util.function.IntPredicate }
          |def main(args: String[]): Int {
          |  val p: IntPredicate = (x: Int?) -> true
          |  return 0
          |}""".stripMargin, "None", Array())
      assert(Shell.Failure(-1) == r)
    }
  }
}
