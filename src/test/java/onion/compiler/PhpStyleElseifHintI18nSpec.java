package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The elseif hint (`ControlFlowSyntaxHints`'s `PhpStyleElseif` case) must
 * resolve through the bilingual `error.parsing.hint.*` bundle in both
 * locales, like every other hint in that match -- see OldForInHintI18nSpec
 * for the motivating regression.
 */
public class PhpStyleElseifHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.elseif_not_supported";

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

    // fires for a PHP-style `elseif` clause
    @Test public void test3FiresForAPHPStyleElseifClause() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): Int {
                val x = 1
                if x == 1 {
                  IO::println("one")
                } elseif x == 2 {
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

    // does not fire when `elseif` is merely an identifier elsewhere on the error line
    @Test public void test4DoesNotFireWhenElseifIsMerelyAnIdentifierElsewhereOnTheErrorLine() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): Int {
                foo bar; val elseif = 1
                return 0
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertFalse("hint should not fire for an unrelated `elseif` identifier, got: " + msgs, msgs.contains("else if"));
        assertTrue("expected the missing-call-parens hint instead, got: " + msgs, msgs.contains("foo(...)"));
    }
}
