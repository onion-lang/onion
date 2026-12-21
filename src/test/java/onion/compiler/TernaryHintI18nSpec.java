package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The `cond ? a : b` ternary-operator hint (`SyntaxHintClassifier`'s bare
 * `"?"` case) must resolve through the bilingual `error.parsing.hint.*`
 * bundle in both locales, like every other hint in that match -- see
 * IfLetBindingHintI18nSpec for the same pattern.
 */
public class TernaryHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.ternary";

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

    // fires for a C/Java-style `cond ? a : b` ternary expression
    @Test public void test3FiresForACJavaStyleCondABTernaryExpression() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val x = true ? 1 : 2
                IO::println(x)
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The hint text is identical in both bundles' example code, so this
        // assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `if/else` example, got: " + msgs, msgs.contains("if cond { a } else { b }"));
    }
}
