package onion.compiler.tools;

import org.junit.Test;

/**
 * `foreach a: T in array` converts each element to the annotation the way `as`
 * does: widen, narrow, box, unbox (#2984). Each used to fail in code generation
 * (I0000) or in the JVM verifier.
 */
public class ArrayForeachConversionSpec extends ShellTest {
    private onion.tools.ShellOutcome run(String body) {
        return run("""

            class Test {
            public:
              static def main(args: String[]): Int {
            $body
              }
            }
            """.replace("$body", body), "None");
    }
    // foreach with an annotation that differs from the array's element type

    // widens Int[] elements to Long
    @Test public void test1WidensIntElementsToLong() {
        var result = run("""

                val xs: Int[] = new Int[2]
                xs[0] = 3; xs[1] = 4
                var sum: Long = 0L
                foreach a: Long in xs { sum = sum + a }
                return sum as Int
            """);
        assertSuccess(7, result);
    }

    // narrows Long[] elements to Int
    @Test public void test2NarrowsLongElementsToInt() {
        var result = run("""

                val xs: Long[] = new Long[2]
                xs[0] = 5L; xs[1] = 6L
                var sum = 0
                foreach a: Int in xs { sum = sum + a }
                return sum
            """);
        assertSuccess(11, result);
    }

    // boxes Int[] elements into Object
    @Test public void test3BoxesIntElementsIntoObject() {
        var result = run("""

                val xs: Int[] = new Int[2]
                xs[0] = 1; xs[1] = 2
                var n = 0
                foreach o: Object in xs { if o is JInteger { n = n + 1 } }
                return n
            """);
        assertSuccess(2, result);
    }

    // unboxes Object[] elements into Int
    @Test public void test4UnboxesObjectElementsIntoInt() {
        var result = run("""

                val xs: Object[] = new Object[2]
                xs[0] = 8; xs[1] = 9
                var sum = 0
                foreach a: Int in xs { sum = sum + a }
                return sum
            """);
        assertSuccess(17, result);
    }

    // keeps a loop with no conversion unchanged
    @Test public void test5KeepsALoopWithNoConversionUnchanged() {
        var result = run("""

                val xs: Int[] = new Int[2]
                xs[0] = 2; xs[1] = 5
                var sum = 0
                foreach a: Int in xs { sum = sum + a }
                return sum
            """);
        assertSuccess(7, result);
    }
}
