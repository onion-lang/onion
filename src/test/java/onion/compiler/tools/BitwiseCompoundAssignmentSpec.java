package onion.compiler.tools;

import org.junit.Test;

public class BitwiseCompoundAssignmentSpec extends ShellTest {
    // Bitwise AND assignment (&=)

    // computes bitwise AND with assignment
    @Test public void test1ComputesBitwiseANDWithAssignment() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var x: Int = 15;
                x &= 10;
                return x;
              }
            }
            """, "None");
        // 15 & 10 = 0b1111 & 0b1010 = 0b1010 = 10
        assertSuccess(10, result);
    }

    // works with larger values
    @Test public void test2WorksWithLargerValues() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var x: Int = 255;
                x &= 15;
                return x;
              }
            }
            """, "None");
        assertSuccess(15, result);
    }
    // Bitwise OR assignment (|=)

    // computes bitwise OR with assignment
    @Test public void test3ComputesBitwiseORWithAssignment() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var x: Int = 10;
                x |= 5;
                return x;
              }
            }
            """, "None");
        // 10 | 5 = 0b1010 | 0b0101 = 0b1111 = 15
        assertSuccess(15, result);
    }

    // works with zero
    @Test public void test4WorksWithZero() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var x: Int = 0;
                x |= 42;
                return x;
              }
            }
            """, "None");
        assertSuccess(42, result);
    }
    // Bitwise XOR assignment (^=)

    // computes bitwise XOR with assignment
    @Test public void test5ComputesBitwiseXORWithAssignment() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var x: Int = 15;
                x ^= 5;
                return x;
              }
            }
            """, "None");
        // 15 ^ 5 = 0b1111 ^ 0b0101 = 0b1010 = 10
        assertSuccess(10, result);
    }

    // XOR with same value results in zero
    @Test public void test6XORWithSameValueResultsInZero() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var x: Int = 12345;
                x ^= 12345;
                return x;
              }
            }
            """, "None");
        assertSuccess(0, result);
    }
    // Left shift assignment (<<=)

    // shifts bits left with assignment
    @Test public void test7ShiftsBitsLeftWithAssignment() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var x: Int = 1;
                x <<= 4;
                return x;
              }
            }
            """, "None");
        assertSuccess(16, result);
    }

    // works with multiple shifts
    @Test public void test8WorksWithMultipleShifts() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var x: Int = 3;
                x <<= 2;
                x <<= 1;
                return x;
              }
            }
            """, "None");
        assertSuccess(24, result);
    }
    // Arithmetic right shift assignment (>>=)

    // shifts bits right with sign extension
    @Test public void test9ShiftsBitsRightWithSignExtension() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var x: Int = 32;
                x >>= 2;
                return x;
              }
            }
            """, "None");
        assertSuccess(8, result);
    }

    // preserves sign for negative numbers
    @Test public void test10PreservesSignForNegativeNumbers() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var x: Int = -16;
                x >>= 2;
                return x;
              }
            }
            """, "None");
        assertSuccess(-4, result);
    }
    // Logical right shift assignment (>>>=)

    // shifts bits right without sign extension for positive
    @Test public void test11ShiftsBitsRightWithoutSignExtensionForPositive() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var x: Int = 64;
                x >>>= 3;
                return x;
              }
            }
            """, "None");
        assertSuccess(8, result);
    }

    // fills with zeros for negative numbers
    @Test public void test12FillsWithZerosForNegativeNumbers() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var x: Int = -1;
                x >>>= 28;
                return x;
              }
            }
            """, "None");
        assertSuccess(15, result);
    }
    // Combined bitwise operations

    // chains multiple bitwise compound assignments
    @Test public void test13ChainsMultipleBitwiseCompoundAssignments() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var x: Int = 240;
                x &= 252;
                x |= 3;
                x ^= 15;
                return x;
              }
            }
            """, "None");
        // 240 & 252 = 240 (0b11110000)
        // 240 | 3 = 243 (0b11110011)
        // 243 ^ 15 = 252 (0b11111100)
        assertSuccess(252, result);
    }

    // works with Long type
    @Test public void test14WorksWithLongType() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Long {
                var x: Long = 1L;
                x <<= 32;
                x |= 1L;
                return x;
              }
            }
            """, "None");
        assertSuccess(4294967297L, result);
    }
}
