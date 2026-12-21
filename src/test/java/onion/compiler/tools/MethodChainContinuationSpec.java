package onion.compiler.tools;

import org.junit.Test;

public class MethodChainContinuationSpec extends ShellTest {
    // leading-dot method-chain continuation

    // continues a chain when . starts the next line
    @Test public void test1ContinuesAChainWhenStartsTheNextLine() {
        var result = run("""

            import { java.lang.StringBuilder }
            class Test {
            public:
              static def main(args: String[]): String {
                val sb = new StringBuilder()
                sb.append("Hello")
                  .append(" ")
                  .append("World")
                return sb.toString()
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("Hello World", result);
    }

    // continues a chain across blank lines before the dot
    @Test public void test2ContinuesAChainAcrossBlankLinesBeforeTheDot() {
        var result = run("""

            import { java.lang.StringBuilder }
            class Test {
            public:
              static def main(args: String[]): String {
                val sb = new StringBuilder()
                sb.append("A")

                  .append("B")
                return sb.toString()
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("AB", result);
    }

    // continues with the safe-call operator on the next line
    @Test public void test3ContinuesWithTheSafeCallOperatorOnTheNextLine() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val s = "hello"
                val r = s
                  ?.toUpperCase()
                return r ?: "none"
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("HELLO", result);
    }

    // does NOT join a following [ ] as indexing across a newline
    @Test public void test4DoesNOTJoinAFollowingAsIndexingAcrossANewline() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val foo = ["a", "b", "c"]
                [1, 2, 3]
                return foo[0]
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("a", result);
    }

    // does not regress expression-body methods separated by a blank line
    @Test public void test5DoesNotRegressExpressionBodyMethodsSeparatedByABlankLine() {
        var result = run("""

            class Calc {
            public:
              static def f(): Int = 1

              static def g(): Int = 2
              static def main(args: String[]): Int = Calc::f() + Calc::g()
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(3, result);
    }

    // allows blank lines between top-level local declarations
    @Test public void test6AllowsBlankLinesBetweenTopLevelLocalDeclarations() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val a = 1

                val b = 2


                val c = 3
                return a + b + c
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(6, result);
    }
}
