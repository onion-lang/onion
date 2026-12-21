package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import java.io.StringReader
import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource}
import onion.tools.Shell

/** `sum` is exact for the element type, through `Numeric` (RFC #2760). */
class NumericSumSpec extends AbstractShellSpec {
  private def eval(body: String): Shell.Result =
    shell.run(
      s"""
         |import { java.math.BigDecimal }
         |class Test {
         |public:
         |  static def main(args: String[]): String {
         |    $body
         |  }
         |}
         |""".stripMargin,
      "None",
      Array()
    )

  describe("sum") {
    it("returns an Int for a List[Int], by method and by Stats::sum") {
      assert(eval("""val xs: List[Int] = [1, 2, 4]
                    |return "" + xs.sum() + "|" + Stats::sum(xs) / 2""".stripMargin) == Shell.Success("7|3"))
    }
    it("sums a range and an Iterable[Int] (#3492)") {
      assert(eval("""val it: Iterable[Int] = [1, 2, 3]
                    |return "" + (1..10).sum() + "|" + it.sum() + "|" + Stats::sum(1..<4)""".stripMargin) == Shell.Success("55|6|6"))
    }
    it("throws on Int overflow") {
      assert(eval("""val big: List[Int] = [2147483647, 1]
                    |try { return "" + big.sum() } catch e: ArithmeticException { return "overflow" }""".stripMargin) == Shell.Success("overflow"))
    }
    it("is exact for BigDecimal") {
      assert(eval("""val bs: List[BigDecimal] = [new BigDecimal("0.1"), new BigDecimal("0.2")]
                    |return "" + bs.sum()""".stripMargin) == Shell.Success("0.3"))
    }
    it("keeps Double a Double and sums an empty list to zero") {
      assert(eval("""val ds: List[Double] = [0.5, 0.25]
                    |val e: List[Int] = []
                    |return "" + ds.sum() + "|" + e.sum()""".stripMargin) == Shell.Success("0.75|0"))
    }
    it("skips a null element and gives an Int for List[Int?]") {
      assert(eval("""val ns: List[Int?] = [1, null, 3]
                    |val z: Int = ns.sum() + 1
                    |return "" + z""".stripMargin) == Shell.Success("5"))
    }
    it("reports E0119 for an element type with no Numeric instance") {
      val r = eval("""val sh: List[Short] = [1 as Short]
                     |return "" + sh.sum()""".stripMargin)
      assert(r == Shell.Failure(-1))
    }
  }

  describe("a failed call") {
    it("lists sum(Iterable[T]) without the hidden Numeric parameter") {
      val config = new CompilerConfig(Seq("."), null, "UTF-8", "", 10)
      val result = new OnionCompiler(config).compileDetailed(
        Seq(new StreamInputSource(() => new StringReader("val a = Stats::sum(5)\nprintln(a)\n"), "N.on")))
      val text = result.diagnostics.errors.map(_.fullMessage).mkString("\n")
      assert(text.contains("sum(Iterable[T])"), text)
      assert(!text.contains("Numeric[T]"), text)
    }
  }
}
