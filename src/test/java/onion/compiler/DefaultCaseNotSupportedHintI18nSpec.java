package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The default-case hint (`SyntaxHintClassifier`'s `DefaultCaseLabel` case) must
 * resolve through the bilingual `error.parsing.hint.*` bundle in both locales,
 * like every other hint in that match -- see JavaStyleAnnotatedMethodHintI18nSpec
 * for the same pattern.
 */
public class DefaultCaseNotSupportedHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.default_case_not_supported";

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

    // fires for a Java/JS-style `default:` case inside a `select` block
    @Test public void test3FiresForAJavaJSStyleDefaultCaseInsideASelectBlock() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): Int {
                select 1 {
                case 1: IO::println("one")
                default: IO::println("other")
                }
                return 0
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertTrue("expected the hint to mention `else`, got: " + msgs, msgs.contains("else"));
    }
}
