package onion.compiler.tools;

import org.junit.Test;

/**
 * Execution coverage for `onion.Json` accessors that are documented in
 * docs/reference/stdlib.md (the `getString`/`getInt`/`getLong`/`getDouble`/
 * `getFloat`/`getBoolean`/`getShort`/`getByte` family and their `*Or`
 * defaulted counterparts) but, unlike `getInt`/`getDouble`/`getBoolean`/
 * `getIntOr`/`getStringOr`, were never invoked by a `shell.run` test case:
 * `getLong`, `getFloat`, `getShort`, `getByte`, `getLongOr`, `getDoubleOr`,
 * `getFloatOr`, `getBooleanOr`.
 */
public class JsonAccessorCoverageSpec extends ShellTest {

    // getLong() converts a number to Long
    @Test public void test1GetLongConvertsANumberToLong() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Long {
                val obj = Json::parse("{\\"count\\": 42}")
                val count: Long = Json::getLong(obj, "count")
                return count
              }
            }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess(42L, result);
    }

    // getFloat() converts a number to Float
    @Test public void test2GetFloatConvertsANumberToFloat() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Float {
                val obj = Json::parse("{\\"pi\\": 3.5}")
                val pi: Float = Json::getFloat(obj, "pi")
                return pi
              }
            }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess(3.5f, result);
    }

    // getShort() converts a number to Short
    @Test public void test3GetShortConvertsANumberToShort() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val obj = Json::parse("{\\"n\\": 100}")
                val n: Short = Json::getShort(obj, "n")
                return n as Int
              }
            }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess(100, result);
    }

    // getByte() converts a number to Byte
    @Test public void test4GetByteConvertsANumberToByte() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val obj = Json::parse("{\\"n\\": 7}")
                val n: Byte = Json::getByte(obj, "n")
                return n as Int
              }
            }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess(7, result);
    }

    // getLongOr() returns the value when present and the default when missing
    @Test public void test5GetLongOrReturnsTheValueWhenPresentAndTheDefaultWhenMissing() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("{\\"n\\": 5}")
                return Long::toString(Json::getLongOr(obj, "n", 99L)) + "|" + Long::toString(Json::getLongOr(obj, "missing", 99L))
              }
            }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess("5|99", result);
    }

    // getDoubleOr() returns the value when present and the default when missing
    @Test public void test6GetDoubleOrReturnsTheValueWhenPresentAndTheDefaultWhenMissing() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("{\\"pi\\": 3.5}")
                return Double::toString(Json::getDoubleOr(obj, "pi", 0.0)) + "|" + Double::toString(Json::getDoubleOr(obj, "missing", 1.5))
              }
            }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess("3.5|1.5", result);
    }

    // getFloatOr() returns the value when present and the default when missing
    @Test public void test7GetFloatOrReturnsTheValueWhenPresentAndTheDefaultWhenMissing() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("{\\"pi\\": 2.5}")
                return Float::toString(Json::getFloatOr(obj, "pi", 0.0f)) + "|" + Float::toString(Json::getFloatOr(obj, "missing", 1.5f))
              }
            }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess("2.5|1.5", result);
    }

    // getBooleanOr() returns the value when present and the default when missing
    @Test public void test8GetBooleanOrReturnsTheValueWhenPresentAndTheDefaultWhenMissing() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("{\\"active\\": true}")
                return Boolean::toString(Json::getBooleanOr(obj, "active", false)) + "|" + Boolean::toString(Json::getBooleanOr(obj, "missing", false))
              }
            }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess("true|false", result);
    }
}
