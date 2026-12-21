package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource, CompilationOutcome}
import onion.tools.Shell

import java.io.StringReader

/**
 * `extension List[T] { ... }` uses `T` without declaring it. An `extension` block
 * declares its type parameters after the keyword (`extension[T] List[T] { ... }`),
 * so here `T` is an ordinary type reference that does not resolve: E0003, with a
 * hint that shows where the declaration goes.
 */
class ExtensionReceiverTypeParameterSpec extends AbstractShellSpec {
  private def newConfig: CompilerConfig = CompilerConfig(Seq("."), null, "UTF-8", "", 10)

  private def compile(code: String) =
    new OnionCompiler(newConfig).compile(Seq(new StreamInputSource(() => new StringReader(code), "Test.on")))

  private val src =
    """
      |extension List[T] {
      |  def second: Object? = if this.size > 1 { this[1] } else { null }
      |}
      |
      |class Main {
      |public:
      |  static def main(args: String[]): void { }
      |}
      |""".stripMargin

  describe("extension List[T] { ... } (T meant as a fresh type parameter)") {
    it("fails to compile") {
      val result = shell.run(src, "ExtTypeParam.on", Array())
      assert(Shell.Failure(-1) == result)
    }

    it("still reports E0003 (the receiver genuinely doesn't resolve)") {
      compile(src) match {
        case CompileFailed(errors) =>
          val codes = errors.flatMap(_.errorCode)
          assert(codes.contains("E0003"), s"expected E0003 in $codes")
        case other => fail(s"expected a compile failure, got: $other")
      }
    }

    it("hints at `extension[T] List[T] { ... }` / `extension List[Int] { ... }` instead of just 'check spelling'") {
      compile(src) match {
        case CompileFailed(errors) =>
          val messages = errors.map(_.message)
          assert(
            messages.exists(m => m.contains("extension[T] List[T]") && m.contains("extension List[Int]")),
            s"expected a hint naming `extension List { ... }`/`extension List[Int] { ... }`, got: $messages"
          )
        case other => fail(s"expected a compile failure, got: $other")
      }
    }
  }

  describe("extension List[Int] { ... } (a real concrete instantiation, no regression)") {
    it("still compiles fine") {
      val result = shell.run(
        """
          |extension List[Int] {
          |  def intSum(): Int {
          |    return this.fold(0) { acc, x -> (acc as Int) + (x as Int) }
          |  }
          |}
          |
          |class Main {
          |public:
          |  static def main(args: String[]): String {
          |    return "" + [1, 2, 3].intSum()
          |  }
          |}
          |""".stripMargin,
        "ExtConcrete.on",
        Array()
      )
      assert(Shell.Success("6") == result)
    }
  }
}
