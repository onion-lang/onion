package onion.compiler

import onion.compiler.CompilerTestApi.*

import org.scalatest.funspec.AnyFunSpec

import java.io.StringReader

/**
 * A syntax error inside a `do[M] { ... }` block is reported once. Error recovery used to
 * stop at the `;` after a rejected `val`, re-parse the block's `yield` as a top-level
 * statement and add a second error saying `yield` works only inside a do block (#3540).
 */
class DoBlockErrorRecoverySpec extends AnyFunSpec {
  private def errors(src: String): Seq[CompileError] = {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "test.on"))) match {
      case CompileFailed(es) => es.toSeq
      case _ => Seq.empty
    }
  }

  private val doBlockHint = "error.parsing.hint.do_block_let"

  it("reports a `val` inside a do block once, with no second error at its `yield`") {
    val es = errors(
      "val r: Option[Int] = do[Option] { x <- Option::some(1); val y = x + 1; yield y }\nprintln(r)\n")
    assert(es.size == 1, es.map(_.message).mkString("\n"))
    assert(es.head.message.contains("x <- expr") || es.head.message.contains("x <-"), es.head.message)
  }

  it("reports a `val` inside a multi-line do block once") {
    val es = errors(
      "val r: Option[Int] = do[Option] {\n  x <- Option::some(1)\n  val y = x + 1\n  yield y\n}\nprintln(r)\n")
    assert(es.size == 1, es.map(_.message).mkString("\n"))
  }

  it("still reports a separate error after the do block") {
    val es = errors(
      "val r: Option[Int] = do[Option] { x <- Option::some(1); val y = x + 1; yield y }\nval z = = 3\n")
    assert(es.size == 2, es.map(_.message).mkString("\n"))
  }
}
