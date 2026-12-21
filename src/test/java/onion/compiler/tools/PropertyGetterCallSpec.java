package onion.compiler.tools;

import org.junit.Test;

/**
 * A zero-arg call to a name with no matching method resolves to a bean-property
 * getter, so `e.message()` works like `e.message` (parens optional on property
 * accessors, matching no-arg methods). A user extension method still wins over the
 * getter (resolution order: method > extension > getter).
 */
public class PropertyGetterCallSpec extends ShellTest {

    // resolves e.message() to getMessage()
    @Test public void test1ResolvesEMessageToGetMessage() {
        assertSuccess("boom", run("def main(args: String[]): String { try { throw new Exception(\"boom\") } catch e: Exception { return e.message() } }", "None"));
    }

    // still allows the parenless property form
    @Test public void test2StillAllowsTheParenlessPropertyForm() {
        assertSuccess("boom", run("def main(args: String[]): String { try { throw new Exception(\"boom\") } catch e: Exception { return e.message } }", "None"));
    }

    // lets a user extension method win over a same-named getter
    @Test public void test3LetsAUserExtensionMethodWinOverASameNamedGetter() {
        assertSuccess("user:a", run("extension List[String] { def first(): String { return \"user:\" + this.get(0) } }\ndef main(args: String[]): String { val xs = new java.util.ArrayList[String]()\n xs.add(\"a\")\n return xs.first() }", "None"));
    }

    // still reports a clean error for a truly unknown method
    @Test public void test4StillReportsACleanErrorForATrulyUnknownMethod() {
        assertFailure(-1, run("def main(args: String[]): void { val o = new Object()\n IO::println(o.nope()) }", "None"));
    }
}
