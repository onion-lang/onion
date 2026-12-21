package onion.compiler.tools;

import org.junit.Test;

/** A trailing-lambda call never lets an inherited private overload beat a public one (#3160). */
public class LambdaInheritedPrivateSpec extends ShellTest {
    // foo { v -> v } with a private and a public overload in the superclass

    // calls the public overload
    @Test public void test1CallsThePublicOverload() {
        var r = run("""
            class A {
            private:
              def foo(f: Function1[Int, Int]): Int = 1
            public:
              def foo(f: java.util.function.UnaryOperator[Object]): Int = 2
            }
            class B extends A {
            public:
              def go(): Int = foo { v -> v }
            }
            def main(args: String[]): Int = new B().go()\
            """, "None");
        assertSuccess(2, r);
    }
}
