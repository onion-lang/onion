package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import java.io.StringReader
import onion.compiler.{CompilationOutcome, CompilerConfig, OnionCompiler, StreamInputSource}
import org.scalatest.funspec.AnyFunSpec

/** Issue #3635: E0008 for two nested types of one name says `Dup.X`, not the JVM's `Dup$X`. */
class NestedDuplicateNameSpec extends AnyFunSpec {
  private def errors(src: String): String = {
    val config = new CompilerConfig(Seq("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "t.on"))) match {
      case CompileSucceeded(_)    => ""
      case CompileFailed(errs) => errs.map(_.toString).mkString("\n")
    }
  }

  for (kind <- Seq("record X(a: Int)", "class X {}", "interface X {}", "enum X { A }")) {
    it(s"a duplicated nested `$kind` is named with a dot") {
      val out = errors(s"class Dup {\npublic:\n  $kind\n  $kind\n}\n")
      assert(out.contains("E0008"), out)
      assert(out.contains("Dup.X"), out)
      assert(!out.contains("Dup$X"), out)
    }
  }

  it("a top-level class whose name contains `$` keeps it") {
    val out = errors("class `Foo$Bar` {}\nclass `Foo$Bar` {}\n")
    assert(out.contains("Foo$Bar"), out)
  }
}
