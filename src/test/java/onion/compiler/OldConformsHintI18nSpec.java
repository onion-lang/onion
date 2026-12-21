package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The symbolic `<:` spelling of interface conformance, replaced by `conforms`.
 * `<:` no longer appears in any production, so meeting one can only be old
 * source (`SyntaxHintClassifier`'s `case "<:"`) -- like every other hint in that
 * match, the message must resolve through the bilingual `error.parsing.hint.*`
 * bundle in both locales; see OldForInHintI18nSpec for the motivating regression.
 */
public class OldConformsHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.old_conforms";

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

    // fires for the old `class A <: I { }` interface-conformance syntax
    @Test public void test3FiresForTheOldClassAIInterfaceConformanceSyntax() {
        String src = """

            interface I { }
            class A <: I {
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example code shown in the hint is literal, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `class A conforms I` example, got: " + msgs, msgs.contains("class A conforms I"));
    }
}
