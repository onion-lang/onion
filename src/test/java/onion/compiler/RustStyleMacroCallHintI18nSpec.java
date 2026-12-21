package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Rust-style `name!(...)` macro-call hint (`SyntaxHintClassifier`'s `"!"`
 * case) must resolve through the bilingual `error.parsing.hint.*` bundle in
 * both locales, like every other hint in that match -- see
 * DollarSigilHintI18nSpec for the same pattern.
 */
public class RustStyleMacroCallHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.rust_style_macro_call";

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

    // fires for a Rust-style `println!(...)` macro call
    @Test public void test3FiresForARustStylePrintlnMacroCall() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                println!("hi")
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted macro name is a literal argument, identical in both
        // bundles, so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `println(...)` rewrite, got: " + msgs, msgs.contains("println(...)"));
    }

    // fires for a Rust-style macro call with an underscore in the name, e.g. `assert_eq!`
    @Test public void test4FiresForARustStyleMacroCallWithAnUnderscoreInTheNameEGAssertEq() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val x = 1
                val y = 1
                assert_eq!(x, y)
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertTrue("expected the hint's `assert_eq(...)` rewrite, got: " + msgs, msgs.contains("assert_eq(...)"));
    }
}
