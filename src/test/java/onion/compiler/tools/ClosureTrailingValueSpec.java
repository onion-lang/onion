package onion.compiler.tools;

import org.junit.Test;

/**
 * A block lambda with an early `return <value>` also returns its last expression.
 * It used to evaluate that expression and return null instead (#3025).
 */
public class ClosureTrailingValueSpec extends ShellTest {
    private onion.tools.ShellOutcome run(String body) {
        return run("""

            class Test {
            public:
              static def main(args: String[]): Int {
            $body
              }
            }
            """.replace("$body", body), "None");
    }
    // a block lambda with an early return

    // returns its last expression on the other path (Int)
    @Test public void test1ReturnsItsLastExpressionOnTheOtherPathInt() {
        var result = run("""
                val n: (Boolean) -> Int = (c) -> {
                  if c { return 5 }
                  40
                }
                return n(false) + n(true) * 100\
            """);
        assertSuccess(540, result);
    }

    // returns its last expression on the other path (String)
    @Test public void test2ReturnsItsLastExpressionOnTheOtherPathString() {
        var result = run("""
                val s: (Boolean) -> String = (c) -> {
                  if c { return "early" }
                  "late"
                }
                return s(false).length() * 10 + s(true).length()\
            """);
        assertSuccess(45, result);
    }

    // types the last expression against the expected return type (Object)
    @Test public void test3TypesTheLastExpressionAgainstTheExpectedReturnTypeObject() {
        var result = run("""
                val describe: (Int) -> Object = (x) -> {
                  if x == 0 { return "zero" }
                  x
                }
                return (describe(0) as String).length() * 10 + (describe(7) as Integer).intValue()\
            """);
        assertSuccess(47, result);
    }

    // counts the last expression when the return type is inferred
    @Test public void test4CountsTheLastExpressionWhenTheReturnTypeIsInferred() {
        var result = run("""
                val xs = [1, -2, 3]
                val zs = xs.map { x ->
                  if x < 0 { return "neg" }
                  x * 10
                }
                return zs.size + (if zs.toString() == "[10, neg, 30]" { 100 } else { 0 }) + 1000\
            """);
        assertSuccess(1103, result);
    }

    // pins a generic call in the last expression from the expected type
    @Test public void test5PinsAGenericCallInTheLastExpressionFromTheExpectedType() {
        var result = run("""
                val r: (Boolean) -> onion.Result[Int, String] = (c) -> {
                  if c { return onion.Result::err("bad") }
                  onion.Result::ok(3)
                }
                return r(false).getOrElse(0) + (if r(true).isErr() { 10 } else { 0 })\
            """);
        assertSuccess(13, result);
    }

    // returns a trailing if/else
    @Test public void test6ReturnsATrailingIfElse() {
        var result = run("""
                val d: (Boolean) -> Int = (c) -> {
                  if c { return 1 }
                  if c { 2 } else { 3 }
                }
                return d(false) + 1 + d(true) * 10\
            """);
        assertSuccess(14, result);
    }

    // returns a trailing try/catch
    @Test public void test7ReturnsATrailingTryCatch() {
        var result = run("""
                val d: (Boolean) -> Int = (c) -> {
                  if c { return 1 }
                  try { Integer::parseInt("x") } catch e: NumberFormatException { 6 }
                }
                return d(false) + d(true) * 10\
            """);
        assertSuccess(16, result);
    }

    // returns an assignment's value, as a lambda with no return does
    @Test public void test8ReturnsAnAssignmentSValueAsALambdaWithNoReturnDoes() {
        var result = run("""
                var k = 0
                val f: (Boolean) -> Int = (c) -> { k += 7 }
                val g: (Boolean) -> Int = (c) -> {
                  if c { return 5 }
                  k += 7
                }
                var hits = 0
                val h: (Boolean) -> Object = (c) -> {
                  if c { return "x" }
                  hits = hits + 1
                }
                return f(false) + g(false) + g(true) * 100 + (if h(false).toString() == "1" { 1000 } else { 0 })\
            """);
        // f: 7, g(false): 14, g(true): 5, h(false): 1
        assertSuccess(1521, result);
    }

    // returns an assignment's value through an inferred return type
    @Test public void test9ReturnsAnAssignmentSValueThroughAnInferredReturnType() {
        var result = run("""
                val xs: List[Int] = [1, -2, 3]
                val ys = xs.map { x ->
                  if x < 0 { return 0 }
                  var y = x
                  y = y * 10
                }
                return ys[0] + ys[1] + ys[2]\
            """);
        assertSuccess(40, result);
    }

    // keeps a void last expression a statement
    @Test public void test10KeepsAVoidLastExpressionAStatement() {
        var result = run("""
                val g: (Boolean) -> Object = (c) -> {
                  if c { return "x" }
                  IO::print("")
                }
                return if g(false) == null { 10 } else { 0 }\
            """);
        assertSuccess(10, result);
    }

    // still ends in a throw
    @Test public void test11StillEndsInAThrow() {
        var result = run("""
                val f: (Boolean) -> Int = (c) -> {
                  if c { return 7 }
                  throw new Exception("no")
                }
                return f(true)\
            """);
        assertSuccess(7, result);
    }
}
