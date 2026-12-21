package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The C-style prefix-cast hint (`SyntaxHintClassifier`'s `CStyleCast` case)
 * must resolve through the bilingual `error.parsing.hint.*` bundle in both
 * locales, like every other hint in that match -- see GuardElseHintI18nSpec
 * for the same pattern.
 */
public class CStyleCastHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.c_style_cast";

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

    // fires for a C-style prefix cast `(Type) expr`
    @Test public void test3FiresForACStylePrefixCastTypeExpr() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val o: Object = "hi"
                val s: String = (String) o
                IO::println(s)
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted type name is literal source text, identical in both
        // bundles, so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's postfix-`as` example, got: " + msgs, msgs.contains("(expr as String)"));
    }
}
