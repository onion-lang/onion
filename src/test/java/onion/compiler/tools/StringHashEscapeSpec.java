package onion.compiler.tools;

import org.junit.Test;

/**
 * Regression tests for `\#{` escape in string literals — previously the lexer
 * could not parse a `\#` escape at all, causing "string literal not closed"
 * parse errors.
 */
public class StringHashEscapeSpec extends ShellTest {
    // \\#{ escape in string literals

    // produces a literal #{ without triggering interpolation
    @Test public void test1ProducesALiteralWithoutTriggeringInterpolation() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return "\\#{ not interpolated }"
              }
            }
            """, "StringHashEscape.on");
        assertSuccess("#{ not interpolated }", result);
    }

    // \\#{ can be mixed with real interpolation
    @Test public void test2CanBeMixedWithRealInterpolation() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val name = "world"
                return "hello #{name} and \\#{ escaped }"
              }
            }
            """, "StringHashEscapeMixed.on");
        assertSuccess("hello world and #{ escaped }", result);
    }

    // multiple \\#{ escapes work in one string
    @Test public void test3MultipleEscapesWorkInOneString() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return "\\#{ a } and \\#{ b }"
              }
            }
            """, "StringMultiHashEscape.on");
        assertSuccess("#{ a } and #{ b }", result);
    }

    // normal string interpolation still works after fix
    @Test public void test4NormalStringInterpolationStillWorksAfterFix() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val x = 42
                return "value is #{x}"
              }
            }
            """, "StringInterpStillWorks.on");
        assertSuccess("value is 42", result);
    }
}
