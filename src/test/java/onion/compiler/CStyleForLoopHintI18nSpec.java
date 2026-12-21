package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The C-style-for-loop hint (`SyntaxHintClassifier`'s `CStyleForLoop` case) must resolve
 * through the bilingual `error.parsing.hint.*` bundle in both locales, like every other
 * hint in that match -- see OldForInHintI18nSpec for the motivating regression.
 */
public class CStyleForLoopHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.c_style_for";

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

    // fires for a C-style parenthesized for loop
    @Test public void test3FiresForACStyleParenthesizedForLoop() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): Int {
                for (int i = 0; i < 10; i++) {
                  IO::println(i)
                }
                return 0
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example loop shown in the hint is literal code, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's example loop, got: " + msgs, msgs.contains("for var i: Int = 0; i < 10; i++"));
    }
}
