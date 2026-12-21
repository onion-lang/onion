package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The case-type-colon hint (`SyntaxHintClassifier`'s `JavaStyleTypeCase` case) must resolve
 * through the bilingual `error.parsing.hint.*` bundle in both locales, like every other
 * hint in that match -- see OldForInHintI18nSpec for the motivating regression.
 */
public class CaseTypeColonHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.case_type_colon";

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

    // fires for a Java/Scala-style `case s: String:` type pattern
    @Test public void test3FiresForAJavaScalaStyleCaseSStringTypePattern() {
        String src = """

            class Sample {
            public:
              def describe(x: Object): String = {
                select x {
                case s: String:
                  return s
                else:
                  return "other"
                }
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example code shown in the hint is literal, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `case s is String` example, got: " + msgs, msgs.contains("case s is String"));
    }
}
