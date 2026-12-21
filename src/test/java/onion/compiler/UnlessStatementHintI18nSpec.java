package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The unless hint (`SyntaxHintClassifier`'s `LeadingUnlessStatement` case) must
 * resolve through the bilingual `error.parsing.hint.*` bundle in both locales,
 * like every other hint in that match -- see OldForInHintI18nSpec for the
 * motivating regression.
 */
public class UnlessStatementHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.unless_not_supported";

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

    // fires for a Ruby-style `unless` statement
    @Test public void test3FiresForARubyStyleUnlessStatement() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): Int {
                val done = false
                unless done {
                  IO::println("not done")
                }
                return 0
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example code shown in the hint is literal, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `if !` example, got: " + msgs, msgs.contains("if !"));
    }
}
