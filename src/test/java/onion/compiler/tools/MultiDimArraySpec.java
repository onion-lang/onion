package onion.compiler.tools;

import org.junit.Test;

public class MultiDimArraySpec extends ShellTest {
    // Multi-dimensional array support

    // creates and accesses 2D Int arrays
    @Test public void test1CreatesAndAccesses2DIntArrays() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): Int {
                var arr: Int[][] = new Int[3][4];
                arr[0][0] = 10;
                arr[1][2] = 25;
                arr[2][3] = 99;
                var sum: Int = arr[0][0] + arr[1][2] + arr[2][3];
                return sum;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "TwoDArray.on");
        assertSuccess(134, result);
    }

    // creates and accesses 3D String arrays
    @Test public void test2CreatesAndAccesses3DStringArrays() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): Int {
                var arr: String[][][] = new String[2][3][4];
                arr[0][0][0] = "Hello";
                arr[1][2][3] = "World";

                if (arr[0][0][0] == "Hello" && arr[1][2][3] == "World") {
                  return 42;
                }
                return 0;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "ThreeDArray.on");
        assertSuccess(42, result);
    }

    // creates 2D arrays of different sizes per dimension
    @Test public void test3Creates2DArraysOfDifferentSizesPerDimension() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): Int {
                var arr: Int[][] = new Int[5][10];
                arr[4][9] = 123;
                return arr[4][9];
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "JaggedArray.on");
        assertSuccess(123, result);
    }

    // works with array length for multi-dimensional arrays
    @Test public void test4WorksWithArrayLengthForMultiDimensionalArrays() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): Int {
                var arr: Int[][] = new Int[3][4];
                var rows: Int = arr.length;
                var cols: Int = arr[0].length;
                return rows * 10 + cols;  // Should return 34
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "ArrayLength.on");
        assertSuccess(34, result);
    }

    // supports multiple assignments to 2D arrays
    @Test public void test5SupportsMultipleAssignmentsTo2DArrays() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): Int {
                var arr: Int[][] = new Int[3][3];

                arr[0][0] = 1;
                arr[0][1] = 2;
                arr[0][2] = 3;
                arr[1][0] = 4;
                arr[1][1] = 5;
                arr[1][2] = 6;
                arr[2][0] = 7;
                arr[2][1] = 8;
                arr[2][2] = 9;

                var sum: Int = arr[0][0] + arr[0][1] + arr[0][2] +
                               arr[1][0] + arr[1][1] + arr[1][2] +
                               arr[2][0] + arr[2][1] + arr[2][2];

                return sum;  // 1+2+3+4+5+6+7+8+9 = 45
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "MultipleAssignments.on");
        assertSuccess(45, result);
    }
}
