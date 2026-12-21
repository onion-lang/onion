package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{OnionCompiler, CompilerConfig, StreamInputSource, CompilationOutcome}
import java.io.StringReader

/**
 * `Proc::capture(...)` returns a `Proc.Result` whose exit code is `status()`. Other
 * languages call it `exitCode` (Kotlin/Node), `exitValue` (Java), `returncode` (Python),
 * `exitStatus` (Ruby); each failed with a bare E0005 (#3554). Each now names `status`.
 */
class ProcStatusHintSpec extends AbstractShellSpec {
  private def messagesOf(src: String): String = {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "test.on"))) match {
      case CompileFailed(errs) => errs.map(_.message).mkString("\n")
      case _ => ""
    }
  }

  private def program(call: String) =
    s"""import { onion.Proc }\nval r = Proc::capture("true")\nprintln(r.$call)\n"""

  describe("a foreign exit-code accessor on Proc.Result") {
    Seq("exitCode()", "exitValue()", "returncode()", "exitStatus()").foreach { call =>
      it(s"hints at status for r.$call") {
        val msgs = messagesOf(program(call))
        assert(msgs.contains(": status\n") || msgs.endsWith(": status"), s"expected status, got: $msgs")
      }
    }

    it("the suggested name compiles") {
      assert(messagesOf(program("status()")).isEmpty)
    }

    it("leaves the same name on another class alone") {
      val msgs = messagesOf("class Foo { public: def this {} }\nprintln(new Foo().exitCode())\n")
      assert(!msgs.contains(": status"), msgs)
    }
  }
}
