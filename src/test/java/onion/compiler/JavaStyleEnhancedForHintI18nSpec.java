package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Java enhanced-for hint (`SyntaxHintClassifier`'s
 * `JavaStyleEnhancedForLoop` case, for `for (Type name : coll) { ... }`) must
 * resolve through the bilingual `error.parsing.hint.*` bundle in both
 * locales, like every other hint in that match -- see GuardElseHintI18nSpec
 * for the same pattern.
 */
public class JavaStyleEnhancedForHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.java_style_enhanced_for";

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

    // fires for a Java enhanced-for loop `for (String s : list) { ... }`
    @Test public void test3FiresForAJavaEnhancedForLoopForStringSList() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val list: List = ["a", "b"]
                for (String s : list) {
                  IO::println(s)
                }
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted variable/type/collection text is literal source text,
        // identical in both bundles, so this assertion holds regardless of the
        // JVM's default locale.
        assertTrue("expected the hint's `foreach` example, got: " + msgs, msgs.contains("foreach s: String in list"));
    }
}
