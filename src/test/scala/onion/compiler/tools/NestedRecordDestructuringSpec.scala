package onion.compiler.tools

import onion.tools.Shell

// #3632: a destructuring pattern names a nested record the way `new` and a type pattern do.
class NestedRecordDestructuringSpec extends AbstractShellSpec {
  private def run(source: String, file: String): Shell.Result = shell.run(source.stripMargin, file, Array())

  describe("a destructuring pattern over a nested record") {
    it("binds the components inside the host and with a dotted name outside it") {
      val result = run(
        """
          |class Parser {
          |public:
          |  record Tok(kind: String, n: Int)
          |  def value(o: Object): Int = select o {
          |    case Tok(k, n): n + k.length()
          |    else: -1
          |  }
          |}
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val t = new Parser.Tok("num", 40)
          |    val outside = select (t as Object) {
          |      case Parser.Tok(k, n): n
          |      else: -1
          |    }
          |    return new Parser().value(t) + outside
          |  }
          |}
        """, "NestedRecordDestructuring.on")
      assert(Shell.Success(83) == result)
    }

    it("works for a nested sealed interface's records and a nested case enum") {
      val result = run(
        """
          |class Geo {
          |public:
          |  sealed interface Shape {
          |    record Sq(side: Int) conforms Shape
          |    record Rect(w: Int, h: Int) conforms Shape
          |    def area(): Int = select this {
          |      case Sq(a): a * a
          |      case Rect(w, h): w * h
          |    }
          |  }
          |  enum Mark { case Pin(x: Int); case Dot }
          |  static def area(s: Shape): Int = select s {
          |    case Geo.Shape.Sq(a): a * a
          |    case Geo.Shape.Rect(w, h): w * h
          |  }
          |  static def x(m: Mark): Int = select m {
          |    case Pin(x): x
          |    case d is Dot: 0
          |  }
          |}
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    return new Geo.Shape.Sq(1).area() + Geo::area(new Geo.Shape.Sq(3)) + Geo::area(new Geo.Shape.Rect(2, 5)) + Geo::x(new Geo.Pin(7))
          |  }
          |}
        """, "NestedRecordDestructuringSealed.on")
      assert(Shell.Success(27) == result)
    }

    it("prefers a nested record over a top-level record of the same name") {
      val result = run(
        """
          |record P(a: String, b: String)
          |class H {
          |public:
          |  record P(a: Int, b: Int, c: Int)
          |  static def f(o: Object): Int = select o { case P(a, b, c): a + b + c; else: -1 }
          |  static def g(): Object = new P(1, 2, 3)
          |}
          |class Test2 {
          |public:
          |  static def main(args: String[]): Int = H::f(H::g())
          |}
        """, "NestedRecordShadowing.on")
      assert(Shell.Success(6) == result)
    }
  }
}
