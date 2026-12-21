package onion.compiler.tools;

import org.junit.Test;

/**
 * Onion has no Kotlin-style `when` expression -- `select` covers the same ground.
 * `when` IS reserved in Onion, but only as the case-guard keyword (`case p when
 * guard:`); using it to open a block at statement position trips the parser right
 * on the `when` token itself, with an expected-token dump that names whatever
 * would legally close the enclosing block instead, never mentioning `select`.
 */
public class WhenStatementHintSpec extends ShellTest {
    // when statement

    // hints at select for an unparenthesized when
    @Test public void test1HintsAtSelectForAnUnparenthesizedWhen() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val x = 1
                when x {
                case 1: IO::println("one")
                else: IO::println("other")
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning select, got: " + msgs, msgs.contains("select"));
        org.junit.Assert.assertTrue("expected the hint to name when, got: " + msgs, msgs.contains("when"));
    }

    // hints at select for a parenthesized when
    @Test public void test2HintsAtSelectForAParenthesizedWhen() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val x = 1
                when (x) {
                case 1: IO::println("one")
                else: IO::println("other")
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning select, got: " + msgs, msgs.contains("select"));
        org.junit.Assert.assertTrue("expected the hint to name when, got: " + msgs, msgs.contains("when"));
    }

    // does not fire for a legitimate case-guard `when`
    @Test public void test3DoesNotFireForALegitimateCaseGuardWhen() {
        var msgs = messages("""

            class Sample {
            public:
              def describe(x: Int): String = {
                select x {
                case n when n > 0: return "positive"
                else: return "other"
                }
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertFalse("hint should not fire for a valid case-guard when, got: " + msgs, msgs.contains("select"));
    }
}
