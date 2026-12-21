package onion.compiler.tools;

import org.junit.Test;

/**
 * `foreach` never parentheses a single loop variable -- `foreach x: Type in xs { ... }` --
 * parentheses are reserved for the two-variable map-destructuring form,
 * `foreach (k, v) in map { ... }`. Writing the Java/Kotlin/JS-style
 * `foreach (x in xs) { ... }` makes the parser take the map-destructuring
 * branch, consume `x` as the key, and then trip on `in` expecting a `,` --
 * which used to surface the unrelated `old_for_in` ("use a C-style loop")
 * hint, even though the fix here is simply to use `foreach` correctly.
 */
public class ForeachParensHintSpec extends ShellTest {
    // foreach with parenthesized single variable

    // hints at the correct foreach forms instead of the old-style for-in hint
    @Test public void test1HintsAtTheCorrectForeachFormsInsteadOfTheOldStyleForInHint() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val xs = [1, 2, 3]
                foreach (x in xs) {
                  IO::println(x)
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected the hint to mention foreach, got: " + msgs, msgs.contains("foreach"));
        org.junit.Assert.assertFalse("hint should not fall back to the for-in advice, got: " + msgs, msgs.contains("for var i"));
    }

    // does not fire for the valid two-variable map-destructuring form
    @Test public void test2DoesNotFireForTheValidTwoVariableMapDestructuringForm() {
        var msgs = messages("""

            class Main {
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
        org.junit.Assert.assertTrue("expected no errors for valid foreach, got: " + msgs, msgs.isEmpty());
    }

    // still hints at a C-style loop for the unrelated old `for x in xs` mistake
    @Test public void test3StillHintsAtACStyleLoopForTheUnrelatedOldForXInXsMistake() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val xs = [1, 2, 3]
                for x in xs {
                  IO::println(x)
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected the old for-in hint to still fire, got: " + msgs, msgs.contains("for var i"));
    }
}
