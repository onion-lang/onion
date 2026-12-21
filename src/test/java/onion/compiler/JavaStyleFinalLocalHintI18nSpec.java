package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Java-style `final Type name = ...` local-variable-declaration hint
 * (`SyntaxHintClassifier`'s `JavaStyleFinalLocalDeclaration` case) must resolve
 * through the bilingual `error.parsing.hint.*` bundle in both locales, like
 * every other hint in that match -- see RustStyleMutDeclarationHintI18nSpec
 * for the same pattern.
 */
public class JavaStyleFinalLocalHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.java_style_final_local";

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

    // fires for a Java-style `final Int x = 5` local declaration
    @Test public void test3FiresForAJavaStyleFinalIntX5LocalDeclaration() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                final Int x = 5
                IO::println(x)
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted type and name are literal source text, identical in
        // both bundles, so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `val x: Int = ...` example, got: " + msgs, msgs.contains("val x: Int = ..."));
    }
}
