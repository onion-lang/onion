package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * A JS-style `console.log(...)`/`console.error(...)`/`console.warn(...)` call has no
 * `console` object in Onion, so `console` parses as a bare identifier reference and the
 * mistake surfaces as a VARIABLE_NOT_FOUND (E0002) on `console` with nothing connecting
 * it back to Onion's actual output API. `SemanticErrorReporter.reportVariableNotFound`
 * recognizes the exact unresolved name `console` and points at `IO::println` instead.
 */
public class JsConsoleLogHintI18nSpec extends HintTest {
    private static final String KEY = "suggestion.jsConsoleLog";

    // resolves in the English bundle
    @Test public void test1ResolvesInTheEnglishBundle() {
        assertTrue(EN.getString(KEY).contains("IO::println"));
    }

    // resolves in the Japanese bundle with actual Japanese text
    @Test public void test2ResolvesInTheJapaneseBundleWithActualJapaneseText() {
        String text = JA.getString(KEY);
        assertTrue("expected the IO::println hint, got: " + text, text.contains("IO::println"));
        assertNotEquals(EN.getString(KEY), text);
    }

    // fires for a JS-style `console.log(...)` call
    @Test public void test3FiresForAJSStyleConsoleLogCall() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                console.log("hi")
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertTrue("expected the console.log hint, got: " + msgs, msgs.contains("IO::println"));
    }

    // fires for a JS-style `console.error(...)` call
    @Test public void test4FiresForAJSStyleConsoleErrorCall() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                console.error("boom")
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertTrue("expected the console.log hint, got: " + msgs, msgs.contains("IO::println"));
    }

    // does not fire for an ordinary unresolved variable name
    @Test public void test5DoesNotFireForAnOrdinaryUnresolvedVariableName() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                IO::println(doesNotExist)
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertFalse("did not expect the console.log hint, got: " + msgs, msgs.contains("IO::println"));
    }
}
