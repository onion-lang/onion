package onion.compiler.tools;

import org.junit.Test;

/**
 * Onion has no Python-style `except` clause on a `try` block -- exceptions
 * are caught with `catch`. `except` isn't a keyword in Onion, so it parses
 * as a bare identifier-reference statement and the parser actually trips on
 * whatever follows it (the exception type or bound name), never on `except`
 * itself.
 */
public class ExceptClauseHintSpec extends ShellTest {
    // except clause

    // hints at catch for a Python-style except chained onto the closing brace
    @Test public void test1HintsAtCatchForAPythonStyleExceptChainedOntoTheClosingBrace() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                try {
                  IO::println("risky")
                } except e: Exception {
                  IO::println("caught")
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning catch, got: " + msgs, msgs.contains("catch"));
        org.junit.Assert.assertTrue("expected the hint to name except, got: " + msgs, msgs.contains("except"));
    }

    // hints at catch for a Python `except Type as name:` clause
    @Test public void test2HintsAtCatchForAPythonExceptTypeAsNameClause() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                try {
                  IO::println("risky")
                } except Exception as e {
                  IO::println("caught")
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning catch, got: " + msgs, msgs.contains("catch"));
        org.junit.Assert.assertTrue("expected the hint to name except, got: " + msgs, msgs.contains("except"));
    }

    // does not fire for an unrelated bare-identifier-statement typo
    @Test public void test3DoesNotFireForAnUnrelatedBareIdentifierStatementTypo() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                foo bar
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertFalse("hint should not fire without an `except`, got: " + msgs, msgs.contains("except"));
    }

    // hints at catch when the closing brace is on the previous line
    @Test public void test4HintsAtCatchWhenTheClosingBraceIsOnThePreviousLine() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                try {
                  IO::println("risky")
                }
                except e: Exception {
                  IO::println("caught")
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning catch, got: " + msgs, msgs.contains("catch"));
        org.junit.Assert.assertTrue("expected the hint to name except, got: " + msgs, msgs.contains("except"));
    }

    // does not fire when `except` is merely an identifier elsewhere on the error line
    @Test public void test5DoesNotFireWhenExceptIsMerelyAnIdentifierElsewhereOnTheErrorLine() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                foo bar; val except = 1
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertFalse("hint should not fire for an unrelated `except` identifier, got: " + msgs, msgs.contains("except"));
        org.junit.Assert.assertTrue("expected the missing-call-parens hint instead, got: " + msgs, msgs.contains("foo(...)"));
    }
}
