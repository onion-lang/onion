package onion.compiler.tools;

import org.junit.Test;

/**
 * Scala-3-style HETEROGENEOUS (ADT) enum cases. An `enum` whose cases use the
 * `case` keyword gives each case its OWN fields; it is desugared (Rewriting
 * phase) to a `sealed interface` + one `record` per case + singleton statics.
 * A `select` over `case x is X:` is then exhaustiveness-checked (E0042) for free.
 */
public class AdtEnumSpec extends ShellTest {
    // ADT enum cases

    // compiles and runs the Shape example (product + singleton cases)
    @Test public void test1CompilesAndRunsTheShapeExampleProductSingletonCases() {
        var r = run("""

            enum Shape {
              case Circle(radius: Double)
              case Square(side: Double)
              case Origin
            public:
              def area(): Double = select this {
                case c is Circle: c.radius() * c.radius() * 3.14
                case s is Square: s.side() * s.side()
                case o is Origin: 0.0
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val a: Double = (new Circle(2.0) as Shape).area()
                val b: Double = (new Square(3.0) as Shape).area()
                val c: Double = (new Origin() as Shape).area()
                return "" + a + "|" + b + "|" + c
              }
            }
            """, "None");
        assertSuccess("12.56|9.0|0.0", r);
    }

    // supports a product-case accessor and construction
    @Test public void test2SupportsAProductCaseAccessorAndConstruction() {
        var r = run("""

            enum Tree {
              case Leaf(value: Int)
              case Branch(left: Int, right: Int)
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val leaf = new Leaf(42)
                val br = new Branch(1, 2)
                return "" + leaf.value() + "|" + br.left() + "|" + br.right()
              }
            }
            """, "None");
        assertSuccess("42|1|2", r);
    }

    // constructs a singleton case via new and matches it
    @Test public void test3ConstructsASingletonCaseViaNewAndMatchesIt() {
        var r = run("""

            enum Color {
              case Red
              case Custom(rgb: Int)
            public:
              def name(): String = select this {
                case r is Red: "red"
                case c is Custom: "custom"
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val red: Color = new Red()
                val cus: Color = new Custom(255)
                return red.name() + "|" + cus.name()
              }
            }
            """, "None");
        assertSuccess("red|custom", r);
    }

    // accepts semicolon-separated case clauses on a single line (CLAUDE.md-documented form)
    @Test public void test4AcceptsSemicolonSeparatedCaseClausesOnASingleLineCLAUDEMdDocumentedForm() {
        var r = run("""

            enum Shape { case Circle(radius: Double); case Square(side: Double); case Origin; public: def area(): Double = select this { case c is Circle: c.radius() * c.radius() * 3.14; case s is Square: s.side() * s.side(); case o is Origin: 0.0 } }
            class Test {
            public:
              static def main(args: String[]): String {
                val a: Double = (new Circle(2.0) as Shape).area()
                val b: Double = (new Square(3.0) as Shape).area()
                val c: Double = (new Origin() as Shape).area()
                return "" + a + "|" + b + "|" + c
              }
            }
            """, "None");
        assertSuccess("12.56|9.0|0.0", r);
    }

    // reports E0042 when a select over the ADT enum omits a case
    @Test public void test5ReportsE0042WhenASelectOverTheADTEnumOmitsACase() {
        var r = run("""

            enum Shape {
              case Circle(radius: Double)
              case Square(side: Double)
              case Origin
            public:
              def area(): Double = select this {
                case c is Circle: c.radius() * c.radius()
                case s is Square: s.side() * s.side()
              }
            }
            class Test {
            public:
              static def main(args: String[]): String { return "x" }
            }
            """, "None");
        assertFailure(-1, r);
    }

    // resolves a static method declared in the ADT enum's public section
    @Test public void test6ResolvesAStaticMethodDeclaredInTheADTEnumSPublicSection() {
        // Regression: static methods in an ADT case-enum's `public:` block were
        // registered in the sealed-interface ClassDefinition WITHOUT the M_STATIC
        // modifier (processInterfaceMethodDeclaration hard-coded M_PUBLIC only).
        // collectMethodsMatching(filter = isStaticMethod) then found nothing, and
        // Grade::fromScore(score()) raised E0005 even though the signature matched.
        var r = run("""

            enum Grade {
              case A()
              case B()
              case F()
            public:
              def label(): String = select this {
                case g is A: "A"
                case g is B: "B"
                case g is F: "F"
              }
              static def fromScore(s: Double): Grade {
                if s >= 80.0 { return new A() }
                if s >= 60.0 { return new B() }
                return new F()
              }
            }
            record Result(score: Double) {
            public:
              def grade(): Grade = Grade::fromScore(score())
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val r1 = new Result(90.0)
                val r2 = new Result(70.0)
                val r3 = new Result(50.0)
                return r1.grade().label() + r2.grade().label() + r3.grade().label()
              }
            }
            """, "None");
        assertSuccess("ABF", r);
    }

    // allows explicit return in every branch of an ADT enum method (no operand-stack underflow)
    @Test public void test7AllowsExplicitReturnInEveryBranchOfAnADTEnumMethodNoOperandStackUnderflow() {
        var r = run("""

            enum R {
              case Found(n: Int)
              case None
            public:
              def describe(): String = select this {
                case f is Found: return "found " + f.n()
                case r is None: return "none"
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val r1: R = new Found(4)
                val r2: R = new None()
                return r1.describe() + "|" + r2.describe()
              }
            }
            """, "None");
        assertSuccess("found 4|none", r);
    }

    // dispatches a shared-body `override def toString` from every case (not the per-case synthetic)
    @Test public void test8DispatchesASharedBodyOverrideDefToStringFromEveryCaseNotThePerCaseSynthetic() {
        // Regression: desugarAdtEnum turns the shared body into a sealed-interface
        // default method and each `case` into a bare `record X(...) conforms Shape`
        // with no body. TypingOutlinePass.processRecordDeclaration only skips
        // generating a record's synthetic toString/equals/hashCode/copy when the
        // RECORD's OWN sections declare an override — it had no way to see the
        // interface's default method, so every case record still got its own
        // synthetic toString, which (a class's own method always wins over an
        // inherited interface default) silently shadowed the user's override.
        var r = run("""

            enum Shape {
              case Circle(radius: Double)
              case Square(side: Double)
            public:
              override def toString(): String = select this {
                case c is Circle: "Circle(" + c.radius() + ")"
                case s is Square: "Square(" + s.side() + ")"
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val c: Shape = new Circle(2.0)
                val s: Shape = new Square(3.0)
                return c.toString() + "|" + s.toString()
              }
            }
            """, "None");
        assertSuccess("Circle(2.0)|Square(3.0)", r);
    }

    // dispatches a shared-body `override def equals` from every case
    @Test public void test9DispatchesASharedBodyOverrideDefEqualsFromEveryCase() {
        var r = run("""

            enum Box {
              case Full(value: Int)
              case Empty
            public:
              override def equals(o: Object): Boolean {
                if o == null { return false }
                if !(o is Box) { return false }
                return true
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val a: Box = new Full(1)
                val b: Box = new Empty()
                return "" + a.equals(b)
              }
            }
            """, "None");
        assertSuccess("true", r);
    }

    // allows explicit return of a Boolean in every branch (primitive return via StatementTerm)
    @Test public void test10AllowsExplicitReturnOfABooleanInEveryBranchPrimitiveReturnViaStatementTerm() {
        var r = run("""

            enum R {
              case Found(n: Int)
              case None
            public:
              def isFound(): Boolean = select this {
                case f is Found: return true
                case u is None: return false
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val r1: R = new Found(4)
                val r2: R = new None()
                return "" + r1.isFound() + "|" + r2.isFound()
              }
            }
            """, "None");
        assertSuccess("true|false", r);
    }
}
