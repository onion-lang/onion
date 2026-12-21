package onion.compiler.tools;

import org.junit.Test;

public class GenericArrayTypeInferenceSpec extends ShellTest {
    // Generic type parameter inference over array-typed arguments

    // infers T from a 1D T[] argument
    @Test public void test1InfersTFromA1DTArgument() {
        var result = run("""

            class Util {
            public:
              static def first[T](arr: T[]): T {
                return arr[0];
              }

              static def main(args: String[]): Int {
                var arr: String[] = new String[3];
                arr[0] = "seven";
                var r: String = Util::first(arr);
                if (r == "seven") { return 1; }
                return 0;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "GenericArray1D.on");
        assertSuccess(1, result);
    }

    // infers T from a 2D T[][] argument
    @Test public void test2InfersTFromA2DTArgument() {
        var result = run("""

            class Util {
            public:
              static def first[T](arr: T[][]): T {
                return arr[0][0];
              }

              static def main(args: String[]): Int {
                var arr: String[][] = new String[3][4];
                arr[0][0] = "forty-two";
                var r: String = Util::first(arr);
                if (r == "forty-two") { return 1; }
                return 0;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "GenericArray2D.on");
        assertSuccess(1, result);
    }

    // infers T from a 3D T[][][] argument
    @Test public void test3InfersTFromA3DTArgument() {
        var result = run("""

            class Util {
            public:
              static def first[T](arr: T[][][]): T {
                return arr[0][0][0];
              }

              static def main(args: String[]): Int {
                var arr: String[][][] = new String[2][3][4];
                arr[0][0][0] = "ninety-nine";
                var r: String = Util::first(arr);
                if (r == "ninety-nine") { return 1; }
                return 0;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "GenericArray3D.on");
        assertSuccess(1, result);
    }
}
