package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * A Python-style `with expr as name { ... }` resource-management block
 * (`ControlFlowSyntaxHints`'s `LeadingWithAsStatement` case) must resolve
 * through the bilingual `error.parsing.hint.*` bundle in both locales, like
 * every other hint in that family -- see AwaitStatementHintI18nSpec for the
 * same pattern. `with` is not a keyword in Onion, so this previously read as
 * a bare `with` identifier followed by another expression with nothing in
 * between, hitting the generic "missing call parens" fallback (suggesting
 * the nonsensical `with(...)`), which pointed nowhere near Onion's actual
 * equivalent, `try (val name = expr) { ... }`.
 */
public class WithAsStatementHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.with_as_statement";

    // resolves the key in the English bundle
    @Test public void test1ResolvesTheKeyInTheEnglishBundle() {
        assertTrue(EN.getString(KEY).contains("Hint:"));
    }

    // resolves the key in the Japanese bundle with actual Japanese text
    @Test public void test2ResolvesTheKeyInTheJapaneseBundleWithActualJapaneseText() {
        String text = JA.getString(KEY);
        assertTrue("expected a Japanese hint, got: " + text, text.contains("ヒント"));
        assertFalse("hint leaked untranslated English, got: " + text, text.contains("Hint:"));
        assertNotEquals(EN.getString(KEY), text);
    }

    // fires for a Python-style `with expr as name { ... }` block
    @Test public void test3FiresForAPythonStyleWithExprAsNameBlock() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                with openResource() as f {
                  IO::println(f)
                }
              }
              static def openResource(): Int = 1
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted name/expression are literal source text, identical in
        // both bundles, so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's try-with-resources example, got: " + msgs, msgs.contains("try (val f = openResource())"));
    }
}
