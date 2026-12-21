package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The JS-style-`const` hint (`SyntaxHintClassifier`'s `"const"` case) must
 * resolve through the bilingual `error.parsing.hint.*` bundle in both
 * locales, like every other hint in that match -- see
 * JavaStyleImplementsHintI18nSpec for the same pattern.
 */
public class JsStyleConstHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.js_style_const";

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

    // fires for a JS-style `const x: Int = 5` declaration
    @Test public void test3FiresForAJSStyleConstXInt5Declaration() {
        String src = """

            const x: Int = 5
            IO::println(x)
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example code shown in the hint is literal, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `val name: Type = value` example, got: " + msgs, msgs.contains("val name: Type = value"));
    }
}
