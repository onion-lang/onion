package onion.compiler.tools;

import org.junit.Test;

/**
 * `arr?.length` on a nullable array used to crash the compiler (I0000) — the
 * array `length` pseudo-field has no affiliation class, and the safe-field-access
 * codegen dereferenced it unconditionally instead of emitting ARRAYLENGTH.
 */
public class SafeArrayLengthSpec extends ShellTest {
    // safe access to an array's length

    // returns the length when the array is non-null
    @Test public void test1ReturnsTheLengthWhenTheArrayIsNonNull() {
        var result = run("""

             static def main(args: String[]): Int {
               val a: Int[]? = new Int[3]
               val m: Int? = a?.length
               return m!!
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(3, result);
    }

    // returns null when the array is null
    @Test public void test2ReturnsNullWhenTheArrayIsNull() {
        var result = run("""

             static def main(args: String[]): String {
               val a: Int[]? = null
               val m: Int? = a?.length
               return "" + m
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("null", result);
    }
}
