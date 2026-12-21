package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The `??` nullish-coalescing hint (`SyntaxHintClassifier`'s `"?"` case,
 * ahead of the plain ternary fallback) must resolve through the bilingual
 * `error.parsing.hint.*` bundle in both locales, like every other hint in
 * that match -- see TernaryHintI18nSpec for the same pattern.
 */
public class NullishCoalescingHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.nullish_coalescing";

    // resolves in the English bundle
    @Test public void test1ResolvesInTheEnglishBundle() {
        assertTrue(EN.getString(KEY).contains("Hint:"));
    }

    // resolves in the Japanese bundle with actual Japanese text
    @Test public void test2ResolvesInTheJapaneseBundleWithActualJapaneseText() {
        String text = JA.getString(KEY);
        assertTrue("expected a Japanese hint, got: " + text, text.contains("ヒント"));
        assertFalse("hint leaked untranslated English, got: " + text, text.contains("Hint:"));
        assertNotEquals(EN.getString(KEY), text);
    }

    // fires for a JS/TS/Kotlin-style `a ?? b` nullish-coalescing expression
    @Test public void test3FiresForAJSTSKotlinStyleABNullishCoalescingExpression() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val a: Int? = null
                val b: Int = a ?? 5
                IO::println(b)
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The hint text is identical in both bundles' example code, so this
        // assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's Elvis-operator example, got: " + msgs, msgs.contains("a ?: b"));
    }
}
