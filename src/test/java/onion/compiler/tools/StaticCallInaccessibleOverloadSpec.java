package onion.compiler.tools;

import org.junit.Test;

/** #2981: `C::m(..)` resolves among the overloads the caller may name, as Java does. */
public class StaticCallInaccessibleOverloadSpec extends ShellTest {
    // a static call from outside the class

    // skips a more specific private overload for an accessible one
    @Test public void test1SkipsAMoreSpecificPrivateOverloadForAnAccessibleOne() {
        assertSuccess(1, run("""
            class P {
              static def f(s: String): String = "priv-String"
            public:
              static def f(o: Object): String = "public-Object"
            }
            def main(args: String[]): Int { return if P::f("x") == "public-Object" { 1 } else { 0 } }
            """, "None"));
    }

    // is still E0013 when only a private overload applies
    @Test public void test2IsStillE0013WhenOnlyAPrivateOverloadApplies() {
        assertFailure(-1, run("""
            class P {
              static def f(s: String): String = "priv-String"
            public:
              static def g(o: Object): String = "g"
            }
            def main(args: String[]): Int { return if P::f("x") == "priv-String" { 1 } else { 0 } }
            """, "None"));
    }
}
