package onion.compiler.tools;

import org.junit.Test;

/**
 * The primary/secondary constructor model.
 *
 * A class with a primary constructor -- a parameter list, or arguments on `extends`, or
 * both -- routes every construction through it: the primary owns the superclass call and
 * stores the `val`/`var` parameter fields, and every `def this` delegates to it with
 * `: this(...)`. A class with neither has no primary, and its `def this` constructors
 * call the superclass no-arg constructor directly, as they always did.
 *
 * Two of the cases here were silent wrong answers before the model existed, and they are
 * the reason it does: `class P(val x: Int) { def this { } }` compiled and gave
 * `new P().x == 0`, and `class Q(val x: Int) { var total: Int = x * 2 }` gave
 * `total == 0` because the initializer ran before the field was stored.
 */
public class ConstructorDelegationSpec extends ShellTest {
    // delegating to the primary

    // a secondary reaches the primary's field stores
    @Test public void test1ASecondaryReachesThePrimarySFieldStores() {
        var result = run("""

            class P(val x: Int, val y: Int) {
            public:
              def this(x: Int) : this(x, 0) { }
            }
            class Test {
            public:
              static def main(args: String[]): String { val p = new P(5); return "" + p.x + "," + p.y }
            }
            """, "None");
        assertSuccess("5,0", result);
    }

    // secondaries may chain, as long as the chain ends at the primary
    @Test public void test2SecondariesMayChainAsLongAsTheChainEndsAtThePrimary() {
        var result = run("""

            class P(val x: Int, val y: Int, val z: Int) {
            public:
              def this(x: Int, y: Int) : this(x, y, 0) { }
              def this(x: Int) : this(x, 0) { }
              def this : this(9) { }
            }
            class Test {
            public:
              static def main(args: String[]): String { val p = new P(); return "" + p.x + p.y + p.z }
            }
            """, "None");
        assertSuccess("900", result);
    }

    // the primary passes its arguments to the superclass; a secondary reaches them through it
    @Test public void test3ThePrimaryPassesItsArgumentsToTheSuperclassASecondaryReachesThemThroughIt() {
        var result = run("""

            class Base {
              val tag: String
            public:
              def this(tag: String) { this.tag = tag }
              def getTag(): String = tag
            }
            class Sub(tag: String, val n: Int) extends Base(tag) {
            public:
              def this(n: Int) : this("default", n) { }
            }
            class Test {
            public:
              static def main(args: String[]): String { val s = new Sub(3); return s.getTag() + s.n }
            }
            """, "None");
        assertSuccess("default3", result);
    }

    // a generic primary can be delegated to with a boxed primitive and with null
    @Test public void test4AGenericPrimaryCanBeDelegatedToWithABoxedPrimitiveAndWithNull() {
        // Self-delegation resolves against the class's own erased constructor, so `Int`
        // has to box into `T` on the way -- the same path `new Box[Int](7)` takes.
        var result = run("""

            class Box[T](val v: T) {
            public:
              def this : this(null) { }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val a = new Box[Int](7)
                val b = new Box[String]()
                return "" + a.v + "," + b.v
              }
            }
            """, "None");
        assertSuccess("7,null", result);
    }
    // field initializers

    // run after the primary's parameter fields are stored
    @Test public void test5RunAfterThePrimarySParameterFieldsAreStored() {
        // Was 0: the initializer was spliced in *before* `this.x = x`, so `x` -- resolved
        // to the field, since initializers are typed without the constructor's parameters
        // in scope -- was still at its default.
        var result = run("""

            class Q(val x: Int) {
            public:
              var total: Int = x * 2
            }
            class Test {
            public:
              static def main(args: String[]): String { return "" + new Q(21).total }
            }
            """, "None");
        assertSuccess("42", result);
    }

    // run exactly once, in the primary, even when construction goes through a secondary
    @Test public void test6RunExactlyOnceInThePrimaryEvenWhenConstructionGoesThroughASecondary() {
        var result = run("""

            class Counter {
            public:
              static var inits: Int = 0
            }
            class R(val x: Int) {
            public:
              var seen: Int = { Counter::inits = Counter::inits + 1; x }
              def this : this(1) { }
            }
            class Test {
            public:
              static def main(args: String[]): String { new R(); new R(2); return "" + Counter::inits }
            }
            """, "None");
        assertSuccess("2", result);
    }
    // classes without a primary

    // keep the old behaviour: def this calls the superclass no-arg constructor
    @Test public void test7KeepTheOldBehaviourDefThisCallsTheSuperclassNoArgConstructor() {
        var result = run("""

            class L {
            public:
              val v: Int
              def this(v: Int) { this.v = v }
              def this : this(9) { }
            }
            class Test {
            public:
              static def main(args: String[]): String { return "" + new L().v + new L(4).v }
            }
            """, "None");
        assertSuccess("94", result);
    }

    // a class with neither parameters nor extends(args) still gets an implicit no-arg constructor
    @Test public void test8AClassWithNeitherParametersNorExtendsArgsStillGetsAnImplicitNoArgConstructor() {
        var result = run("""

            class E { public: def hi(): String = "hi" }
            class Test {
            public:
              static def main(args: String[]): String { return new E().hi() }
            }
            """, "None");
        assertSuccess("hi", result);
    }

    // a class with only def this(x) does NOT gain a public no-arg constructor
    @Test public void test9AClassWithOnlyDefThisXDoesNOTGainAPublicNoArgConstructor() {
        // If every class silently had a no-arg primary, `new C()` would start compiling for
        // a class that only ever offered `new C(1)`.
        var result = run("""

            class C {
            public:
              def this(x: Int) { }
            }
            class Test {
            public:
              static def main(args: String[]): String { new C(); return "" }
            }
            """, "None");
        assertFailure(-1, result);
    }
    // closures in delegation arguments

    // are allowed: they capture this and run later, when the object exists
    @Test public void test10AreAllowedTheyCaptureThisAndRunLaterWhenTheObjectExists() {
        var result = run("""

            class W(val f: () -> Int) {
            public:
              def this : this(() -> 5) { }
            }
            class Test {
            public:
              static def main(args: String[]): String { val g = new W().f; return "" + g() }
            }
            """, "None");
        assertSuccess("5", result);
    }
}
