package onion.compiler.tools;

import org.junit.Test;

/**
 * Arrays are covariant only in a REFERENCE component (`String[] <: Object[]`);
 * primitive-component arrays are INVARIANT on the JVM (`int[]` is not a
 * `long[]`). Assigning `int[]` to `long[]` used to be accepted via numeric
 * widening of the element type, then failed at runtime with a ClassCastException
 * (a wrong array checkcast). See issue #310.
 */
public class ArrayInvarianceSpec extends ShellTest {
    // primitive arrays are invariant

    // rejects assigning an int[] to a long[] at compile time
    @Test public void test1RejectsAssigningAnIntToALongAtCompileTime() {
        var result = run("""

             static def main(args: String[]): void {
               val x: Long[] = new Int[2]
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertFailure(-1, result);
        // was: accepted, then ClassCastException at runtime
    }

    // still allows a primitive array to itself
    @Test public void test2StillAllowsAPrimitiveArrayToItself() {
        var result = run("""

             static def main(args: String[]): Int {
               val x: Int[] = new Int[3]
               return x.length
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(3, result);
    }
    // reference arrays stay covariant

    // allows a String[] where an Object[] is expected
    @Test public void test3AllowsAStringWhereAnObjectIsExpected() {
        var result = run("""

             import { java.lang.* }
             static def main(args: String[]): Int {
               val x: Object[] = new String[2]
               return x.length
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(2, result);
    }
    // merging incompatible primitive-array branches (#310)

    // types the merge as Object and runs without a wrong array checkcast
    @Test public void test4TypesTheMergeAsObjectAndRunsWithoutAWrongArrayCheckcast() {
        var result = run("""

             static def main(args: String[]): String {
               val xs = if true { new Int[2] } else { new Long[2] }
               return "done"
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("done", result);
        // was: ClassCastException [I -> [J
    }
}
