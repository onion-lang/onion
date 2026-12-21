package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for compound assignment to indexed lvalues (issue #122) and the
 * underlying fix: xs[i] on a generic collection is typed with the
 * specialized element type instead of the erased one.
 */
public class IndexedCompoundAssignmentSpec extends ShellTest {
    // Indexed compound assignment

    // applies += to a list element
    @Test public void test1AppliesToAListElement() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val xs = [10, 20, 30]
                xs[1] += 5
                return xs.get(1) as Integer
              }
            }
            """, "ListCompoundAssign.on");
        assertSuccess(25, result);
    }

    // applies *= to an array element
    @Test public void test2AppliesToAnArrayElement() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val arr = new Int[3]
                arr[0] = 7
                arr[0] *= 6
                return arr[0]
              }
            }
            """, "ArrayCompoundAssign.on");
        assertSuccess(42, result);
    }

    // types indexed reads with the specialized element type
    @Test public void test3TypesIndexedReadsWithTheSpecializedElementType() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val xs = [40, 1]
                val a: Int = xs[0]
                return a + xs[1]
              }
            }
            """, "IndexedReadElementType.on");
        assertSuccess(41, result);
    }
}
