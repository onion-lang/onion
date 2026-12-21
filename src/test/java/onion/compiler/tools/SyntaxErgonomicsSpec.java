package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for syntax ergonomics: else-if chains and single-line blocks
 * (statements terminated by the closing brace instead of ';'/newline).
 */
public class SyntaxErgonomicsSpec extends ShellTest {
    // else if

    // chains else if as statements
    @Test public void test1ChainsElseIfAsStatements() {
        var result = run("""

            class Test {
            public:
              static def grade(score: Int): String {
                if score >= 90 {
                  return "A"
                } else if score >= 70 {
                  return "B"
                } else if score >= 50 {
                  return "C"
                } else {
                  return "D"
                }
              }
              static def main(args: String[]): String {
                return grade(73) + grade(95) + grade(51) + grade(10)
              }
            }
            """, "ElseIfChain.on");
        assertSuccess("BACD", result);
    }

    // uses else if chains as expressions
    @Test public void test2UsesElseIfChainsAsExpressions() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val score = 73
                val grade = if score >= 90 { "A" } else if score >= 70 { "B" } else { "C" }
                return grade
              }
            }
            """, "ElseIfExpression.on");
        assertSuccess("B", result);
    }

    // works without a trailing else
    @Test public void test3WorksWithoutATrailingElse() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var x = 0
                val n = 5
                if n > 10 {
                  x = 1
                } else if n > 3 {
                  x = 2
                }
                return x
              }
            }
            """, "ElseIfNoElse.on");
        assertSuccess(2, result);
    }
    // single-line blocks

    // allows return before the closing brace
    @Test public void test4AllowsReturnBeforeTheClosingBrace() {
        var result = run("""

            class Test {
            public:
              static def f(n: Int): Int {
                if n == 0 { return 0 }
                return n * 2
              }
              static def main(args: String[]): Int {
                return f(0) + f(3)
              }
            }
            """, "SingleLineReturn.on");
        assertSuccess(6, result);
    }

    // allows break and continue before the closing brace
    @Test public void test5AllowsBreakAndContinueBeforeTheClosingBrace() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var sum = 0
                var i = 0
                while true {
                  i = i + 1
                  if i > 5 { break }
                  if i == 2 { continue }
                  sum = sum + i
                }
                return sum
              }
            }
            """, "SingleLineBreakContinue.on");
        assertSuccess(13, result);
    }

    // allows val declarations before the closing brace
    @Test public void test6AllowsValDeclarationsBeforeTheClosingBrace() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val x = if true { val y = 21
                  y * 2 } else { 0 }
                return x
              }
            }
            """, "SingleLineVal.on");
        assertSuccess(42, result);
    }

    // allows throw before the closing brace
    @Test public void test7AllowsThrowBeforeTheClosingBrace() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                try {
                  if true { throw new RuntimeException("boom") }
                  return "no"
                } catch e: Exception {
                  return e.getMessage()
                }
              }
            }
            """, "SingleLineThrow.on");
        assertSuccess("boom", result);
    }

    // still treats a same-line if after return as the return value
    @Test public void test8StillTreatsASameLineIfAfterReturnAsTheReturnValue() {
        var result = run("""

            class Test {
            public:
              static def f(n: Int): String {
                return if n > 0 { "pos" } else { "neg" }
              }
              static def main(args: String[]): String {
                return f(1) + f(-1)
              }
            }
            """, "ReturnIfValue.on");
        assertSuccess("posneg", result);
    }
}
