package onion.compiler.tools;

import org.junit.Test;

public class BreakContinueSpec extends ShellTest {
    // Break and Continue statements

    // break exits loop early
    @Test public void test1BreakExitsLoopEarly() {
        var result = run("""

            class BreakTest {
            public:
              static def main(args: String[]): Int {
                var count: Int = 0
                var i: Int = 0
                while i < 10 {
                  if i == 5 {
                    break
                  }
                  count = count + 1
                  i = i + 1
                }
                return count
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(5, result);
    }

    // continue skips to next iteration
    @Test public void test2ContinueSkipsToNextIteration() {
        var result = run("""

            class ContinueTest {
            public:
              static def main(args: String[]): Int {
                var count: Int = 0
                var i: Int = 0
                while i < 10 {
                  i = i + 1
                  if i % 2 == 0 {
                    continue
                  }
                  count = count + 1
                }
                return count
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(5, result);
        // Count odd numbers: 1, 3, 5, 7, 9
    }
}
