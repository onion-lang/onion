package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for issue #233: a throw-only lambda body (a closure that never returns
 * normally) used to infer an Object element type when passed to a generative
 * generic method, e.g. `Future::async(() -> { throw ... })` produced
 * `Future[Object]` and failed to match the expected `Future[String]`.
 *
 * The closure is now routed through bidirectional inference so the expected
 * parameter/return type pins the type variable before the bottom body is
 * widened to Object.
 */
public class ThrowOnlyClosureSpec extends ShellTest {
    // throw-only closures against generic methods

    // infers the expected element type for Future::async
    @Test public void test1InfersTheExpectedElementTypeForFutureAsync() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val f: Future[String] = Future::async(() -> { throw new RuntimeException("x") })
                return "compiled"
              }
            }
            """, "ThrowOnlyAsync.on");
        assertSuccess("compiled", result);
    }

    // honors an explicit type argument with a throw-only body
    @Test public void test2HonorsAnExplicitTypeArgumentWithAThrowOnlyBody() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val f: Future[String] = Future::async[String](() -> { throw new RuntimeException("x") })
                return "compiled"
              }
            }
            """, "ThrowOnlyAsyncExplicit.on");
        assertSuccess("compiled", result);
    }

    // infers through a user-defined generic method
    @Test public void test3InfersThroughAUserDefinedGenericMethod() {
        var result = run("""

            class Box {
            public:
              static def make[T](f: Function0[T]): T {
                return null
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val s: String = Box::make(() -> { throw new RuntimeException("x") })
                return "compiled"
              }
            }
            """, "ThrowOnlyBox.on");
        assertSuccess("compiled", result);
    }

    // accepts a throw-only body whose paths all complete abruptly
    @Test public void test4AcceptsAThrowOnlyBodyWhosePathsAllCompleteAbruptly() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val f: Future[String] = Future::async(() -> {
                  if true { throw new RuntimeException("a") } else { throw new RuntimeException("b") }
                })
                return "compiled"
              }
            }
            """, "ThrowOnlyIfElse.on");
        assertSuccess("compiled", result);
    }

    // still infers a normal value-returning body
    @Test public void test5StillInfersANormalValueReturningBody() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val f: Future[Int] = Future::async(() -> { 42 })
                return "compiled"
              }
            }
            """, "ValueBodyAsync.on");
        assertSuccess("compiled", result);
    }

    // reports a clean error for a wrong-arity explicit type argument
    @Test public void test6ReportsACleanErrorForAWrongArityExplicitTypeArgument() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val f: Future[String] = Future::async[String, Int](() -> { throw new RuntimeException("x") })
                return "compiled"
              }
            }
            """, "ThrowOnlyWrongArity.on");
        assertFailure(-1, result);
    }
}
