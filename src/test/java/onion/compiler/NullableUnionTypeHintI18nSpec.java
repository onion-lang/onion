package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The nullable-union-type hint (`SyntaxHintClassifier`'s `NullableUnionType` case)
 * must resolve through the bilingual `error.parsing.hint.*` bundle in both
 * locales, like every other hint in that match -- see
 * JavaStyleImplementsHintI18nSpec for the same pattern.
 */
public class NullableUnionTypeHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.nullable_union_type";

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

    // fires for a TypeScript-style `String | null` nullable type
    @Test public void test3FiresForATypeScriptStyleStringNullNullableType() {
        String src = """

            class Test {
            public:
              static def main(args: String[]): Int {
                val x: String | null = "a"
                IO::println(x)
                return 0
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example code shown in the hint is literal, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `String?` example, got: " + msgs, msgs.contains("String?"));
    }
}
