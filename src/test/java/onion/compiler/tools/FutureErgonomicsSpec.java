package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for #132 items: void (side-effect-only) lambdas against generic
 * SAM returns, and primitive type-argument boxing in inference
 * (Future::async of an Int lambda is Future[Integer], not Future[int]).
 */
public class FutureErgonomicsSpec extends ShellTest {
    // Future with lambdas

    // accepts a side-effect-only lambda in async
    @Test public void test1AcceptsASideEffectOnlyLambdaInAsync() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val sb = new StringBuffer()
                val f = Future::async(() -> sb.append("ran"))
                f.await()
                return sb.toString()
              }
            }
            """, "VoidLambdaAsync.on");
        assertSuccess("ran", result);
    }

    // boxes primitive results into the Future's type argument
    @Test public void test2BoxesPrimitiveResultsIntoTheFutureSTypeArgument() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val f = Future::async(() -> 21 * 2)
                val sb = new StringBuffer()
                val r = f.await()
                f.onSuccess { v -> sb.append("got " + v) }
                return sb.toString() + ":" + r
              }
            }
            """, "FutureBoxedTypeArg.on");
        assertSuccess("got 42:42", result);
    }

    // chains map with trailing lambdas
    @Test public void test3ChainsMapWithTrailingLambdas() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val g = Future::async(() -> 10).map { x -> (x as Int) + 5 }
                return (g.await() as Int)
              }
            }
            """, "FutureMapChain.on");
        assertSuccess(15, result);
    }
}
