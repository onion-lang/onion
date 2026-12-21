package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * A JS/TS-style backtick template literal (`` `Hello ${name}` ``) is not a string
 * in Onion -- backticks only escape a reserved word into an identifier (see
 * `` `class` `` in CLAUDE.md), so the whole ``${name}`` text becomes the literal
 * name of a local variable reference. That variable is never declared, so the
 * mistake surfaces as a VARIABLE_NOT_FOUND (E0002) whose message repeats the
 * entire template text as if it were an identifier, with nothing connecting it
 * back to the actual mistake. `SemanticErrorReporter.reportVariableNotFound`
 * recognizes the `${...}` shape in the unresolved name and points at Onion's
 * actual string interpolation syntax, `"text #{expr}"`, instead.
 */
public class JsTemplateLiteralHintI18nSpec extends HintTest {
    private static final String KEY = "suggestion.jsTemplateLiteral";

    // resolves in the English bundle
    @Test public void test1ResolvesInTheEnglishBundle() {
        assertTrue(EN.getString(KEY).contains("#{"));
    }

    // resolves in the Japanese bundle with actual Japanese text
    @Test public void test2ResolvesInTheJapaneseBundleWithActualJapaneseText() {
        String text = JA.getString(KEY);
        assertTrue("expected the interpolation example, got: " + text, text.contains("#{"));
        assertNotEquals(EN.getString(KEY), text);
    }

    // fires for a JS/TS-style backtick template literal used as a string
    @Test public void test3FiresForAJSTSStyleBacktickTemplateLiteralUsedAsAString() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val name = "world"
                IO::println(`Hello ${name}`)
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The hint's interpolation example is identical in both bundles, so this
        // assertion holds regardless of the JVM's default locale.
        assertTrue("expected the JS-template-literal hint, got: " + msgs, msgs.contains("#{"));
    }

    // does not fire for an ordinary unresolved variable name
    @Test public void test4DoesNotFireForAnOrdinaryUnresolvedVariableName() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                IO::println(doesNotExist)
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertFalse("did not expect the JS-template-literal hint, got: " + msgs, msgs.contains("#{"));
    }
}
