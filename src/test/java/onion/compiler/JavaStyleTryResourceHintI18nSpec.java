package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Java-style-try-resource hint (`SyntaxHintClassifier`'s `JavaStyleTryResource`
 * case) must resolve through the bilingual `error.parsing.hint.*` bundle in
 * both locales, like every other hint in that match -- see
 * JavaStyleRecordBodyHintI18nSpec for the same pattern.
 */
public class JavaStyleTryResourceHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.java_style_try_resource";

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

    // fires for a Java-style `try (Res r = ...) { ... }` declaration
    @Test public void test3FiresForAJavaStyleTryResRDeclaration() {
        String src = """

            class Res {
            public:
              def this { }
              def close: void { }
            }
            class Main {
            public:
              static def main(args: String[]): void {
                try (Res r = new Res()) {
                  IO::println("using")
                }
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example code shown in the hint is literal, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `val r: Res` example, got: " + msgs, msgs.contains("val r: Res"));
    }
}
