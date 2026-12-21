package onion.compiler.tools;

import org.junit.Test;

/**
 * A call whose arguments are written without parentheses (a Python 2
 * `print "x"` or Ruby `puts x` habit) parses as a bare identifier-reference
 * statement followed by a stray token, with a generic expected-token dump
 * that never mentions the missing parentheses.
 */
public class MissingCallParensHintSpec extends ShellTest {
    // missing call parentheses

    // hints at parentheses for a call written without them
    @Test public void test1HintsAtParenthesesForACallWrittenWithoutThem() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                foo bar
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning foo(...), got: " + msgs, msgs.contains("foo(...)"));
    }

    // hints at parentheses for a Python2-style `print` statement
    @Test public void test2HintsAtParenthesesForAPython2StylePrintStatement() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                println "Hello"
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning println(...), got: " + msgs, msgs.contains("println(...)"));
    }

    // does not fire when the leading token is a keyword, not a call name
    @Test public void test3DoesNotFireWhenTheLeadingTokenIsAKeywordNotACallName() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val x = 5
                return x
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertFalse("hint should not fire for a well-formed val, got: " + msgs, msgs.contains("(...)"));
    }
}
