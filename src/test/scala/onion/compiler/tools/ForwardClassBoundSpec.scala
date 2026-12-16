package onion.compiler.tools

import onion.tools.Shell

/** A class that meets a bound is accepted when it is declared further down the file (#3087). */
class ForwardClassBoundSpec extends AbstractShellSpec {
  private val num =
    """class MyNum2 extends Number {
      |public:
      |  def this { }
      |  def intValue: Int = 0
      |  def longValue: Long = 0L
      |  def floatValue: Float = 0.0f
      |  def doubleValue: Double = 0.0
      |}
      |class Box[T extends Number] { }
      |""".stripMargin

  describe("a bound met by a class declared later") {
    it("is accepted in a method bound") {
      val r = shell.run("class Y { public: def f[U extends Box[MyNum2]](u: U): void { } }\n" + num +
        "def main(args: String[]): Int { return 1 }", "None", Array())
      assert(Shell.Success(1) == r)
    }
    it("is accepted in a field type") {
      val r = shell.run("class Y { public: var b: Box[MyNum2] }\n" + num +
        "def main(args: String[]): Int { return 2 }", "None", Array())
      assert(Shell.Success(2) == r)
    }
    it("is accepted in a superclass argument") {
      val r = shell.run("class Y extends Box[MyNum2] { }\n" + num +
        "def main(args: String[]): Int { return 3 }", "None", Array())
      assert(Shell.Success(3) == r)
    }
    it("still rejects a class that does not meet the bound") {
      val r = shell.run("class Y { public: var b: Box[String] }\n" + num +
        "def main(args: String[]): Int { return 4 }", "None", Array())
      assert(Shell.Failure(-1) == r)
    }
  }
}
