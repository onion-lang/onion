package onion.compiler.tools;

import org.junit.Test;

/**
 * An outer lambda's early `return`s keep their inferred type when its body
 * holds another lambda with early returns. The inner inference used to drop
 * the outer one's collected return types (#3235).
 */
public class NestedClosureReturnInferenceSpec extends ShellTest {
    private onion.tools.ShellOutcome run(String body) {
        return run("""

            import { onion.Option; }
            class Test {
            public:
              static def ch2[U](f: () -> U): U = f()
              static def pick(b: Boolean): Option[Int] = ch2(() -> {
                val x = ch2(() -> { if b { return 1 } 2 })
                if b { return Option::some(x) }
                Option::none()
              })
              static def main(args: String[]): Int {
            $body
              }
            }
            """.replace("$body", body), "None");
    }
    // an outer lambda around an inner early-return lambda

    // infers the outer return from its own returns (generic call)
    @Test public void test1InfersTheOuterReturnFromItsOwnReturnsGenericCall() {
        var result = run("""
                val a = pick(true).getOrElse(0)
                val b = pick(false).getOrElse(-5)
                return a * 10 + b\
            """);
        assertSuccess(5, result);
    }

    // infers the outer return from its own returns (plain val)
    @Test public void test2InfersTheOuterReturnFromItsOwnReturnsPlainVal() {
        var result = run("""
                val f = () -> { val g = () -> { return "a" }; return g() }
                val s: String = f()
                return s.length()\
            """);
        assertSuccess(1, result);
    }
}
