package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Python-style `lambda x: expr` hint (`SyntaxHintClassifier`'s
 * `PythonStyleLambdaExpression` case) must resolve through the bilingual
 * `error.parsing.hint.*` bundle in both locales, like every other hint in
 * that match -- see NullishCoalescingHintI18nSpec for the same pattern.
 */
public class PythonStyleLambdaHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.python_style_lambda";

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

    // fires for a Python-style `lambda x: expr` expression
    @Test public void test3FiresForAPythonStyleLambdaXExprExpression() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val f = lambda x: x + 1
                IO::println(f)
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The hint text is identical in both bundles' example code, so this
        // assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's arrow-lambda example, got: " + msgs, msgs.contains("(x) -> x + 1"));
    }
}
