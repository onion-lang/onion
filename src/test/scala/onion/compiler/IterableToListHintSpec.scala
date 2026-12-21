package onion.compiler

import onion.compiler.CompilerTestApi.*

import org.scalatest.diagrams.Diagrams
import org.scalatest.funspec.AnyFunSpec

import java.io.StringReader

/**
 * `Rand::choice(1..6)` is E0005: a range (or a Set) is an Iterable but not the List the
 * method takes. The error points at `.toList()` (#3572).
 */
class IterableToListHintSpec extends AnyFunSpec with Diagrams {
  private def errors(body: String): String = {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    val src = "class Main {\npublic:\n  static def main(args: String[]): void {\n" + body + "\n  }\n}\n"
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "test.on"))) match {
      case CompileFailed(es) => es.map(_.message).mkString("\n")
      case _ => ""
    }
  }

  it("resolves in both bundles") {
    assert(MessageBundles.english.getString("suggestion.iterableToList").contains(".toList()"))
    val ja = MessageBundles.japanese.getString("suggestion.iterableToList")
    assert(ja.contains(".toList()") && ja != MessageBundles.english.getString("suggestion.iterableToList"))
  }

  it("hints .toList() for a range passed where a List is expected") {
    val m = errors("    val face = Rand::choice(1..6)")
    assert(m.contains(".toList()"), m)
  }

  it("hints .toList() for a Set passed where a List is expected") {
    val m = errors("    val s: Set[String] = new HashSet[String]()\n    val x = Rand::choice(s)")
    assert(m.contains(".toList()"), m)
  }

  it("does not hint .toList() for an argument that is not Iterable") {
    val m = errors("    val x = Rand::choice(\"abc\")")
    assert(m.nonEmpty && !m.contains(".toList()"), m)
  }
}
