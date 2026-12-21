package onion.compiler.tools;

import org.junit.Test;

/**
 * Regression tests for issue #132: closures referencing the enclosing
 * instance (unqualified calls to top-level functions, which compile to
 * instance methods of the script class) need a generated this$0 field.
 */
public class OuterThisCaptureSpec extends ShellTest {
    // Closures capturing the enclosing instance

    // calls an instance method of the enclosing class from a lambda
    @Test public void test1CallsAnInstanceMethodOfTheEnclosingClassFromALambda() {
        var result = run("""

            class Test {
            public:
              def greet(name: String): String { return "Hello, " + name }
              def run(): String {
                val f = (x: String) -> greet(x)
                return f("world")
              }
              def this {}
              static def main(args: String[]): String {
                return new Test().run()
              }
            }
            """, "OuterThisLambda.on");
        assertSuccess("Hello, world", result);
    }

    // calls unqualified enclosing methods from nested lambdas
    @Test public void test2CallsUnqualifiedEnclosingMethodsFromNestedLambdas() {
        var result = run("""

            class Test {
            public:
              def shout(s: String): String { return s + "!" }
              def run(): String {
                val outer = (a: String) -> {
                  val inner = (b: String) -> shout(a + b)
                  return inner("world")
                }
                return outer("hello ")
              }
              def this {}
              static def main(args: String[]): String {
                return new Test().run()
              }
            }
            """, "NestedOuterThis.on");
        assertSuccess("hello world!", result);
    }

    // resolves this.method() inside a closure to the enclosing instance
    @Test public void test3ResolvesThisMethodInsideAClosureToTheEnclosingInstance() {
        var result = run("""

            class Test {
            public:
              def greet(name: String): String { return "Hello, " + name }
              def run(): String {
                val f = (x: String) -> this.greet(x)
                return f("self")
              }
              def this {}
              static def main(args: String[]): String {
                return new Test().run()
              }
            }
            """, "ThisInClosure.on");
        assertSuccess("Hello, self", result);
    }

    // calls a private enclosing method from a closure (nestmates)
    @Test public void test4CallsAPrivateEnclosingMethodFromAClosureNestmates() {
        var result = run("""

            class Test {
              def secretGreet(name: String): String { return "psst, " + name }
            public:
              def run(): String {
                val f = (x: String) -> this.secretGreet(x)
                return f("nest")
              }
              def this {}
              static def main(args: String[]): String {
                return new Test().run()
              }
            }
            """, "PrivateFromClosure.on");
        assertSuccess("psst, nest", result);
    }
}
