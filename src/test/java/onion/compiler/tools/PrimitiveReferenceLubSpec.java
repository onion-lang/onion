package onion.compiler.tools;

import org.junit.Test;

/**
 * Regression tests for issue #308: the least-upper-bound of a PRIMITIVE branch
 * and a REFERENCE branch boxes the primitive to its wrapper and computes the
 * reference LUB, instead of taking the first branch's type and rejecting the
 * second (E0000). So `if b { 1 } else { "s" }` merges to Object (Integer|String)
 * rather than failing, and `Integer|Number` merges to Number.
 */
public class PrimitiveReferenceLubSpec extends ShellTest {
    // branch LUB of a primitive branch and a reference branch

    // a) Int then, String else, declared Object return, compiles and runs
    @Test public void test1AIntThenStringElseDeclaredObjectReturnCompilesAndRuns() {
        var result = run("""

             def f(b: Boolean): Object = if b { 1 } else { "s" }
             static def main(args: String[]): String {
               return "" + f(true) + ":" + f(false)
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("1:s", result);
    }

    // b) String then, Int else (reversed) also merges to Object
    @Test public void test2BStringThenIntElseReversedAlsoMergesToObject() {
        var result = run("""

             def g(b: Boolean): Object = if b { "s" } else { 1 }
             static def main(args: String[]): String {
               return "" + g(true) + ":" + g(false)
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("s:1", result);
    }

    // c) val bound to an Object-typed if-merge of Int and String
    @Test public void test3CValBoundToAnObjectTypedIfMergeOfIntAndString() {
        var result = run("""

             static def main(args: String[]): String {
               val b = true
               val x: Object = if b { 1 } else { "s" }
               return "" + x
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("1", result);
    }

    // d) Integer and Number branches merge to Number
    @Test public void test4DIntegerAndNumberBranchesMergeToNumber() {
        var result = run("""

             import { java.lang.Number as Num }
             static def main(args: String[]): String {
               val n: Num = (java.lang.Integer::valueOf(5) as Num)
               val b = true
               val r: Num = if b { 1 } else { n }
               return "" + r
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("1", result);
    }

    // e) UNCHANGED: both-Int branches stay Int
    @Test public void test5EUNCHANGEDBothIntBranchesStayInt() {
        var result = run("""

             static def main(args: String[]): Int {
               val b = true
               return if b { 1 } else { 2 }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(1, result);
    }
}
