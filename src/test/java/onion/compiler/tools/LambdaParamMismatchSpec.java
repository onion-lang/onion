package onion.compiler.tools;

import org.junit.Test;

/**
 * Regression coverage for issue #317: an explicit lambda parameter type that
 * mismatches the expected function type must report a clean INCOMPATIBLE_TYPE
 * rather than leaking the synthetic `.call` method / the raw interface's
 * unsubstituted type variable. Exact-match and inferred-parameter lambdas must
 * still compile and run (the boxing/type-variable cases a naive check breaks).
 */
public class LambdaParamMismatchSpec extends ShellTest {
    // lambda explicit parameter type checking

    // rejects a String parameter where Int is expected
    @Test public void test1RejectsAStringParameterWhereIntIsExpected() {
        assertFailure(-1, run("""

            val f: Function1[Int, Int] = (x: String) -> x
            IO::println(f.call(1))
            """, "None"));
    }

    // accepts an exact-match Int parameter (primitive/boxed)
    @Test public void test2AcceptsAnExactMatchIntParameterPrimitiveBoxed() {
        assertSuccess(10, run("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val f: Function1[Int, Int] = (x: Int) -> x * 2
                return f.call(5)
              }
            }
            """, "None"));
    }

    // accepts an inferred parameter lambda
    @Test public void test3AcceptsAnInferredParameterLambda() {
        assertSuccess(10, run("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val f: Function1[Int, Int] = x -> x * 2
                return f.call(5)
              }
            }
            """, "None"));
    }
}
