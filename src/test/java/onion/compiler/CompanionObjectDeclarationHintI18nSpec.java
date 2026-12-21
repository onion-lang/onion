package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Kotlin-style `companion object` hint (`SyntaxHintClassifier`'s
 * `CompanionObjectDeclaration` case) must resolve through the bilingual
 * `error.parsing.hint.*` bundle in both locales, like every other hint in
 * that match -- see ObjectDeclarationHintI18nSpec for the same pattern.
 */
public class CompanionObjectDeclarationHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.companion_object_declaration";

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

    // fires for a Kotlin-style `companion object` nested inside a class
    @Test public void test3FiresForAKotlinStyleCompanionObjectNestedInsideAClass() {
        String src = """

            class Registry {
            public:
              companion object {
                static def size(): Int = 0
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The hint's `companion object` example text is literal, identical in both
        // bundles, so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the companion-object hint, got: " + msgs, msgs.contains("companion object"));
    }
}
