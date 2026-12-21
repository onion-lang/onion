package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource}
import onion.compiler.toolbox.Message
import org.scalatest.funspec.AnyFunSpec

import java.io.StringReader

/**
 * #3528: `val r = println(1)` stores the result of a call that returns nothing. The error
 * stays E0000, but it says the call has no value and drops "Consider a cast", which no
 * cast can satisfy. Expected text comes from `Message(...)`, so this holds in both locales.
 */
class VoidInitializerHintSpec extends AnyFunSpec {

  private def compile(code: String) =
    new OnionCompiler(CompilerConfig(Seq("."), null, "UTF-8", "", 10)).compileDetailed(
      Seq(new StreamInputSource(() => new StringReader(code), "Test.on"))
    )

  private val castAdvice = Message("error.semantic.incompatibleType", "Object", "void")

  describe("a val or var initialized by a void call") {
    val cases = Seq(
      ("val r = println(1)", "r"),
      ("var r = println(1)", "r"),
      ("def f(): void { }\nval done = f()", "done"),
      ("val out = [1, 2] |> println", "out"),
      ("def g(): Int {\n  val x = println(2)\n  return 1\n}", "x")
    )
    cases.foreach { case (code, name) =>
      it(s"says the call has no value: `${code.replace("\n", "; ")}`") {
        val errors = compile(code + "\n").allErrors
        assert(errors.nonEmpty)
        val messages = errors.map(_.message)
        assert(messages.exists(_.contains(Message("suggestion.voidInitializer", name))), s"expected the void hint, got: $messages")
        assert(!messages.exists(_.contains(castAdvice)), s"cast advice cannot fix void: $messages")
      }
    }
  }

  describe("a val or var initialized by a void expression that is not a call (#3544)") {
    val cases = Seq(
      ("val b = true\nval x = if b { println(\"a\") } else { println(\"b\") }", "x"),
      ("val n = 1\nvar y = select n {\ncase 1: println(\"one\")\nelse: println(\"other\")\n}", "y")
    )
    cases.foreach { case (code, name) =>
      it(s"says the expression has no value: `${code.replace("\n", "; ")}`") {
        val messages = compile(code + "\n").allErrors.map(_.message)
        assert(messages.exists(_.contains(Message("suggestion.voidInitializerExpression", name))), s"expected the expression hint, got: $messages")
        assert(!messages.exists(_.contains(Message("suggestion.voidInitializer", name))), s"not a call: $messages")
      }
    }
  }

  describe("a val initialized by a value") {
    it("compiles") {
      assert(compile("val r = 1 + 2\nprintln(r)\n").allErrors.isEmpty)
    }
  }
}
