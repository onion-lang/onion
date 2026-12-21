package onion.compiler.tools;

import org.junit.Test;

/** A private overload does not make `p.f(..)` ambiguous from outside the class (#2981). */
public class InstanceCallPrivateAmbiguitySpec extends ShellTest {
    // p.f(\"a\", \"b\") with private f(String, Object), public f(Object, String) and f(Object, Object)

    // calls the most specific accessible overload
    @Test public void test1CallsTheMostSpecificAccessibleOverload() {
        var r = run("""
            class P {
            private:
              def f(a: String, b: Object): Int = 1
            public:
              def this {}
              def f(a: Object, b: String): Int = 2
              def f(a: Object, b: Object): Int = 3
            }
            def main(args: String[]): Int = new P().f("a", "b")\
            """, "None");
        assertSuccess(2, r);
    }
}
