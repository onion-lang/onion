package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import java.io.StringReader
import onion.compiler.{CompilationOutcome, CompilerConfig, OnionCompiler, StreamInputSource}
import org.scalatest.funspec.AnyFunSpec

/** Issue #3635: a nested type that uses its host's type parameter gets E0003 with a hint. */
class NestedHostTypeParameterSpec extends AnyFunSpec {
  private def errors(src: String): String = {
    val config = new CompilerConfig(Seq("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "t.on"))) match {
      case CompileSucceeded(_)    => ""
      case CompileFailed(errs) => errs.map(_.toString).mkString("\n")
    }
  }

  for (use <- Seq("record Holder(x: T)", "record Holder(x: List[T])", "record Holder(x: T?)", "class Holder { public: def get(): T = null }")) {
    it(s"`$use` inside `class Box[T]` names Box and the fix") {
      val out = errors(s"class Box[T] {\npublic:\n  $use\n}\n")
      assert(out.contains("E0003"), out)
      assert(out.contains("`Box`"), out)
      assert(out.contains("Holder[T]"), out)
      assert(!out.contains("Int"), out)
    }
  }

  it("a type two levels down still names the host that declares the parameter") {
    val out = errors("class Outer[K] {\npublic:\n  class Mid {\n  public:\n    record Leaf(k: K)\n  }\n}\n")
    assert(out.contains("E0003"), out)
    assert(out.contains("`Outer`"), out)
    assert(out.contains("Leaf[K]"), out)
  }

  it("an unknown name in a top-level class gets no host hint") {
    val out = errors("class Box[T] {\npublic:\n  def f(): U = null\n}\n")
    assert(out.contains("E0003"), out)
    assert(!out.contains("Holder"), out)
    assert(!out.contains("static"), out)
  }

  it("a nested type that declares its own parameter compiles") {
    assert(errors("class Box[T] {\npublic:\n  record Holder[T](x: T)\n  def wrap(v: T): Holder[T] = new Holder[T](v)\n}\n") == "")
  }
}
