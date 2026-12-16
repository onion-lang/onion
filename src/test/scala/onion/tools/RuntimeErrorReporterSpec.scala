package onion.tools

import org.scalatest.funspec.AnyFunSpec

/**
 * Runtime errors are presented like diagnostics (issue #450): the position the user
 * can act on, frames they actually wrote, a name in the language's own vocabulary, and
 * an escape hatch to the untouched JVM trace.
 */
class RuntimeErrorReporterSpec extends AnyFunSpec {

  /** A throwable carrying a stack trace shaped like a real compiled script's. */
  private def withTrace(t: Throwable, frames: (String, String, String, Int)*): Throwable = {
    t.setStackTrace(frames.map { case (cls, method, file, line) =>
      new StackTraceElement(cls, method, file, line)
    }.toArray)
    t
  }

  private val scriptFrames = Seq(
    ("aMain", "main", "a.on", 2),
    ("aMain", "start", "a.on", 1),      // synthesized wrapper
    ("aMain", "main", "a.on", -1),      // synthesized entry, no position
    ("jdk.internal.reflect.DirectMethodHandleAccessor", "invoke", "X.java", 104),
    ("java.lang.reflect.Method", "invoke", "Method.java", 565)
  )

  describe("what the user is shown") {
    it("leads with the position of the first frame they wrote") {
      val out = RuntimeErrorReporter.render(
        withTrace(new ArithmeticException("/ by zero"), scriptFrames: _*), "a.on")
      assert(out.startsWith("a.on:2: error:"), out)
    }

    it("names the failure in the language's vocabulary, not the JVM class") {
      val out = RuntimeErrorReporter.render(
        withTrace(new ArithmeticException("/ by zero"), scriptFrames: _*), "a.on")
      // The name is localized, so assert on what is locale-independent: the JVM class
      // name must NOT appear, and the headline must be the resolved message.
      assert(!out.contains("ArithmeticException"), out)
      assert(out.contains(onion.compiler.toolbox.Message("runtime.divisionByZero")), out)
    }

    it("does not repeat the JVM message when the headline already says it") {
      val out = RuntimeErrorReporter.render(
        withTrace(new ArithmeticException("/ by zero"), scriptFrames: _*), "a.on")
      assert(!out.contains("/ by zero"), out)
    }

    it("keeps a JVM message that adds information") {
      val out = RuntimeErrorReporter.render(
        withTrace(new ArrayIndexOutOfBoundsException("Index 5 out of bounds for length 2"),
          ("bMain", "main", "b.on", 3)), "b.on")
      assert(out.contains(onion.compiler.toolbox.Message("runtime.arrayIndexOutOfRange")), out)
      assert(out.contains("Index 5 out of bounds for length 2"), out)
    }

    it("hides synthesized wrappers and everything below the launcher") {
      val out = RuntimeErrorReporter.render(
        withTrace(new ArithmeticException("/ by zero"), scriptFrames: _*), "a.on")
      assert(!out.contains("start"), out)
      assert(!out.contains("DirectMethodHandleAccessor"), out)
      assert(!out.contains("Method.java"), out)
    }

    it("shows the call path, capped, saying how many were dropped") {
      val deep = (1 to 40).map(i => ("cMain", if (i % 2 == 0) "g" else "f", "c.on", i % 2 + 1))
      val out = RuntimeErrorReporter.render(
        withTrace(new StackOverflowError(), deep: _*), "c.on")
      // "called from"/"more frames" are localized, so assert on structure: the path is
      // present, capped at 10 lines, and the count of elided frames (40 given, 1 is the
      // headline, 10 shown => 29) appears somewhere.
      val pathLines = out.linesIterator.count(l => l.startsWith("  ") && l.contains("c.on:"))
      assert(pathLines == 10, s"expected the path capped at 10, got $pathLines:\n$out")
      assert(out.contains("29"), s"expected the elided-frame count:\n$out")
    }

    it("names a default argument's frame by its method, never the synthesized name (#2548)") {
      val out = RuntimeErrorReporter.render(
        withTrace(new RuntimeException("bad default"),
          ("A", "boom", "d.on", 4),
          ("A", "f$default$1$A", "d.on", 5),
          ("dMain", "main", "d.on", 7)), "d.on")
      assert(!out.contains("$default$"), out)
      assert(out.contains("d.on:5 (f)"), out)
    }

    it("explains a stack overflow instead of just naming it") {
      val out = RuntimeErrorReporter.render(
        withTrace(new StackOverflowError(), ("cMain", "f", "c.on", 1)), "c.on")
      // The note's wording is localized; assert it is present and non-empty rather
      // than matching English text (the trap CLAUDE.md warns about).
      assert(out.contains("note:"), out)
      assert(out.linesIterator.exists(l => l.trim.startsWith("note:") && l.trim.length > 20), out)
    }

    it("points at --stacktrace") {
      val out = RuntimeErrorReporter.render(
        withTrace(new RuntimeException("boom"), ("aMain", "main", "a.on", 2)), "a.on")
      assert(out.contains("--stacktrace"), out)
    }
  }

  describe("a failed assertion (FRICTION F12)") {
    // A top-level statement runs inside the synthesized `start`; for `Assert::isTrue(...)`
    // written at the top level, that frame is the only one of the user's.
    val topLevelAssert = Seq(
      ("onion.Assert", "isTrue", "Assert.java", 106),
      ("onion.Assert", "isTrue", "Assert.java", 97),
      ("tMain", "start", "t.on", 3),
      ("tMain", "main", "t.on", -1),
      ("java.lang.reflect.Method", "invoke", "Method.java", 565)
    )

    it("is reported at the line of a top-level Assert:: call") {
      val out = RuntimeErrorReporter.render(
        withTrace(new AssertionError("Expected true but was false"), topLevelAssert: _*), "t.on")
      assert(out.startsWith("t.on:3: error: AssertionError: Expected true but was false"), out)
      assert(!out.contains(onion.compiler.toolbox.Message("runtime.noUserFrames")), out)
      assert(!out.contains("Assert.java"), out)
    }

    it("is reported at the assertion inside a function, never at the start wrapper") {
      val out = RuntimeErrorReporter.render(
        withTrace(new AssertionError("Expected <3> but was <2>"),
          ("onion.Assert", "equals", "Assert.java", 30),
          ("tMain", "check", "t.on", 2),
          ("tMain", "start", "t.on", 5)), "t.on")
      assert(out.startsWith("t.on:2: error:"), out)
      assert(!out.contains("start"), out)
    }

    it("exposes the same position to `onion test`") {
      val t = withTrace(new AssertionError("x"), topLevelAssert: _*)
      val f = RuntimeErrorReporter.firstUserFrame(t)
      assert(f.map(x => (x.getFileName, x.getLineNumber)).contains(("t.on", 3)))
    }

    it("shows the source line when the frame is in the script being run") {
      val dir = java.nio.file.Files.createTempDirectory("onion-rer")
      val script = dir.resolve("s.on")
      java.nio.file.Files.writeString(script, "println(\"a\")\nval x = 2\nAssert::isTrue(x == 3)   \n")
      val out = RuntimeErrorReporter.render(
        withTrace(new AssertionError("Expected true but was false"),
          ("onion.Assert", "isTrue", "Assert.java", 106), ("sMain", "start", "s.on", 3)),
        script.toString)
      assert(out.linesIterator.toSeq.lift(1).contains("  3 | Assert::isTrue(x == 3)"), out)
    }

    it("shows no source line for a file it cannot find") {
      val out = RuntimeErrorReporter.render(
        withTrace(new AssertionError("x"), ("qMain", "start", "q.on", 3)), "no/such/q.on")
      assert(!out.contains(" | "), out)
    }
  }

  describe("failures with nothing of the user's in the trace") {
    it("falls back to the script name and says why there is no position") {
      val out = RuntimeErrorReporter.render(
        withTrace(new RuntimeException("internal"),
          ("java.util.ArrayList", "get", "ArrayList.java", 10)), "z.on")
      assert(out.startsWith("z.on: error:"), out)
      assert(out.contains("note:"), out)
    }
  }

  describe("an exception with no friendly name") {
    it("uses the simple class name rather than inventing one") {
      class WeirdProblem(msg: String) extends RuntimeException(msg)
      val out = RuntimeErrorReporter.render(
        withTrace(new WeirdProblem("odd"), ("aMain", "main", "a.on", 5)), "a.on")
      assert(out.contains("WeirdProblem"), out)
      assert(out.contains("odd"), out)
    }
  }

  describe("a null message about an unnamed value (#3104)") {
    it("drops the JVM's slot name, which points at nothing in the source") {
      val npe = new NullPointerException("Cannot invoke \"P.a()\" because \"<local4>\" is null")
      val out = RuntimeErrorReporter.render(withTrace(npe, scriptFrames: _*), "a.on")
      assert(!out.contains("<local4>"), out)
      assert(out.contains("Cannot invoke \"P.a()\""), out)
    }

    it("keeps a name the user wrote") {
      val npe = new NullPointerException("Cannot invoke \"String.length()\" because \"s\" is null")
      val out = RuntimeErrorReporter.render(withTrace(npe, scriptFrames: _*), "a.on")
      assert(out.contains("because \"s\" is null"), out)
    }
  }
}
