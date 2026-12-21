package onion.compiler.tools;

import org.junit.Test;

/**
 * `Int`/`Long`/`Double`/... are reserved keyword tokens in Onion, valid only in a type
 * position or before `::` for static member access (`Long::toString(3L)`) -- they can
 * never start a value expression. So a Java-style `Long.toString(3L)` (dot instead of
 * `::`) doesn't fail on the `.`; the parser trips on `Long` itself, since no expression
 * can start with that token, and the resulting message is a generic expected-token dump
 * that never mentions `::`.
 */
public class PrimitiveDotStaticCallHintSpec extends ShellTest {
    // Java-style dot access on a primitive type name

    // hints at `::` for `Long.toString(3L)`
    @Test public void test1HintsAtForLongToString3L() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                IO::println(Long.toString(3L))
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `Long::toString`, got: " + msgs, msgs.contains("Long::toString"));
    }

    // hints for other primitive type names too, e.g. `Int.parseInt(...)`
    @Test public void test2HintsForOtherPrimitiveTypeNamesTooEGIntParseInt() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val n = Int.parseInt("3")
                return n
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `Int::parseInt`, got: " + msgs, msgs.contains("Int::parseInt"));
    }

    // does not fire for the correct `::` form
    @Test public void test3DoesNotFireForTheCorrectForm() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                IO::println(Long::toString(3L))
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for the correct `::` form, got: " + msgs, msgs.isEmpty());
    }
}
