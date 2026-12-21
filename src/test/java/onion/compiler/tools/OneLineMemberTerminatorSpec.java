package onion.compiler.tools;

import org.junit.Test;

/**
 * A field or `forward` member that is the last member on the same line as the
 * class's closing brace terminates at the `}` (it used to require a newline or a
 * semicolon; `class C { public: var x: Int = 0 }` was a syntax error).
 */
public class OneLineMemberTerminatorSpec extends ShellTest {

    // allows a field as the last member on the closing-brace line
    @Test public void test1AllowsAFieldAsTheLastMemberOnTheClosingBraceLine() {
        assertSuccess(5, run("class C { public: var x: Int = 5 }\ndef main(args: String[]): Int { val c = new C()\n return c.x }", "None"));
    }

    // allows a forward field on the closing-brace line
    @Test public void test2AllowsAForwardFieldOnTheClosingBraceLine() {
        assertSuccess("hi", run("interface Greet { def hi(): String }\nclass Impl conforms Greet { public: def this{}\n def hi(): String = \"hi\" }\nclass C conforms Greet { public: def this{}\n forward val g: Greet = new Impl() }\ndef main(args: String[]): String { return new C().hi() }", "None"));
    }

    // still parses multi-line fields
    @Test public void test3StillParsesMultiLineFields() {
        assertSuccess(3, run("class C {\npublic:\n val x: Int = 1\n val y: Int = 2\n def sum(): Int = x + y\n}\ndef main(args: String[]): Int { return new C().sum() }", "None"));
    }
}
