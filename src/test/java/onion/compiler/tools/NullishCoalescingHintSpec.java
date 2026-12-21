package onion.compiler.tools;

import org.junit.Test;

/**
 * Onion has no JS/TS/Kotlin-style `??` nullish-coalescing operator. Without a
 * dedicated hint, a lone `?` reuses the ternary-operator hint (`if`/`else`),
 * which is the wrong fix here -- the actual replacement is the Elvis
 * operator `?:`.
 */
public class NullishCoalescingHintSpec extends ShellTest {
    // nullish-coalescing operator

    // hints that Onion has no ?? operator, not the ternary hint
    @Test public void test1HintsThatOnionHasNoOperatorNotTheTernaryHint() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val a: Int? = null
                val b: Int = a ?? 5
                return b
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning the Elvis operator, got: " + msgs, msgs.contains("?:"));
        org.junit.Assert.assertFalse("expected the ternary hint not to fire instead, got: " + msgs, msgs.contains("if cond"));
    }
}
