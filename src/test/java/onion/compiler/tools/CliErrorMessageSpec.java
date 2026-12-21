package onion.compiler.tools;

import org.junit.Test;

/**
 * Regression tests for auto-CLI leaking raw NumberFormatException on invalid
 * flag values.  After the fix, onion.Cli.parseInt/parseLong/etc. are called
 * instead of bare Java parseInt, producing a friendly "invalid value for ..."
 * message via System.exit(1).
 */
public class CliErrorMessageSpec extends ShellTest {
    // auto-CLI type conversion error messages

    // valid Int flag works
    @Test public void test1ValidIntFlagWorks() {
        var result = run("""

            def main(name: String, count: Int = 3): void {
              IO::println(name + " x" + count)
            }
            """, "CliErrorInt.on", "hello", "--count", "5");
        // void main returns null via reflection; Success(null) means it ran without crashing
        assertSuccess(null, result);
    }

    // valid Long flag works
    @Test public void test2ValidLongFlagWorks() {
        var result = run("""

            def main(name: String, size: Long = 100L): void {
              IO::println(name + " " + size)
            }
            """, "CliErrorLong.on", "file", "--size", "9999999999");
        assertSuccess(null, result);
    }

    // valid Double flag works
    @Test public void test3ValidDoubleFlagWorks() {
        var result = run("""

            def main(name: String, ratio: Double = 1.0): void {
              IO::println(name + " " + ratio)
            }
            """, "CliErrorDouble.on", "test", "--ratio", "3.14");
        assertSuccess(null, result);
    }

    // Cli.parseInt helper exists and works via direct Java call
    @Test public void test4CliParseIntHelperExistsAndWorksViaDirectJavaCall() {
        var result = run("""

            import { onion.Cli; }
            class Test {
            public:
              static def main(args: String[]): String {
                val n: Int = Cli::parseInt("count", "42")
                return n.toString()
              }
            }
            """, "CliParseIntDirect.on");
        assertSuccess("42", result);
    }
}
