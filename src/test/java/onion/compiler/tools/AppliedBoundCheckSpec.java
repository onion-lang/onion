package onion.compiler.tools;

import org.junit.Test;

/**
 * A type argument is checked against its bound with the bound's type arguments, not by
 * erasure: a `Cat` that is an `Animal[Dog]` does not meet `C extends Animal[C]`, and an
 * `Integer` does not meet `T extends Comparable[String]` (#2780). Before, such calls
 * compiled and then threw ClassCastException.
 */
public class AppliedBoundCheckSpec extends ShellTest {
    private static final String animals = """
            interface Animal[A] { def me(): A }
            class Dog conforms Animal[Dog] { public: def me(): Dog = this }
            class Cat conforms Animal[Dog] { public: def me(): Dog = new Dog() }
            class G { public: static def f[C extends Animal[C]](c: C): C = c.me() }
            """;
    private static final String cmp = """
            import { java.lang.Integer as JInteger }
            class K { public: static def m[T extends Comparable[String]](x: T): Int = x.compareTo("x") }
            """;
    // an inferred type argument

    // is rejected when the class meets the F-bound for another type
    @Test public void test1IsRejectedWhenTheClassMeetsTheFBoundForAnotherType() {
        var r = run(animals + "def main(args: String[]): Int { val c: Cat = G::f(new Cat()); return 0 }\n", "None");
        assertFailure(-1, r);
    }

    // is accepted when the class meets the F-bound for itself
    @Test public void test2IsAcceptedWhenTheClassMeetsTheFBoundForItself() {
        var r = run(animals + "def main(args: String[]): Int { val d: Dog = G::f(new Dog()); return if d != null { 1 } else { 0 } }\n", "None");
        assertSuccess(1, r);
    }

    // is rejected when a boxed class's own view contradicts the bound
    @Test public void test3IsRejectedWhenABoxedClassSOwnViewContradictsTheBound() {
        var r = run(cmp + "def main(args: String[]): Int { val b: JInteger = 5; return K::m(b) }\n", "None");
        assertFailure(-1, r);
    }

    // is rejected for a primitive argument whose box contradicts the bound
    @Test public void test4IsRejectedForAPrimitiveArgumentWhoseBoxContradictsTheBound() {
        var r = run(cmp + "def main(args: String[]): Int { return K::m(5) }\n", "None");
        assertFailure(-1, r);
    }

    // is accepted when the class's own view matches the bound
    @Test public void test5IsAcceptedWhenTheClassSOwnViewMatchesTheBound() {
        var r = run(cmp + "def main(args: String[]): Int { return if K::m(\"x\") == 0 { 1 } else { 0 } }\n", "None");
        assertSuccess(1, r);
    }

    // keeps the Comparable F-bound working for String and Integer
    @Test public void test6KeepsTheComparableFBoundWorkingForStringAndInteger() {
        var r = run("""
            class M { public: static def mx[T extends Comparable[T]](a: T, b: T): T = if a.compareTo(b) >= 0 { a } else { b } }
            def main(args: String[]): Int { return if M::mx("a", "b") == "b" { M::mx(1, 2) } else { 0 } }
            """, "None");
        assertSuccess(2, r);
    }
    // an explicit type argument in a type position

    // is rejected when a class's own view contradicts the bound
    @Test public void test7IsRejectedWhenAClassSOwnViewContradictsTheBound() {
        var r = run(cmp + "class H[T extends Comparable[String]] { public: def this {} }\ndef main(args: String[]): Int { val h = new H[JInteger](); return 0 }\n", "None");
        assertFailure(-1, r);
    }

    // is rejected when the class meets the F-bound for another type
    @Test public void test8IsRejectedWhenTheClassMeetsTheFBoundForAnotherType() {
        var r = run(animals + "class P[C extends Animal[C]] { public: def this {} }\ndef main(args: String[]): Int { val p = new P[Cat](); return 0 }\n", "None");
        assertFailure(-1, r);
    }

    // is accepted when the class meets the F-bound for itself
    @Test public void test9IsAcceptedWhenTheClassMeetsTheFBoundForItself() {
        var r = run(animals + "class P[C extends Animal[C]] { public: def this {} }\ndef main(args: String[]): Int { val p = new P[Dog](); return 1 }\n", "None");
        assertSuccess(1, r);
    }
}
