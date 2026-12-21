package onion.compiler.tools;

import org.junit.Test;

/**
 * A basic-type keyword (Long, Int, Double, ...) may be used as a static-call
 * receiver; it maps to its boxed class, so `Long::toString(42L)` calls
 * java.lang.Long.toString. Basic-type keywords are otherwise reserved words, so
 * this was previously a syntax error.
 */
public class BasicTypeStaticCallSpec extends ShellTest {
    // basic-type keyword static receiver

    // Long::toString
    @Test public void test1LongToString() {
        assertSuccess("42", run("def main(args: String[]): String { return Long::toString(42L) }", "None"));
    }

    // Int::parseInt maps to Integer
    @Test public void test2IntParseIntMapsToInteger() {
        assertSuccess(7, run("def main(args: String[]): Int { return Int::parseInt(\"7\") }", "None"));
    }

    // Long::MAX_VALUE static field
    @Test public void test3LongMAXVALUEStaticField() {
        assertSuccess(9223372036854775807L, run("def main(args: String[]): Long { return Long::MAX_VALUE }", "None"));
    }

    // does not disturb basic types in type positions
    @Test public void test4DoesNotDisturbBasicTypesInTypePositions() {
        var r = run("""

            def main(args: String[]): Int {
              val xs = new Int[3]
              xs[0] = 5
              val y = (5 as Long)
              return xs[0] + (y as Int)
            }
            """, "None");
        assertSuccess(10, r);
    }
}
