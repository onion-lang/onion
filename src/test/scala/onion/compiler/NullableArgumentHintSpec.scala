package onion.compiler

import onion.compiler.CompilerTestApi.*

import org.scalatest.diagrams.Diagrams
import org.scalatest.funspec.AnyFunSpec

import java.io.StringReader

/** A `String?` passed to a `String` parameter is E0005 that also names nullability (#2722). */
class NullableArgumentHintSpec extends AnyFunSpec with Diagrams {
  private val key = "suggestion.nullableArgument"

  private def errorsOf(body: String): Seq[CompileError] = {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    val src =
      s"""
         |def shout(x: String): String = x.toUpperCase()
         |def pick(a: String, b: Int): String = a
         |$body
         |""".stripMargin
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "test.on"))) match {
      case CompileFailed(errors) => errors.toSeq
      case _ => Seq.empty
    }
  }

  it("has the hint in both bundles") {
    assert(MessageBundles.english.getString(key).contains("!!"))
    assert(MessageBundles.japanese.getString(key) != MessageBundles.english.getString(key))
  }

  it("keeps E0005 and names the nullable argument for a user function") {
    val errs = errorsOf("val s: String? = null\nprintln(shout(s))")
    assert(errs.exists(_.errorCode.contains("E0005")))
    assert(errs.exists(e => e.message.contains("argument 1") || e.message.contains("引数 1")))
  }

  it("names the right position for a stdlib call") {
    val errs = errorsOf("val s: String? = null\nprintln(pick(\"a\", 1))\nprintln(Files::exists(s))")
    assert(errs.exists(_.errorCode.contains("E0005")))
    assert(errs.exists(e => e.message.contains("argument 1") || e.message.contains("引数 1")))
  }

  it("adds no hint when the types differ for another reason") {
    val errs = errorsOf("println(shout(42))")
    assert(errs.nonEmpty)
    assert(!errs.exists(e => e.message.contains("non-null") && e.message.contains("argument")))
  }

  it("names the nullable argument for a Java constructor too (E0021)") {
    val errs = errorsOf("val s: String? = \"x\"\nval sb = new StringBuilder(s)")
    assert(errs.exists(_.errorCode.contains("E0021")))
    assert(errs.exists(e => e.message.contains("argument 1") || e.message.contains("引数 1")))
  }

  it("adds no nullable hint to E0021 when the types differ for another reason") {
    val errs = errorsOf("val sb = new StringBuilder(true, 1)")
    assert(errs.exists(_.errorCode.contains("E0021")))
    assert(!errs.exists(e => e.message.contains("non-null") && e.message.contains("argument")))
  }

  private def mentions(errs: Seq[CompileError], n: Int): Boolean =
    errs.exists(e => e.message.contains(s"argument $n") || e.message.contains(s"引数 $n"))

  it("does not blame a nullable argument that goes to a nullable parameter when arguments are named (#3132)") {
    val errs = errorsOf(
      """class P(val a: String, val b: Object?)
        |val s: String? = "x"
        |val o: Object = "y"
        |val p = new P(b = s, a = o)""".stripMargin)
    assert(errs.exists(_.errorCode.contains("E0021")))
    assert(!mentions(errs, 1))
  }

  private def mentionsName(errs: Seq[CompileError], name: String): Boolean =
    errs.exists(e => e.message.contains(s"argument `$name`") || e.message.contains(s"引数 `$name`"))

  it("names the parameter of a nullable named argument (#3132, #3410)") {
    val errs = errorsOf(
      """class Q(val a: String, val b: String)
        |val s: String? = "x"
        |val q = new Q(b = s, a = "y")""".stripMargin)
    assert(errs.exists(_.errorCode.contains("E0021")))
    assert(mentionsName(errs, "b"))
    assert(!mentions(errs, 1) && !mentions(errs, 2))
  }

  it("does not number a named argument by slot when the header lists it elsewhere (#3410)") {
    val errs = errorsOf(
      """class P { def this(a: String, b: Object?) { } }
        |val s: String? = null
        |new P(b = 1, a = s)""".stripMargin)
    assert(errs.exists(_.errorCode.contains("E0021")))
    assert(mentionsName(errs, "a"))
    assert(!mentions(errs, 1))
  }
}
