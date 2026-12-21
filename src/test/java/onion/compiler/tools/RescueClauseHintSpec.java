package onion.compiler.tools;

import org.junit.Test;

/**
 * Onion has no Ruby-style `rescue` clause on a `try` block -- exceptions
 * are caught with `catch`. `rescue` isn't a keyword in Onion, so it parses
 * as a bare identifier-reference statement and the parser actually trips on
 * whatever follows it (the exception type or bound name), never on `rescue`
 * itself.
 */
public class RescueClauseHintSpec extends ShellTest {
    // rescue clause

    // hints at catch for a Ruby-style rescue chained onto the closing brace
    @Test public void test1HintsAtCatchForARubyStyleRescueChainedOntoTheClosingBrace() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                try {
                  IO::println("risky")
                } rescue e: Exception {
                  IO::println("caught")
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning catch, got: " + msgs, msgs.contains("catch"));
        org.junit.Assert.assertTrue("expected the hint to name rescue, got: " + msgs, msgs.contains("rescue"));
    }

    // does not fire for an unrelated bare-identifier-statement typo
    @Test public void test2DoesNotFireForAnUnrelatedBareIdentifierStatementTypo() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                foo bar
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertFalse("hint should not fire without a `rescue`, got: " + msgs, msgs.contains("rescue"));
    }

    // hints at catch when the closing brace is on the previous line
    @Test public void test3HintsAtCatchWhenTheClosingBraceIsOnThePreviousLine() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                try {
                  IO::println("risky")
                }
                rescue e: Exception {
                  IO::println("caught")
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning catch, got: " + msgs, msgs.contains("catch"));
        org.junit.Assert.assertTrue("expected the hint to name rescue, got: " + msgs, msgs.contains("rescue"));
    }

    // does not fire when `rescue` is merely an identifier elsewhere on the error line
    @Test public void test4DoesNotFireWhenRescueIsMerelyAnIdentifierElsewhereOnTheErrorLine() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                foo bar; val rescue = 1
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertFalse("hint should not fire for an unrelated `rescue` identifier, got: " + msgs, msgs.contains("rescue"));
        org.junit.Assert.assertTrue("expected the missing-call-parens hint instead, got: " + msgs, msgs.contains("foo(...)"));
    }
}
