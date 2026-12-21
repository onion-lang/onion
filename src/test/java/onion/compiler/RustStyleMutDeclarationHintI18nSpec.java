package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Rust-style `val mut`/`var mut` declaration hint (`SyntaxHintClassifier`'s
 * `RustStyleMutDeclaration` case) must resolve through the bilingual
 * `error.parsing.hint.*` bundle in both locales, like every other hint in
 * that match -- see GoStyleShortVarDeclHintI18nSpec for the same pattern.
 */
public class RustStyleMutDeclarationHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.rust_style_mut";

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

    // fires for a Rust-style `val mut x = 5` declaration
    @Test public void test3FiresForARustStyleValMutX5Declaration() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val mut x = 5
                IO::println(x)
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted keyword and name are literal source text, identical in
        // both bundles, so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `var x = ...` example, got: " + msgs, msgs.contains("var x = ..."));
    }
}
