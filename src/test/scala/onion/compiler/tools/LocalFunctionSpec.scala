package onion.compiler.tools

import java.io.StringReader

import onion.compiler.parser.{JJOnionParser, OnionParser}
import onion.tools.Shell

/**
 * A `def` in a block declares a local function: a `val` holding a closure, whose own
 * name is in scope in its body, so it may call itself.
 */
class LocalFunctionSpec extends AbstractShellSpec {
  private val program =
    """def outer[T](xs: List[T], f: (T) -> Int): Int {
      |  def weigh(x: T): Int = f(x) * 2
      |  var sum = 0
      |  foreach x in xs { sum = sum + weigh(x) }
      |  return sum
      |}
      |def size(): Int = 1000
      |
      |class Test1 {
      |public:
      |  static def main(args: String[]): Int {
      |    var total: Int = 0
      |    def fact(k: Int): Int {
      |      if k <= 1 { return 1 }
      |      return k * fact(k - 1)
      |    }
      |    def bump(d: Int) { total += d }
      |    def twice(x: Int): Int = x * 2
      |    def seven(): Int = 7
      |    bump(fact(5))
      |    bump(twice(3))
      |    bump(seven())
      |    val fibs = [1, 2, 3].map { x ->
      |      def fib(i: Int): Int = if i < 2 { i } else { fib(i - 1) + fib(i - 2) }
      |      fib(x + 5)
      |    }
      |    foreach f in fibs { bump(f) }
      |    val adders = new java.util.ArrayList[(Int) -> Int]()
      |    foreach i in 1..3 {
      |      def addI(x: Int): Int = x + i
      |      adders.add(addI)
      |    }
      |    foreach a in adders { bump(a(10)) }
      |    if total > 0 {
      |      def size(): Int = 5
      |      bump(size())
      |    }
      |    val asValue: (Int) -> Int = twice
      |    bump(asValue(1))
      |    bump(outer([1, 2], (n: Int) -> n))
      |    return total + size()
      |  }
      |}
      |""".stripMargin

  describe("a def in a block") {
    it("declares a function that sees the enclosing locals and may call itself") {
      // 120 + 6 + 7 + (8 + 13 + 21) + (11 + 12 + 13) + 5 + 2 + 6 + 1000
      assert(Shell.Success(1224) == shell.run(program, "LocalFunctions.on", Array()))
    }

    it("is accepted by the handwritten parser, with the JavaCC parser's AST") {
      val fast =
        try OnionParser.parse(program)
        catch { case f: OnionParser.Fail => fail(s"the handwritten parser rejected the program: $f") }
      assert(fast == new JJOnionParser(new StringReader(program)).unit())
    }

    it("lets a function value assigned to a local call itself by name") {
      val result = shell.run(
        """class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    var fact: (Int) -> Int
          |    fact = (k: Int) -> {
          |      if k <= 1 { return 1 }
          |      return k * fact(k - 1)
          |    }
          |    return fact(5)
          |  }
          |}
          |""".stripMargin, "RecursiveLambda.on", Array())
      assert(Shell.Success(120) == result)
    }

    it("checks the body against the declared result type") {
      val result = shell.run(
        """class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    def g(x: Int): Int = "s"
          |    return g(1)
          |  }
          |}
          |""".stripMargin, "LocalFunctionType.on", Array())
      assert(Shell.Failure(-1) == result)
    }

    it("reports a second function of the same name in the block as a duplicate local") {
      val result = shell.run(
        """class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    def h(x: Int): Int = x
          |    def h(y: Int): Int = y
          |    return h(1)
          |  }
          |}
          |""".stripMargin, "LocalFunctionDuplicate.on", Array())
      assert(Shell.Failure(-1) == result)
    }

    it("takes no default value for a parameter") {
      val result = shell.run(
        """class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    def g(x: Int = 3): Int = x
          |    return g()
          |  }
          |}
          |""".stripMargin, "LocalFunctionDefault.on", Array())
      assert(Shell.Failure(-1) == result)
    }

    it("leaves a top-level def a function of the script") {
      val result = shell.run(
        """def twice(x: Int): Int = x * 2
          |def main(args: String[]): Int = twice(4)
          |""".stripMargin, "TopLevelDef.on", Array())
      assert(Shell.Success(8) == result)
    }
  }
}
