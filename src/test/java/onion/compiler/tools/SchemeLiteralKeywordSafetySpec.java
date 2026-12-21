package onion.compiler.tools;

import org.junit.Test;

/**
 * Keyword-safety for user-definable scheme-prefixed literals. A reserved keyword
 * immediately followed (no whitespace) by a string — e.g. {@code return"x"} —
 * MUST lex/parse as the keyword followed by a string literal, NOT as a scheme
 * call {@code return("x")}. Only a genuine identifier prefix forms a scheme
 * literal. (This is the regression that reverted an earlier lexer-only attempt.)
 */
public class SchemeLiteralKeywordSafetySpec extends ShellTest {
    // keyword + string with no space stays keyword + string

    // return\"x\" (no space) returns the string
    @Test public void test1ReturnXNoSpaceReturnsTheString() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return"hello"
              }
            }
            """, "None");
        assertSuccess("hello", result);
    }

    // throw\"x\" (no space) is a type error (String not Throwable), not method-not-found
    @Test public void test2ThrowXNoSpaceIsATypeErrorStringNotThrowableNotMethodNotFound() {
        // If this lexed as throw("x") it would be a "method throw not found" error;
        // instead it is throw + string, which fails type-checking as a non-Throwable.
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): void {
                throw"x"
              }
            }
            """, "None");
        assertFailure(-1, result);
    }

    // an identifier that merely starts with a keyword IS a scheme literal
    @Test public void test3AnIdentifierThatMerelyStartsWithAKeywordISASchemeLiteral() {
        // "returnValue" is not the keyword "return"; it is an ordinary identifier.
        var result = run("""

            class Test {
            public:
              static def returnValue(s: String): String = "got:" + s
              static def main(args: String[]): String {
                return returnValue"ok"
              }
            }
            """, "None");
        assertSuccess("got:ok", result);
    }

    // identifier prefix WITH a space is not a scheme literal (parse error)
    @Test public void test4IdentifierPrefixWITHASpaceIsNotASchemeLiteralParseError() {
        var result = run("""

            class Test {
            public:
              static def sql(q: String): String = q
              static def main(args: String[]): String {
                return sql "x"
              }
            }
            """, "None");
        assertFailure(-1, result);
    }
}
