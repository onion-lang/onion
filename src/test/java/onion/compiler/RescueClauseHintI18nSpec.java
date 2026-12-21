package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * A Ruby-style `rescue` clause on a `try` block (`ControlFlowSyntaxHints`'s
 * `RescueClause` case) must resolve through the bilingual `error.parsing.hint.*`
 * bundle in both locales, like every other hint in that family -- see
 * ExceptClauseHintI18nSpec for the same pattern. Onion has no `rescue`
 * clause; exceptions are caught with `catch`, so a bare
 * `try { ... } rescue e: Exception { ... }` previously had no dedicated
 * diagnostic pointing at it.
 */
public class RescueClauseHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.rescue_not_supported";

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

    // fires for a Ruby-style `rescue` clause on a `try` block
    @Test public void test3FiresForARubyStyleRescueClauseOnATryBlock() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                try {
                  IO::println("risky")
                } rescue e: Exception {
                  IO::println("caught")
                }
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The hint text is identical in both bundles' relevant markers, so this
        // assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `catch` suggestion, got: " + msgs, msgs.contains("catch"));
    }
}
