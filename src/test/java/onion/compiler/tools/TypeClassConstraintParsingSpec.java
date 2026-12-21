package onion.compiler.tools;

import org.junit.Test;

/**
 * Type classes stage 1: `[T: Numeric]` context-bound syntax parses on methods and
 * classes (and composes with `[T extends B]`). The constraint is not yet enforced
 * — that is a later typing step — so a constrained parameter currently behaves
 * like an unconstrained one.
 */
public class TypeClassConstraintParsingSpec extends ShellTest {
    private static final String numeric = "trait Numeric[T] { def zero(): T }\ninstance Numeric[Integer] { def zero(): Integer = 0 }\n";
    // [T: C] constraint syntax

    // parses on a generic method
    @Test public void test1ParsesOnAGenericMethod() {
        assertSuccess("got 5", run(numeric + "def describe[T: Numeric](x: T): String { return \"got \" + x }\ndef main(args: String[]): String { return describe(5) }", "None"));
    }

    // parses a multi-parameter list with a mix of constrained/unconstrained
    @Test public void test2ParsesAMultiParameterListWithAMixOfConstrainedUnconstrained() {
        assertSuccess("1x", run(numeric + "def multi[T: Numeric, U](a: T, b: U): String { return \"\" + a + b }\ndef main(args: String[]): String { return multi(1, \"x\") }", "None"));
    }

    // parses on a generic class
    @Test public void test3ParsesOnAGenericClass() {
        assertSuccess(7, run(numeric + "class Box[T: Numeric] { val v: T\npublic: def this(x: T) { v = x }\n def get(): T = v }\ndef main(args: String[]): Int { return new Box[Integer](7).get() }", "None"));
    }

    // composes with an [T extends B] upper bound
    @Test public void test4ComposesWithAnTExtendsBUpperBound() {
        assertSuccess(3, run(numeric + "def both[T extends Comparable[T]: Numeric](x: T): T { return x }\ndef main(args: String[]): Int { return both(3) }", "None"));
    }
}
