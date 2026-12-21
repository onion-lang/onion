package onion.compiler.tools;

import org.junit.Test;

/** A private overload that ties with a public one does not make the call ambiguous (#3160). */
public class InheritedPrivateAmbiguitySpec extends ShellTest {
    // foo(1, 1) with private foo(Int, Object) and public foo(Object, Int) in the superclass

    // calls the public overload
    @Test public void test1CallsThePublicOverload() {
        var r = run("""
            class A {
            private:
              def foo(a: Int, b: Object): Int = 1
            public:
              def foo(a: Object, b: Int): Int = 2
            }
            class B extends A {
            public:
              def go(): Int = foo(1, 1)
            }
            def main(args: String[]): Int = new B().go()\
            """, "None");
        assertSuccess(2, r);
    }
}
