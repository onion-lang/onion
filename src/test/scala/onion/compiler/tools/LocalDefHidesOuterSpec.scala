package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource}
import onion.tools.Shell

import java.io.StringReader

/** A block `def f` hides every outer `f` in an unqualified call, whatever the arguments (#3684). */
class LocalDefHidesOuterSpec extends AbstractShellSpec {
  /** Top-level `defs`, then a class whose main returns `run()`. */
  private def script(src: String): Shell.Result = {
    val defs = src.stripMargin.linesIterator.filterNot(_.trim == "run()").mkString("\n")
    if (defs.contains("class ")) shell.run(defs, "None", Array())
    else shell.run(defs + "\nclass T {\npublic:\n  static def main(args: String[]): String = \"\" + run()\n}\n", "None", Array())
  }

  private def errorCodes(src: String): Seq[String] = {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src.stripMargin), "test.on"))) match {
      case CompileFailed(errors) => errors.flatMap(_.errorCode)
      case _ => Seq.empty
    }
  }

  describe("a local def and an outer function of the same name") {
    it("calls the local def over a top-level function") {
      assert(script(
        """def label(): String = "top-level"
          |def run(): String {
          |  def label(): String = "local"
          |  return label()
          |}
          |run()
          |""") == Shell.Success("local"))
    }

    it("calls the local def over a method of the class") {
      assert(script(
        """class Box {
          |public:
          |  def label(): String = "method"
          |  def run(): String {
          |    def label(): String = "local"
          |    return label()
          |  }
          |  static def main(args: String[]): String = new Box().run()
          |}
          |""") == Shell.Success("local"))
    }

    it("calls the local def when both take the same parameters") {
      assert(script(
        """def label(x: Int): String = "top " + x
          |def run(): String {
          |  def label(x: Int): String = "local " + x
          |  return label(1)
          |}
          |run()
          |""") == Shell.Success("local 1"))
    }

    it("passes an untyped lambda and a trailing lambda to the local def") {
      assert(script(
        """def ap(f: (String) -> String): String = "top"
          |def run(): String {
          |  def ap(f: (Int) -> Int): Int = f(21)
          |  return "" + ap((x) -> x * 2) + "," + ap { x -> x + 1 }
          |}
          |run()
          |""") == Shell.Success("42,22"))
    }

    it("reports arguments the local def cannot take, instead of calling the outer one") {
      assert(errorCodes(
        """def label(s: String): String = "top " + s
          |def run(): String {
          |  def label(x: Int): String = "local " + x
          |  return label("a")
          |}
          |run()
          |""").nonEmpty)
    }

    it("does not let named arguments skip the local def") {
      assert(errorCodes(
        """def h(a: Int): Int = a
          |def run(): Int {
          |  def h(a: Int): Int = a + 1
          |  return h(a = 3)
          |}
          |run()
          |""").nonEmpty)
    }

    it("calls the outer function again outside the block") {
      assert(script(
        """def label(): String = "top-level"
          |def run(): String {
          |  if true {
          |    def label(): String = "local"
          |    label()
          |  }
          |  return label()
          |}
          |run()
          |""") == Shell.Success("top-level"))
    }
  }
}
