package onion.compiler.tools;

import org.junit.Test;

/**
 * A trailing lambda attaches to a static call without an empty argument list, the way it
 * already does to an instance call: `Future::async { -> compute() }` mirrors
 * `list.map { x -> x * 2 }`. Before this, only `Future::async() { -> ... }` parsed.
 */
public class StaticTrailingLambdaSpec extends ShellTest {
    // a trailing lambda on a static call without parentheses

    // is the only argument of a simple `Type::method` call
    @Test public void test1IsTheOnlyArgumentOfASimpleTypeMethodCall() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val f: Future[Int] = Future::async { -> 21 * 2 }
                return f.await()
              }
            }
            """, "StaticTrailingLambda.on");
        assertSuccess(42, result);
    }

    // binds lambda parameters and reaches a user-defined static method
    @Test public void test2BindsLambdaParametersAndReachesAUserDefinedStaticMethod() {
        var result = run("""

            class Helper {
            public:
              static def twice(f: Function1[Int, Int]): Int = f.call(f.call(1))
            }
            class Test {
            public:
              static def main(args: String[]): Int {
                return Helper::twice { x -> x + 1 }
              }
            }
            """, "StaticTrailingLambdaParams.on");
        assertSuccess(3, result);
    }

    // works on a package-qualified type and inside do notation
    @Test public void test3WorksOnAPackageQualifiedTypeAndInsideDoNotation() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val r: Future[Int] = do[Future] {
                  x <- onion.Future::async { -> 1 }
                  y <- Future::async { ->
                    x + 1
                  }
                  yield x + y
                }
                return r.await()
              }
            }
            """, "StaticTrailingLambdaDo.on");
        assertSuccess(3, result);
    }
}
