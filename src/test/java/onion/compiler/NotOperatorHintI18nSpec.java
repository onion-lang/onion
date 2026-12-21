package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * A Python/Ruby-style `not` boolean negation in an `if`/`while`/`else if`
 * condition (`SyntaxHintClassifier`'s `NotOperatorCondition` case) must
 * resolve through the bilingual `error.parsing.hint.*` bundle in both
 * locales, like every other hint in that family -- see
 * NullishCoalescingHintI18nSpec for the same pattern with a zero-argument
 * hint. `not` isn't a keyword in Onion, so `if not ready { ... }` previously
 * fell through to the generic "a block is expected here" fallback, which
 * pointed nowhere near the actual mistake. Onion's negation is `!`.
 */
public class NotOperatorHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.not_operator";

    // resolves the key in the English bundle
    @Test public void test1ResolvesTheKeyInTheEnglishBundle() {
        assertTrue(EN.getString(KEY).contains("Hint:"));
    }

    // resolves the key in the Japanese bundle with actual Japanese text
    @Test public void test2ResolvesTheKeyInTheJapaneseBundleWithActualJapaneseText() {
        String text = JA.getString(KEY);
        assertTrue("expected a Japanese hint, got: " + text, text.contains("ヒント"));
        assertFalse("hint leaked untranslated English, got: " + text, text.contains("Hint:"));
        assertNotEquals(EN.getString(KEY), text);
    }

    // fires for a Python/Ruby-style `not` boolean negation in an `if` condition
    @Test public void test3FiresForAPythonRubyStyleNotBooleanNegationInAnIfCondition() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val ready: Boolean = false
                if not ready {
                  IO::println("not ready")
                }
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The hint's rewrite and mistake are both literal code examples,
        // identical in both bundles, so this assertion holds regardless of the
        // JVM's default locale.
        assertTrue("expected the hint's `!` rewrite, got: " + msgs, msgs.contains("if !condition"));
        assertTrue("expected the hint to echo the mistake shape, got: " + msgs, msgs.contains("if not condition"));
    }
}
