package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The `catch (e: Exception) { }` hint (`SyntaxHintClassifier`'s parenthesized-catch
 * case in Parsing.scala) must resolve in both locale bundles, with the Japanese
 * entry actually written in Japanese rather than falling back to English.
 */
public class CatchParensHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.catch_parens";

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
}
