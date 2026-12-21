package onion.compiler.tools;

import org.junit.Test;

/**
 * An F-bounded parameter (`A extends Animal[A]`) used to fill another F-bound: in a
 * second declaration's bounds, and as the inferred argument of a generic call (#2338).
 */
public class FBoundDeclarationSpec extends ShellTest {
    private static final String animal = """
            abstract class Animal[A extends Animal[A]] {
            public:
              abstract def me(): A
            }
            """;
    // an F-bounded parameter in another declaration's bounds

    // is accepted where it meets the bound
    @Test public void test1IsAcceptedWhereItMeetsTheBound() {
        var r = run(animal + """
            class Holder[A extends Animal[A], C extends Animal[C]] {
            }
            class Dog extends Animal[Dog] { public: def me(): Dog = this }
            def main(args: String[]): Int { val h = new Holder[Dog, Dog](); return 1 }
            """, "None");
        assertSuccess(1, r);
    }

    // is accepted in a generic method's bounds inside the F-bounded class
    @Test public void test2IsAcceptedInAGenericMethodSBoundsInsideTheFBoundedClass() {
        var r = run("""
            abstract class Animal[A extends Animal[A]] {
            public:
              abstract def me(): A
              def other[B extends Animal[B]](b: B): B = b.me()
            }
            class Dog extends Animal[Dog] { public: def me(): Dog = this }
            def main(args: String[]): Int { return if new Dog().other(new Dog()) != null { 1 } else { 0 } }
            """, "None");
        assertSuccess(1, r);
    }

    // is still rejected when the parameter has no such bound
    @Test public void test3IsStillRejectedWhenTheParameterHasNoSuchBound() {
        var r = run(animal + """
            class Holder[C, D extends Animal[C]] {
            }
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // still rejects a type argument that does not meet the bound
    @Test public void test4StillRejectsATypeArgumentThatDoesNotMeetTheBound() {
        var r = run(animal + """
            class Holder[C extends Animal[C]] {
            }
            def main(args: String[]): Int { val h = new Holder[String](); return 0 }
            """, "None");
        assertFailure(-1, r);
    }
    // an F-bounded generic method called with an inferred type argument

    // accepts a variable with the same F-bound
    @Test public void test5AcceptsAVariableWithTheSameFBound() {
        var r = run("""
            class G {
            public:
              static def f[T extends Comparable[T]](x: List[T]): Int = x.size
              static def g[U extends Comparable[U]](x: List[U]): Int = G::f(x)
              static def h[T extends Comparable[T]](x: List[T]): Int = G::f(x)
            }
            def main(args: String[]): Int { return G::g(["a"]) + G::h(["a", "b"]) }
            """, "None");
        assertSuccess(3, r);
    }

    // accepts a concrete type that meets the bound
    @Test public void test6AcceptsAConcreteTypeThatMeetsTheBound() {
        var r = run("""
            import { java.lang.Integer as JI }
            class G {
            public:
              static def f[T extends Comparable[T]](x: List[T]): Int = x.size
            }
            def main(args: String[]): Int { val xs: List[JI] = [1, 2]; return G::f(xs) + G::f[String](["q"]) }
            """, "None");
        assertSuccess(3, r);
    }

    // still rejects a variable bounded by a different Comparable
    @Test public void test7StillRejectsAVariableBoundedByADifferentComparable() {
        var r = run("""
            class G {
            public:
              static def f[T extends Comparable[T]](x: List[T]): Int = x.size
              static def k[U extends Comparable[String]](x: List[U]): Int = G::f(x)
            }
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // still rejects a type that is not Comparable to itself
    @Test public void test8StillRejectsATypeThatIsNotComparableToItself() {
        var r = run("""
            class G {
            public:
              static def f[T extends Comparable[T]](x: List[T]): Int = x.size
            }
            def main(args: String[]): Int { val os: List[Object] = ["a"]; return G::f(os) }
            """, "None");
        assertFailure(-1, r);
    }
    // derive!(Json) on an F-bounded generic record

    // compiles and serializes
    @Test public void test9CompilesAndSerializes() {
        var r = run("""
            record B[T extends Comparable[T]](n: Int) derive!(Json)
            def main(args: String[]): Int { return if B::toJson(new B[String](1)) == "{\\"n\\":1}" { 1 } else { 0 } }
            """, "None");
        assertSuccess(1, r);
    }
}
