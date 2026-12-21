package onion.compiler.tools;

import org.junit.Test;

/**
 * The elvis operator's right-hand side may be a control expression
 * (`throw` / `return`), so a null-check early-exit fits on one line.
 */
public class ElvisControlExpressionSpec extends ShellTest {
    // elvis with a control-expression right-hand side

    // keeps the value when the left is non-null (throw RHS)
    @Test public void test1KeepsTheValueWhenTheLeftIsNonNullThrowRHS() {
        var r = run("""

            def firstOr(xs: List[String]): String {
              val x: String? = xs.get(0)
              return x ?: throw new RuntimeException("empty")
            }
            def main(args: String[]): String { return firstOr(["hi"]) }
            """, "None");
        assertSuccess("hi", r);
    }

    // throws when the left is null (throw RHS)
    @Test public void test2ThrowsWhenTheLeftIsNullThrowRHS() {
        var r = run("""

            def main(args: String[]): Int {
              val s: String? = null
              var caught: Int = 0
              try { val v: String = s ?: throw new RuntimeException("nil") } catch e: Exception { caught = 1 }
              return caught
            }
            """, "None");
        assertSuccess(1, r);
    }

    // allows return as the RHS
    @Test public void test3AllowsReturnAsTheRHS() {
        var r = run("""

            def firstOrEmpty(xs: List[String]): String {
              val x: String? = if xs.size() > 0 { xs.get(0) } else { null }
              return x ?: return "default"
            }
            def main(args: String[]): String { return firstOrEmpty([]) }
            """, "None");
        assertSuccess("default", r);
    }

    // still works for an ordinary value RHS
    @Test public void test4StillWorksForAnOrdinaryValueRHS() {
        var r = run("def main(args: String[]): Int { val n: Int? = null\n return n ?: -1 }", "None");
        assertSuccess(-1, r);
    }
}
