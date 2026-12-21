package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for the line-oriented IO helpers added to `onion.IO` (auto-imported):
 * printLines, printAll, and flush. These are side-effecting `void` methods, so
 * the tests verify they compile and run cleanly (returning a computed value).
 * The stdin readers (readLines/eachLine/tryReadLong) are covered by piped
 * smoke tests rather than the shell harness, which does not feed stdin.
 */
public class IOEnrichedSpec extends ShellTest {
    private onion.tools.ShellOutcome runInt(String body) {
        return run("class Test {\npublic:\n  static def main(args: String[]): Int {\n" + body + "\n  }\n}\n", "IOEnriched.on");
    }
    // enriched IO output helpers

    // printLines prints each element and runs cleanly
    @Test public void test1PrintLinesPrintsEachElementAndRunsCleanly() {
        assertSuccess(3, runInt("val xs = [10, 20, 30]\n" + "IO::printLines(xs)\n" + "IO::flush()\n" + "return xs.size()"));
    }

    // printAll prints each argument and runs cleanly
    @Test public void test2PrintAllPrintsEachArgumentAndRunsCleanly() {
        assertSuccess(42, runInt("IO::printAll(\"a\", \"b\", \"c\")\n" + "return 42"));
    }
}
