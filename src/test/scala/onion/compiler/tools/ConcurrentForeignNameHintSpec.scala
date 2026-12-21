package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{OnionCompiler, CompilerConfig, StreamInputSource, CompilationOutcome}
import java.io.StringReader

/**
 * Java users guess `BlockingQueue`/`ExecutorService` names on `onion.Concurrent`'s channel
 * and pool. `ch.take()` suggested `size` (which compiles and does something else) and
 * `pool.shutdown()` got no hint (#3556). Each now names Onion's method.
 */
class ConcurrentForeignNameHintSpec extends AbstractShellSpec {
  private def messagesOf(src: String): String = {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "test.on"))) match {
      case CompileFailed(errs) => errs.map(_.message).mkString("\n")
      case _ => ""
    }
  }

  private def program(stmt: String) =
    s"""import { onion.Concurrent }\nval ch = Concurrent::channel(4)\nval pool = Concurrent::pool(1)\n$stmt\n"""

  private def hinted(msgs: String, name: String) =
    msgs.contains(s": $name\n") || msgs.endsWith(s": $name")

  describe("a Java collection/executor name on Concurrent") {
    Seq(
      "ch.take()" -> "receive",
      "ch.put(1)" -> "send",
      "ch.offer(1)" -> "trySend",
      "pool.shutdown()" -> "close",
      "pool.shutdownNow()" -> "close"
    ).foreach { case (call, expected) =>
      it(s"hints at $expected for $call") {
        val msgs = messagesOf(program(call))
        assert(hinted(msgs, expected), s"expected $expected, got: $msgs")
      }
    }

    it("the suggested names compile") {
      assert(messagesOf(program("ch.send(1)\nprintln(ch.receive())\nprintln(ch.trySend(2))\npool.close()")).isEmpty)
    }

    it("leaves the same name on another class alone") {
      val msgs = messagesOf("class Foo { public: def this {} }\nnew Foo().take()\n")
      assert(!hinted(msgs, "receive"), msgs)
    }
  }
}
