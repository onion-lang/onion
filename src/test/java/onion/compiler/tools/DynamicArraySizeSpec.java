package onion.compiler.tools;

import org.junit.Test;

/**
 * `new Type[expr]` with a non-literal size expression must allocate an array of
 * that size, not be misread as the parameterized type `Type[expr]`. The grammar
 * disambiguates by trailing context: a bracketed TYPE list followed by `(` is a
 * type-argument list (generic instantiation); a bracketed EXPRESSION is an array
 * dimension. This covers dynamic sizes, multi-dimensional arrays, size
 * expressions, and that generic `new C[T](...)` still parses.
 */
public class DynamicArraySizeSpec extends ShellTest {
    // new Type[expr] array allocation

    // allocates a String array using a variable size
    @Test public void test1AllocatesAStringArrayUsingAVariableSize() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val n: Int = 3
                val arr = new String[n]
                arr[0] = "a"
                arr[1] = "b"
                arr[2] = "c"
                return arr[0] + arr[1] + arr[2] + ":" + arr.length
              }
            }
            """, "None");
        assertSuccess("abc:3", result);
    }

    // still allocates with a literal size
    @Test public void test2StillAllocatesWithALiteralSize() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val arr = new Int[4]
                arr[0] = 10
                arr[3] = 32
                return arr[0] + arr[3] + arr.length
              }
            }
            """, "None");
        assertSuccess(46, result);
    }

    // allocates a multi-dimensional array with variable sizes
    @Test public void test3AllocatesAMultiDimensionalArrayWithVariableSizes() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val rows: Int = 2
                val cols: Int = 3
                val grid = new Int[rows][cols]
                grid[0][0] = 1
                grid[1][2] = 9
                return grid[0][0] + grid[1][2]
              }
            }
            """, "None");
        assertSuccess(10, result);
    }

    // uses an arbitrary expression as the size
    @Test public void test4UsesAnArbitraryExpressionAsTheSize() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val base: Int = 2
                val arr = new Int[base * 3 + 1]
                return arr.length
              }
            }
            """, "None");
        assertSuccess(7, result);
    }

    // uses a member access as the size (new Int[arr.length])
    @Test public void test5UsesAMemberAccessAsTheSizeNewIntArrLength() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val src = new Int[5]
                val copy = new Int[src.length]
                return copy.length
              }
            }
            """, "None");
        assertSuccess(5, result);
    }

    // uses a method call as the size (new String[list.size()])
    @Test public void test6UsesAMethodCallAsTheSizeNewStringListSize() {
        var result = run("""

            import { java.util.* }
            class Test {
            public:
              static def main(args: String[]): Int {
                val list = new ArrayList[String]()
                list.add("a")
                list.add("b")
                list.add("c")
                val arr = new String[list.size()]
                return arr.length
              }
            }
            """, "None");
        assertSuccess(3, result);
    }

    // keeps generic instantiation (new C[T]()) working
    @Test public void test7KeepsGenericInstantiationNewCTWorking() {
        var result = run("""

            import { java.util.* }
            class Test {
            public:
              static def main(args: String[]): Int {
                val list = new ArrayList[String]()
                list.add("x")
                list.add("y")
                val m = new HashMap[String, Integer]()
                m.put("k", 5)
                return list.size() + m.get("k")
              }
            }
            """, "None");
        assertSuccess(7, result);
    }

    // rejects a null size expression with a diagnostic instead of crashing (new Boolean[null])
    @Test public void test8RejectsANullSizeExpressionWithADiagnosticInsteadOfCrashingNewBooleanNull() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val arr: Boolean[] = new Boolean[null]
                return arr.length
              }
            }
            """, "None");
        assertFailure(-1, result);
    }

    // rejects a null size expression in one dimension of a multi-dimensional array
    @Test public void test9RejectsANullSizeExpressionInOneDimensionOfAMultiDimensionalArray() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val grid = new Int[2][null]
                return grid.length
              }
            }
            """, "None");
        assertFailure(-1, result);
    }

    // allocates with an uppercase variable size (new Int[N], not a type arg)
    @Test public void test10AllocatesWithAnUppercaseVariableSizeNewIntNNotATypeArg() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val N: Int = 5
                val arr = new Int[N]
                arr[0] = 7
                return arr[0] + arr.length
              }
            }
            """, "None");
        assertSuccess(12, result);
    }
}
