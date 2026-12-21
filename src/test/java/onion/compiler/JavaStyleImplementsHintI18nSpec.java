package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Java-style-`implements` hint (`SyntaxHintClassifier`'s `JavaStyleImplements`
 * case) must resolve through the bilingual `error.parsing.hint.*` bundle in
 * both locales, like every other hint in that match -- see
 * JavaStyleRecordBodyHintI18nSpec for the same pattern.
 */
public class JavaStyleImplementsHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.java_style_implements";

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

    // fires for a Java-style `class Person implements Greeter { ... }` declaration
    @Test public void test3FiresForAJavaStyleClassPersonImplementsGreeterDeclaration() {
        String src = """

            interface Greeter { def greet(): String }
            class Person implements Greeter {
            public:
              def this {}
              def greet(): String = "hi"
            }
            class Test {
            public:
              static def main(args: String[]): Int { return 0 }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example code shown in the hint is literal, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `class Person conforms Greeter` example, got: " + msgs, msgs.contains("class Person conforms Greeter"));
    }
}
