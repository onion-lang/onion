package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for the Future library for asynchronous programming.
 *
 * Note: Some transformation methods (map, flatMap, filter) require generic type
 * parameter inference that Onion's current type system doesn't fully support.
 * These are tested through direct Java interop in more complex scenarios.
 */
public class FutureSpec extends ShellTest {
    // Future
    // factory methods

    // creates a successful future with value
    @Test public void test1CreatesASuccessfulFutureWithValue() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = Future::successful[String]("hello");
                return f.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("hello", result);
    }

    // creates a failed future with exception
    @Test public void test2CreatesAFailedFutureWithException() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = Future::failed[String](new RuntimeException("test error"));
                return if(f.isFailure()) { "failed" } else { "success" }
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("failed", result);
    }

    // async runs operation in background and returns result
    @Test public void test3AsyncRunsOperationInBackgroundAndReturnsResult() {
        var result = run("""

            import { onion.Future; java.lang.Integer; }
            class Test {
            public:
              static def main(args: String[]): Integer {
                val f = Future::async[Integer](() -> { Integer::valueOf(40 + 2) });
                return f.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(42, result);
    }
    // transformation methods

    // map transforms the value when successful
    @Test public void test4MapTransformsTheValueWhenSuccessful() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = Future::successful[String]("hello");
                val f2 = f.map((s: String) -> { s + " world" });
                return f2.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("hello world", result);
    }

    // map propagates failure
    @Test public void test5MapPropagatesFailure() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = Future::failed[String](new RuntimeException("error"));
                val f2 = f.map((s: String) -> { s + " world" });
                return if(f2.isFailure()) { "failed" } else { "success" }
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("failed", result);
    }

    // flatMap chains async operations
    @Test public void test6FlatMapChainsAsyncOperations() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f1 = Future::successful[String]("hello");
                val f2 = f1.flatMap((s: String) -> { Future::successful[String](s + "!") });
                return f2.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("hello!", result);
    }

    // filter keeps value when predicate is true
    @Test public void test7FilterKeepsValueWhenPredicateIsTrue() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = Future::successful[String]("hello");
                val f2 = f.filter((s: String) -> { s.length() > 3 });
                return f2.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("hello", result);
    }

    // filter fails when predicate is false
    @Test public void test8FilterFailsWhenPredicateIsFalse() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): Boolean {
                val f = Future::successful[String]("hi");
                val f2 = f.filter((s: String) -> { s.length() > 3 });
                return f2.isFailure()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(true, result);
    }
    // error handling

    // recover provides fallback value on failure
    @Test public void test9RecoverProvidesFallbackValueOnFailure() {
        var result = run("""

            import { onion.Future; java.lang.Throwable; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = Future::failed[String](new RuntimeException("error"));
                val f2 = f.recover((e: Throwable) -> { "recovered" });
                return f2.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("recovered", result);
    }

    // recover does nothing on success
    @Test public void test10RecoverDoesNothingOnSuccess() {
        var result = run("""

            import { onion.Future; java.lang.Throwable; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = Future::successful[String]("original");
                val f2 = f.recover((e: Throwable) -> { "recovered" });
                return f2.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("original", result);
    }
    // blocking operations

    // getOrElse returns value on success
    @Test public void test11GetOrElseReturnsValueOnSuccess() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = Future::successful[String]("value");
                return f.getOrElse("default")
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("value", result);
    }

    // getOrElse returns default on failure
    @Test public void test12GetOrElseReturnsDefaultOnFailure() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = Future::failed[String](new RuntimeException("error"));
                return f.getOrElse("default")
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("default", result);
    }

    // awaitTimeout returns value within timeout
    @Test public void test13AwaitTimeoutReturnsValueWithinTimeout() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = Future::successful[String]("quick");
                return f.awaitTimeout(1000L)
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("quick", result);
    }
    // status queries

    // isCompleted returns true for completed future
    @Test public void test14IsCompletedReturnsTrueForCompletedFuture() {
        var result = run("""

            import { onion.Future; java.lang.Integer; }
            class Test {
            public:
              static def main(args: String[]): Boolean {
                val f = Future::successful[Integer](Integer::valueOf(1));
                return f.isCompleted()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(true, result);
    }

    // isSuccess returns true for successful future
    @Test public void test15IsSuccessReturnsTrueForSuccessfulFuture() {
        var result = run("""

            import { onion.Future; java.lang.Integer; }
            class Test {
            public:
              static def main(args: String[]): Boolean {
                val f = Future::successful[Integer](Integer::valueOf(1));
                return f.isSuccess()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(true, result);
    }

    // isFailure returns true for failed future
    @Test public void test16IsFailureReturnsTrueForFailedFuture() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): Boolean {
                val f = Future::failed[String](new RuntimeException("error"));
                return f.isFailure()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(true, result);
    }
    // type inference

    // infers type argument for static method from argument type
    @Test public void test17InfersTypeArgumentForStaticMethodFromArgumentType() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = Future::successful("hello");
                return f.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("hello", result);
    }

    // infers lambda parameter type from context
    @Test public void test18InfersLambdaParameterTypeFromContext() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = Future::successful[String]("hello");
                val f2 = f.map((s) -> { s + " world" });
                return f2.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("hello world", result);
    }

    // chains type inference through multiple map calls
    @Test public void test19ChainsTypeInferenceThroughMultipleMapCalls() {
        var result = run("""

            import { onion.Future; java.lang.Integer; }
            class Test {
            public:
              static def main(args: String[]): Integer {
                val f1 = Future::successful("test");
                val f2 = f1.map((s) -> { Integer::valueOf(s.length()) });
                val f3 = f2.map((n) -> { Integer::valueOf(n.intValue() * 2) });
                return f3.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(8, result);
    }

    // supports trailing lambda syntax for instance method
    @Test public void test20SupportsTrailingLambdaSyntaxForInstanceMethod() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = Future::successful[String]("hello");
                val f2 = f.map() { s -> s + " world" };
                return f2.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("hello world", result);
    }

    // supports trailing lambda with type inference
    @Test public void test21SupportsTrailingLambdaWithTypeInference() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = Future::successful("hi");
                val f2 = f.map() { s -> s + "!" };
                return f2.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("hi!", result);
    }
    // conversion methods

    // toOption returns Some for success
    @Test public void test22ToOptionReturnsSomeForSuccess() {
        var result = run("""

            import { onion.Future; onion.Option; }
            class Test {
            public:
              static def main(args: String[]): Boolean {
                val f = Future::successful[String]("value");
                val opt = f.toOption();
                return opt.isDefined()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(true, result);
    }

    // toOption returns None for failure
    @Test public void test23ToOptionReturnsNoneForFailure() {
        var result = run("""

            import { onion.Future; onion.Option; }
            class Test {
            public:
              static def main(args: String[]): Boolean {
                val f = Future::failed[String](new RuntimeException("error"));
                val opt = f.toOption();
                return opt.isEmpty()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(true, result);
    }

    // toResult returns Ok for success
    @Test public void test24ToResultReturnsOkForSuccess() {
        var result = run("""

            import { onion.Future; onion.Result; }
            class Test {
            public:
              static def main(args: String[]): Boolean {
                val f = Future::successful[String]("value");
                val res = f.toResult();
                return res.isOk()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(true, result);
    }

    // toResult returns Err for failure
    @Test public void test25ToResultReturnsErrForFailure() {
        var result = run("""

            import { onion.Future; onion.Result; }
            class Test {
            public:
              static def main(args: String[]): Boolean {
                val f = Future::failed[String](new RuntimeException("error"));
                val res = f.toResult();
                return res.isErr()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(true, result);
    }
    // do notation

    // desugars single yield to successful
    @Test public void test26DesugarsSingleYieldToSuccessful() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = do[Future] { yield "hello" };
                return f.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("hello", result);
    }

    // desugars bind with arrow notation
    @Test public void test27DesugarsBindWithArrowNotation() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = do[Future] {
                  x <- Future::successful("hello");
                  yield x + " world"
                };
                return f.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("hello world", result);
    }

    // chains multiple bindings
    @Test public void test28ChainsMultipleBindings() {
        var result = run("""

            import { onion.Future; java.lang.Integer; }
            class Test {
            public:
              static def main(args: String[]): Integer {
                val f = do[Future] {
                  x <- Future::successful(Integer::valueOf(10));
                  y <- Future::successful(Integer::valueOf(20));
                  z <- Future::successful(Integer::valueOf(12));
                  yield Integer::valueOf(x.intValue() + y.intValue() + z.intValue())
                };
                return f.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(42, result);
    }

    // supports final expression without yield
    @Test public void test29SupportsFinalExpressionWithoutYield() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = do[Future] {
                  x <- Future::successful("test");
                  x + "!"
                };
                return f.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("test!", result);
    }

    // works with type inference
    @Test public void test30WorksWithTypeInference() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f = do[Future] {
                  x <- Future::successful("hi");
                  y <- Future::successful(" there");
                  yield x + y
                };
                return f.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("hi there", result);
    }
    // combining futures

    // race returns the value shared by both completed futures
    @Test public void test31RaceReturnsTheValueSharedByBothCompletedFutures() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): Int {
                val f1 = Future::successful[Int](42);
                val f2 = Future::successful[Int](42);
                val raced = f1.race(f2);
                return raced.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(42, result);
    }

    // all combines multiple futures into a List of results in order
    @Test public void test32AllCombinesMultipleFuturesIntoAListOfResultsInOrder() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val f1 = Future::successful[Int](1);
                val f2 = Future::successful[Int](2);
                val f3 = Future::successful[Int](3);
                val combined = Future::all(f1, f2, f3);
                return combined.await().toString()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("[1, 2, 3]", result);
    }

    // all accepts a dynamically built List[Future[T]], not just varargs
    @Test public void test33AllAcceptsADynamicallyBuiltListFutureTNotJustVarargs() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val fs: List[Future[Int]] = [Future::successful[Int](1), Future::successful[Int](2), Future::successful[Int](3)];
                val combined = Future::all(fs);
                return combined.await().toString()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("[1, 2, 3]", result);
    }

    // all keeps the element type, so the result assigns to Future[List[Int]]
    @Test public void test34AllKeepsTheElementTypeSoTheResultAssignsToFutureListInt() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                val fs: List[Future[Int]] = [Future::successful[Int](1), Future::successful[Int](2)];
                val combined: Future[List[Int]] = Future::all(fs);
                val viaVarargs: Future[List[Int]] = Future::all(Future::successful[Int](3), Future::successful[Int](4));
                return combined.await().toString() + viaVarargs.await().toString()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("[1, 2][3, 4]", result);
    }

    // first returns the value shared by both completed futures
    @Test public void test35FirstReturnsTheValueSharedByBothCompletedFutures() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): Int {
                val f1 = Future::successful[Int](42);
                val f2 = Future::successful[Int](42);
                val firstDone = Future::first(f1, f2);
                return firstDone.await()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(42, result);
    }

    // first with no futures reports an error instead of hanging forever
    @Test public void test36FirstWithNoFuturesReportsAnErrorInsteadOfHangingForever() {
        var result = run("""

            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): String {
                try {
                  val f: Future[Int] = Future::first();
                  return f.awaitTimeout(2000L).toString()
                } catch e: Exception {
                  return "rejected: " + e.message()
                }
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("rejected: Future.first: requires at least one future", result);
    }
}
