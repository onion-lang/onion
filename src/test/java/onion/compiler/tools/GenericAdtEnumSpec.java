package onion.compiler.tools;

import org.junit.Test;

/**
 * Generic ADT enums (issue #311): `enum Opt[T] { case Some(value: T); case
 * Nothing }`. Two gaps were in the way — the grammar rejected the type
 * parameters outright, and a type pattern did not recover the scrutinee's type
 * argument, so a matched case's components came back as bare type variables.
 *
 * The type-argument recovery is independent of enums: it applies to any type
 * pattern over a parameterized sealed hierarchy, so the hand-written desugared
 * form is covered too.
 */
public class GenericAdtEnumSpec extends ShellTest {
    private static final String optEnum = """
            enum Opt[T] {
              case Some(value: T)
              case Nothing
            }
            """;

    // declares a generic ADT enum and narrows a case to the scrutinee's type argument
    @Test public void test1DeclaresAGenericADTEnumAndNarrowsACaseToTheScrutineeSTypeArgument() {
        // "some:hi" requires value() to be a String, not the bare T.
        assertSuccess("some:hi", run(optEnum + """
            def describe(o: Opt[String]): String = select o {
              case s is Some: "some:" + s.value()
              case n is Nothing: "none"
            }
            def main(args: String[]): String { return describe(new Some[String]("hi")) }
            """, "None"));
    }

    // matches the singleton case of a generic ADT enum
    @Test public void test2MatchesTheSingletonCaseOfAGenericADTEnum() {
        assertSuccess("none", run(optEnum + """
            def describe(o: Opt[String]): String = select o {
              case s is Some: "some:" + s.value()
              case n is Nothing: "none"
            }
            def main(args: String[]): String { return describe(new Nothing[String]()) }
            """, "None"));
    }

    // infers the singleton case's type argument from the expected type (constructor diamond)
    @Test public void test3InfersTheSingletonCaseSTypeArgumentFromTheExpectedTypeConstructorDiamond() {
        // `Nothing` conforms to `Opt[T]` by passing its own type parameter straight
        // through, so `val o: Opt[String] = new Nothing()` should pin T the same way
        // `val b: Box[String] = new Box(...)` already does for a same-class
        // constructor (ConstructorDiamondSpec) -- just via a supertype instead of
        // an exact class match.
        assertSuccess("none", run(optEnum + """
            def describe(o: Opt[String]): String = select o {
              case s is Some: "some:" + s.value()
              case n is Nothing: "none"
            }
            def main(args: String[]): String { val o: Opt[String] = new Nothing()
              return describe(o) }
            """, "None"));
    }

    // infers a hand-written generic sealed hierarchy's singleton case the same way
    @Test public void test4InfersAHandWrittenGenericSealedHierarchySSingletonCaseTheSameWay() {
        assertSuccess("none", run("""
            sealed interface Box[T] {}
            record Full[T](value: T) conforms Box[T]
            record Empty[T]() conforms Box[T]
            def get(b: Box[String]): String = select b {
              case f is Full: f.value()
              case e is Empty: "none"
            }
            def main(args: String[]): String { val b: Box[String] = new Empty()
              return get(b) }
            """, "None"));
    }

    // checks exhaustiveness over a generic sealed hierarchy
    @Test public void test5ChecksExhaustivenessOverAGenericSealedHierarchy() {
        // Before, the parameterized scrutinee skipped the sealed check entirely and
        // a missing case compiled, then returned null at runtime.
        assertFailure(-1, run(optEnum + """
            def describe(o: Opt[String]): String = select o {
              case s is Some: "some"
            }
            def main(args: String[]): String { return describe(new Nothing[String]()) }
            """, "None"));
    }

    // recovers the type argument for a hand-written generic sealed hierarchy too
    @Test public void test6RecoversTheTypeArgumentForAHandWrittenGenericSealedHierarchyToo() {
        assertSuccess("hi", run("""
            sealed interface Box[T] {}
            record Full[T](value: T) conforms Box[T]
            record Empty[T]() conforms Box[T]
            def get(b: Box[String]): String = select b {
              case f is Full: f.value()
              case e is Empty: "none"
            }
            def main(args: String[]): String { return get(new Full[String]("hi")) }
            """, "None"));
    }

    // rejects type parameters on a homogeneous enum
    @Test public void test7RejectsTypeParametersOnAHomogeneousEnum() {
        // A plain enum compiles to a java.lang.Enum, which cannot be generic.
        assertFailure(-1, run("enum Color[T] { RED, GREEN }\ndef main(args: String[]): String { return \"x\" }", "None"));
    }

    // still supports a non-generic ADT enum unchanged
    @Test public void test8StillSupportsANonGenericADTEnumUnchanged() {
        assertSuccess("circle", run("""
            enum Shape {
              case Circle(r: Double)
              case Square(s: Double)
            }
            def name(x: Shape): String = select x {
              case c is Circle: "circle"
              case s is Square: "square"
            }
            def main(args: String[]): String { return name(new Circle(1.0)) }
            """, "None"));
    }
}
