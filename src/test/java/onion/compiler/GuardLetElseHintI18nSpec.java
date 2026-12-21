package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Swift-style `guard let ... else` early-exit hint
 * (`SyntaxHintClassifier`'s `GuardLetElseBinding` case) must resolve through
 * the bilingual `error.parsing.hint.*` bundle in both locales, like every
 * other hint in that match -- see IfLetBindingHintI18nSpec for the same
 * pattern.
 */
public class GuardLetElseHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.guard_let_else";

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

    // fires for a Swift-style `guard let x = ... else { ... }` early exit
    @Test public void test3FiresForASwiftStyleGuardLetXElseEarlyExit() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val opt: String? = "hi"
                guard let x = opt else {
                  return
                }
                IO::println(x)
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted name/expression are literal source text, identical in
        // both bundles, so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `val x = opt` example, got: " + msgs, msgs.contains("val x = opt"));
        assertTrue("expected the hint's `if x == null` example, got: " + msgs, msgs.contains("if x == null"));
    }
}
