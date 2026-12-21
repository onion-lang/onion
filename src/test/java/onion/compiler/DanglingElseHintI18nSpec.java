package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The dangling-`else`-with-no-matching-`if` hint (`SyntaxHintClassifier`'s
 * bare `"else"` case) must resolve through the bilingual
 * `error.parsing.hint.*` bundle in both locales, like every other hint in
 * that match -- see TernaryHintI18nSpec for the same pattern.
 */
public class DanglingElseHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.dangling_else";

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

    // fires for an `else` with no matching preceding `if`
    @Test public void test3FiresForAnElseWithNoMatchingPrecedingIf() {
        String src = """

            val x = 5
            else {
              IO::println(x)
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // Unlike TernaryHintI18nSpec's literal code example, this hint's explanation is
        // ordinary prose, and the Japanese bundle translates it in full -- so an English
        // phrase like "only `if` takes an `else`" is not actually present under a
        // Japanese-locale JVM. The backticked tokens themselves are the one part left
        // untranslated in both bundles, so assert on those instead.
        assertTrue("expected the hint to mention `else`, got: " + msgs, msgs.contains("`else`"));
        assertTrue("expected the hint to mention `if`, got: " + msgs, msgs.contains("`if`"));
    }
}
