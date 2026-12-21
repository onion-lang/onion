package onion.compiler.tools;

import org.junit.Test;

/**
 * A user-defined top-level `def main(args: String[])` must be used as the entry
 * point, not collide with the synthesized main (previously E0010).
 */
public class TopLevelMainSpec extends ShellTest {
    // top-level def main

    // is used as the entry point
    @Test public void test1IsUsedAsTheEntryPoint() {
        var r = run("def main(args: String[]): Int { return 7 }", "None");
        assertSuccess(7, r);
    }

    // receives the program arguments
    @Test public void test2ReceivesTheProgramArguments() {
        var r = run("""

            def main(args: String[]): Int {
              var total: Int = 0
              foreach a: String in args { total = total + a.length() }
              return total
            }
            """, "None", "aa", "bbb");
        assertSuccess(5, r);
    }

    // does not break plain top-level scripts
    @Test public void test3DoesNotBreakPlainTopLevelScripts() {
        // No user main: the synthesized void main runs the top-level statements.
        var r = run("IO::println(\"x\")\n1 + 2", "None");
        assertSuccess(null, r);
    }
}
