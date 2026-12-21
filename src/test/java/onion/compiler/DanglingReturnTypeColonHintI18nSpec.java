package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The dangling-return-type-colon hint (`SyntaxHintClassifier`'s
 * `DanglingReturnTypeColon` case, for a `def foo():` header with no return
 * type before the block) must resolve through the bilingual
 * `error.parsing.hint.*` bundle in both locales, like every other hint in
 * that match -- see GuardElseHintI18nSpec for the same pattern.
 */
public class DanglingReturnTypeColonHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.dangling_return_type_colon";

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

    // fires for a `def foo():` header with no return type before the block
    @Test public void test3FiresForADefFooHeaderWithNoReturnTypeBeforeTheBlock() {
        String src = """

            class Main {
            public:
              def foo():
                IO::println("hi")
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted method name is literal source text, identical in both
        // bundles, so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `: Void` example, got: " + msgs, msgs.contains("def foo(...): Void"));
    }
}
