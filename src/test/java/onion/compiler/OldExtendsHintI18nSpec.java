package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The symbolic `:` spelling of superclass inheritance, replaced by `extends`.
 * `SyntaxHintClassifier`'s `case ":" if expected.contains("extends")` fires when the
 * parser trips on `:` right where a superclass name would follow `extends` --
 * like every other hint in that match, the message must resolve through the
 * bilingual `error.parsing.hint.*` bundle in both locales; see
 * OldForInHintI18nSpec for the motivating regression.
 */
public class OldExtendsHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.old_extends";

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

    // fires for the old `class A : B { }` superclass syntax
    @Test public void test3FiresForTheOldClassABSuperclassSyntax() {
        String src = """

            class B { }
            class A : B {
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example code shown in the hint is literal, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `class A extends B` example, got: " + msgs, msgs.contains("class A extends B"));
    }
}
