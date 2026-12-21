package onion.compiler.tools;

import org.junit.Test;

/** #3041: a bare `return` in a lambda whose result type is inferred is a `void` early exit. */
public class LambdaBareReturnSpec extends ShellTest {
    // bare return in a lambda with an inferred result

    // exits early from a side-effect lambda
    @Test public void test1ExitsEarlyFromASideEffectLambda() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                var total = 0
                val add = (x: Int) -> { if x < 0 { return } total += x; val done = 1 }
                add(5)
                add(-3)
                add(2)
                val h = (x: Int) -> { if x < 0 { return } }
                h(1)
                h(-1)
                return total.toString()
              }
            }
            """, "LambdaBareReturn.on");
        assertSuccess("7", result);
    }

    // still rejects a bare return against a value-returning target
    @Test public void test2StillRejectsABareReturnAgainstAValueReturningTarget() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val f: Function1[Int, String] = (x: Int) -> { if x < 0 { return } "a" }
                return f(1)
              }
            }
            """, "LambdaBareReturnTarget.on");
        assertFailure(-1, result);
    }
}
