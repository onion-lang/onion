package onion.compiler.tools;

import org.junit.Test;

/**
 * Regression for #1971: a closure created inside a classic C-style
 * `for var i: Int = 0; i < n; i++ { }` loop captured a single storage cell
 * shared across every iteration, so every closure observed only `i`'s final
 * post-loop value. `i` is reassigned by the loop's own `i++` update, so it is
 * boxed for closure capture; the box was only ever freshly allocated at the
 * `for`-init (the first place codegen sees a `SetLocal` for that slot), and
 * every `i++` thereafter just mutated that same box in place. `foreach` does
 * not have this problem because its element variable is assigned exactly
 * once, lexically inside the loop body, so a fresh box is allocated on every
 * iteration automatically.
 */
public class ForLoopClosureCaptureSpec extends ShellTest {
    // a closure capturing a C-style for loop's induction variable

    // sees each iteration's own value, not just the final one (#1971)
    @Test public void test1SeesEachIterationSOwnValueNotJustTheFinalOne1971() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val fns: List[Function0[Int]] = []
                for var i: Int = 0; i < 5; i++ {
                  fns.add(() -> i)
                }
                var result = ""
                foreach f: Function0[Int] in fns {
                  result = result + f() + " "
                }
                return result.trim()
              }
            }
            """, "ForLoopClosureCapture.on");
        assertSuccess("0 1 2 3 4", result);
    }

    // still lets a closure mutate the induction variable when it is never reassigned in the body
    @Test public void test2StillLetsAClosureMutateTheInductionVariableWhenItIsNeverReassignedInTheBody() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                var last: Int = -1
                for var i: Int = 0; i < 3; i++ {
                  val f = () -> { last = i }
                  f()
                }
                return "" + last
              }
            }
            """, "ForLoopClosureCaptureMutation.on");
        assertSuccess("2", result);
    }

    // does not disturb a plain for loop with no closures
    @Test public void test3DoesNotDisturbAPlainForLoopWithNoClosures() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                var sum: Int = 0
                for var i: Int = 0; i < 5; i++ {
                  sum = sum + i
                }
                return "" + sum
              }
            }
            """, "ForLoopNoClosure.on");
        assertSuccess("10", result);
    }
}
