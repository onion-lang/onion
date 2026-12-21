package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * A Go-style prefix `defer expr` statement (`ControlFlowSyntaxHints`'s
 * `LeadingDeferStatement` case) must resolve through the bilingual `error.parsing.hint.*`
 * bundle in both locales, like every other hint in that family -- see
 * AwaitStatementHintI18nSpec for the same pattern. Onion has no `defer` statement, so
 * the previous generic "missing call parens" fallback (suggesting the nonsensical
 * `defer(...)`) was actively misleading.
 */
public class DeferStatementHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.defer_not_supported";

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

    // fires for a Go-style prefix `defer expr` statement
    @Test public void test3FiresForAGoStylePrefixDeferExprStatement() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val f = "x"
                defer f.length
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted expression is literal source text, identical in both
        // bundles, so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `try`/`finally` example, got: " + msgs, msgs.contains("finally { f.length }"));
        assertFalse("the misleading missing-call-parens fallback should not fire, got: " + msgs, msgs.contains("defer(f.length)"));
    }
}
