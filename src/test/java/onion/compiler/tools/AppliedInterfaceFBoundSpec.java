package onion.compiler.tools;

import org.junit.Test;

/** #2861: an applied interface as a type argument meets an F-bound by its type arguments,
  * not by erasure: `Comparable[String]` is no `Comparable[Comparable[String]]`. */
public class AppliedInterfaceFBoundSpec extends ShellTest {
    // an explicit applied type argument against an F-bound

    // is rejected when its view of the bound's class names another type
    @Test public void test1IsRejectedWhenItsViewOfTheBoundSClassNamesAnotherType() {
        assertFailure(-1, run("""
            class H[A extends Comparable[A]] { public: def this {} }
            def main(args: String[]): Int { val h = new H[Comparable[String]](); return 1 }
            """, "None"));
    }

    // is accepted when the argument is its own bound's type argument
    @Test public void test2IsAcceptedWhenTheArgumentIsItsOwnBoundSTypeArgument() {
        assertSuccess(1, run("""
            interface Node[A] { def me(): A }
            class Leaf conforms Node[Leaf] { public: def me(): Leaf = this }
            class H[A extends Node[A]] { public: def this {} }
            def main(args: String[]): Int { val h = new H[Leaf](); return 1 }
            """, "None"));
    }

    // still accepts a class that is a Comparable of itself
    @Test public void test3StillAcceptsAClassThatIsAComparableOfItself() {
        assertSuccess(1, run("""
            class H[A extends Comparable[A]] { public: def this {} }
            def main(args: String[]): Int { val h = new H[String](); return 1 }
            """, "None"));
    }
}
