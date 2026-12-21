package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Java-style-import-alias hint (`SyntaxHintClassifier`'s `JavaStyleImportAlias` case)
 * must resolve through the bilingual `error.parsing.hint.*` bundle in both locales,
 * like every other hint in that match -- see OldForInHintI18nSpec for the motivating
 * regression.
 */
public class JavaStyleImportAliasHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.java_style_import_alias";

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

    // fires for a Java-style import alias written before the target
    @Test public void test3FiresForAJavaStyleImportAliasWrittenBeforeTheTarget() {
        String src = """

            import {
              Foo = java.lang.Long;
            }

            class Main {
            public:
              static def main(args: String[]): Int {
                return 0
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The captured identifiers are literal source text, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `java.lang.Long as Foo` rewrite, got: " + msgs, msgs.contains("java.lang.Long as Foo"));
    }
}
