package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * A JavaScript/Python-style `typeof expr` runtime type check
 * (`SyntaxHintClassifier`'s `TypeofCondition` case) must resolve through the
 * bilingual `error.parsing.hint.*` bundle in both locales, like every other
 * hint in that family -- see InstanceofHintI18nSpec for the same pattern.
 * `typeof` isn't a keyword in Onion, so it parses as a bare identifier and
 * the parser trips on whatever follows it, never on `typeof` itself; the
 * generic "a block is expected here" fallback pointed nowhere near the
 * actual mistake. Onion's type check is the `is` operator (`expr is Type`).
 */
public class TypeofHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.typeof_not_supported";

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

    // fires for a JS/Python-style `typeof expr` condition
    @Test public void test3FiresForAJSPythonStyleTypeofExprCondition() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val x: Object = "hi"
                if typeof x == "string" {
                  IO::println("yes")
                }
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted expression is literal source text, identical in both
        // bundles, so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `is` rewrite, got: " + msgs, msgs.contains("x is"));
        assertTrue("expected the hint to echo the mistake, got: " + msgs, msgs.contains("typeof x"));
    }
}
