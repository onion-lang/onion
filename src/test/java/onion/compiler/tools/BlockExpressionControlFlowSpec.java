package onion.compiler.tools;

import org.junit.Test;

/**
 * Regression tests for issue #296: a block used as an EXPRESSION value
 * (a `val x = { ... }` block-expression, or a `select` `case P: { ... }` body)
 * failed to parse when a control-flow statement (if/while/foreach) appeared
 * before the trailing value expression.
 */
public class BlockExpressionControlFlowSpec extends ShellTest {
    // Block-as-expression with a control-flow statement before the trailing value

    // accepts an if statement before the trailing expression in a val block-expression
    @Test public void test1AcceptsAnIfStatementBeforeTheTrailingExpressionInAValBlockExpression() {
        var result = run("""

            class BlockExprIf {
            public:
              static def main(args: String[]): Int {
                val y = {
                  var x = 0
                  if true { x = 5 }
                  x + 5
                }
                return y
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(10, result);
    }

    // accepts a while statement before the trailing expression in a val block-expression
    @Test public void test2AcceptsAWhileStatementBeforeTheTrailingExpressionInAValBlockExpression() {
        var result = run("""

            class BlockExprWhile {
            public:
              static def main(args: String[]): Int {
                val y = {
                  var x = 0
                  while x < 3 { x = x + 1 }
                  x + 100
                }
                return y
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(103, result);
    }

    // accepts a foreach statement before the trailing expression in a val block-expression
    @Test public void test3AcceptsAForeachStatementBeforeTheTrailingExpressionInAValBlockExpression() {
        var result = run("""

            class BlockExprForeach {
            public:
              static def main(args: String[]): Int {
                val y = {
                  var s = 0
                  foreach i: Int in [1, 2, 3] { s = s + i }
                  s * 10
                }
                return y
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(60, result);
    }

    // accepts a control-flow statement before the trailing value in a select case body
    @Test public void test4AcceptsAControlFlowStatementBeforeTheTrailingValueInASelectCaseBody() {
        var result = run("""

            class SelectCaseBlock {
            public:
              static def main(args: String[]): Int {
                val n = 2
                val r = select n {
                  case 2: {
                    var x = 0
                    if true { x = 10 }
                    x + 5
                  }
                  else: 0
                }
                return r
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(15, result);
    }

    // still accepts a block-expression with only simple statements
    @Test public void test5StillAcceptsABlockExpressionWithOnlySimpleStatements() {
        var result = run("""

            class BlockExprSimple {
            public:
              static def main(args: String[]): Int {
                val y = {
                  var x = 5
                  x + 5
                }
                return y
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(10, result);
    }

    // still accepts an ordinary statement-position block containing control flow
    @Test public void test6StillAcceptsAnOrdinaryStatementPositionBlockContainingControlFlow() {
        var result = run("""

            class StatementBlock {
            public:
              static def main(args: String[]): Int {
                var out: Int = 0
                {
                  var x = 0
                  if true { x = 5 }
                  out = x
                }
                return out
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(5, result);
    }
}
