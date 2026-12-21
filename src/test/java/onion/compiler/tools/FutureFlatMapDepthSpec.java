package onion.compiler.tools;

import org.junit.Test;

/** #2040: a recursive Future::flatMap / do[Future] chain must not overflow the stack. */
public class FutureFlatMapDepthSpec extends ShellTest {
    // recursive Future chains

    // flatMap recursion 200000 levels deep completes
    @Test public void test1FlatMapRecursion200000LevelsDeepCompletes() {
        var result = run("""

            class Test {
            public:
              static def chain(n: Int): Future[Int] {
                if n <= 0 { return Future::successful(0) }
                return Future::successful(0).flatMap((x: Int) -> Test::chain(n - 1))
              }
              static def main(args: String[]): Int {
                return Test::chain(200000).await()
              }
            }
            """, "DeepFlatMap.on");
        assertSuccess(0, result);
    }

    // do[Future] recursion 200000 levels deep completes
    @Test public void test2DoFutureRecursion200000LevelsDeepCompletes() {
        var result = run("""

            class Test {
            public:
              static def chain(n: Int): Future[Int] {
                if n <= 0 { return Future::successful(0) }
                return do[Future] { x <- Future::successful(1); y <- Test::chain(n - 1); yield x + y }
              }
              static def main(args: String[]): Int {
                return Test::chain(200000).await()
              }
            }
            """, "DeepDoFuture.on");
        assertSuccess(200000, result);
    }
}
