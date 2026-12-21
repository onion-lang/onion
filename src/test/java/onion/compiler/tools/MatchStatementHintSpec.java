package onion.compiler.tools;

import org.junit.Test;

/**
 * Onion has no Rust/Scala/OCaml-style `match` expression -- `select` covers the
 * same ground. `match` isn't a keyword in Onion, so it parses as a bare
 * identifier reference and the parser actually trips on whatever follows it
 * (the scrutinee, or the `{` of a parenthesized scrutinee), never mentioning
 * `select`.
 */
public class MatchStatementHintSpec extends ShellTest {
    // match statement

    // hints at select for an unparenthesized match
    @Test public void test1HintsAtSelectForAnUnparenthesizedMatch() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val x = 1
                match x {
                case 1: IO::println("one")
                else: IO::println("other")
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning select, got: " + msgs, msgs.contains("select"));
        org.junit.Assert.assertTrue("expected the hint to name match, got: " + msgs, msgs.contains("match"));
    }

    // hints at select for a parenthesized match
    @Test public void test2HintsAtSelectForAParenthesizedMatch() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val x = 1
                match (x) {
                case 1: IO::println("one")
                else: IO::println("other")
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning select, got: " + msgs, msgs.contains("select"));
        org.junit.Assert.assertTrue("expected the hint to name match, got: " + msgs, msgs.contains("match"));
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
        org.junit.Assert.assertFalse("hint should not fire without a leading `match`, got: " + msgs, msgs.contains("select"));
    }
}
