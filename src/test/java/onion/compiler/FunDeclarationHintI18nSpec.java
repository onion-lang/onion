package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The `fun`/`func`/`fn`/`function`-keyword hint (`SyntaxHintClassifier`'s
 * `FunDeclaration` case) must resolve through the bilingual
 * `error.parsing.hint.*` bundle in both locales, like every other hint in
 * that match -- see JsStyleLetHintI18nSpec for the same pattern.
 */
public class FunDeclarationHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.fun_declaration";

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

    // fires for a Kotlin/Rust/JS-style `fun add(x, y)` declaration
    @Test public void test3FiresForAKotlinRustJSStyleFunAddXYDeclaration() {
        String src = """

            fun add(x: Int, y: Int): Int {
              return x + y
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example code shown in the hint is literal, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `def name(...): ReturnType` example, got: " + msgs, msgs.contains("def name(...): ReturnType"));
    }
}
