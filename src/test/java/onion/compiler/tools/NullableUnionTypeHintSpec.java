package onion.compiler.tools;

import org.junit.Test;

/**
 * A TypeScript/Kotlin-style union nullable type, `String | null`. Onion writes
 * a nullable type with a trailing `?` (`String?`) -- `|` never appears in a
 * type position, so the parser accepts the base type and then trips right on
 * the `|`, with an expected-token dump that never mentions `?`.
 */
public class NullableUnionTypeHintSpec extends ShellTest {
    // TypeScript-style `T | null` nullable type

    // hints at `?` for a `val` declaration's type
    @Test public void test1HintsAtForAValDeclarationSType() {
        var msgs = messages("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val x: String | null = "a"
                IO::println(x)
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `String?`, got: " + msgs, msgs.contains("String?"));
    }

    // hints at `?` for a parameter's type
    @Test public void test2HintsAtForAParameterSType() {
        var msgs = messages("""

            class Test {
            public:
              static def f(x: String | null): Int { return 0 }
              static def main(args: String[]): Int { return 0 }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `String?`, got: " + msgs, msgs.contains("String?"));
    }

    // does not fire for the correct `String?` nullable form
    @Test public void test3DoesNotFireForTheCorrectStringNullableForm() {
        var msgs = messages("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val x: String? = "a"
                IO::println(x)
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for the correct `String?` form, got: " + msgs, msgs.isEmpty());
    }
}
