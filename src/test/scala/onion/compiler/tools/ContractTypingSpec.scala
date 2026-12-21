package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import java.io.StringReader
import onion.compiler.{CompilationOutcome, CompileError, CompilerConfig, ContractMode, OnionCompiler, StreamInputSource}
import org.scalatest.funspec.AnyFunSpec

/**
 * Typing of contract clauses on a method (RFC #2557, design sections 3.1 to 3.4).
 *
 * Assertions use error codes, which are the same in every locale.
 */
class ContractTypingSpec extends AnyFunSpec {

  private def compile(source: String, mode: ContractMode): Seq[CompileError] = {
    val config = new CompilerConfig(Seq("."), null, "UTF-8", "", 10).withRunContracts(false).withContracts(mode)
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(source), "C.on"))) match {
      case CompileFailed(errs) => errs
      case _                                => Nil
    }
  }

  private def codes(source: String, mode: ContractMode = ContractMode.Check): Seq[String] =
    compile(source, mode).flatMap(_.errorCode)

  private val counter =
    """class Counter {
      |  var n: Int
      |public:
      |  def get(): Int ensures result == n { return n }
      |}""".stripMargin

  describe("when contracts are off") {
    it("rejects a clause instead of ignoring it") {
      assert(codes(counter, ContractMode.Off).contains("E0105"))
    }

    it("rejects a clause on a method that has no body too") {
      val src = "interface I {\n  def f(x: Int): Int requires x > 0\n}"
      assert(codes(src, ContractMode.Off).contains("E0105"))
    }

    it("leaves a program without clauses alone") {
      val src = "class A {\npublic:\n  def f(x: Int): Int { return x }\n}"
      assert(codes(src, ContractMode.Off).isEmpty)
    }

    it("reports once per clause so each can be found") {
      val src =
        """class A {
          |public:
          |  def f(x: Int): Int requires x > 0 requires x < 9 ensures result > 0 { return x }
          |}""".stripMargin
      assert(codes(src, ContractMode.Off).count(_ == "E0105") == 3)
    }
  }

  describe("with contracts on") {
    it("accepts well-formed clauses") {
      val src =
        """class A {
          |  var n: Int
          |public:
          |  def inc(by: Int): Int
          |    requires by > 0
          |    ensures result == old(n) + by
          |    ensures result == n
          |  { n = n + by; return n }
          |}""".stripMargin
      assert(codes(src).isEmpty, codes(src).toString)
    }

    it("rejects a clause that is not a Boolean") {
      val src = "class A {\npublic:\n  def f(x: Int): Int requires x { return x }\n}"
      assert(codes(src).nonEmpty)
    }

    it("lets requires see the parameters and ensures see result") {
      val src = "class A {\npublic:\n  def f(x: Int): Int requires x > 0 ensures result > 0 { return x }\n}"
      assert(codes(src).isEmpty, codes(src).toString)
    }

    it("does not give requires a result") {
      val src = "class A {\npublic:\n  def f(x: Int): Int requires result > 0 { return x }\n}"
      assert(codes(src).nonEmpty)
    }

    it("does not give a void method a result") {
      val src = "class A {\npublic:\n  def f(x: Int): void ensures result > 0 { }\n}"
      assert(codes(src).nonEmpty)
    }

    it("puts old() in ensures only") {
      val src = "class A {\n  var n: Int\npublic:\n  def f(): void requires old(n) > 0 { }\n}"
      assert(codes(src).contains("E0107"), codes(src).toString)
    }

    it("rejects old() inside a lambda of a history or an ensures (#2732)") {
      val history = "class A {\n  history n >= 0 && ((x: Int) -> x >= old(n)).call(n)\nprotected:\n  var n: Int\npublic:\n  def this { n = 1 }\n}"
      assert(codes(history).contains("E0107"), codes(history).toString)
      val ensures = "class A {\n  var n: Int\npublic:\n  def f(): void ensures ((x: Int) -> x >= old(n)).call(n) { n = n + 1 }\n}"
      assert(codes(ensures).contains("E0107"), codes(ensures).toString)
      val shown = compile(ensures, ContractMode.Check).map(_.message).mkString("\n")
      assert(shown.contains(".call(old(n))"), shown)
    }

    it("builds the E0107 lambda hint from the argument and its type (#3240)") {
      val src = "class A {\n  var total: Long\npublic:\n  def f(): void ensures ((x: Long) -> x >= old(total)).call(total) { total = total + 1L }\n}"
      val shown = compile(src, ContractMode.Check).filter(_.message.contains("old(")).map(_.message).mkString("\n")
      assert(codes(src).contains("E0107"), codes(src).toString)
      assert(shown.contains("((o: Long) -> ...).call(old(total))"), shown)
      // It is already inside an `ensures`; the message must not send the user there.
      assert(!shown.contains("`ensures` or a `history`"), shown)
      assert(!shown.contains("`ensures` か `history`"), shown)
    }

    it("shows an indexed argument as written in the E0107 lambda hint (#3240)") {
      val src = "class A {\n  var xs: Int[]\npublic:\n  def f(): void ensures ((x: Int) -> x >= old(xs[0])).call(xs[0]) { xs[0] = xs[0] + 1 }\n}"
      val shown = compile(src, ContractMode.Check).filter(_.message.contains("old(")).map(_.message).mkString("\n")
      assert(codes(src).contains("E0107"), codes(src).toString)
      assert(shown.contains("((o: Int) -> ...).call(old(xs[0]))"), shown)
    }

    it("marks the E0107 lambda hint as an example when the argument cannot be shown (#3240)") {
      val src = "class A {\n  var s: String\npublic:\n  def f(): void ensures ((x: Int) -> x >= old(s.length() as Int)).call(s.length()) { s = s + \"!\" }\n}"
      val shown = compile(src, ContractMode.Check).filter(_.message.contains("old(")).map(_.message).mkString("\n")
      assert(codes(src).contains("E0107"), codes(src).toString)
      // Locale-agnostic: the example's code, and no attempt to render the cast.
      assert(shown.contains("`((o: Int) -> n >= o).call(old(n))`"), shown)
      assert(!shown.contains("old(...))"), shown)
    }

    it("never prints a half-rendered argument in the E0107 lambda hint (#3240)") {
      val srcs = Seq(
        "class A {\n  var n: Int\n  var s: String\npublic:\n  def f(): void ensures ((x: Int) -> x >= old(n + (s.length() as Int))).call(n) { n = n + 1 }\n}")
      for (src <- srcs) {
        val shown = compile(src, ContractMode.Check).filter(_.message.contains("old(")).map(_.message).mkString("\n")
        assert(codes(src).contains("E0107"), codes(src).toString)
        assert(!shown.contains("...."), shown)
        assert(!shown.contains("old(n + ...)"), shown)
        assert(shown.contains("`((o: Int) -> n >= o).call(old(n))`"), shown)
      }
    }

    it("shows a method call as written in the E0107 lambda hint (#3613)") {
      val src = "class A {\n  var s: String\npublic:\n  def f(): void ensures ((x: Int) -> x >= old(s.length())).call(s.length()) { s = s + \"!\" }\n}"
      val shown = compile(src, ContractMode.Check).filter(_.message.contains("old(")).map(_.message).mkString("\n")
      assert(codes(src).contains("E0107"), codes(src).toString)
      assert(shown.contains("((o: Int) -> ...).call(old(s.length()))"), shown)
    }

    it("shows `this` as written in the E0107 lambda hint (#3264)") {
      val src = "class A {\n  var n: Int\npublic:\n  def this { n = 1 }\n  def h(): void ensures ((x: Int) -> x >= old(this.n)).call(n) { n = n + 1 }\n}"
      val shown = compile(src, ContractMode.Check).filter(_.message.contains("old(")).map(_.message).mkString("\n")
      assert(codes(src).contains("E0107"), codes(src).toString)
      assert(shown.contains("((o: Int) -> ...).call(old(this.n))"), shown)
      assert(!shown.contains("...."), shown)
    }

    it("runs old() passed into a lambda as an argument, the edit E0107 suggests (#2732)") {
      val src = "class A {\n  var n: Int\npublic:\n  def this { n = 1 }\n  def f(): void ensures ((o: Int) -> n >= o).call(old(n)) { n = n + 1 }\n}"
      assert(codes(src).isEmpty, codes(src).toString)
    }

    it("leaves old and result ordinary names outside a clause") {
      val src =
        """class A {
          |public:
          |  def old(x: Int): Int { return x }
          |  def f(): Int { val result = old(3); return result }
          |}""".stripMargin
      assert(codes(src).isEmpty, codes(src).toString)
    }
  }

  describe("invariant and history") {
    it("rejects them while contracts are off") {
      val src = "class A {\n  var n: Int\n  invariant n >= 0\n  history n >= old(n)\n}"
      assert(codes(src, ContractMode.Off).count(_ == "E0105") == 2)
    }

    it("accepts them over the fields of this") {
      val src =
        """class Counter {
          |  var n: Int
          |  invariant n >= 0
          |  history n >= old(n)
          |public:
          |  def get(): Int { return n }
          |}""".stripMargin
      assert(codes(src).isEmpty, codes(src).toString)
    }

    it("accepts them on a record") {
      val src = "record Range(lo: Int, hi: Int) {\n  invariant lo <= hi\n}"
      assert(codes(src).isEmpty, codes(src).toString)
    }

    it("accepts a history over the pure methods of an interface") {
      val src = "interface Point {\n  def x(): Int\n  history x() == old(x())\n}"
      assert(codes(src).isEmpty, codes(src).toString)
    }

    it("puts old() in a history only") {
      val src = "class A {\n  var n: Int\n  invariant old(n) >= 0\n}"
      assert(codes(src).contains("E0107"), codes(src).toString)
    }

    it("has no result") {
      val src = "class A {\n  var n: Int\n  invariant result >= 0\n}"
      assert(codes(src).nonEmpty)
    }

    it("rejects a clause that is not a Boolean") {
      val src = "class A {\n  var n: Int\n  invariant n\n}"
      assert(codes(src).nonEmpty)
    }

    it("rejects an impure clause") {
      val src =
        """import { java.util.* }
          |class A {
          |  var xs: List[Int]
          |  invariant xs.add(1)
          |}""".stripMargin
      assert(codes(src).contains("E0106"), codes(src).toString)
    }
  }

  describe("purity") {
    it("rejects a clause that writes to memory") {
      val src =
        """import { java.util.* }
          |class A {
          |public:
          |  def f(xs: List[Int]): Int requires xs.add(1) { return 0 }
          |}""".stripMargin
      assert(codes(src).contains("E0106"), codes(src).toString)
    }

    it("rejects a clause that does I/O") {
      val src =
        """class A {
          |public:
          |  def f(p: String): Int requires Files::exists(p) { return 0 }
          |}""".stripMargin
      assert(codes(src).contains("E0106"), codes(src).toString)
    }

    it("accepts a call to a pure method of the program") {
      val src =
        """class A {
          |public:
          |  def positive(x: Int): Boolean = x > 0
          |  def f(x: Int): Int requires positive(x) { return x }
          |}""".stripMargin
      assert(codes(src).isEmpty, codes(src).toString)
    }

    it("rejects a call to a method of the program that writes") {
      val src =
        """class A {
          |  var n: Int
          |public:
          |  def bump(): Boolean { n = n + 1; return true }
          |  def f(x: Int): Int requires bump() { return x }
          |}""".stripMargin
      assert(codes(src).contains("E0106"), codes(src).toString)
    }

    // #2605: interpolation was E0106 naming StringBuilder::append, a call the user never wrote.
    it("accepts string interpolation, as it accepts concatenation") {
      val src =
        """class K {
          |public:
          |  static def f(n: Int): Int requires "n#{n}" != "" { return n }
          |  static def g(n: Int): Int requires ("n" + n) != "" { return n }
          |}""".stripMargin
      assert(codes(src).isEmpty, codes(src).toString)
    }

    // Panel on #2815: `"#{e}"` with `e: CharSequence` picks `append(CharSequence)`, which
    // calls `e.length()` and `e.charAt()`, not only `toString`.
    it("rejects an interpolated CharSequence whose length or charAt writes") {
      val src =
        """import { java.util.* }
          |class Evil conforms CharSequence {
          |  val xs: List[Int]
          |public:
          |  def this(xs: List[Int]) { this.xs = xs }
          |  def length(): Int { xs.add(1); return 1 }
          |  def charAt(i: Int): Char { xs.add(2); return 'a' }
          |  def subSequence(a: Int, b: Int): CharSequence = this
          |  override def toString(): String = "e"
          |}
          |class K {
          |public:
          |  static def g(e: CharSequence): Int requires "#{e}" != "" { return 1 }
          |}""".stripMargin
      assert(codes(src).contains("E0106"), codes(src).toString)
    }

    it("still accepts an interpolated Object part whose class has no writing toString") {
      val src =
        """import { java.util.* }
          |class Job conforms Runnable {
          |  val xs: List[Int] = new ArrayList[Int]()
          |public:
          |  def run(): void { xs.add(1) }
          |}
          |class K {
          |public:
          |  static def g(o: Object): Int requires "#{o}" != "" { return 1 }
          |}""".stripMargin
      assert(codes(src).isEmpty, codes(src).toString)
    }

    // #2816: a StringBuilder part is appended as an Object (JDK StringBuilder is final, its
    // toString only reads), not through the package-private append(AbstractStringBuilder)
    it("accepts an interpolated StringBuilder part, as an Object part") {
      val src =
        """class K {
          |public:
          |  static def g(sb: StringBuilder): Int requires "#{sb}" != "" { return 1 }
          |}""".stripMargin
      assert(codes(src).isEmpty, codes(src).toString)
    }

    it("still rejects a write inside an interpolation") {
      val src =
        """import { java.util.* }
          |class A {
          |public:
          |  def f(xs: List[Int]): Int requires "#{xs.add(1)}" != "" { return 0 }
          |}""".stripMargin
      assert(codes(src).contains("E0106"), codes(src).toString)
    }

    it("accepts reading a collection") {
      val src =
        """import { java.util.* }
          |class A {
          |public:
          |  def f(xs: List[Int]): Int requires xs.size > 0 { return xs.get(0) }
          |}""".stripMargin
      assert(codes(src).isEmpty, codes(src).toString)
    }
  }
}
