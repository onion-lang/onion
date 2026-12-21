package onion.compiler.tools;

import org.junit.Test;

/**
 * Regression spec for issue #265.
 *
 * `Int + Boolean` previously fell back to string concatenation, inferring the
 * whole expression to String, so an assignment to Int surfaced a confusing
 * "String used" mismatch that hid the offending Boolean operand. When numeric
 * addition fails and NEITHER operand is a String, the compiler now reports an
 * invalid-operand-for-'+' diagnostic instead of silently concatenating.
 *
 * Intentional concatenation (at least one String operand) must still work.
 */
public class AdditionOperandDiagnosticSpec extends ShellTest {
    // addition operand diagnostics (#265)

    // rejects Int + Boolean instead of silently concatenating to String
    @Test public void test1RejectsIntBooleanInsteadOfSilentlyConcatenatingToString() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): Int {
                val x: Int = 5;
                val b: Boolean = true;
                val r: Int = x + b;
                return r;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "IntPlusBoolean.on");
        assertFailure(-1, result);
    }

    // rejects Boolean + Boolean (neither operand is a String)
    @Test public void test2RejectsBooleanBooleanNeitherOperandIsAString() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): String {
                val a: Boolean = true;
                val b: Boolean = false;
                return a + b;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "BoolPlusBool.on");
        assertFailure(-1, result);
    }

    // still concatenates when the left operand is a String literal
    @Test public void test3StillConcatenatesWhenTheLeftOperandIsAStringLiteral() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): String {
                val b: Boolean = true;
                return "flag=" + b;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "StringPlusBool.on");
        assertSuccess("flag=true", result);
    }

    // still concatenates when the right operand is a String literal
    @Test public void test4StillConcatenatesWhenTheRightOperandIsAStringLiteral() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): String {
                val x: Int = 5;
                return x + "s";
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "IntPlusString.on");
        assertSuccess("5s", result);
    }

    // still adds two numbers
    @Test public void test5StillAddsTwoNumbers() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): Int {
                return 3 + 4;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "IntPlusInt.on");
        assertSuccess(7, result);
    }
}
