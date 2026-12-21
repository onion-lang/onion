package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The TypeScript-style optional field/parameter hint (`SyntaxHintClassifier`'s
 * `"?:"` case) must resolve through the bilingual `error.parsing.hint.*` bundle
 * in both locales, like every other hint in that match -- see
 * NullishCoalescingHintI18nSpec for the same pattern.
 */
public class TypeScriptStyleOptionalAnnotationHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.typescript_style_optional_annotation";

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

    // fires for a TypeScript-style optional field `name?: Type`
    @Test public void test3FiresForATypeScriptStyleOptionalFieldNameType() {
        String src = """

            class Foo {
              var name?: String
            public:
              static def main(args: String[]): Int {
                return 0
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example code in the hint is literal, identical in both bundles, so this
        // assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's fixed-up example, got: " + msgs, msgs.contains("name: String?"));
    }

    // fires for a TypeScript-style optional parameter `name?: Type`
    @Test public void test4FiresForATypeScriptStyleOptionalParameterNameType() {
        String src = """

            class Foo {
            public:
              def bar(count?: Int): Int {
                return 0
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertTrue("expected the hint's fixed-up example, got: " + msgs, msgs.contains("count: Int?"));
    }
}
