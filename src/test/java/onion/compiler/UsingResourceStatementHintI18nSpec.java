package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The `using`-resource-statement hint (`SyntaxHintClassifier`'s
 * `UsingResourceStatement` case) must resolve through the bilingual
 * `error.parsing.hint.*` bundle in both locales, like every other hint in
 * that match -- see JsStyleLetHintI18nSpec for the same pattern.
 */
public class UsingResourceStatementHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.using_resource_statement";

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

    // fires for a C#/Python-style `using r = new Res() { ... }` statement
    @Test public void test3FiresForACPythonStyleUsingRNewResStatement() {
        String src = """

            class Res {
            public:
              def this { }
              def close: void { }
            }
            class Main {
            public:
              static def main(args: String[]): void {
                using r = new Res() {
                  IO::println("using")
                }
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted variable name and expression are literal source text,
        // identical in both bundles, so this assertion holds regardless of the
        // JVM's default locale.
        assertTrue("expected the hint's `try (val r = new Res())` example, got: " + msgs, msgs.contains("try (val r = new Res())"));
    }
}
