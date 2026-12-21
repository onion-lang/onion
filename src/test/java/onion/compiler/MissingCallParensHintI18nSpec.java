package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The missing-call-parentheses hint (`SyntaxHintClassifier`'s bottom-of-chain
 * bare-adjacent-tokens case) must resolve through the bilingual
 * `error.parsing.hint.*` bundle in both locales, like every other hint in
 * that match -- see DollarSigilHintI18nSpec for the same pattern.
 */
public class MissingCallParensHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.missing_call_parens";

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

    // fires for a call written without parentheses
    @Test public void test3FiresForACallWrittenWithoutParentheses() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): Int {
                foo bar
                return 0
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example code shown in the hint is literal, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's foo(...) example, got: " + msgs, msgs.contains("foo(...)"));
    }
}
