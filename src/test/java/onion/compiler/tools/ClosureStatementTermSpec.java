package onion.compiler.tools;

import org.junit.Test;

/**
 * Regression tests for ICE in CapturedVariableCollector when a closure body
 * contains a StatementTerm (e.g., a block with a val binding followed by an
 * if-expression).  Previously crashed with MatchError on StatementTerm.
 */
public class ClosureStatementTermSpec extends ShellTest {
    // closure with StatementTerm in body

    // groupBy with val binding and if-expression in closure does not crash
    @Test public void test1GroupByWithValBindingAndIfExpressionInClosureDoesNotCrash() {
        var result = run("""

            import { java.util.*; }
            class Test {
            public:
              static def main(args: String[]): String {
                val list: List[String] = ["hello", "world", "hi", "there"]
                val grouped: Map[String, List[String]] = list.groupBy { s ->
                  val x = s
                  if x != null { x } else { "??" }
                }
                return grouped.size.toString()
              }
            }
            """, "ClosureStatementTerm.on");
        assertSuccess("4", result);
    }

    // captures outer variable from closure with local val binding
    @Test public void test2CapturesOuterVariableFromClosureWithLocalValBinding() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                var prefix = "pre"
                val f = (s: String) -> {
                  val x = s
                  if x != null { prefix + "_" + x } else { prefix + "_null" }
                }
                return f("hello")
              }
            }
            """, "ClosureStatementTermCapture.on");
        assertSuccess("pre_hello", result);
    }
}
