package onion.compiler.tools

import onion.compiler.{OnionCompiler, CompilerConfig, StreamInputSource, CompilationOutcome}
import java.io.StringReader

/** A do-block step that is not a value of the monad has one code, E0118, whatever its type
 *  (#3411). It used to borrow E0040 (void) or E0005 (any other type) from the `bind` call
 *  the user never wrote. Asserts codes only, so it passes in every locale. */
class DoStepErrorCodeSpec extends AbstractShellSpec {
  private def codes(src: String): Seq[String] = {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "test.on"))) match {
      case CompilationOutcome.Failure(errs) => errs.flatMap(_.code)
      case _ => Seq.empty
    }
  }

  private val voidFn = "def f(): void { }\n"

  describe("a do-block step that is not a value of the monad") {
    it("is E0118 for a void value on the right of <-") {
      assert(codes(voidFn + "val r = do[Option] { x <- Option::some(1); y <- f(); yield x }\n") == Seq("E0118"))
    }
    it("is E0118 for an Int value on the right of <-") {
      assert(codes("val r = do[Option] { x <- 42; yield x }\n") == Seq("E0118"))
    }
    it("is E0118 for a bare void statement") {
      assert(codes(voidFn + "val r = do[Option] { x <- Option::some(1); f(); yield x }\n") == Seq("E0118"))
    }
    it("is E0118 for a bare Int statement") {
      assert(codes("val r = do[Option] { x <- Option::some(1); 42; yield x }\n") == Seq("E0118"))
    }
    it("leaves a user-written bind on a void value as E0040") {
      assert(codes(voidFn + "val x = f().bind((v) -> v)\n") == Seq("E0040"))
    }
  }
}
