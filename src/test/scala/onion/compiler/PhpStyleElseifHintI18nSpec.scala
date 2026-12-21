package onion.compiler

import onion.compiler.CompilerTestApi.*

import org.scalatest.diagrams.Diagrams
import org.scalatest.funspec.AnyFunSpec

import java.io.StringReader

/**
 * The elseif hint (`ControlFlowSyntaxHints`'s `PhpStyleElseif` case) must
 * resolve through the bilingual `error.parsing.hint.*` bundle in both
 * locales, like every other hint in that match -- see OldForInHintI18nSpec
 * for the motivating regression.
 */
class PhpStyleElseifHintI18nSpec extends AnyFunSpec with Diagrams {
  private val key = "error.parsing.hint.elseif_not_supported"
  private val en = MessageBundles.english
  private val ja = MessageBundles.japanese

  it("resolves in the English bundle") {
    assert(en.getString(key).contains("Hint:"))
  }

  it("resolves in the Japanese bundle with actual Japanese text") {
    val text = ja.getString(key)
    assert(text.contains("ヒント"), s"expected a Japanese hint, got: $text")
    assert(!text.contains("Hint:"), s"hint leaked untranslated English, got: $text")
    assert(text != en.getString(key))
  }

  it("fires for a PHP-style `elseif` clause") {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    val src =
      """
        |class Main {
        |public:
        |  static def main(args: String[]): Int {
        |    val x = 1
        |    if x == 1 {
        |      IO::println("one")
        |    } elseif x == 2 {
        |      IO::println("two")
        |    }
        |    return 0
        |  }
        |}
        |""".stripMargin
    val msgs = new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "test.on"))) match {
      case CompileFailed(errors) => errors.map(_.message).mkString("\n")
      case _ => ""
    }
    // The example code shown in the hint is literal, identical in both bundles,
    // so this assertion holds regardless of the JVM's default locale.
    assert(msgs.contains("else if"), s"expected the hint's `else if` example, got: $msgs")
  }

  it("does not fire when `elseif` is merely an identifier elsewhere on the error line") {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    val src =
      """
        |class Main {
        |public:
        |  static def main(args: String[]): Int {
        |    foo bar; val elseif = 1
        |    return 0
        |  }
        |}
        |""".stripMargin
    val msgs = new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "test.on"))) match {
      case CompileFailed(errors) => errors.map(_.message).mkString("\n")
      case _ => ""
    }
    assert(!msgs.contains("else if"), s"hint should not fire for an unrelated `elseif` identifier, got: $msgs")
    assert(msgs.contains("foo(...)"), s"expected the missing-call-parens hint instead, got: $msgs")
  }
}
