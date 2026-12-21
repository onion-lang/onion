package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * A Java/C/JavaScript-style `switch` statement (`ControlFlowSyntaxHints`'s
 * `LeadingSwitchStatement` case) must resolve through the bilingual
 * `error.parsing.hint.*` bundle in both locales, like every other hint in
 * that family -- see YieldStatementHintI18nSpec for the same pattern. Onion
 * has no `switch` statement; `select` covers the same ground, so a bare
 * `switch value { ... }` previously had no dedicated diagnostic pointing at it.
 */
public class SwitchStatementHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.switch_not_supported";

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

    // fires for a Java/C/JavaScript-style `switch` statement
    @Test public void test3FiresForAJavaCJavaScriptStyleSwitchStatement() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val x: Int = 1
                switch x {
                  case 1:
                    IO::println("one")
                }
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The hint text is identical in both bundles' relevant markers, so this
        // assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `select` suggestion, got: " + msgs, msgs.contains("select"));
    }
}
