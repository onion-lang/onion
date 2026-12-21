package onion.compiler.tools;

import org.junit.Test;

public class ArrayReceiverExtensionSpec extends ShellTest {
    private onion.tools.ShellOutcome run(String body) {
        return run("""

            extension String[] {
              def total(): Int = this.length
            }
            extension Int[] {
              def sum2(): Int = this[0] + this[1]
            }
            class Main {
            public:
              static def main(args: String[]): String {
            $body
              }
            }
            """.replace("$body", body), "None");
    }
    // extension on an array type

    // finds a String[] extension method
    @Test public void test1FindsAStringExtensionMethod() {
        assertSuccess("3", run("    val ss = new String[3]\n    return \"\" + ss.total()"));
    }

    // finds an Int[] extension method
    @Test public void test2FindsAnIntExtensionMethod() {
        assertSuccess("5", run("    val xs = new Int[2]\n    xs[0] = 2\n    xs[1] = 3\n    return \"\" + xs.sum2()"));
    }

    // does not apply a String[] extension to an Integer[]
    @Test public void test3DoesNotApplyAStringExtensionToAnInteger() {
        assertFailure(-1, run("    val xs = new Integer[2]\n    return \"\" + xs.total()"));
    }

    // does not apply an Int[] extension to a Long[]
    @Test public void test4DoesNotApplyAnIntExtensionToALong() {
        assertFailure(-1, run("    val xs = new Long[2]\n    return \"\" + xs.sum2()"));
    }
}
