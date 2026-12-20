package onion.compiler.tools

import java.io.StringReader

import onion.compiler.parser.{JJOnionParser, OnionParser}
import onion.tools.Shell

/**
 * A parameter list may break across lines: after `(`, after a `,` and before `)`.
 * A member's header is read with newlines significant, so `def f(` followed by a line
 * break used to be a syntax error inside a class body.
 */
class MultiLineParameterListSpec extends AbstractShellSpec {
  private val program =
    """record Point(
      |  x: Int,
      |  y: Int
      |)
      |enum Shape {
      |  case Rect(
      |    w: Int,
      |    h: Int
      |  )
      |  case Dot
      |}
      |interface Scaled {
      |  def scaled(
      |    by: Int
      |  ): Int
      |}
      |class Calc(
      |  val base: Int,
      |  scale: Int = 2
      |) conforms Scaled {
      |public:
      |  def this(
      |    a: Int,
      |    b: Int,
      |    c: Int
      |  ) : this(a + b + c, 1) { }
      |
      |  def add(
      |    a: Int,
      |    b: Int = 10
      |  ): Int = base + a + b
      |
      |  def scaled(by: Int): Int = base * by
      |
      |  static def sum(a: Int,
      |                 b: Int,
      |                 c: Int): Int {
      |    return a + b + c
      |  }
      |
      |  static def none(
      |  ): Int = 0
      |
      |  record Pair(
      |    first: Int,
      |    second: Int
      |  )
      |}
      |extension String {
      |  def twice(
      |    sep: String
      |  ): String = this + sep + this
      |}
      |def top(
      |  p: Point,
      |  n: Int
      |): Int = p.x() * n + p.y()
      |
      |class Test1 {
      |public:
      |  static def main(args: String[]): Int {
      |    val calc = new Calc(1, 2, 3)
      |    val pair = new Calc.Pair(1, 2)
      |    return new Calc(1).add(2) + Calc::sum(1, 2, 3) + top(new Point(3, 4), 5) + calc.base +
      |      calc.scaled(2) + "a".twice("-").length() + pair.second() + Calc::none()
      |  }
      |}
      |""".stripMargin

  describe("a parameter list that breaks across lines") {
    it("declares the same members as the one-line form") {
      // 13 + 6 + 19 + 6 + 12 + 3 + 2 + 0
      assert(Shell.Success(61) == shell.run(program, "MultiLineParameters.on", Array()))
    }

    it("is accepted by the handwritten parser, with the JavaCC parser's AST") {
      val fast =
        try OnionParser.parse(program)
        catch { case f: OnionParser.Fail => fail(s"the handwritten parser rejected the program: $f") }
      assert(fast == new JJOnionParser(new StringReader(program)).unit())
    }

    it("still reports a parameter list that never closes") {
      val result = shell.run(
        """class Test1 {
          |public:
          |  static def f(
          |    a: Int,
          |  static def main(args: String[]): Int = 0
          |}
          |""".stripMargin, "UnclosedParameters.on", Array())
      assert(Shell.Failure(-1) == result)
    }
  }
}
