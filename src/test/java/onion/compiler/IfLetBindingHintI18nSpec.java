package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Swift/Rust-style `if let`/`while let` optional-binding hint
 * (`SyntaxHintClassifier`'s `IfWhileLetBinding` case) must resolve through the
 * bilingual `error.parsing.hint.*` bundle in both locales, like every other
 * hint in that match -- see RustStyleMutDeclarationHintI18nSpec for the same
 * pattern.
 */
public class IfLetBindingHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.if_let_binding";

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

    // fires for a Swift-style `if let x = ...` optional binding
    @Test public void test3FiresForASwiftStyleIfLetXOptionalBinding() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val opt: String? = "hi"
                if let x = opt {
                  IO::println(x)
                }
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted keyword/name/expression are literal source text, identical
        // in both bundles, so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `var x = opt` example, got: " + msgs, msgs.contains("var x = opt"));
        assertTrue("expected the hint's `if x != null` example, got: " + msgs, msgs.contains("if x != null"));
    }

    // fires for a Rust-style `while let Some(x) = ...` pattern binding
    @Test public void test4FiresForARustStyleWhileLetSomeXPatternBinding() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val opt: String? = "hi"
                while let Some(y) = opt {
                  IO::println(y)
                }
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertTrue("expected the hint's `var y = opt` example, got: " + msgs, msgs.contains("var y = opt"));
        assertTrue("expected the hint's `while y != null` example, got: " + msgs, msgs.contains("while y != null"));
    }
}
