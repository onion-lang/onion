package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * A Ruby-style bare `puts(...)` call has no equivalent in Onion -- there is no
 * default-imported `puts` function -- so it surfaces as an ordinary METHOD_NOT_FOUND
 * (E0005) on the enclosing script's synthesized main class, with nothing connecting it
 * back to Onion's actual output API. `SemanticErrorReporter.reportMethodNotFound`
 * recognizes an unqualified call to the exact name `puts` and points at `IO::println`
 * instead of a name-similarity guess.
 */
public class RubyStylePutsHintI18nSpec extends HintTest {
    private static final String KEY = "suggestion.rubyPuts";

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

    // fires for a Ruby-style `puts(...)` call with an argument
    @Test public void test3FiresForARubyStylePutsCallWithAnArgument() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                puts("hi")
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertTrue("expected the puts hint, got: " + msgs, msgs.contains("IO::println"));
    }

    // fires for a Ruby-style bare `puts()` call
    @Test public void test4FiresForARubyStyleBarePutsCall() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                puts()
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertTrue("expected the puts hint, got: " + msgs, msgs.contains("IO::println"));
    }

    // does not fire for an ordinary unresolved method call
    @Test public void test5DoesNotFireForAnOrdinaryUnresolvedMethodCall() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                doesNotExist("hi")
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertFalse("did not expect the puts hint, got: " + msgs, msgs.contains("IO::println"));
    }

    // does not fire when the class defines its own `puts` method with a mismatched call
    @Test public void test6DoesNotFireWhenTheClassDefinesItsOwnPutsMethodWithAMismatchedCall() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                puts(1, 2, 3)
              }
              static def puts(x: Int): void { }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertFalse("did not expect the puts hint, got: " + msgs, msgs.contains("IO::println"));
    }
}
