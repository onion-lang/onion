package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The trailing-lambda arrow used to be `=>`; it is `->` now, the same as every
 * other arrow in the language (`SyntaxHintClassifier`'s `OldArrowTrailingLambdaHead`
 * case). The functional behavior is covered by TrailingLambdaParenHintSpec, but
 * like every other hint in that match, the message must also resolve through
 * the bilingual `error.parsing.hint.*` bundle in both locales; see
 * OldForInHintI18nSpec for the motivating regression.
 */
public class OldTrailingArrowHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.old_trailing_arrow";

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

    // fires for a trailing lambda still using the old `=>`
    @Test public void test3FiresForATrailingLambdaStillUsingTheOld() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): Int {
                val xs = [1, 2, 3].filter { x => x > 1 }
                return 0
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example code shown in the hint is literal, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `{ x -> ... }` example, got: " + msgs, msgs.contains("{ x -> ... }"));
    }
}
