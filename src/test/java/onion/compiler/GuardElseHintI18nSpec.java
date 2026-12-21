package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Swift-style bare `guard <condition> else { ... }` early-exit hint
 * (`SyntaxHintClassifier`'s `GuardElseBinding` case) must resolve through
 * the bilingual `error.parsing.hint.*` bundle in both locales, like every
 * other hint in that match -- see GuardLetElseHintI18nSpec for the same
 * pattern with the `let`-binding variant.
 */
public class GuardElseHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.guard_else";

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

    // fires for a Swift-style bare `guard cond else { ... }` early exit
    @Test public void test3FiresForASwiftStyleBareGuardCondElseEarlyExit() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val cond: Boolean = false
                guard cond else {
                  return
                }
                IO::println("ok")
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted condition text is literal source text, identical in
        // both bundles, so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `if !(cond)` example, got: " + msgs, msgs.contains("if !(cond)"));
        assertFalse("must not fall back to the nonsensical missing-call-parens hint, got: " + msgs, msgs.contains("guard(cond)"));
    }
}
