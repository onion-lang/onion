package onion.compiler.tools;

import org.junit.Test;

public class RaggedArraySpec extends ShellTest {
    // new T[n][] (trailing empty dimensions)

    // allocates the outer array and leaves each row null
    @Test public void test1AllocatesTheOuterArrayAndLeavesEachRowNull() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): Int {
                val rows: Int[][] = new Int[3][]
                var nulls: Int = 0
                for var i: Int = 0; i < rows.length; i++ {
                  if rows[i] == null { nulls += 1 }
                }
                return rows.length * 10 + nulls
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "RaggedNull.on");
        assertSuccess(33, result);
    }

    // takes rows of different lengths
    @Test public void test2TakesRowsOfDifferentLengths() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): Int {
                val rows: Int[][] = new Int[3][]
                for var i: Int = 0; i < 3; i++ {
                  rows[i] = new Int[i + 1]
                  rows[i][i] = i + 1
                }
                return rows[0].length + rows[1].length * 10 + rows[2].length * 100 + rows[2][2] * 1000
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "RaggedRows.on");
        assertSuccess(3321, result);
    }

    // infers the array type without an annotation
    @Test public void test3InfersTheArrayTypeWithoutAnAnnotation() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): Int {
                val rows = new String[2][]
                rows[1] = new String[1]
                rows[1][0] = "ok"
                return rows[1][0].length() + rows.length * 10
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "RaggedInfer.on");
        assertSuccess(22, result);
    }

    // mixes sized and empty dimensions
    @Test public void test4MixesSizedAndEmptyDimensions() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): Int {
                val cube: Int[][][] = new Int[2][3][]
                cube[1][2] = new Int[5]
                val deep: Long[][][] = new Long[4][][]
                deep[3] = new Long[2][]
                var n: Int = cube.length + cube[0].length * 10 + cube[1][2].length * 100
                if cube[0][0] == null { n += 1000 }
                return n + deep.length * 10000 + deep[3].length * 100000
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "RaggedMixed.on");
        assertSuccess(241532, result);
    }

    // works for a nullable element type
    @Test public void test5WorksForANullableElementType() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): Int {
                val rows: String?[][] = new String?[2][]
                rows[0] = new String?[3]
                if rows[0][1] == null { return rows[0].length } else { return -1 }
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "RaggedNullable.on");
        assertSuccess(3, result);
    }

    // rejects a size after an empty dimension
    @Test public void test6RejectsASizeAfterAnEmptyDimension() {
        var result = run("""

            val rows = new Int[][3]
            \s\s\s\s\s\s\s\s\
            """, "RaggedBad.on");
        assertFailure(-1, result);
    }
}
