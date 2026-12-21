package onion.compiler.tools;

import org.junit.Test;

/**
 * A Java-style parenthesized `catch (e: Exception) { }` clause. `catch` is a
 * real keyword in Onion, but its binding is never parenthesized, so the parser
 * expects the variable name directly after `catch` and trips on the `(` with an
 * expected-token dump that never mentions the actual mistake.
 */
public class CatchParensHintSpec extends ShellTest {
    // parenthesized catch clause

    // hints at the unparenthesized form for `catch (e: Exception) { }`
    @Test public void test1HintsAtTheUnparenthesizedFormForCatchEException() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                try {
                  IO::println("hi")
                } catch (e: Exception) {
                  IO::println("caught")
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint showing the unparenthesized form, got: " + msgs, msgs.contains("catch e: Exception"));
        org.junit.Assert.assertTrue("expected the hint to name the mistaken form, got: " + msgs, msgs.contains("catch (e: Exception)"));
    }

    // does not fire for the correct unparenthesized form
    @Test public void test2DoesNotFireForTheCorrectUnparenthesizedForm() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                try {
                  IO::println("hi")
                } catch e: Exception {
                  IO::println("caught")
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for valid syntax, got: " + msgs, msgs.isEmpty());
    }
}
