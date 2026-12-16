package onion.compiler.tools

import onion.tools.Shell

// #3278: a named argument to a `[T: Trait]` method failed to infer `T` (E0000 "type Int is
// expected, but type T is used"), because the defaulted dictionary slot was read as evidence.
class TypeClassNamedArgumentInferenceSpec extends AbstractShellSpec {
  private def run(body: String) = shell.run(body, "None", Array())

  private val prelude =
    """trait Num[T] {
      |  def zero(): T
      |  def plus(a: T, b: T): T
      |}
      |instance Num[Int] {
      |  def zero(): Int = 0
      |  def plus(a: Int, b: Int): Int = a + b
      |}
      |""".stripMargin

  describe("Named arguments to a type-class constrained method") {
    it("infers T for an instance method") {
      assert(Shell.Success(3) == run(prelude +
        """class Agg {
          |public:
          |  def this { }
          |  def total[T: Num](xs: List[T]): T {
          |    var acc: T = Num[T]::zero()
          |    foreach x: T in xs { acc = Num[T]::plus(acc, x) }
          |    return acc
          |  }
          |}
          |def main(args: String[]): Int { val a = new Agg(); return a.total(xs = [1, 2]) }
          |""".stripMargin))
    }

    it("infers T for a static method") {
      assert(Shell.Success(3) == run(prelude +
        """class Agg {
          |public:
          |  static def total[T: Num](xs: List[T]): T {
          |    var acc: T = Num[T]::zero()
          |    foreach x: T in xs { acc = Num[T]::plus(acc, x) }
          |    return acc
          |  }
          |}
          |def main(args: String[]): Int { return Agg::total(xs = [1, 2]) }
          |""".stripMargin))
    }

    it("forwards the caller's dictionary when it passes its own T by name") {
      assert(Shell.Success(3) == run(prelude +
        """class Agg {
          |public:
          |  def this { }
          |  def total[T: Num](xs: List[T]): T {
          |    var acc: T = Num[T]::zero()
          |    foreach x: T in xs { acc = Num[T]::plus(acc, x) }
          |    return acc
          |  }
          |  def total2[T: Num](xs: List[T]): T = total(xs = xs)
          |}
          |def main(args: String[]): Int { val a = new Agg(); return a.total2([1, 2]) }
          |""".stripMargin))
    }
  }
}
