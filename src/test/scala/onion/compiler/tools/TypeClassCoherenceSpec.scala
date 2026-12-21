package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{OnionCompiler, CompilerConfig, StreamInputSource, CompilationOutcome}
import onion.tools.Shell
import java.io.StringReader

/**
 * Type classes stage 1: coherence -- at most one instance per (trait, type) in a
 * compilation unit. A duplicate is rejected; distinct type arguments are
 * unaffected. (The message itself is a clear "already defined" text rather than a
 * leaked internal class name; verified manually via the CLI.)
 */
class TypeClassCoherenceSpec extends AbstractShellSpec {
  private def errorMessages(src: String): Seq[String] = {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "test.on"))) match {
      case CompileFailed(errs) => errs.map(_.message)
      case _ => Seq.empty
    }
  }

  describe("instance coherence") {
    it("rejects two instances for the same trait application") {
      assert(Shell.Failure(-1) == shell.run(
        "trait Numeric[T] { def zero(): T }\ninstance Numeric[Integer] { def zero(): Integer = 0 }\ninstance Numeric[Integer] { def zero(): Integer = 1 }\ndef main(args: String[]): void { IO::println(\"x\") }", "None", Array()))
    }
    it("reports the duplicate-instance message, bilingual, carrying E0097 (#2026-adjacent diagnostics cleanup)") {
      // The message now goes through the same Message(...)/errorMessage.properties
      // lookup every other diagnostic uses, so it renders in whichever locale the
      // JVM default locale selects -- this asserts against that same lookup rather
      // than hardcoding one language's text (see CLAUDE.md's locale-independence
      // testing note).
      val expected = onion.compiler.toolbox.Message(
        "error.semantic.duplicateTraitInstance", Array[Any]("Numeric[Integer]"))
      val messages = errorMessages(
        "trait Numeric[T] { def zero(): T }\ninstance Numeric[Integer] { def zero(): Integer = 0 }\ninstance Numeric[Integer] { def zero(): Integer = 1 }\ndef main(args: String[]): void { IO::println(\"x\") }")
      assert(messages.exists(_.contains(expected)), s"expected a message containing '$expected', got: $messages")
    }
    it("allows distinct type arguments of the same trait") {
      assert(Shell.Success("ok") == shell.run(
        "trait Show[T] { def show(x: T): String }\ninstance Show[String] { def show(x: String): String = x }\ninstance Show[Integer] { def show(x: Integer): String { return \"\" + x } }\ndef main(args: String[]): String { return (new `Show$$String`()).show(\"ok\") }", "None", Array()))
    }
    it("unifies primitive and boxed of the same type (one instance per erased type)") {
      // Numeric[Int] and Numeric[Integer] are the same erased instance, so
      // declaring both is an overlap.
      assert(Shell.Failure(-1) == shell.run(
        "trait Numeric[T] { def zero(): T }\ninstance Numeric[Integer] { def zero(): Integer = 0 }\ninstance Numeric[Int] { def zero(): Int = 0 }\ndef main(args: String[]): String { return \"d\" }", "None", Array()))
    }
    it("allows genuinely distinct type arguments to coexist") {
      assert(Shell.Success("d") == shell.run(
        "trait Show[T] { def show(x: T): String }\ninstance Show[Integer] { def show(x: Integer): String { return \"\" + x } }\ninstance Show[String] { def show(x: String): String = x }\ndef main(args: String[]): String { return \"d\" }", "None", Array()))
    }
    it("keeps instances for two instantiations of one generic type apart (#2778)") {
      val src = "trait Show[T] { def show(x: T): String }\n" +
        "instance Show[List[String]] { def show(x: List[String]): String = \"strings \" + x.size }\n" +
        "instance Show[List[Integer]] { def show(x: List[Integer]): String = \"ints \" + x.size }\n" +
        "def main(args: String[]): String {\n" +
        "  val a: List[String] = [\"a\"]\n  val b: List[Integer] = [1, 2]\n" +
        "  return Show[List[String]]::show(a) + \"/\" + Show[List[Integer]]::show(b)\n}"
      assert(Shell.Success("strings 1/ints 2") == shell.run(src, "None", Array()))
    }
    it("still rejects the same generic instantiation twice (#2778)") {
      val messages = errorMessages(
        "trait Show[T] { def show(x: T): String }\n" +
        "instance Show[List[String]] { def show(x: List[String]): String = \"a\" }\n" +
        "instance Show[List[String]] { def show(x: List[String]): String = \"b\" }\n" +
        "def main(args: String[]): void { IO::println(\"x\") }")
      assert(messages.nonEmpty, "expected a duplicate-instance error")
    }
  }
}
