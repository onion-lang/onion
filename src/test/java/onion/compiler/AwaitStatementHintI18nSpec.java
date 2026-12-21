package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * A JavaScript/Python-style prefix `await expr` statement (`ControlFlowSyntaxHints`'s
 * `LeadingAwaitStatement` case) must resolve through the bilingual `error.parsing.hint.*`
 * bundle in both locales, like every other hint in that family -- see
 * PythonStyleRaiseHintI18nSpec for the same pattern. Onion's `Future` is awaited
 * postfix (`f.await()`), so the previous generic "missing call parens" fallback
 * (suggesting the nonsensical `await(...)`) was actively misleading.
 */
public class AwaitStatementHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.await_not_supported";

    // resolves the key in the English bundle
    @Test public void test1ResolvesTheKeyInTheEnglishBundle() {
        assertTrue(EN.getString(KEY).contains("Hint:"));
    }

    // resolves the key in the Japanese bundle with actual Japanese text
    @Test public void test2ResolvesTheKeyInTheJapaneseBundleWithActualJapaneseText() {
        String text = JA.getString(KEY);
        assertTrue("expected a Japanese hint, got: " + text, text.contains("ヒント"));
        assertFalse("hint leaked untranslated English, got: " + text, text.contains("Hint:"));
        assertNotEquals(EN.getString(KEY), text);
    }

    // fires for a JavaScript/Python-style prefix `await expr` statement
    @Test public void test3FiresForAJavaScriptPythonStylePrefixAwaitExprStatement() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                await foo()
              }
              static def foo(): Int = 1
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted expression is literal source text, identical in both
        // bundles, so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's postfix `.await()` example, got: " + msgs, msgs.contains("foo().await()"));
    }
}
