package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The elif hint (`SyntaxHintClassifier`'s `ElifStatement` case) must resolve
 * through the bilingual `error.parsing.hint.*` bundle in both locales, like
 * every other hint in that match -- see OldForInHintI18nSpec for the
 * motivating regression.
 */
public class ElifStatementHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.elif_not_supported";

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

    // fires for a Python-style `elif` clause
    @Test public void test3FiresForAPythonStyleElifClause() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): Int {
                val x = 1
                if x == 1 {
                  IO::println("one")
                } elif x == 2 {
                  IO::println("two")
                }
                return 0
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example code shown in the hint is literal, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `else if` example, got: " + msgs, msgs.contains("else if"));
    }
}
