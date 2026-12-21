package onion.compiler.tools;

import org.junit.Test;

/**
 * Onion has no Python-style `elif` clause -- `else if` covers the same
 * ground. `elif` isn't a keyword in Onion, so it parses as a bare
 * identifier-reference statement and the parser actually trips on whatever
 * follows it (the condition), never on `elif` itself.
 */
public class ElifStatementHintSpec extends ShellTest {
    // elif clause

    // hints at else if for a Python-style elif chained onto the closing brace
    @Test public void test1HintsAtElseIfForAPythonStyleElifChainedOntoTheClosingBrace() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val x = 1
                if x == 1 {
                  IO::println("one")
                } elif x == 2 {
                  IO::println("two")
                } else {
                  IO::println("other")
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning else if, got: " + msgs, msgs.contains("else if"));
        org.junit.Assert.assertTrue("expected the hint to name elif, got: " + msgs, msgs.contains("elif"));
    }

    // hints at else if for a leading elif on its own line
    @Test public void test2HintsAtElseIfForALeadingElifOnItsOwnLine() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val x = 1
                if x == 1 {
                  IO::println("one")
                }
                elif x == 2 {
                  IO::println("two")
                }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning else if, got: " + msgs, msgs.contains("else if"));
        org.junit.Assert.assertTrue("expected the hint to name elif, got: " + msgs, msgs.contains("elif"));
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
        org.junit.Assert.assertFalse("hint should not fire without an `elif`, got: " + msgs, msgs.contains("else if"));
    }

    // does not fire when `elif` is merely an identifier elsewhere on the error line
    @Test public void test4DoesNotFireWhenElifIsMerelyAnIdentifierElsewhereOnTheErrorLine() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                foo bar; val elif = 1
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertFalse("hint should not fire for an unrelated `elif` identifier, got: " + msgs, msgs.contains("else if"));
        org.junit.Assert.assertTrue("expected the missing-call-parens hint instead, got: " + msgs, msgs.contains("foo(...)"));
    }
}
