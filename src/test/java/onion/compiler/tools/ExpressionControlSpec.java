package onion.compiler.tools;

import org.junit.Test;

public class ExpressionControlSpec extends ShellTest {
    // Expression control forms

    // uses if expression in val assignment
    @Test public void test1UsesIfExpressionInValAssignment() {
        var result = run("""

            class IfExpressionSample {
            public:
              static def main(args: String[]): String = {
                val value = if true { "ok" } else { "ng" }
                value
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("ok", result);
    }

    // returns last expression in a block
    @Test public void test2ReturnsLastExpressionInABlock() {
        var result = run("""

            class BlockExpressionSample {
            public:
              static def main(args: String[]): String = {
                val value = {
                  val base = "a"
                  base + "!"
                }
                value
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("a!", result);
    }

    // propagates return in an if branch
    @Test public void test3PropagatesReturnInAnIfBranch() {
        var result = run("""

            class IfReturnSample {
            public:
              static def main(args: String[]): String = {
                if false {
                  return "no"
                } else {
                  "yes"
                }
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("yes", result);
    }
}
