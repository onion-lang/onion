package onion.compiler.tools;

import org.junit.Test;

/**
 * A Java/Python/JS-style `for (a, b) in xs { ... }` (or unparenthesized
 * `for a, b in xs { ... }`) loop, meant to destructure map entries or iterate
 * a collection. Onion's `for` never destructures or iterates directly -- that
 * is `foreach`'s job -- but the comma inside the parens makes the parser trip
 * on it while still trying to read a C-style `for (init; cond; step)` clause,
 * so without a dedicated hint the line falls through to the generic
 * C-style-`for` hint, which recommends a numeric-index rewrite that has
 * nothing to do with the actual mistake.
 */
public class ForEachDestructureHintSpec extends ShellTest {
    // `for (a, b) in xs` destructuring mistake

    // hints at `foreach (k, v) in m` for the parenthesized form
    @Test public void test1HintsAtForeachKVInMForTheParenthesizedForm() {
        var msgs = messages("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val m = ["a": 1, "b": 2]
                for (k, v) in m {
                  IO::println(k)
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `foreach (k, v) in m`, got: " + msgs, msgs.contains("foreach (k, v) in m"));
    }

    // hints at `foreach (k, v) in m` for the unparenthesized form
    @Test public void test2HintsAtForeachKVInMForTheUnparenthesizedForm() {
        var msgs = messages("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val m = ["a": 1, "b": 2]
                for k, v in m {
                  IO::println(k)
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `foreach (k, v) in m`, got: " + msgs, msgs.contains("foreach (k, v) in m"));
    }

    // does not fire for the correct `foreach (k, v) in m` form
    @Test public void test3DoesNotFireForTheCorrectForeachKVInMForm() {
        var msgs = messages("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val m = ["a": 1, "b": 2]
                foreach (k, v) in m {
                  IO::println(k)
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for the correct `foreach` form, got: " + msgs, msgs.isEmpty());
    }

    // still hints at the C-style rewrite for a real `for (init; cond; step)` loop
    @Test public void test4StillHintsAtTheCStyleRewriteForARealForInitCondStepLoop() {
        var msgs = messages("""

            class Test {
            public:
              static def main(args: String[]): Int {
                for (int i = 0; i < 10; i++) {
                  IO::println(i)
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected the C-style `for` hint to still fire, got: " + msgs, msgs.contains("for var i"));
    }
}
