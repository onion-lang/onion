package onion.compiler.tools;

import org.junit.Test;

/**
 * Onion has no `switch` statement -- `select` covers the same ground. `switch`
 * isn't a keyword in Onion, so it parses as a bare identifier reference and the
 * parser actually trips on whatever follows it (the condition, or the `{` of a
 * parenthesized condition), never mentioning `select`.
 */
public class SwitchStatementHintSpec extends ShellTest {
    // switch statement

    // hints at select for an unparenthesized switch
    @Test public void test1HintsAtSelectForAnUnparenthesizedSwitch() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val x = 1
                switch x {
                case 1: IO::println("one")
                else: IO::println("other")
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning select, got: " + msgs, msgs.contains("select"));
        org.junit.Assert.assertTrue("expected the hint to name switch, got: " + msgs, msgs.contains("switch"));
    }

    // hints at select for a parenthesized switch
    @Test public void test2HintsAtSelectForAParenthesizedSwitch() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val x = 1
                switch (x) {
                case 1: IO::println("one")
                else: IO::println("other")
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning select, got: " + msgs, msgs.contains("select"));
        org.junit.Assert.assertTrue("expected the hint to name switch, got: " + msgs, msgs.contains("switch"));
    }

    // does not fire for an unrelated bare-identifier-statement typo
    @Test public void test3DoesNotFireForAnUnrelatedBareIdentifierStatementTypo() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                foo bar
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertFalse("hint should not fire without a leading `switch`, got: " + msgs, msgs.contains("select"));
    }
}
