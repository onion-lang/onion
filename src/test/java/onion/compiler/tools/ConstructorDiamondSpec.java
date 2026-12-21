package onion.compiler.tools;

import org.junit.Test;

/**
 * A generic constructor may omit its type arguments when the expected type pins
 * them (constructor diamond): `val b: Box[String] = new Box("x")`. When no
 * expected type supplies them they are inferred from the constructor arguments
 * instead (issue #305, covered by GenericConstructorInferenceSpec); a bare
 * generic that nothing pins is still rejected (E0066).
 */
public class ConstructorDiamondSpec extends ShellTest {
    private static final String box = """

            class Box[T] {
              val v: T
            public:
              def this(x: T) { v = x }
              def get(): T = v
            }
            """;
    // constructor diamond from the expected type

    // infers the type argument from a val annotation
    @Test public void test1InfersTheTypeArgumentFromAValAnnotation() {
        var r = run(box + "def main(args: String[]): String { val b: Box[String] = new Box(\"hi\")\n return b.get() }", "None");
        assertSuccess("hi", r);
    }

    // infers a primitive type argument
    @Test public void test2InfersAPrimitiveTypeArgument() {
        var r = run(box + "def main(args: String[]): Int { val b: Box[Int] = new Box(42)\n return b.get() }", "None");
        assertSuccess(42, r);
    }

    // infers from a return type, and for multiple type parameters
    @Test public void test3InfersFromAReturnTypeAndForMultipleTypeParameters() {
        var r = run("""

            class Pair[A, B] {
              val a: A
              val b: B
            public:
              def this(x: A, y: B) { a = x
                b = y }
              def first(): A = a
            }
            def make(): Pair[String, Int] { return new Pair("k", 9) }
            def main(args: String[]): String { return make().first() }
            """, "None");
        assertSuccess("k", r);
    }

    // still accepts explicit type arguments
    @Test public void test4StillAcceptsExplicitTypeArguments() {
        var r = run(box + "def main(args: String[]): String { val b: Box[String] = new Box[String](\"x\")\n return b.get() }", "None");
        assertSuccess("x", r);
    }

    // falls back to argument inference when there is no expected type
    @Test public void test5FallsBackToArgumentInferenceWhenThereIsNoExpectedType() {
        // Previously E0066: with no expected type the bare generic was rejected.
        // The constructor arguments now pin T the same way a generic method call
        // infers from its arguments (#305).
        assertSuccess("hi", run(box + "def main(args: String[]): String { val b = new Box(\"hi\")\n return b.get() }", "None"));
    }

    // still rejects a bare generic constructor that nothing pins
    @Test public void test6StillRejectsABareGenericConstructorThatNothingPins() {
        assertFailure(-1, run("class Empty[T] { public: def this {} }\ndef main(args: String[]): Int { val e = new Empty()\n return 0 }", "None"));
    }

    // checks a bound that names another type parameter against the inferred arguments (#2539)
    @Test public void test7ChecksABoundThatNamesAnotherTypeParameterAgainstTheInferredArguments2539() {
        var p = """

            class P[B, T extends B] {
            public:
              val b: B
              val t: T
              def this(b: B, t: T) { this.b = b; this.t = t }
              def get(): B = (t as B)
            }
            """;
        assertFailure(-1, run(p + "def main(args: String[]): String { val p = new P(\"a\", Integer::valueOf(1))\n return p.get() }", "None"));
        assertSuccess("b", run(p + "def main(args: String[]): String { val p = new P(\"a\", \"b\")\n return p.get() }", "None"));
    }

    // reads a nullable argument for the named parameter as its class when checking the bound (#2539 review)
    @Test public void test8ReadsANullableArgumentForTheNamedParameterAsItsClassWhenCheckingTheBound2539Review() {
        var p = """

            class P[B, T extends B] {
            public:
              val b: B
              val t: T
              def this(b: B, t: T) { this.b = b; this.t = t }
            }
            """;
        // Inferred: B is String?, and "x" is a String
        assertSuccess("x|x", run(p + "def f(ns: String?): String = new P(ns, \"x\").t\n" + "def main(args: String[]): String { return f(null) + \"|\" + f(\"y\") }", "None"));
        // Explicit: the same instantiation written out
        assertSuccess("x", run(p + "def main(args: String[]): String { val e: P[String?, String] = new P[String?, String](null, \"x\")\n return e.t }", "None"));
        // Still checked: an unrelated class is not a String?
        assertFailure(-1, run(p + "def f(ns: String?): Object = new P(ns, Integer::valueOf(1)).t\n" + "def main(args: String[]): Object { return f(null) }", "None"));
    }
}
