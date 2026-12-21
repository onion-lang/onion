package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource, WarningLevel}
import org.scalatest.funspec.AnyFunSpec

import java.io.StringReader

/** #3260: a `null` element in a list/map literal bound for a non-nullable slot gets W0012. */
class NullLiteralElementWarningSpec extends AnyFunSpec {

  private def w12(source: String): Seq[String] = {
    val config = CompilerConfig(Seq("."), null, "UTF-8", "", 10).withWarningLevel(WarningLevel.On)
    val result = new OnionCompiler(config)
      .compileDetailed(Seq(new StreamInputSource(() => new StringReader(source), "W.on")))
    assert(!result.hasErrors, result.diagnostics.toString)
    result.diagnostics.warnings.filter(_.category.code == "W0012").map(_.message)
  }

  describe("null element in a collection literal") {
    it("warns for a List[String] argument") {
      val ws = w12(
        """def t(xs: List[String]): Int = xs.size
          |IO::println(t(["x", null]))
          |""".stripMargin)
      assert(ws.size == 1, ws.toString)
    }
    it("warns for a Map[String, String] argument") {
      val ws = w12(
        """def t(m: Map[String, String]): Int = m.size
          |IO::println(t(["a": "x", "b": null]))
          |""".stripMargin)
      assert(ws.size == 1, ws.toString)
    }
    it("warns for a typed val") {
      val ws = w12(
        """val xs: List[String] = ["x", null]
          |IO::println(xs.size)
          |""".stripMargin)
      assert(ws.size == 1, ws.toString)
    }
    it("does not warn for a nullable slot or an inferred literal") {
      val ws = w12(
        """val a: List[String?] = ["x", null]
          |val m: Map[String, String?] = ["a": null]
          |val b = ["x", null]
          |IO::println(a.size + m.size + b.size)
          |""".stripMargin)
      assert(ws.isEmpty, ws.toString)
    }
  }
}
