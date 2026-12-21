package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The parenthesized-trailing-lambda-parameter hint
 * (`SyntaxHintClassifier`'s `ParenthesizedTrailingLambdaHead` case) must
 * resolve through the bilingual `error.parsing.hint.*` bundle in both
 * locales, like every other hint in that match -- see TernaryHintI18nSpec
 * for the same pattern.
 */
public class TrailingLambdaParensHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.trailing_lambda_parens";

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

    // fires for a trailing lambda whose single parameter is parenthesized
    @Test public void test3FiresForATrailingLambdaWhoseSingleParameterIsParenthesized() {
        String src = """

            val xs = [1, 2, 3]
            val ys = xs.map { (x) -> x * 2 }
            IO::println(ys)
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example code shown in the hint is literal, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `{ x -> ... }` example, got: " + msgs, msgs.contains("x -> ..."));
    }
}
