package onion.compiler.tools;

import org.junit.Test;

/**
 * A type parameter bounded by another type parameter of the same declaration
 * (`[B, T extends B]`) is accepted where its own bound is expected — the bound
 * declares exactly that relationship (#2259).
 */
public class ChainedTypeVariableBoundSpec extends ShellTest {
    // a type variable bounded by another type variable

    // is returned where its bound is expected
    @Test public void test1IsReturnedWhereItsBoundIsExpected() {
        var r = run("""
            class Holder[B, T extends B] {
              var item: T
            public:
              def this(v: T) { item = v }
              def asB(): B { return item }
            }
            def main(args: String[]): Int {
              val h: Holder[String, String] = new Holder[String, String]("hello")
              return h.asB().length()
            }
            """, "None");
        assertSuccess(5, r);
    }

    // is assignable to a local of its bound's type
    @Test public void test2IsAssignableToALocalOfItsBoundSType() {
        var r = run("""
            class Holder[B, T extends B] {
              var item: T
            public:
              def this(v: T) { item = v }
              def asB(): B { val b: B = item; return b }
            }
            def main(args: String[]): Int {
              val h: Holder[String, String] = new Holder[String, String]("hi")
              return h.asB().length()
            }
            """, "None");
        assertSuccess(2, r);
    }

    // resolves a member through a real (non-root) bound, two levels up the chain
    @Test public void test3ResolvesAMemberThroughARealNonRootBoundTwoLevelsUpTheChain() {
        var r = run("""
            class Holder[B extends CharSequence, T extends B] {
              var item: T
            public:
              def this(v: T) { item = v }
              def len(): Int { return item.length() }
            }
            def main(args: String[]): Int {
              val h: Holder[String, String] = new Holder[String, String]("hello")
              return h.len()
            }
            """, "None");
        assertSuccess(5, r);
    }
    // an unrelated type variable must not be accepted via a shared erased bound

    // rejects returning a chained T as a third, unrelated type parameter A (#2259 review repro)
    @Test public void test4RejectsReturningAChainedTAsAThirdUnrelatedTypeParameterA2259ReviewRepro() {
        var r = run("""
            class Box[A, B, T extends B] {
              var t: T
            public:
              def this(v: T) { t = v }
              def wrong(): A { return t }
            }
            def main(args: String[]): void { }
            """, "None");
        assertFailure(-1, r);
    }

    // rejects assigning U into a sibling T, both bounded by the same B
    @Test public void test5RejectsAssigningUIntoASiblingTBothBoundedByTheSameB() {
        var r = run("""
            class Box3[B, T extends B, U extends B] {
              var t: T
              var u: U
            public:
              def this(tv: T, uv: U) { t = tv; u = uv }
              def bad(): void { t = u }
            }
            def main(args: String[]): void { }
            """, "None");
        assertFailure(-1, r);
    }

    // rejects adding a sibling U into a List[T] via a shared bound B
    @Test public void test6RejectsAddingASiblingUIntoAListTViaASharedBoundB() {
        var r = run("""
            import { java.util.* }
            class Box4[B, T extends B, U extends B] {
              var ts: List[T]
            public:
              def this(v: T) { ts = new ArrayList[T](); ts.add(v) }
              def poison(u: U): void { ts.add(u) }
            }
            def main(args: String[]): void { }
            """, "None");
        assertFailure(-1, r);
    }

    // rejects passing a sibling U where a same-class call expects T (second review repro)
    @Test public void test7RejectsPassingASiblingUWhereASameClassCallExpectsTSecondReviewRepro() {
        var r = run("""
            class Box3b[B, T extends B, U extends B] {
              var t: T
            public:
              def this(tv: T) { t = tv }
              def set(v: T): void { t = v }
              def bad(u: U): void { set(u) }
            }
            def main(args: String[]): void { }
            """, "None");
        assertFailure(-1, r);
    }

    // rejects returning a List[T] field as List[B] (type arguments are invariant)
    @Test public void test8RejectsReturningAListTFieldAsListBTypeArgumentsAreInvariant() {
        var r = run("""
            import { java.util.* }
            class H[B, T extends B] {
              var ts: List[T]
            public:
              def this(l: List[T]) { ts = l }
              def asBs(): List[B] { return ts }
            }
            def main(args: String[]): void { }
            """, "None");
        assertFailure(-1, r);
    }

    // rejects instantiating a chain with unrelated type-variable arguments (third review round)
    @Test public void test9RejectsInstantiatingAChainWithUnrelatedTypeVariableArgumentsThirdReviewRound() {
        var r = run("""
            class Holder[B, T extends B] { var item: T
            public:
              def this(v: T) { item = v }
              def asB(): B { return item } }
            class Mk[P, Q] {
            public:
              def this { }
              def f(q: Q): Holder[P, Q] { return new Holder[P, Q](q) } }
            def main(args: String[]): void { }
            """, "None");
        assertFailure(-1, r);
    }
    // a later type parameter's bound can reference an earlier one

    // substitutes the instantiation's own type arguments into a chained bound (third review repro)
    @Test public void test10SubstitutesTheInstantiationSOwnTypeArgumentsIntoAChainedBoundThirdReviewRepro() {
        var r = run("""
            class C3[A, B extends A, T extends B] {
              var t: T
            public:
              def this(v: T) { t = v }
              def get(): T { return t }
            }
            def main(args: String[]): Int {
              val c = new C3[Object, String, String]("abc")
              return c.get().length()
            }
            """, "None");
        assertSuccess(3, r);
    }

    // does not substitute a parameter's own name into its own F-bounded self-reference
    @Test public void test11DoesNotSubstituteAParameterSOwnNameIntoItsOwnFBoundedSelfReference() {
        var r = run("""
            class Tree[T extends Comparable[T]] {
            public:
              var left: Tree[T]?
              var v: T
              def this(x: T) { v = x; left = null }
            }
            def main(args: String[]): Int { return new Tree[String]("x").v.length() }
            """, "None");
        assertSuccess(1, r);
    }

    // does not substitute a parameter's own name when a method returns `this` as the self-bounded type
    @Test public void test12DoesNotSubstituteAParameterSOwnNameWhenAMethodReturnsThisAsTheSelfBoundedType() {
        var r = run("""
            class Node[T extends Comparable[T]] {
            public:
              var v: T
              def this(x: T) { v = x }
              def next(): Node[T] = this
            }
            def main(args: String[]): Int { return new Node[String]("hi").next().v.length() }
            """, "None");
        assertSuccess(2, r);
    }
}
