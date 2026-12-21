package onion.compiler.tools;

import org.junit.Test;

/** do { body } while cond — body-first loop with break/continue support. */
public class DoWhileSpec extends ShellTest {
    // do-while

    // loops until the condition fails
    @Test public void test1LoopsUntilTheConditionFails() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                var i = 0
                do {
                  i = i + 1
                } while i < 3
                return "" + i
              }
            }
            """, "DoWhileBasic.on");
        assertSuccess("3", result);
    }

    // executes the body at least once
    @Test public void test2ExecutesTheBodyAtLeastOnce() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                var j = 10
                do { j = j + 1 } while j < 5
                return "" + j
              }
            }
            """, "DoWhileOnce.on");
        assertSuccess("11", result);
    }

    // supports break and continue (continue jumps to the check)
    @Test public void test3SupportsBreakAndContinueContinueJumpsToTheCheck() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                var k = 0
                var sum = 0
                do {
                  k = k + 1
                  if k == 2 { continue }
                  if k >= 5 { break }
                  sum = sum + k
                } while true
                return "" + sum
              }
            }
            """, "DoWhileBreakContinue.on");
        assertSuccess("8", result);
    }

    // does not conflict with do-notation
    @Test public void test4DoesNotConflictWithDoNotation() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val r = do[Option] { a <- Option::some(1); yield a + 1 }
                return "" + r.get()
              }
            }
            """, "DoNotationStillWorks.on");
        assertSuccess("2", result);
    }
}
