package onion.compiler.tools;

import org.junit.Test;

/**
 * F-bounded type parameters (a bound that references the parameter itself, e.g.
 * `T extends Comparable[T]`) resolve — the parameter is in scope while its own
 * bound is resolved.
 */
public class FBoundedTypeParamSpec extends ShellTest {
    // F-bounded type parameters

    // resolves an F-bound on a generic class and dispatches through it
    @Test public void test1ResolvesAnFBoundOnAGenericClassAndDispatchesThroughIt() {
        var r = run("""
            class Box[T extends Comparable[T]] {
              val v: T
            public:
              def this(x: T) { v = x }
              def cmp(o: T): Int { return v.compareTo(o) }
            }
            def main(args: String[]): Int { return new Box[Integer](5).cmp(3) }
            """, "None");
        assertSuccess(1, r);
    }

    // resolves an F-bound on a generic method
    @Test public void test2ResolvesAnFBoundOnAGenericMethod() {
        var r = run("""
            def largest[T extends Comparable[T]](a: T, b: T): T {
              if a.compareTo(b) >= 0 { return a } else { return b }
            }
            def main(args: String[]): Int { return largest(3, 9) }
            """, "None");
        assertSuccess(9, r);
    }

    // still resolves ordinary and concrete-argument bounds
    @Test public void test3StillResolvesOrdinaryAndConcreteArgumentBounds() {
        assertSuccess(5.0, run("class B[T extends Number] { val v: T\npublic: def this(x: T) { v = x }\n def d(): Double = v.doubleValue() }\ndef main(args: String[]): Double { return new B[Integer](5).d() }", "None"));
    }

    // accepts a conforming argument on a static method of an F-bounded generic class (#1987)
    @Test public void test4AcceptsAConformingArgumentOnAStaticMethodOfAnFBoundedGenericClass1987() {
        var r = run("""
            class Holder extends Object conforms Comparable[Holder] {
              val v: Int
            public:
              def this(v: Int) { this.v = v }
              def compareTo(o: Holder): Int { return v - o.v }
              def value: Int { return v }
            }
            class MaxFinder[T extends Comparable[T]] {
            public:
              static def max(a: T, b: T): T {
                if a.compareTo(b) >= 0 { return a } else { return b }
              }
            }
            def main(args: String[]): Int { return (MaxFinder::max(new Holder(3), new Holder(8)) as Holder).value }
            """, "None");
        assertSuccess(8, r);
    }
}
