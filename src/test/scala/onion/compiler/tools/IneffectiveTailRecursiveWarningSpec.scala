package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource, WarningLevel}
import org.scalatest.funspec.AnyFunSpec

import java.io.StringReader

/**
 * Tests for W0016: `@TailRecursive` marks a mutual-recursion group, but
 * `MutualRecursionOptimization` only rewrites a group when every member is
 * private, shares one return type, and only tail-calls within the group
 * (`MutualRecursionOptimization.validateGroup`). Before this warning, a group
 * that failed that check compiled silently and only surfaced as a runtime
 * StackOverflowError on deep recursion — the annotation looked honored but
 * was not.
 */
class IneffectiveTailRecursiveWarningSpec extends AnyFunSpec {

  private def compileWarnings(
    source: String,
    level: WarningLevel = WarningLevel.On,
    suppressed: Set[onion.compiler.WarningCategory] = Set.empty
  ) = {
    val config = CompilerConfig(Seq("."), null, "UTF-8", "", 10).withWarningLevel(level).withSuppressedWarnings(suppressed)
    new OnionCompiler(config)
      .compileDetailed(Seq(new StreamInputSource(() => new StringReader(source), "W.on")))
  }

  describe("W0016 ineffective @TailRecursive") {
    val publicGroup =
      """
        |class Parity {
        |public:
        |  @TailRecursive
        |  def isEven(n: Int): Boolean {
        |    if n == 0 { return true }
        |    return isOdd(n - 1)
        |  }
        |  @TailRecursive
        |  def isOdd(n: Int): Boolean {
        |    if n == 0 { return false }
        |    return isEven(n - 1)
        |  }
        |}
        |""".stripMargin

    it("is silenced by --Wno W0016 (#2654)") {
      val result = compileWarnings(publicGroup, suppressed = Set(onion.compiler.WarningCategory.IneffectiveTailRecursive))
      assert(!result.hasErrors)
      assert(!result.diagnostics.warnings.exists(_.category.code == "W0016"))
    }

    it("is silenced by --warn off (#2654)") {
      val result = compileWarnings(publicGroup, level = WarningLevel.Off)
      assert(!result.hasErrors)
      assert(!result.diagnostics.warnings.exists(_.category.code == "W0016"))
    }

    it("does not fire for an out-of-order nested call in a member (#2800)") {
      val result = compileWarnings(
        """
          |class M {
          |private:
          |  static def f(a: Int, b: Int): Int = a - b
          |  static def id(i: Int): Int = i
          |  static @TailRecursive def ev(n: Int, s: Int): Boolean = if n == 0 { true } else { od(n - 1, s) }
          |  static @TailRecursive def od(n: Int, s: Int): Boolean = if n == 0 { false } else { ev(s = f(b = id(1), a = id(s)), n = n - 1) }
          |}
          |""".stripMargin)
      assert(!result.hasErrors)
      val w16 = result.diagnostics.warnings.filter(_.category.code == "W0016")
      assert(w16.isEmpty, w16.map(_.message))
    }

    it("warns for a lone overridable @TailRecursive method (#3032)") {
      val result = compileWarnings(
        """
          |class C {
          |  var base: Int
          |public:
          |  def this { base = 7 }
          |  @TailRecursive
          |  def sum(n: Int, acc: Long): Long = if n == 0 { acc + base } else { sum(n - 1, acc + n) }
          |}
          |""".stripMargin)
      assert(!result.hasErrors)
      val w16 = result.diagnostics.warnings.filter(_.category.code == "W0016")
      assert(w16.length == 1, s"expected one W0016, got: ${result.diagnostics.warnings.map(_.message)}")
      assert(w16.head.message.contains("sum"))
    }

    it("does not warn for a lone private @TailRecursive method that becomes a loop (#3032)") {
      val result = compileWarnings(
        """
          |class C {
          |private:
          |  @TailRecursive
          |  def sum(n: Int, acc: Long): Long = if n == 0 { acc } else { sum(n - 1, acc + n) }
          |public:
          |  def run(n: Int): Long = sum(n, 0L)
          |}
          |""".stripMargin)
      assert(!result.hasErrors)
      assert(result.diagnostics.warnings.filter(_.category.code == "W0016").isEmpty)
    }

    it("warns when the annotated group is not private") {
      val result = compileWarnings(
        """
          |class Parity {
          |public:
          |  @TailRecursive
          |  def isEven(n: Int): Boolean {
          |    if n == 0 { return true }
          |    return isOdd(n - 1)
          |  }
          |  @TailRecursive
          |  def isOdd(n: Int): Boolean {
          |    if n == 0 { return false }
          |    return isEven(n - 1)
          |  }
          |}
          |""".stripMargin)
      assert(!result.hasErrors)
      val w16 = result.diagnostics.warnings.filter(_.category.code == "W0016")
      assert(w16.length == 2, s"expected 2 W0016 (one per method), got: ${result.diagnostics.warnings.map(_.message)}")
      assert(w16.forall(_.message.contains("must be private")))
    }

    it("does not warn when the private group is optimized successfully") {
      val result = compileWarnings(
        """
          |class Parity {
          |private:
          |  @TailRecursive
          |  def isEven(n: Int): Boolean {
          |    if n == 0 { return true }
          |    return isOdd(n - 1)
          |  }
          |  @TailRecursive
          |  def isOdd(n: Int): Boolean {
          |    if n == 0 { return false }
          |    return isEven(n - 1)
          |  }
          |public:
          |  def check(n: Int): Boolean = isEven(n)
          |}
          |""".stripMargin)
      assert(!result.hasErrors)
      assert(result.diagnostics.warnings.filter(_.category.code == "W0016").isEmpty)
    }

    it("warns when the group's parameter lists don't match") {
      val result = compileWarnings(
        """
          |class Parity {
          |private:
          |  @TailRecursive
          |  def isEven(n: Int): Boolean {
          |    if n == 0 { return true }
          |    return isOdd(n - 1, 0)
          |  }
          |  @TailRecursive
          |  def isOdd(n: Int, extra: Int): Boolean {
          |    if n == 0 { return false }
          |    return isEven(n - 1)
          |  }
          |public:
          |  def check(n: Int): Boolean = isEven(n)
          |}
          |""".stripMargin)
      assert(!result.hasErrors)
      val w16 = result.diagnostics.warnings.filter(_.category.code == "W0016")
      assert(w16.length == 2, s"expected 2 W0016 (one per method), got: ${result.diagnostics.warnings.map(_.message)}")
      assert(w16.forall(_.message.contains("parameter")))
    }

    it("warns instead of crashing when the group reads an instance field via `this`") {
      // Regression test (I0000): a private @TailRecursive group is otherwise eligible
      // for the state-machine rewrite (all private, same return type, same parameter
      // list, tail-calls only within the group) but reads an instance field. The
      // generated state machine method is always `private static`, so the field access
      // that survives verbatim into its body used to crash BytecodeGeneration with
      // "no 'this' pointer within static method" instead of compiling. It must now fall
      // back to the ordinary (non-tail-optimized) methods and report W0016 instead.
      val result = compileWarnings(
        """
          |class Accumulator {
          |private:
          |  val base: Int
          |public:
          |  def this(base: Int) { this.base = base }
          |private:
          |  @TailRecursive
          |  def stateA(n: Int, acc: Int): Int {
          |    if n <= 0 { return acc }
          |    return stateB(n - 1, acc + this.base)
          |  }
          |  @TailRecursive
          |  def stateB(n: Int, acc: Int): Int {
          |    if n <= 0 { return acc }
          |    return stateA(n - 1, acc - this.base)
          |  }
          |public:
          |  def run(n: Int): Int = stateA(n, 0)
          |}
          |""".stripMargin)
      assert(!result.hasErrors, s"expected a clean compile, got: ${result.allErrors.map(_.message)}")
      assert(result.diagnostics.errors.filter(_.code.contains("I0000")).isEmpty,
        "must not crash with an internal compiler error (I0000)")
      val w16 = result.diagnostics.warnings.filter(_.category.code == "W0016")
      assert(w16.length == 2, s"expected 2 W0016 (one per method), got: ${result.diagnostics.warnings.map(_.message)}")
      assert(w16.forall(_.message.contains("this")))
    }

    it("fails compilation under warnings-as-errors") {
      val result = compileWarnings(
        """
          |class Parity {
          |public:
          |  @TailRecursive
          |  def isEven(n: Int): Boolean {
          |    if n == 0 { return true }
          |    return isOdd(n - 1)
          |  }
          |  @TailRecursive
          |  def isOdd(n: Int): Boolean {
          |    if n == 0 { return false }
          |    return isEven(n - 1)
          |  }
          |}
          |""".stripMargin,
        WarningLevel.Error)
      assert(result.hasErrors)
    }

    it("prints overload parameter types the way the source writes them (#2407)") {
      val result = compileWarnings(
        """
          |class M {
          |private:
          |  static @TailRecursive def a(n: Int): String {
          |    if n == 0 { return "A0" }
          |    return b(n - 1)
          |  }
          |  static def a(xs: List[String], m: Map[String, Int]?, k: Int[]): String = "other"
          |  static @TailRecursive def b(n: Int): String {
          |    if n == 0 { return a(["x"], null, new Int[0]) }
          |    return a(n - 1)
          |  }
          |public:
          |  static def main(args: String[]): void { IO::println(a(3)) }
          |}
          |""".stripMargin)
      assert(!result.hasErrors)
      val w16 = result.diagnostics.warnings.filter(_.category.code == "W0016")
      assert(w16.nonEmpty, s"expected W0016, got: ${result.diagnostics.warnings.map(_.message)}")
      assert(w16.forall(_.message.contains("a(List[String], Map[String, Int]?, Int[])")), w16.map(_.message).toString)
    }

    it("names an out-of-group overload with its parameter types (#2371)") {
      val result = compileWarnings(
        """
          |class M {
          |private:
          |  static @TailRecursive def a(n: Int): String {
          |    if n == 0 { return "A0" }
          |    return b(n - 1)
          |  }
          |  static def a(s: String): String = "other:" + s
          |  static @TailRecursive def b(n: Int): String {
          |    if n == 0 { return a("x") }
          |    return a(n - 1)
          |  }
          |}
          |""".stripMargin)
      assert(!result.hasErrors)
      val w16 = result.diagnostics.warnings.filter(_.category.code == "W0016")
      assert(w16.nonEmpty, s"expected W0016, got: ${result.diagnostics.warnings.map(_.message)}")
      assert(w16.forall(_.message.contains("non-group methods: a(String)")),
        s"the overload must be told apart from the group member a(Int): ${w16.map(_.message)}")
    }
  
    describe("a tail call to an annotated method through another object (#3257)") {
      def w16(src: String) = {
        val result = compileWarnings(src)
        assert(!result.hasErrors, result.diagnostics)
        result.diagnostics.warnings.filter(_.category.code == "W0016")
      }

      it("warns when every group call goes through a call's result") {
        val ws = w16(
          """
            |class M {
            |public:
            |  def this { }
            |  static def mk(): M { return new M() }
            |private:
            |  @TailRecursive def a(n: Int): Int {
            |    if n <= 0 { return 0 }
            |    return mk().b(n - 1)
            |  }
            |  @TailRecursive def b(n: Int): Int {
            |    if n <= 0 { return 1 }
            |    return mk().a(n - 1)
            |  }
            |}
            |""".stripMargin)
        assert(ws.map(_.message).exists(_.contains("'a'")), ws.map(_.message))
        assert(ws.map(_.message).exists(_.contains("'b'")), ws.map(_.message))
        assert(ws.forall(w => w.message == onion.compiler.toolbox.Message("warning.W0016.foreign", if w.message.contains("'a'") then "a" else "b", if w.message.contains("'a'") then "b" else "a")), ws.map(_.message))
      }

      it("warns for a call through a field (`next!!.sum2(..)`)") {
        val ws = w16(
          """
            |class Node {
            |  val next: Node?
            |  val v: Int
            |public:
            |  def this(v: Int, n: Node?) { this.v = v; next = n }
            |private:
            |  @TailRecursive def sum(acc: Long): Long { if next == null { return acc + v }
            |    return next!!.sum2(acc + v) }
            |  @TailRecursive def sum2(acc: Long): Long { if next == null { return acc + v }
            |    return next!!.sum(acc + v) }
            |}
            |""".stripMargin)
        assert(ws.size == 2, ws.map(_.message))
      }

      it("stays silent for a call through another object to a method without the annotation") {
        val ws = w16(
          """
            |class P {
            |  val peer: P?
            |public:
            |  def this { peer = null }
            |  def other(n: Int): Int = n
            |private:
            |  @TailRecursive def a(n: Int): Int {
            |    if n <= 0 { return 0 }
            |    return a(n - 1)
            |  }
            |  @TailRecursive def b(n: Int): Int {
            |    if n <= 0 { return 0 }
            |    return peer!!.other(n)
            |  }
            |}
            |""".stripMargin)
        assert(ws.isEmpty, ws.map(_.message))
      }
    }
  }
}
