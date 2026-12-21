package onion.compiler.tools;

import org.junit.Test;

/**
 * An override that narrows a reference return type (`name(): String` for an
 * inherited `name(): Object`) needs a bridge method with the inherited
 * signature, as javac emits. Without one, a call through the supertype threw
 * AbstractMethodError (#2386).
 */
public class CovariantReturnBridgeSpec extends ShellTest {
    // a covariant return override

    // dispatches through an interface
    @Test public void test1DispatchesThroughAnInterface() {
        var result = run("""

            interface Named { def name(): Object }
            class Q conforms Named {
            public:
              def this {}
              def name(): String = "q"
              static def main(args: String[]): Object {
                val n: Named = new Q()
                return n.name()
              }
            }
            """, "CovariantInterface.on");
        assertSuccess("q", result);
    }

    // dispatches through an interface for a record accessor
    @Test public void test2DispatchesThroughAnInterfaceForARecordAccessor() {
        var result = run("""

            interface Named { def name(): Object }
            record P(name: String) conforms Named
            class Main {
            public:
              static def main(args: String[]): Object {
                val n: Named = new P("p")
                return n.name()
              }
            }
            """, "CovariantRecord.on");
        assertSuccess("p", result);
    }

    // dispatches through a superclass, and through an interface the superclass conforms to
    @Test public void test3DispatchesThroughASuperclassAndThroughAnInterfaceTheSuperclassConformsTo() {
        var result = run("""

            interface Text { def text(): CharSequence }
            class Base conforms Text {
            public:
              def this {}
              def text(): CharSequence = "base"
              def num(): Number = 1
            }
            class Sub extends Base {
            public:
              def this {}
              override def text(): String = "sub"
              override def num(): Integer = 2
              static def main(args: String[]): String {
                val b: Base = new Sub()
                val t: Text = new Sub()
                return b.text().toString() + t.text().toString() + b.num()
              }
            }
            """, "CovariantSuper.on");
        assertSuccess("subsub2", result);
    }

    // leaves an Int overload beside an inherited Integer method alone
    @Test public void test4LeavesAnIntOverloadBesideAnInheritedIntegerMethodAlone() {
        var result = run("""

            class Base {
            public:
              def this {}
              def foo(x: Integer): String = "boxed"
            }
            class Sub extends Base {
            public:
              def this {}
              def foo(x: Int): String = "prim"
              static def main(args: String[]): String {
                val b: Base = new Sub()
                val i: Integer = 3
                return b.foo(i)
              }
            }
            """, "OverloadNotBridged.on");
        assertSuccess("boxed", result);
    }

    // still calls the narrower method directly
    @Test public void test5StillCallsTheNarrowerMethodDirectly() {
        var result = run("""

            interface Named { def name(): Object }
            class Q conforms Named {
            public:
              def this {}
              def name(): String = "q"
              static def main(args: String[]): Int {
                return new Q().name().length()
              }
            }
            """, "CovariantDirect.on");
        assertSuccess(1, result);
    }

    // dispatches an interface default method that narrows the return type
    @Test public void test6DispatchesAnInterfaceDefaultMethodThatNarrowsTheReturnType() {
        var result = run("""

            interface Named { def name(): Object }
            interface SubNamed conforms Named { def name(): String = "default" }
            class C conforms SubNamed { public: def this {} }
            class Main {
            public:
              static def main(args: String[]): Object {
                val n: Named = new C()
                return n.name()
              }
            }
            """, "CovariantInterfaceDefault.on");
        assertSuccess("default", result);
    }

    // still lets a class override the narrowed default method
    @Test public void test7StillLetsAClassOverrideTheNarrowedDefaultMethod() {
        var result = run("""

            interface Named { def name(): Object }
            interface SubNamed conforms Named { def name(): String = "default" }
            class C conforms SubNamed {
            public:
              def this {}
              def name(): String = "own"
            }
            class Main {
            public:
              static def main(args: String[]): Object {
                val n: Named = new C()
                return n.name()
              }
            }
            """, "CovariantInterfaceOverride.on");
        assertSuccess("own", result);
    }
}
