package onion.compiler.tools;

import org.junit.Test;

/** `new W("a", "b")` with `W(String...)` and `W(Object...)` takes the more specific one (#2868). */
public class CtorVarargsMostSpecificSpec extends ShellTest {
    // overloaded varargs constructors

    // picks String... over Object... for string arguments
    @Test public void test1PicksStringOverObjectForStringArguments() {
        var r = run("""
            class W {
            public:
              val tag: Int
              def this(xs: String...) { this.tag = 1 }
              def this(xs: Object...) { this.tag = 2 }
            }
            def main(args: String[]): Int { return new W("a", "b").tag }\
            """, "None");
        assertSuccess(1, r);
    }

    // still picks Object... when an argument is not a String
    @Test public void test2StillPicksObjectWhenAnArgumentIsNotAString() {
        var r = run("""
            class W {
            public:
              val tag: Int
              def this(xs: String...) { this.tag = 1 }
              def this(xs: Object...) { this.tag = 2 }
            }
            def main(args: String[]): Int { return new W("a", 1).tag }\
            """, "None");
        assertSuccess(2, r);
    }
}
