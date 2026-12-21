package onion.compiler

import onion.compiler.CompilerTestApi.*

import org.scalatest.diagrams.Diagrams
import org.scalatest.funspec.AnyFunSpec

import java.io.StringReader

/** `def greet(self)` (a Python/Rust receiver parameter) gets a hint to drop `self` (#3119). */
class SelfReceiverParameterHintSpec extends AnyFunSpec with Diagrams {
  private val key = "error.parsing.hint.self_receiver_parameter"
  private val en = MessageBundles.english
  private val ja = MessageBundles.japanese

  it("resolves the key in both bundles") {
    assert(en.getString(key).contains("Hint:"))
    val text = ja.getString(key)
    assert(text.contains("ヒント") && !text.contains("Hint:"))
  }

  private def errors(src: String): String = {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "test.on"))) match {
      case CompileFailed(es) => es.map(_.message).mkString("\n")
      case _ => ""
    }
  }

  private val hintText = en.getString(key).take(40)
  private val hintTextJa = ja.getString(key).take(20)
  private def hinted(msgs: String) = msgs.contains(hintText) || msgs.contains(hintTextJa)

  it("fires for `def greet(self)`") {
    val msgs = errors("class G {\npublic:\n  def greet(self): String = \"hi\"\n}\n")
    assert(hinted(msgs), msgs)
  }

  it("fires for `def greet(self, n: Int)` and a generic method") {
    assert(hinted(errors("class G {\npublic:\n  def greet(self, n: Int): String = \"hi\"\n}\n")))
    assert(hinted(errors("class G {\npublic:\n  def id[T](self, x: T): T = x\n}\n")))
  }

  it("does not fire for an unrelated syntax error") {
    assert(!hinted(errors("class G {\npublic:\n  def greet(n: Int: String = \"hi\"\n}\n")))
  }
}
