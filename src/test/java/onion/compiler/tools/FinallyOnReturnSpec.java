package onion.compiler.tools;

import org.junit.Test;

/**
 * A `finally` block runs on every exit path of the try/catch it guards, including
 * `return`, `break`, and `continue` (these used to skip it, silently dropping
 * cleanup). Observed through a static field the blocks append to, returned by main.
 */
public class FinallyOnReturnSpec extends ShellTest {
    private static final String log = "class Log { public: static var s: String = \"\" }\n";

    // runs finally when the try returns
    @Test public void test1RunsFinallyWhenTheTryReturns() {
        assertSuccess("try|fin", run(log + "def f(): void { try { Log::s = Log::s + \"try\"\n return } finally { Log::s = Log::s + \"|fin\" } }\ndef main(args: String[]): String { f()\n return Log::s }", "None"));
    }

    // runs finally when a catch returns
    @Test public void test2RunsFinallyWhenACatchReturns() {
        assertSuccess("catch|fin", run(log + "def f(): void { try { throw new RuntimeException(\"x\") } catch e: Exception { Log::s = Log::s + \"catch\"\n return } finally { Log::s = Log::s + \"|fin\" } }\ndef main(args: String[]): String { f()\n return Log::s }", "None"));
    }

    // runs finally when a break exits the try
    @Test public void test3RunsFinallyWhenABreakExitsTheTry() {
        assertSuccess("try|fin|after", run(log + "def main(args: String[]): String { while true { try { Log::s = Log::s + \"try\"\n break } finally { Log::s = Log::s + \"|fin\" } }\n Log::s = Log::s + \"|after\"\n return Log::s }", "None"));
    }

    // runs finally each iteration when continue restarts the loop
    @Test public void test4RunsFinallyEachIterationWhenContinueRestartsTheLoop() {
        assertSuccess("b1f1f2b3f3", run(log + "def main(args: String[]): String { var i = 0\n while i < 3 { i = i + 1\n try { if i == 2 { continue }\n Log::s = Log::s + \"b\" + i } finally { Log::s = Log::s + \"f\" + i } }\n return Log::s }", "None"));
    }

    // still runs finally on normal completion
    @Test public void test5StillRunsFinallyOnNormalCompletion() {
        assertSuccess("try|fin", run(log + "def main(args: String[]): String { try { Log::s = Log::s + \"try\" } finally { Log::s = Log::s + \"|fin\" }\n return Log::s }", "None"));
    }

    // lets a finally return override the try return
    @Test public void test6LetsAFinallyReturnOverrideTheTryReturn() {
        assertSuccess(2, run("def f(): Int { try { return 1 } finally { return 2 } }\ndef main(args: String[]): Int { return f() }", "None"));
    }
}
