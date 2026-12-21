package onion.compiler.tools;

import org.junit.Test;

/**
 * Issue #298: overload resolution must not leak a bounded type parameter's
 * constraint onto a call that selects a *different*, unbounded overload.
 *
 * When one overload is unbounded `[T]` and another is bounded
 * `[T extends Comparable]`, a call matched to the unbounded overload by arity
 * used to still have the bounded overload's `Comparable` constraint applied,
 * failing with E0000 ("Comparable expected, P used"). The bound error was being
 * emitted while collecting applicability over ALL candidates, including the
 * discarded bounded one. The fix suppresses bound errors during collection; the
 * real bound is still enforced when the bounded overload is the one selected.
 *
 * Locale-independent: asserts on Shell.Success return values and
 * Shell.Failure(-1), never on localized message text (CI runs in English).
 */
public class OverloadBoundLeakSpec extends ShellTest {
    // issue #298: bounded-overload constraint must not leak
    // (a) the arity-selected unbounded overload is checked with its OWN (absent)
    //     bound, so a non-Comparable arg is accepted.

    // picks the unbounded 2-arg overload for a non-Comparable arg
    @Test public void test1PicksTheUnbounded2ArgOverloadForANonComparableArg() {
        var result = run("""

            class U {
            public:
              static def pick[T](x: T, y: T): String = "two"
              static def pick[T extends java.lang.Comparable](x: T): String = "cmp"
            }
            record P(age: Int)
            class Test {
            public:
              static def main(args: String[]): String { return U::pick(new P(1), new P(2)) }
            }
            """, "OverloadBoundLeakA.on");
        assertSuccess("two", result);
    }
    // Declaration order must not matter.

    // is order-independent (bounded overload declared first)
    @Test public void test2IsOrderIndependentBoundedOverloadDeclaredFirst() {
        var result = run("""

            class U {
            public:
              static def pick[T extends java.lang.Comparable](x: T): String = "cmp"
              static def pick[T](x: T, y: T): String = "two"
            }
            record P(age: Int)
            class Test {
            public:
              static def main(args: String[]): String { return U::pick(new P(1), new P(2)) }
            }
            """, "OverloadBoundLeakOrder.on");
        assertSuccess("two", result);
    }
    // (b) real-world trigger: Collections.sort with a Comparator on a
    //     non-Comparable element type must select the 2-arg unbounded overload.

    // sorts a non-Comparable element type via Collections.sort + Comparator
    @Test public void test3SortsANonComparableElementTypeViaCollectionsSortComparator() {
        var result = run("""

            import { java.util.* }
            record P(age: Int)
            class Test {
            public:
              static def main(args: String[]): String {
                val xs: List[P] = [new P(3), new P(1), new P(2)]
                Collections::sort(xs, (a: P, b: P) -> a.age() - b.age())
                return (xs.get(0) as P).age().toString()
              }
            }
            """, "OverloadBoundLeakSort.on");
        assertSuccess("1", result);
    }
    // (c) real bound enforcement is preserved: a genuine single bounded overload
    //     called with a non-Comparable arg must STILL be rejected.

    // still rejects a non-Comparable arg for a genuinely bounded overload
    @Test public void test4StillRejectsANonComparableArgForAGenuinelyBoundedOverload() {
        var result = run("""

            class U {
            public:
              static def pick[T extends java.lang.Comparable](x: T): String = "cmp"
            }
            record P(age: Int)
            class Test {
            public:
              static def main(args: String[]): String { return U::pick(new P(1)) }
            }
            """, "OverloadBoundLeakReject.on");
        assertFailure(-1, result);
    }
    // The bound is also enforced when the bounded overload is the arity-selected
    // one among overloads: a non-Comparable 1-arg call must be rejected.

    // enforces the bound when the bounded overload is arity-selected
    @Test public void test5EnforcesTheBoundWhenTheBoundedOverloadIsAritySelected() {
        var result = run("""

            class U {
            public:
              static def pick[T](x: T, y: T): String = "two"
              static def pick[T extends java.lang.Comparable](x: T): String = "cmp"
            }
            record P(age: Int)
            class Test {
            public:
              static def main(args: String[]): String { return U::pick(new P(1)) }
            }
            """, "OverloadBoundLeakArityReject.on");
        assertFailure(-1, result);
    }
    // A bounded overload with a Comparable arg still resolves and runs.

    // accepts a Comparable arg for the bounded overload
    @Test public void test6AcceptsAComparableArgForTheBoundedOverload() {
        var result = run("""

            class U {
            public:
              static def pick[T](x: T, y: T): String = "two"
              static def pick[T extends java.lang.Comparable](x: T): String = "cmp"
            }
            class Test {
            public:
              static def main(args: String[]): String { return U::pick("hi") }
            }
            """, "OverloadBoundLeakAccept.on");
        assertSuccess("cmp", result);
    }
    // (d) Collections.sort 1-arg on a Comparable element type still works.

    // still sorts a Comparable element type via 1-arg Collections.sort
    @Test public void test7StillSortsAComparableElementTypeVia1ArgCollectionsSort() {
        var result = run("""

            import { java.util.* }
            class Test {
            public:
              static def main(args: String[]): String {
                val xs: List[Integer] = [3, 1, 2]
                Collections::sort(xs)
                return xs.get(0).toString()
              }
            }
            """, "OverloadBoundLeakSort1.on");
        assertSuccess("1", result);
    }
}
