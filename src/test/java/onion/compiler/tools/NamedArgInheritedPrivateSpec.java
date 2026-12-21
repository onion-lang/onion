package onion.compiler.tools;

import org.junit.Test;

/** A named-argument call never lets an inherited private overload beat a public one (#3160). */
public class NamedArgInheritedPrivateSpec extends ShellTest {
    // foo(x = 1) with a private foo(Int) and a public foo(Object) in the superclass

    // calls the public overload
    @Test public void test1CallsThePublicOverload() {
        var r = run("""
            class A {
            private:
              def foo(x: Int): Int = 1
            public:
              def foo(x: Object): Int = 2
            }
            class B extends A {
            public:
              def go(): Int = foo(x = 1)
            }
            def main(args: String[]): Int = new B().go()\
            """, "None");
        assertSuccess(2, r);
    }

    // still reports E0013 when only the private overload exists
    @Test public void test2StillReportsE0013WhenOnlyThePrivateOverloadExists() {
        var r = run("""
            class A {
            private:
              def foo(x: Int): Int = 1
            }
            class B extends A {
            public:
              def go(): Int = foo(x = 1)
            }
            def main(args: String[]): Int = new B().go()\
            """, "None");
        assertFailure(-1, r);
    }
}
