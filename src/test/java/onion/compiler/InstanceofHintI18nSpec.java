package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * A Java/JavaScript/PHP-style `expr instanceof Type` runtime type check
 * (`SyntaxHintClassifier`'s `InstanceofExpression` case) must resolve through
 * the bilingual `error.parsing.hint.*` bundle in both locales, like every
 * other hint in that family -- see PythonStyleRaiseHintI18nSpec for the same
 * pattern. Onion's type check is the `is` operator (`expr is Type`, also
 * usable as `case x is Type:` in `select`), so `instanceof` previously fell
 * through to the generic "a block is expected here" fallback, which pointed
 * nowhere near the actual mistake.
 */
public class InstanceofHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.instanceof_not_supported";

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

    // fires for a Java-style `expr instanceof Type` condition
    @Test public void test3FiresForAJavaStyleExprInstanceofTypeCondition() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val x: Object = "hi"
                if x instanceof String {
                  IO::println("yes")
                }
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted expression/type are literal source text, identical in
        // both bundles, so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `is` rewrite, got: " + msgs, msgs.contains("x is String"));
        assertTrue("expected the hint to echo the mistake, got: " + msgs, msgs.contains("x instanceof String"));
    }
}
