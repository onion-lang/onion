package onion.compiler.tools;

import org.junit.Test;

/**
 * Onion has no Python/Ruby-style `not` operator for boolean negation --
 * conditions are negated with `!`. `not` isn't a keyword in Onion, so it
 * parses as a bare identifier-reference expression and the parser actually
 * trips on whatever follows it, never on `not` itself.
 */
public class NotOperatorHintSpec extends ShellTest {
    // not operator

    // hints at ! for a Python-style `not` in an if condition
    @Test public void test1HintsAtForAPythonStyleNotInAnIfCondition() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val done = false
                if not done {
                  IO::println("not done")
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning !, got: " + msgs, msgs.contains("!"));
        org.junit.Assert.assertTrue("expected the hint to name not, got: " + msgs, msgs.contains("not"));
    }

    // hints at ! for a Python-style `not` in a while condition
    @Test public void test2HintsAtForAPythonStyleNotInAWhileCondition() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val empty = true
                while not empty {
                  IO::println("looping")
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning !, got: " + msgs, msgs.contains("!"));
        org.junit.Assert.assertTrue("expected the hint to name not, got: " + msgs, msgs.contains("not"));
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
        org.junit.Assert.assertFalse("hint should not fire without a `not`, got: " + msgs, msgs.contains("not"));
    }
}
