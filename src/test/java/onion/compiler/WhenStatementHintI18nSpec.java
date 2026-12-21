package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * A Kotlin-style `when` expression (`ControlFlowSyntaxHints`'s
 * `LeadingWhenStatement` case) must resolve through the bilingual
 * `error.parsing.hint.*` bundle in both locales, like every other hint in
 * that family -- see SwitchStatementHintI18nSpec for the same pattern. Onion
 * has no `when` expression (the keyword is reserved only as the case-guard
 * `case p when guard:`); `select` covers the same ground, so a bare
 * `when value { ... }` previously had no dedicated diagnostic pointing at it.
 */
public class WhenStatementHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.when_not_supported";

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

    // fires for a Kotlin-style `when` expression
    @Test public void test3FiresForAKotlinStyleWhenExpression() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val x: Int = 1
                when x {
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
