package onion.compiler.tools;

import org.junit.Test;

/** A `T extends Comparable[T]` is a `Comparable[T]` wherever one is expected (#2338). */
public class FBoundSelfAssignSpec extends ShellTest {
    // a type variable with an F-bound

    // is accepted where its own bound is expected
    @Test public void test1IsAcceptedWhereItsOwnBoundIsExpected() {
        var r = run("""
            class J[T extends Comparable[T]] {
            public:
              def asCmp(t: T): Comparable[T] = t
            }
            def main(args: String[]): Int { return new J[String]().asCmp("a").compareTo("b") + 2 }
            """, "None");
        assertSuccess(1, r);
    }

    // is accepted in a val of its own bound's type
    @Test public void test2IsAcceptedInAValOfItsOwnBoundSType() {
        var r = run("""
            def pick[T extends Comparable[T]](a: T, b: T): Int {
              val c: Comparable[T] = a
              return c.compareTo(b)
            }
            def main(args: String[]): Int { return pick(5, 3) }
            """, "None");
        assertSuccess(1, r);
    }

    // is still rejected where an unrelated applied type is expected
    @Test public void test3IsStillRejectedWhereAnUnrelatedAppliedTypeIsExpected() {
        var r = run("""
            class J[T extends Comparable[T]] {
            public:
              def bad(t: T): Comparable[String] = t
            }
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // is still rejected as the bound of a different F-bounded variable
    @Test public void test4IsStillRejectedAsTheBoundOfADifferentFBoundedVariable() {
        var r = run("""
            class J[T extends Comparable[T], U extends Comparable[U]] {
            public:
              def bad(t: T): Comparable[U] = t
            }
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // is still rejected as the bound of a different variable in a generic method
    @Test public void test5IsStillRejectedAsTheBoundOfADifferentVariableInAGenericMethod() {
        var r = run("""
            def bad[T extends Comparable[T], U extends Comparable[U]](t: T): Comparable[U] = t
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // is still rejected when a raw bound would stand in for an applied type (class)
    @Test public void test6IsStillRejectedWhenARawBoundWouldStandInForAnAppliedTypeClass() {
        var r = run("""
            class J[T extends Comparable, U] {
            public:
              def f(t: T): Comparable[U] = t
            }
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // is still rejected when a raw bound would stand in for an applied type (generic method)
    @Test public void test7IsStillRejectedWhenARawBoundWouldStandInForAnAppliedTypeGenericMethod() {
        var r = run("""
            def f[T extends Comparable, U](t: T, u: U): Comparable[U] = t
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // is still rejected when a concrete type argument would stand in for a variable (class)
    @Test public void test8IsStillRejectedWhenAConcreteTypeArgumentWouldStandInForAVariableClass() {
        var r = run("""
            import { java.util.* }
            class J[T extends List[Object], U] {
            public:
              def f(t: T): List[U] = t
            }
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // is still rejected when a concrete type argument would stand in for a variable (generic method)
    @Test public void test9IsStillRejectedWhenAConcreteTypeArgumentWouldStandInForAVariableGenericMethod() {
        var r = run("""
            import { java.util.* }
            def f[T extends List[Object], U](t: T, u: U): List[U] = t
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // is still rejected when a concrete type argument would stand in for a variable (user class)
    @Test public void test10IsStillRejectedWhenAConcreteTypeArgumentWouldStandInForAVariableUserClass() {
        var r = run("""
            class Box[A] {
            public:
              var v: A
              def this(a: A) { v = a }
            }
            class J[T extends Box[Object], U] {
            public:
              def f(t: T): Box[U] = t
            }
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // is accepted as a call argument of its own bound's type
    @Test public void test11IsAcceptedAsACallArgumentOfItsOwnBoundSType() {
        var r = run("""
            class J[T extends Comparable[T]] {
            public:
              def cmp(c: Comparable[T], b: T): Int = c.compareTo(b)
            }
            class K[T extends Comparable[T]] {
            public:
              val j: J[T]
              def this(j0: J[T]) { j = j0 }
              def go(a: T, b: T): Int = j.cmp(a, b)
            }
            def go2[T extends Comparable[T]](j: J[T], a: T, b: T): Int = j.cmp(a, b)
            def main(args: String[]): Int { return new K[String](new J[String]()).go("b", "a") + go2(new J[Integer](), 1, 3) + 3 }
            """, "None");
        assertSuccess(3, r);
    }

    // is still rejected as a call argument of a different variable's bound
    @Test public void test12IsStillRejectedAsACallArgumentOfADifferentVariableSBound() {
        var r = run("""
            class J[T extends Comparable[T], U extends Comparable[U]] {
            public:
              def take(c: Comparable[U]): Int = 0
              def go(j: J[T, U], a: T): Int = j.take(a)
            }
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // keeps type arguments invariant for a call argument: List[T] is not a List[Comparable[T]]
    @Test public void test13KeepsTypeArgumentsInvariantForACallArgumentListTIsNotAListComparableT() {
        var r = run("""
            import { java.util.* }
            class J[T extends Comparable[T]] {
            public:
              def take(xs: List[Comparable[T]]): Int = 0
              def go(j: J[T], xs: List[T]): Int = j.take(xs)
            }
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // keeps type arguments invariant: List[T] is not a List[Comparable[T]]
    @Test public void test14KeepsTypeArgumentsInvariantListTIsNotAListComparableT() {
        var r = run("""
            import { java.util.* }
            class J[T extends Comparable[T]] {
            public:
              def widen(xs: List[T]): List[Comparable[T]] = xs
            }
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }
}
