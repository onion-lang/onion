package onion.compiler.tools;

import org.junit.Test;

/** A default on an abstract or interface method can be omitted at a call (#2638). */
public class AbstractMethodDefaultSpec extends ShellTest {
    // Defaults on bodiless methods

    // lets a call through an abstract class omit the argument
    @Test public void test1LetsACallThroughAnAbstractClassOmitTheArgument() {
        var result = run("""

            abstract class A {
            public:
              def this {}
              abstract def f(n: Int = 5): Int
            }
            class B extends A {
            public:
              def this {}
              def f(n: Int): Int = n
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val a: A = new B()
                return "" + a.f() + "," + a.f(7)
              }
            }
            """, "AbstractDefault.on");
        assertSuccess("5,7", result);
    }

    // lets a call written above the abstract method omit the argument
    @Test public void test2LetsACallWrittenAboveTheAbstractMethodOmitTheArgument() {
        var result = run("""

            abstract class A {
            public:
              def this {}
              def run(): Int = f()
              abstract def f(n: Int = 9): Int
            }
            class B extends A {
            public:
              def this {}
              def f(n: Int): Int = n + 1
            }
            class Test {
            public:
              static def main(args: String[]): String = "" + (new B()).run()
            }
            """, "AbstractDefaultAbove.on");
        assertSuccess("10", result);
    }

    // lets a call through an interface omit the argument
    @Test public void test3LetsACallThroughAnInterfaceOmitTheArgument() {
        var result = run("""

            interface I {
              def g(n: Int = 3): Int
            }
            class C conforms I {
            public:
              def this {}
              def g(n: Int): Int = n * 2
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val i: I = new C()
                return "" + i.g() + "," + i.g(4)
              }
            }
            """, "InterfaceDefault.on");
        assertSuccess("6,8", result);
    }
}
