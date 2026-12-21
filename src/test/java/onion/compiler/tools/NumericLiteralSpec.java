package onion.compiler.tools;

import org.junit.Test;

/** Numeric literal ergonomics: underscore separators and binary literals. */
public class NumericLiteralSpec extends ShellTest {
    // Numeric literals

    // accepts underscore separators in int, long, hex and double literals
    @Test public void test1AcceptsUnderscoreSeparatorsInIntLongHexAndDoubleLiterals() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val big = 1_000_000
                val hex = 0xFF_FF
                val lng = 1_000_000_000_000L
                val dbl = 1_234.5
                return "" + big + " " + hex + " " + lng + " " + dbl
              }
            }
            """, "Underscores.on");
        assertSuccess("1000000 65535 1000000000000 1234.5", result);
    }

    // accepts binary literals with suffixes
    @Test public void test2AcceptsBinaryLiteralsWithSuffixes() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val b = 0b1010_1010
                val l = 0b1111L
                return "" + b + " " + l
              }
            }
            """, "BinaryLiterals.on");
        assertSuccess("170 15", result);
    }

    // accepts both lowercase and uppercase float/double suffixes (f/F/d/D)
    @Test public void test3AcceptsBothLowercaseAndUppercaseFloatDoubleSuffixesFFDD() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val a: Float  = 2.5f
                val b: Float  = 2.5F
                val c: Double = 2.5d
                val e: Double = 2.5D
                val g: Float  = 3f
                return "" + a + " " + b + " " + c + " " + e + " " + g
              }
            }
            """, "FloatSuffixes.on");
        assertSuccess("2.5 2.5 2.5 2.5 3.0", result);
    }

    // reads a trailing B in a hex literal as a digit, not a Byte suffix (#2324)
    @Test public void test4ReadsATrailingBInAHexLiteralAsADigitNotAByteSuffix2324() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val a: Int = 0xAB
                val b: Int = 0x1FFB
                val c: Long = 0xABL
                val d: Short = 0x1S
                return "" + a + " " + b + " " + c + " " + d + " " + 0xFFB + " " + 0x1B
              }
            }
            """, "HexBDigit.on");
        assertSuccess("171 8187 171 1 4091 27", result);
    }
}
