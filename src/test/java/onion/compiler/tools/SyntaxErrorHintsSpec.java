package onion.compiler.tools;

import org.junit.Test;

public class SyntaxErrorHintsSpec extends ShellTest {
    // Syntax error hints

    // rejects `for x in xs` syntax
    @Test public void test1RejectsForXInXsSyntax() {
        var result = run("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val xs = [1, 2, 3]
                for x in xs {
                  println(x)
                }
                return 0
              }
            }
            """, "ForInHint.on");
        org.junit.Assert.assertFalse(result.succeeded());
    }

    // rejects `if` used as an expression
    @Test public void test2RejectsIfUsedAsAnExpression() {
        var result = run("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val x = if (true) 1 else 2
                return x
              }
            }
            """, "IfExpressionHint.on");
        org.junit.Assert.assertFalse(result.succeeded());
    }
}
