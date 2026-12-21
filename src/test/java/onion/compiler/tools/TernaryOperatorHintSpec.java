package onion.compiler.tools;

import org.junit.Test;

/**
 * Onion has no `cond ? a : b` ternary operator — `if`/`else` is a statement,
 * not an expression, so the fix is a differently-shaped rewrite rather than a
 * one-token swap. Without a hint, `?` fails with an expected-token dump that
 * never says the operator doesn't exist.
 */
public class TernaryOperatorHintSpec extends ShellTest {
    // ternary operator

    // hints that Onion has no ?: operator
    @Test public void test1HintsThatOnionHasNoOperator() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val x = 5
                val y = (x > 3) ? 1 : 0
                return y
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning if/else, got: " + msgs, msgs.contains("if"));
        org.junit.Assert.assertTrue("expected the hint to name the ternary operator, got: " + msgs, msgs.contains("?"));
    }
}
