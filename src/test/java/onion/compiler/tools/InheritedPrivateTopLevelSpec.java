package onion.compiler.tools;

import org.junit.Test;

/** An inherited private method does not hide a top-level function of the same name (#3160). */
public class InheritedPrivateTopLevelSpec extends ShellTest {
    private static final String classes = """
            class A {
            private:
              def log(s: String): Int = 1
            }
            """;
    // bare log(..) in a subclass of a class with a private log(..)

    // calls the top-level function
    @Test public void test1CallsTheTopLevelFunction() {
        var r = run(classes + """
            def log(s: String): Int = 2
            class B extends A {
            public:
              def go(): Int = log("x")
            }
            def main(args: String[]): Int = new B().go()\
            """, "None");
        assertSuccess(2, r);
    }

    // is still E0013 with no top-level function
    @Test public void test2IsStillE0013WithNoTopLevelFunction() {
        var r = run(classes + """
            class B extends A {
            public:
              def go(): Int = log("x")
            }
            def main(args: String[]): Int = new B().go()\
            """, "None");
        assertFailure(-1, r);
    }
}
