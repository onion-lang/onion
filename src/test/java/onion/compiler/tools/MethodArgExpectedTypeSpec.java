package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for issue #232 (method-argument sub-case): the expected parameter type
 * is now propagated into a generic call that appears in argument position, so
 * its type arguments are pinned instead of defaulting to Object.
 *
 * `take(Result::ok(7))` where `take` expects `Result[Integer, String]` used to
 * fail with `take(Result[Int, Object]) not found`: the argument `Result::ok(7)`
 * was typed with no expected type, so `Result::ok`'s error type parameter E was
 * left unbound and defaulted to Object, which is not assignable to the expected
 * `Result[Integer, String]` under invariant generics.
 *
 * When resolution finds no applicable method, the compiler now narrows the
 * candidates to a single one by name and arity, re-types the malleable
 * arguments (a generic static/unqualified call, or a collection literal)
 * against that candidate's parameter types, and retries resolution.
 */
public class MethodArgExpectedTypeSpec extends ShellTest {
    // expected-type propagation into a method argument

    // pins the error type of Result::ok passed to a top-level function
    @Test public void test1PinsTheErrorTypeOfResultOkPassedToATopLevelFunction() {
        var result = run("""

            def take(r: Result[Integer, String]): Int = r.getOrElse(-1)
            def main(args: String[]): Int { return take(Result::ok(7)) }
            """, "TopLevelResultArg.on");
        assertSuccess(7, result);
    }

    // pins Result::ok passed to a generic context-bound function (#232 repro)
    @Test public void test2PinsResultOkPassedToAGenericContextBoundFunction232Repro() {
        var result = run("""

            trait Show[T] { def show(x: T): String }
            instance Show[Integer] { def show(x: Integer): String = "n" + x }
            def render[T: Show](r: Result[T, String]): String = r.map((x) -> Show[T]::show(x)).getOrElse("err")
            def main(args: String[]): String { return render(Result::ok(42)) }
            """, "RenderResultArg.on");
        assertSuccess("n42", result);
    }

    // pins the error type of Result::ok passed to an instance method
    @Test public void test3PinsTheErrorTypeOfResultOkPassedToAnInstanceMethod() {
        var result = run("""

            class Box {
            public:
              def unwrap(r: Result[Integer, String]): Int = r.getOrElse(-1)
            }
            def main(args: String[]): Int {
              val b = new Box()
              return b.unwrap(Result::ok(11))
            }
            """, "InstanceResultArg.on");
        assertSuccess(11, result);
    }

    // pins the error type of Result::ok passed to a static method
    @Test public void test4PinsTheErrorTypeOfResultOkPassedToAStaticMethod() {
        var result = run("""

            class Helper {
            public:
              static def take(r: Result[Integer, String]): Int = r.getOrElse(-1)
            }
            def main(args: String[]): Int { return Helper::take(Result::ok(5)) }
            """, "StaticResultArg.on");
        assertSuccess(5, result);
    }

    // pins Option::some passed as an argument
    @Test public void test5PinsOptionSomePassedAsAnArgument() {
        var result = run("""

            def unwrap(o: Option[Integer]): Int = o.getOrElse(-1)
            def main(args: String[]): Int { return unwrap(Option::some(9)) }
            """, "OptionSomeArg.on");
        assertSuccess(9, result);
    }

    // takes the error branch when the argument is Result::err
    @Test public void test6TakesTheErrorBranchWhenTheArgumentIsResultErr() {
        var result = run("""

            def take(r: Result[Integer, String]): Int = r.getOrElse(-3)
            def main(args: String[]): Int { return take(Result::err("bad")) }
            """, "ResultErrArg.on");
        assertSuccess(-3, result);
    }
    // existing resolution is preserved

    // still resolves an ordinary overloaded call
    @Test public void test7StillResolvesAnOrdinaryOverloadedCall() {
        var result = run("""

            def g(x: Integer): String = "int"
            def g(x: String): String = "str"
            def main(args: String[]): String { return g(3) + g("x") }
            """, "OverloadPreserved.on");
        assertSuccess("intstr", result);
    }

    // still reports an ambiguous overloaded call
    @Test public void test8StillReportsAnAmbiguousOverloadedCall() {
        var result = run("""

            def f(x: Integer): Int = 1
            def f(x: String): Int = 2
            def main(args: String[]): Int { return f(null) }
            """, "AmbiguousPreserved.on");
        assertFailure(-1, result);
    }

    // still reports a genuine not-found call
    @Test public void test9StillReportsAGenuineNotFoundCall() {
        var result = run("""

            def take(r: Result[Integer, String]): Int = r.getOrElse(-1)
            def main(args: String[]): Int { return take("not a result") }
            """, "NotFoundPreserved.on");
        assertFailure(-1, result);
    }

    // still resolves a non-generic argument
    @Test public void test10StillResolvesANonGenericArgument() {
        var result = run("""

            def take(r: Result[Integer, String]): Int = r.getOrElse(-1)
            def make(): Result[Integer, String] = Result::ok(4)
            def main(args: String[]): Int { return take(make()) }
            """, "NonGenericArg.on");
        assertSuccess(4, result);
    }
}
