package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Kotlin/Scala-style `object` singleton declaration hint (`SyntaxHintClassifier`'s
 * `KotlinScalaStyleObjectDeclaration` case) must resolve through the bilingual
 * `error.parsing.hint.*` bundle in both locales, like every other hint in
 * that match -- see StructDeclarationHintI18nSpec for the same pattern.
 */
public class ObjectDeclarationHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.object_declaration";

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

    // fires for a Kotlin/Scala-style `object` singleton declaration
    @Test public void test3FiresForAKotlinScalaStyleObjectSingletonDeclaration() {
        String src = """

            object Registry {
            public:
              static def size(): Int = 0
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted name is literal source text, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `class Registry` example, got: " + msgs, msgs.contains("class Registry"));
    }
}
