package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The removed anonymous super-call constructor form, `def this(x) : (x) { }`.
 * After the colon the parser now expects only `this` (delegating with
 * `: this(...)`), so tripping on a `(` there is a strong signal of the old
 * form -- `SyntaxHintClassifier`'s `case "(" if expected.contains("\"this\"") ...`
 * -- like every other hint in that match, the message must resolve through the
 * bilingual `error.parsing.hint.*` bundle in both locales; see
 * OldForInHintI18nSpec for the motivating regression.
 */
public class OldSuperInitHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.old_super_init";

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

    // fires for the old `def this(x) : (x) { }` anonymous super-call syntax
    @Test public void test3FiresForTheOldDefThisXXAnonymousSuperCallSyntax() {
        String src = """

            class Base {
            public:
              def this(x: Int) { }
            }
            class Sub extends Base {
            public:
              def this(x: Int) : (x) {
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example code shown in the hint is literal, identical in both bundles,
        // so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `: this(...)` example, got: " + msgs, msgs.contains(": this(...)"));
    }
}
