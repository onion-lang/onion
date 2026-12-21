package onion.compiler.tools;

import org.junit.Test;

/**
 * A lambda with the wrong number of parameters for its target functional
 * interface is a compile error, not a VerifyError or a silent no-op (#2069).
 */
public class LambdaArityMismatchSpec extends ShellTest {
    // lambda arity against a functional interface

    // rejects a 1-param lambda for Comparator (2 params)
    @Test public void test1RejectsA1ParamLambdaForComparator2Params() {
        assertFailure(-1, run("""

            val c: Comparator[Int] = (a) -> a
            """, "None"));
    }

    // rejects a 2-param lambda for Function1
    @Test public void test2RejectsA2ParamLambdaForFunction1() {
        assertFailure(-1, run("""

            val c: Function1[Int, Int] = (a, b) -> a
            """, "None"));
    }

    // rejects a sort-by-key lambda passed to List.sort
    @Test public void test3RejectsASortByKeyLambdaPassedToListSort() {
        assertFailure(-1, run("""

            val xs = [3, 1, 2]
            xs.sort { i -> i }
            """, "None"));
    }

    // still accepts the matching arity
    @Test public void test4StillAcceptsTheMatchingArity() {
        assertSuccess("ok", run("""

            def main(args: String[]): String {
              val xs = [3, 1, 2]
              xs.sort { a, b -> a - b }
              val c: Comparator[Int] = (a, b) -> a - b
              return "ok"
            }
            """, "None"));
    }
}
