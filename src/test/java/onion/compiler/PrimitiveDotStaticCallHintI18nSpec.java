package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The primitive-dot-static-call hint (`SyntaxHintClassifier`'s `PrimitiveDotStaticCall` case)
 * must resolve through the bilingual `error.parsing.hint.*` bundle in both locales, like
 * every other hint in that match -- see OldForInHintI18nSpec for the motivating regression.
 */
public class PrimitiveDotStaticCallHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.primitive_dot_static";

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

    // fires for a Java-style dot static call on a primitive type name
    @Test public void test3FiresForAJavaStyleDotStaticCallOnAPrimitiveTypeName() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): Int {
                IO::println(Long.toString(3L))
                return 0
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example call shown in the hint is literal code, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's example call, got: " + msgs, msgs.contains("Long::toString"));
    }
}
