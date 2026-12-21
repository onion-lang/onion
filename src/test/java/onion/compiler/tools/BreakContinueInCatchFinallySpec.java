package onion.compiler.tools;

import org.junit.Test;

/**
 * `break`/`continue` inside a `catch` block share the same `finallyStack` unwind
 * machinery (`emitBreak`/`emitContinue` in `ControlFlowEmitter`) already exercised for
 * a `catch` that `return`s (`FinallyOnReturnSpec`) or throws (`CatchThrowsFinallySpec`).
 * This locks in that a `break`/`continue` taken from inside a catch block still runs
 * that try statement's own `finally` -- exactly once -- before unwinding to the loop,
 * both with and without a resourced try (JLS 14.20.2 / 14.20.3.1).
 */
public class BreakContinueInCatchFinallySpec extends ShellTest {
    private static final String log = "class Log { public: static var s: String = \"\" }\n";

    // runs finally once when a break inside a catch exits the loop
    @Test public void test1RunsFinallyOnceWhenABreakInsideACatchExitsTheLoop() {
        assertSuccess("catch|fin", run(log + "def f(): void { while true { try { throw new RuntimeException(\"x\") } catch e: RuntimeException { Log::s = Log::s + \"catch\"\n break } finally { Log::s = Log::s + \"|fin\" } } }\n" + "def main(args: String[]): String { f()\n return Log::s }", "None"));
    }

    // runs finally each iteration when a continue inside a catch restarts the loop
    @Test public void test2RunsFinallyEachIterationWhenAContinueInsideACatchRestartsTheLoop() {
        assertSuccess("catch1|fin1catch2|fin2", run(log + "def f(): void { var i = 0\n while i < 2 { i = i + 1\n try { throw new RuntimeException(\"x\") } catch e: RuntimeException { Log::s = Log::s + \"catch\" + i\n continue } finally { Log::s = Log::s + \"|fin\" + i } } }\n" + "def main(args: String[]): String { f()\n return Log::s }", "None"));
    }

    // closes the resource before running finally when a break inside a catch exits a resourced try
    @Test public void test3ClosesTheResourceBeforeRunningFinallyWhenABreakInsideACatchExitsAResourcedTry() {
        assertSuccess("close|catch|fin", run("import { java.lang.AutoCloseable; }\n" + "class R conforms AutoCloseable { public: def this { }\n def close(): void { Log::s = Log::s + \"close\" } }\n" + log + "def f(): void { while true { try (val r = new R()) { throw new RuntimeException(\"x\") } catch e: RuntimeException { Log::s = Log::s + \"|catch\"\n break } finally { Log::s = Log::s + \"|fin\" } } }\n" + "def main(args: String[]): String { f()\n return Log::s }", "None"));
    }
}
