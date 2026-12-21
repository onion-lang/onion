package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Python/Rust/TypeScript-style `-> Type` return-type-arrow hint
 * (`SyntaxHintClassifier`'s `PythonStyleReturnArrow` case) must resolve
 * through the bilingual `error.parsing.hint.*` bundle in both locales, like
 * every other hint in that match -- see GuardElseHintI18nSpec for the same
 * pattern.
 */
public class PythonStyleReturnArrowHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.python_style_return_arrow";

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

    // fires for a `def bar(x: Int) -> Int { ... }` return-type arrow
    @Test public void test3FiresForADefBarXIntIntReturnTypeArrow() {
        String src = "def bar(x: Int) -> Int { yield x }\n";
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted method name/return type are literal source text,
        // identical in both bundles, so this assertion holds regardless of the
        // JVM's default locale.
        assertTrue("expected the hint's colon-return-type example, got: " + msgs, msgs.contains("def bar(...): Int"));
    }
}
