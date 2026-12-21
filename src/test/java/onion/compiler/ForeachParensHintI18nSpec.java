package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The foreach-parens hint (`SyntaxHintClassifier`'s `ForeachParenMistake` case) must
 * resolve through the bilingual `error.parsing.hint.*` bundle in both locales,
 * like every other hint in that match -- see OldForInHintI18nSpec for the
 * motivating regression.
 */
public class ForeachParensHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.foreach_parens";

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

    // fires for a Java/Kotlin/JS-style `foreach (x in xs)` clause
    @Test public void test3FiresForAJavaKotlinJSStyleForeachXInXsClause() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): Int {
                val xs = [1, 2, 3]
                foreach (x in xs) {
                  IO::println(x)
                }
                return 0
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example code shown in the hint is literal, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's foreach example, got: " + msgs, msgs.contains("foreach x in xs { ... }"));
    }
}
