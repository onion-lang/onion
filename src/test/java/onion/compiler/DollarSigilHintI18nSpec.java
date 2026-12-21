package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The `$`-sigil hint (`SyntaxHintClassifier`'s `"$"` case) must resolve
 * through the bilingual `error.parsing.hint.*` bundle in both locales, like
 * every other hint in that match -- see JsStyleConstHintI18nSpec for the
 * same pattern.
 */
public class DollarSigilHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.dollar_sigil";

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

    // fires for a C#-style `$\"Hello, {name}!\"` interpolated string
    @Test public void test3FiresForACStyleHelloNameInterpolatedString() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val name = "world"
                IO::println($"Hello, {name}!")
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example code shown in the hint is literal, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `#{expr}` example, got: " + msgs, msgs.contains("#{expr}"));
    }

    // fires for a PHP/Bash-style `$name` variable sigil
    @Test public void test4FiresForAPHPBashStyleNameVariableSigil() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val greeting = $name
                IO::println(greeting)
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertTrue("expected the hint's `#{expr}` example, got: " + msgs, msgs.contains("#{expr}"));
    }
}
