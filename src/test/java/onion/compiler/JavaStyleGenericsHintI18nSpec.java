package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Java-style-generics hint (`SyntaxHintClassifier`'s `JavaStyleGenericAngleBrackets` case)
 * must resolve through the bilingual `error.parsing.hint.*` bundle in both locales, like
 * every other hint in that match -- see OldForInHintI18nSpec for the motivating regression.
 */
public class JavaStyleGenericsHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.java_style_generics";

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

    // fires for a Java-style `List<String>` type
    @Test public void test3FiresForAJavaStyleListStringType() {
        String src = """

            class Main {
              static def main(args: String[]): void {
                var xs: List<String> = null
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The rewritten type shown in the hint is literal, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `List[String]` example, got: " + msgs, msgs.contains("List[String]"));
    }
}
