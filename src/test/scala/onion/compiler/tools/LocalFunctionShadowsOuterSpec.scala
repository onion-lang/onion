package onion.compiler.tools

import onion.tools.Shell

/** A local `def` is the nearest declaration of its name, so a call picks it (#3684). */
class LocalFunctionShadowsOuterSpec extends AbstractShellSpec {
  // Top-level functions, entered through a class whose `main` returns `run()`.
  private def script(src: String): Shell.Result =
    shell.run(src.replace("run()\n", "") +
      "class Entry {\npublic:\n  static def main(args: String[]): String = run()\n}\n", "None", Array())

  describe("a local function and an outer function of the same name") {
    it("calls the local function, not the top-level one") {
      val r = script(
        """def label(): String = "top-level"
          |def run(): String {
          |  def label(): String = "local"
          |  return label()
          |}
          |run()
          |""".stripMargin)
      assert(Shell.Success("local") == r)
    }

    it("calls the local function, not the enclosing class's method") {
      val r = shell.run(
        """class Box {
          |public:
          |  def label(): String = "method"
          |  def run(): String {
          |    def label(): String = "local"
          |    return label()
          |  }
          |  static def main(args: String[]): String = new Box().run()
          |}
          |""".stripMargin, "None", Array())
      assert(Shell.Success("local") == r)
    }

    it("calls the local function when both take the same parameters") {
      val r = script(
        """def label(x: Int): String = "top " + x
          |def run(): String {
          |  def label(x: Int): String = "local " + x
          |  return label(1)
          |}
          |run()
          |""".stripMargin)
      assert(Shell.Success("local 1") == r)
    }

    it("calls the local function from a lambda inside the block") {
      val r = script(
        """def label(): String = "top-level"
          |def run(): String {
          |  def label(): String = "local"
          |  val f: () -> String = () -> label()
          |  return f()
          |}
          |run()
          |""".stripMargin)
      assert(Shell.Success("local") == r)
    }

    it("still calls the outer function when the local one does not accept the arguments") {
      val r = script(
        """def label(s: String): String = "top " + s
          |def run(): String {
          |  def label(x: Int): String = "local " + x
          |  return label("a") + "/" + label(2)
          |}
          |run()
          |""".stripMargin)
      assert(Shell.Success("top a/local 2") == r)
    }

    it("calls the local function when a lambda argument has untyped parameters") {
      val r = script(
        """def ap(f: (Int) -> Int): Int = 100
          |def run(): String {
          |  def ap(f: (Int) -> Int): Int = f(3)
          |  val h: (Int) -> Int = (x) -> x * 2
          |  return ap(h) + "/" + ap((x) -> x * 2) + "/" + ap { x -> x * 3 }
          |}
          |run()
          |""".stripMargin)
      assert(Shell.Success("6/6/9") == r)
    }
  }
}
