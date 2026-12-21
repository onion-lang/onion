package onion.compiler

import onion.compiler.CompilerTestApi.*

import org.scalatest.diagrams.Diagrams
import org.scalatest.funspec.AnyFunSpec

import java.io.StringReader

/** E0005 for a call with a lambda or named argument names that argument instead of printing
 *  an empty `foo()` (#3538). */
class MethodNotFoundLambdaArgumentSpec extends AnyFunSpec with Diagrams {
  private def errorsOf(body: String): Seq[CompileError] = {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    val src = s"val xs = [3, 1]\n$body\n"
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "test.on"))) match {
      case CompileFailed(errors) => errors.toSeq
      case _ => Seq.empty
    }
  }

  private def e0005(body: String): String = {
    val errs = errorsOf(body).filter(_.errorCode.contains("E0005"))
    assert(errs.nonEmpty, s"no E0005 for: $body")
    errs.head.message
  }

  it("names a trailing lambda on a missing extension-style method") {
    val m = e0005("println(xs.sortBy { x -> x })")
    assert(m.contains("sortBy(<lambda>)"))
  }

  it("names a typed lambda argument on a missing method") {
    val m = e0005("println(xs.foo((x: Int) -> x))")
    assert(m.contains("foo(<lambda>)"))
  }

  it("names a named argument and keeps the lambda") {
    val m = e0005("println(xs.foo(f = (x: Int) -> x))")
    assert(m.contains("foo(f = <lambda>)"))
  }

  it("still prints typed arguments by type") {
    val m = e0005("println(xs.foo(\"a\", 1))")
    assert(m.contains("foo(String, Int)"))
  }
}
