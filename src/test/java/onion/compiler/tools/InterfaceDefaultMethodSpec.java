package onion.compiler.tools;

import org.junit.Test;

/**
 * Interface default methods: a body in an interface method declaration
 * compiles to a JVM default method. Implementing classes inherit it,
 * may override it, and dispatch stays virtual through the interface type.
 */
public class InterfaceDefaultMethodSpec extends ShellTest {
    // Interface default methods

    // inherits the default implementation
    @Test public void test1InheritsTheDefaultImplementation() {
        var result = run("""

            interface Greeter {
              def name(): String
              def greet(): String { return "Hello, " + this.name() }
            }
            class K conforms Greeter {
            public:
              def this {}
              def name(): String { return "kota" }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return new K().greet()
              }
            }
            """, "DefaultInherit.on");
        assertSuccess("Hello, kota", result);
    }

    // supports expression-bodied default methods
    @Test public void test2SupportsExpressionBodiedDefaultMethods() {
        var result = run("""

            interface Greeter {
              def name(): String
              def shout(): String = "HEY " + this.name()
            }
            class K conforms Greeter {
            public:
              def this {}
              def name(): String { return "kota" }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return new K().shout()
              }
            }
            """, "DefaultExprBody.on");
        assertSuccess("HEY kota", result);
    }

    // allows overriding and keeps dispatch virtual through the interface
    @Test public void test3AllowsOverridingAndKeepsDispatchVirtualThroughTheInterface() {
        var result = run("""

            interface Greeter {
              def name(): String
              def greet(): String { return "Hello, " + this.name() }
            }
            class Loud conforms Greeter {
            public:
              def this {}
              def name(): String { return "loud" }
              def greet(): String { return "YO " + this.name() }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val g: Greeter = new Loud()
                return g.greet()
              }
            }
            """, "DefaultOverride.on");
        assertSuccess("YO loud", result);
    }

    // does not require implementing classes to define default methods
    @Test public void test4DoesNotRequireImplementingClassesToDefineDefaultMethods() {
        var result = run("""

            interface WithDefault {
              def base(): Int
              def doubled(): Int { return this.base() * 2 }
            }
            class Impl conforms WithDefault {
            public:
              def this {}
              def base(): Int { return 21 }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return "" + new Impl().doubled()
              }
            }
            """, "DefaultNotRequired.on");
        assertSuccess("42", result);
    }
}
