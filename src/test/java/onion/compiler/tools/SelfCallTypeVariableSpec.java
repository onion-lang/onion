package onion.compiler.tools;

import org.junit.Test;

/** A call on `this` (bare or written) sees the class's own type variables, not their bounds (#2547). */
public class SelfCallTypeVariableSpec extends ShellTest {
    // a self-call in a class with an F-bounded type parameter

    // passes a T where the method takes Comparable[T]
    @Test public void test1PassesATWhereTheMethodTakesComparableT() {
        var r = run("""
            class J[T extends Comparable[T]] {
            public:
              def cmp(c: Comparable[T]): Int = 7
              def go(t: T): Int = cmp(t)
            }
            def main(args: String[]): Int { return new J[String]().go("x") }
            """, "None");
        assertSuccess(7, r);
    }

    // picks the most specific overload, as Java does, for f(t) and this.f(t)
    @Test public void test2PicksTheMostSpecificOverloadAsJavaDoesForFTAndThisFT() {
        var r = run("""
            class J[T extends Comparable[T]] {
            public:
              def f(c: Comparable[T]): Int = 1
              def f(o: Object): Int = 2
              def go(t: T): Int = f(t) * 10 + this.f(t)
            }
            def main(args: String[]): Int { return new J[String]().go("x") }
            """, "None");
        assertSuccess(11, r);
    }

    // passes a T from inside a closure in the class body
    @Test public void test3PassesATFromInsideAClosureInTheClassBody() {
        var r = run("""
            class J[T extends Comparable[T]] {
            public:
              def cmp(c: Comparable[T]): Int = 7
              def go(t: T): Int { val g: () -> Int = () -> cmp(t); return g() }
            }
            def main(args: String[]): Int { return new J[String]().go("x") }
            """, "None");
        assertSuccess(7, r);
    }

    // still rejects a T where an unrelated Comparable is expected
    @Test public void test4StillRejectsATWhereAnUnrelatedComparableIsExpected() {
        var r = run("""
            class J[T extends Comparable[T]] {
            public:
              def cmp(c: Comparable[String]): Int = 7
              def go(t: T): Int = cmp(t)
            }
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // still lets an inherited method see the subclass's own variable
    @Test public void test5StillLetsAnInheritedMethodSeeTheSubclassSOwnVariable() {
        var r = run("""
            class Base[T extends Comparable[T]] {
            public:
              def cmp(c: Comparable[T]): Int = 7
            }
            class Sub[U extends Comparable[U]] extends Base[U] {
            public:
              def go(u: U): Int = cmp(u)
            }
            def main(args: String[]): Int { return new Sub[String]().go("x") }
            """, "None");
        assertSuccess(7, r);
    }

    // rejects a List[Number] where a self-call takes List[T] (#2536)
    @Test public void test6RejectsAListNumberWhereASelfCallTakesListT2536() {
        var r = run("""
            import { java.util.* }
            class J[T extends Number] {
            public:
              def first(xs: List[T]): T = xs[0]
              def go(ys: List[Number]): T = first(ys)
            }
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }
}
