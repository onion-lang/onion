package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * A Python-style f-string prefix (`` f"Hello {name}" ``) is not a string literal in
 * Onion -- any bare identifier directly before a string literal desugars to a call
 * to a function named after that identifier (the scheme-literal sugar documented in
 * CLAUDE.md, e.g. `re"..."`/`file"..."`), so `f"Hello {name}"` parses fine as
 * `f("Hello {name}")` and fails only because no function named `f` exists. The
 * resulting METHOD_NOT_FOUND (E0005) message names `f` and the raw `{name}` text with
 * nothing connecting it back to the actual mistake. `SemanticErrorReporter.
 * reportMethodNotFound` recognizes this shape (an unresolved single-String-argument
 * call named `f`) and points at Onion's actual string interpolation syntax,
 * `"text #{expr}"`, instead.
 */
public class PythonStyleFStringHintI18nSpec extends HintTest {
    private static final String KEY = "suggestion.pythonFString";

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

    // fires for a Python-style f-string prefix used as a string
    @Test public void test3FiresForAPythonStyleFStringPrefixUsedAsAString() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val name = "world"
                IO::println(f"Hello {name}")
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The hint's interpolation example is identical in both bundles, so this
        // assertion holds regardless of the JVM's default locale.
        assertTrue("expected the Python-f-string hint, got: " + msgs, msgs.contains("#{"));
    }

    // does not fire for an ordinary unresolved function call
    @Test public void test4DoesNotFireForAnOrdinaryUnresolvedFunctionCall() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                IO::println(doesNotExist("hello"))
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertFalse("did not expect the Python-f-string hint, got: " + msgs, msgs.contains("#{"));
    }

    // does not fire for a call to f with a non-String argument
    @Test public void test5DoesNotFireForACallToFWithANonStringArgument() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                IO::println(f(42))
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertFalse("did not expect the Python-f-string hint, got: " + msgs, msgs.contains("#{"));
    }
}
