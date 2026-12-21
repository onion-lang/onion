package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.tools.Shell
import onion.compiler.{CompilationOutcome, CompilerConfig, OnionCompiler, StreamInputSource}
import java.io.StringReader

/** A lambda takes its parameter types from `F?` as it does from `F` (#3318). */
class NullableFunctionTypeLambdaSpec extends AbstractShellSpec {

  private def run(src: String, name: String): Shell.Result = shell.run(src, name, Array())

  private def errorCodes(src: String): Seq[String] = {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "test.on"))) match {
      case CompileFailed(errors) => errors.map(_.errorCode.getOrElse(""))
      case _ => Seq.empty
    }
  }

  describe("an untyped lambda against a nullable function type") {
    it("in a declaration and an assignment") {
      val src =
        """
          |class Test {
          |public:
          |  static def main(args: String[]): Int {
          |    val n: Function1[Int, Int]? = (x) -> x * 3
          |    var m: Function1[Int, Int]? = null
          |    m = (x) -> x + 1
          |    return (n?.call(2) ?: 0) * 10 + (m?.call(3) ?: 0)
          |  }
          |}
          |""".stripMargin
      assert(Shell.Success(64) == run(src, "NullableFnDecl.on"))
    }

    it("as an argument, and through a type alias") {
      val src =
        """
          |type F = (Int) -> Int
          |class Test {
          |public:
          |  static def f(g: Function1[Int, Int]?): Int = if g != null { g!!.call(4) } else { 0 }
          |  static def main(args: String[]): Int {
          |    var a: F? = null
          |    a = (x) -> x * 3
          |    return f((x) -> x + 1) * 100 + (a?.call(2) ?: 0)
          |  }
          |}
          |""".stripMargin
      assert(Shell.Success(506) == run(src, "NullableFnArg.on"))
    }

    it("written with the arrow, `(A -> B)?` (#3285)") {
      val src =
        """
          |class Test {
          |public:
          |  static def f(g: ((Int) -> Int)?): Int = if g != null { g!!.call(4) } else { 0 }
          |  static def main(args: String[]): Int {
          |    val n: (Int -> Int)? = (x) -> x * 3
          |    var m: (Int -> Int)? = null
          |    val fs: (Int -> Int)[]? = null
          |    val k = if fs == null { 30 } else { 0 }
          |    return f(null) + f((x) -> x + 1) * 100 + (n?.call(2) ?: 0) + (m?.call(1) ?: 0) * 1000 + k
          |  }
          |}
          |""".stripMargin
      assert(Shell.Success(536) == run(src, "NullableFnArrow.on"))
    }
  }

  describe("calling a nullable function value directly after a null check (#3493)") {
    it("a val local, a lambda argument, and a local copied from a field") {
      val src =
        """
          |class Holder {
          |public:
          |  var cb: (Int -> Int)? = null
          |  def this {}
          |  def fire(s: Int): Int { val c = cb; return if c != null { c(s) } else { -1 } }
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): Int {
          |    val g: (Int -> Int)? = (x) -> x + 1
          |    var r = 0
          |    if g != null { r = g(1) }
          |    val ap: ((Int -> Int) -> Int)? = (f) -> f.call(10)
          |    if ap != null { r = r + ap { x -> x * 2 } }
          |    val h = new Holder()
          |    r = r + h.fire(5) * 100
          |    h.cb = (x) -> x * 3
          |    return r + h.fire(5) * 1000
          |  }
          |}
          |""".stripMargin
      assert(Shell.Success(15000 - 100 + 22) == run(src, "NullableFnDirectCall.on"))
    }

    it("an unchecked call is still E0070") {
      val src =
        """
          |class Test {
          |public:
          |  static def main(args: String[]): Int {
          |    val g: (Int -> Int)? = (x) -> x + 1
          |    return g(1)
          |  }
          |}
          |""".stripMargin
      assert(Shell.Failure(-1) == run(src, "NullableFnUnchecked.on"))
    }

    it("a top-level var narrows for g(x) wherever it narrows for g.call(x)") {
      assert(errorCodes(
        """
          |var v: (Int -> Int)? = (x) -> x * 9
          |if v != null { println(v(2)) }
          |""".stripMargin).isEmpty)
      // A def that assigns the var keeps it un-narrowed, for g(x) as for g.call(x).
      val reassigned =
        """
          |var v: (Int -> Int)? = (x) -> x * 9
          |def clear(): void { v = null }
          |if v != null { println(v.call(2)) }
          |if v != null { println(v(2)) }
          |""".stripMargin
      assert(errorCodes(reassigned).count(_ == "E0070") == 2)
    }
    it("a var a lambda assigns is not narrowed, for g(x) or g.call(x) (#3500)") {
      for (call <- Seq("g(1)", "g.call(1)")) {
        val local =
          s"""
            |def m(): void {
            |  var g: (Int -> Int)? = (x: Int) -> x
            |  val k: () -> Int = () -> { g = null; 0 }
            |  if g != null { k(); IO::println($call) }
            |}
            |m()
            |""".stripMargin
        assert(errorCodes(local).contains("E0070"), call)
        val topLevel =
          s"""
            |var g: (Int -> Int)? = (x: Int) -> x
            |val k: () -> Int = () -> { g = null; 0 }
            |if g != null { k(); IO::println($call) }
            |""".stripMargin
        assert(errorCodes(topLevel).contains("E0070"), call)
      }
      // A var only read by a lambda still narrows.
      assert(errorCodes(
        """
          |def m(): void {
          |  var g: (Int -> Int)? = (x: Int) -> x
          |  val k: () -> Int = () -> g!!.call(0)
          |  if g != null { IO::println(g(1) + k()) }
          |}
          |m()
          |""".stripMargin).isEmpty)
    }
  }

  describe("an untyped lambda passed to a constructor whose parameter is `F?` (#3514)") {
    it("for a record, a class and a primary constructor") {
      val src =
        """
          |record R(f: (Int -> Int)?)
          |class W {
          |  val g: (Int -> Int)?
          |public:
          |  def this(f: (Int -> Int)?) { g = f }
          |  def get(): Int = g?.call(1) ?: 0
          |}
          |class P(val f: (Int -> Int)?)
          |class Test {
          |public:
          |  static def main(args: String[]): Int {
          |    val r = new R((x) -> x + 1)
          |    val w = new W((x) -> x * 3)
          |    val p = new P((x) -> x + 2)
          |    return (r.f()?.call(1) ?: 0) * 100 + w.get() * 10 + (p.f?.call(1) ?: 0)
          |  }
          |}
          |""".stripMargin
      assert(Shell.Success(233) == run(src, "NullableFnCtor.on"))
    }

    it("for a zero-parameter lambda") {
      val src =
        """
          |record Btn(label: String, onClick: (() -> Int)?)
          |class Test {
          |public:
          |  static def main(args: String[]): Int {
          |    val b = new Btn("go", () -> 7)
          |    return b.onClick()?.call() ?: 0
          |  }
          |}
          |""".stripMargin
      assert(Shell.Success(7) == run(src, "NullableFnCtor0.on"))
    }
  }
}
