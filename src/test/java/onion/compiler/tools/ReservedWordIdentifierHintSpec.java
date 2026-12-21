package onion.compiler.tools;

import org.junit.Test;

/**
 * A hard keyword token (`class`, `type`, `case`, ...) used where an identifier is
 * expected, e.g. `val class = 5`. Onion lets a reserved word be used as an
 * identifier by escaping it with backticks (`` `class` ``), but the raw
 * expected-token dump (`<ID>, <QUOTED_ID>`) never mentions that. A *soft* keyword
 * like `conforms`/`from`/`shape` lexes as a plain `<ID>` and is already a legal
 * identifier on its own, so it must not trigger this hint.
 */
public class ReservedWordIdentifierHintSpec extends ShellTest {
    // reserved word used as an identifier

    // hints at backtick-escaping for `val class = 5` at top level
    @Test public void test1HintsAtBacktickEscapingForValClass5AtTopLevel() {
        var msgs = messages("""

            val class = 5
            IO::println(class)
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning backtick-escaped `class`, got: " + msgs, msgs.contains("`class`"));
    }

    // hints at backtick-escaping for a `type` local inside a method body
    @Test public void test2HintsAtBacktickEscapingForATypeLocalInsideAMethodBody() {
        var msgs = messages("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val type = 5
                IO::println(type)
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning backtick-escaped `type`, got: " + msgs, msgs.contains("`type`"));
    }

    // does not fire for the correct backtick-escaped form
    @Test public void test3DoesNotFireForTheCorrectBacktickEscapedForm() {
        var msgs = messages("""

            val `class` = 5
            IO::println(`class`)
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for the correct backtick-escaped form, got: " + msgs, msgs.isEmpty());
    }

    // does not fire for the soft keyword `conforms` used as a plain identifier
    @Test public void test4DoesNotFireForTheSoftKeywordConformsUsedAsAPlainIdentifier() {
        var msgs = messages("""

            val conforms = 5
            IO::println(conforms)
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for the soft keyword `conforms` used as an identifier, got: " + msgs, msgs.isEmpty());
    }
}
