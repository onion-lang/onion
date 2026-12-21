package onion.compiler.tools;

import org.junit.Test;

public class NamedLambdaArgumentSpec extends ShellTest {
    // an untyped lambda passed as a named argument (#2799)

    // takes its parameter type from the named parameter
    @Test public void test1TakesItsParameterTypeFromTheNamedParameter() {
        var result = run("""

            class Test {
            public:
              static def ap(f: (String) -> String, s: String): String { return f(s); }
              static def main(args: String[]): String {
                return ap(s = "S", f = (x) -> x + "!");
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("S!", result);
    }

    // works on an instance method too
    @Test public void test2WorksOnAnInstanceMethodToo() {
        var result = run("""

            class Test {
            public:
              def ap(f: (String) -> String, s: String): String { return f(s); }
              static def main(args: String[]): String {
                return new Test().ap(f = (x) -> x + "?", s = "Q");
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("Q?", result);
    }
}
