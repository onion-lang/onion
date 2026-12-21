package onion.compiler

import scala.jdk.CollectionConverters.*

import onion.compiler.parser.OnionParser
import org.scalatest.funspec.AnyFunSpec

/**
 * The parser's error recovery (`OnionParser.enableErrorRecovery`): where it resynchronizes after
 * an error, and the position and found token of each error it reports. The lists are exact and
 * hand-checked against the source.
 *
 * It drives the parser directly, NOT through the compile pipeline, so a failure here is a
 * recovery-logic bug and cannot be confused with a Parsing-wiring or hint-classification bug.
 */
class ErrorRecoveryParitySpec extends AnyFunSpec {

  private case class Err(line: Int, column: Int, found: String)

  private def errorsOf(src: String): List[Err] = {
    val parser = OnionParser.create(src)
    parser.enableErrorRecovery(10)
    parser.unit()
    parser.getCollectedErrors().asScala.toList.map(e => Err(e.line, e.column, e.found))
  }

  private def assertRecoveredErrors(src: String, expected: List[Err]): Unit = {
    val actual = errorsOf(src)
    assert(actual == expected, s"recovered error list changed for:\n$src\n  expected=$expected\n  actual=$actual")
  }

  describe("single-error programs") {
    it("a malformed member declaration inside a class") {
      assertRecoveredErrors(
        """class A {
          |public:
          |  def f(: Int): Int { return 1 }
          |}
          |""".stripMargin,
        List(Err(3, 9, ":")))
    }

    it("a Java-style implements clause") {
      assertRecoveredErrors(
        """class A implements Runnable {
          |}
          |""".stripMargin,
        List(Err(1, 20, "Runnable")))
    }

    it("a Python-style lambda") {
      assertRecoveredErrors(
        """class Main {
          |public:
          |  static def main(args: String[]): void {
          |    val f = lambda x: x + 1
          |  }
          |}
          |""".stripMargin,
        List(Err(4, 20, "x"), Err(6, 1, "}")))
    }

    it("a C-style parenthesized for loop") {
      assertRecoveredErrors(
        """def main(): void {
          |  for (int i = 0; i < 10; i++) {
          |  }
          |}
          |""".stripMargin,
        List(Err(2, 12, "i"), Err(2, 30, ")")))
    }

    it("an unclosed class body (EOF while recovering)") {
      assertRecoveredErrors(
        """class A {
          |public:
          |  def f(): Int { return 1 }
          |""".stripMargin,
        List(Err(3, 28, "")))
    }

    it("an empty file") {
      assertRecoveredErrors("", List(Err(0, 0, "")))
    }
  }

  describe("multi-error programs (exercising the sync-point skip more than once)") {
    it("two malformed declarations in a row: both real errors are found") {
      assertRecoveredErrors(
        """class A {
          |public:
          |  def f(: Int): Int { return 1 }
          |}
          |class B {
          |public:
          |  def g(: Int): Int { return 2 }
          |}
          |""".stripMargin,
        List(Err(3, 9, ":"), Err(7, 9, ":")))
    }

    it("three broken top-level statements: one error per statement") {
      assertRecoveredErrors(
        """val x = ;
          |val y = ;
          |val z = ;
          |""".stripMargin,
        List(Err(1, 9, ";"), Err(2, 9, ";"), Err(3, 9, ";")))
    }

    it("a broken declaration, a valid one, then a broken one: the valid one stays silent") {
      assertRecoveredErrors(
        """class A {
          |public:
          |  def f(: Int): Int { return 1 }
          |}
          |class Ok {
          |public:
          |  def fine(): Int { return 0 }
          |}
          |interface I {
          |  def m(: Int): Int
          |}
          |""".stripMargin,
        List(Err(3, 9, ":"), Err(10, 9, ":")))
    }

    it("never reports a spurious newline-found error") {
      val srcs = List(
        "class A {\npublic:\n  def f(: Int): Int { return 1 }\n}\nclass B {\npublic:\n  def g(): Int { return 2 }\n}\n",
        "val x = ;\nval y = 2\n")
      for (src <- srcs; e <- errorsOf(src))
        assert(!e.found.contains("\n"), s"spurious newline error $e for:\n$src")
    }
  }

  describe("string interpolation") {
    it("a syntax error inside #{...}") {
      assertRecoveredErrors(
        """class Main {
          |public:
          |  static def main(args: String[]): void {
          |    val s = "x#{1 +}"
          |  }
          |}
          |""".stripMargin,
        List(Err(4, 19, ""), Err(6, 1, "}")))
    }
  }
}
