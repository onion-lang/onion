package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Go-style `:=` short-variable-declaration hint (`SyntaxHintClassifier`'s
 * `GoStyleShortVarDecl` case) must resolve through the bilingual
 * `error.parsing.hint.*` bundle in both locales, like every other hint in
 * that match -- see JsStyleLetHintI18nSpec for the same pattern.
 */
public class GoStyleShortVarDeclHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.go_style_short_var_decl";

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

    // fires for a Go-style `x := 5` short variable declaration
    @Test public void test3FiresForAGoStyleX5ShortVariableDeclaration() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                x := 5
                IO::println(x)
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted name and expression are literal source text, identical
        // in both bundles, so this assertion holds regardless of the JVM's
        // default locale.
        assertTrue("expected the hint's `val x = 5` example, got: " + msgs, msgs.contains("val x = 5"));
    }
}
