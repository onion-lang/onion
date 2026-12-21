package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The C++/C#-style `auto x = ...` type-inferred declaration hint
 * (`SyntaxHintClassifier`'s `LeadingAutoDeclaration` case) must resolve
 * through the bilingual `error.parsing.hint.*` bundle in both locales, like
 * every other hint in that match -- see RustStyleMutDeclarationHintI18nSpec
 * for the same pattern.
 */
public class CppStyleAutoDeclarationHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.cpp_style_auto";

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

    // fires for a C++/C#-style `auto x = 5` declaration
    @Test public void test3FiresForACCStyleAutoX5Declaration() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                auto x = 5
                IO::println(x)
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The hint's `val`/`var` example text is literal source text, identical
        // in both bundles, so this assertion holds regardless of the JVM's
        // default locale.
        assertTrue("expected the hint's `val name = ...` example, got: " + msgs, msgs.contains("val name"));
    }
}
