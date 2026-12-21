package onion.compiler.tools;

import org.junit.Test;

/**
 * A `synchronized` block releases its monitor on every exit path, including a
 * `return`/`break` out of the body (it used to skip monitorExit -> the codegen
 * threw IllegalMonitorStateException). A synchronized body that always returns is
 * also recognized as a terminal return (no false E0067).
 */
public class SynchronizedExitSpec extends ShellTest {

    // returns from inside a synchronized body without a monitor error
    @Test public void test1ReturnsFromInsideASynchronizedBodyWithoutAMonitorError() {
        assertSuccess(42, run("def f(): Int { synchronized(\"L\") { return 42 } }\ndef main(args: String[]): Int { return f() }", "None"));
    }

    // recognizes a synchronized-return as terminal (no false E0067)
    @Test public void test2RecognizesASynchronizedReturnAsTerminalNoFalseE0067() {
        assertSuccess(1, run("def f(x: Int): Int { synchronized(\"L\") { if x > 0 { return 1 } else { return 2 } } }\ndef main(args: String[]): Int { return f(5) }", "None"));
    }

    // still requires a return when the synchronized body does not return
    @Test public void test3StillRequiresAReturnWhenTheSynchronizedBodyDoesNotReturn() {
        assertFailure(-1, run("def f(): Int { synchronized(\"L\") { IO::println(\"x\") } }\ndef main(args: String[]): void { IO::println(f()) }", "None"));
    }

    // releases the monitor on break out of a synchronized in a loop
    @Test public void test4ReleasesTheMonitorOnBreakOutOfASynchronizedInALoop() {
        assertSuccess("done", run("def main(args: String[]): String { foreach x: Int in [1,2,3] { synchronized(\"L\") { if x == 2 { break } } }\n return \"done\" }", "None"));
    }
}
