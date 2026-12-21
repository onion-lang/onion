package onion.compiler.tools;

import org.junit.Test;

/**
 * Onion's `for` loop is never parenthesized (`for var i: Int = 0; i < 10; i++ { ... }`),
 * unlike the C/Java/JS `for (init; cond; step) { ... }` form. `for` is a real keyword, so
 * the parser consumes it and then tries to parse the `(` as the start of a parenthesized
 * initializer expression -- it trips several tokens later (on the identifier after the
 * type name, or similar), never mentioning that `for` itself takes no parens.
 */
public class CStyleForLoopHintSpec extends ShellTest {
    // C-style for loop

    // hints at the unparenthesized form for `for (int i = 0; i < 10; i++)`
    @Test public void test1HintsAtTheUnparenthesizedFormForForIntI0I10I() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                for (int i = 0; i < 10; i++) {
                  IO::println(i)
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning the unparenthesized form, got: " + msgs, msgs.contains("for var i"));
    }

    // hints for a for loop with only whitespace between `for` and `(`
    @Test public void test2HintsForAForLoopWithOnlyWhitespaceBetweenForAnd() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                for   (var i = 0; i < 10; i = i + 1) {
                  IO::println(i)
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning the unparenthesized form, got: " + msgs, msgs.contains("for var i"));
    }

    // does not fire for the correct unparenthesized for loop
    @Test public void test3DoesNotFireForTheCorrectUnparenthesizedForLoop() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                for var i: Int = 0; i < 10; i++ {
                  IO::println(i)
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for a correct for loop, got: " + msgs, msgs.isEmpty());
    }
}
