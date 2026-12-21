package onion.compiler.tools;

import org.junit.Test;

/**
 * `self`/`this` is bound as an ordinary local inside an `extension T { ... }`
 * method, so `self is SomeSubtype`/`this is SomeSubtype` should smart-cast it
 * like a type-pattern check on any other immutable local does -- the same way
 * a null check on `self`/`this` already narrows it (`NullableSelfNarrowingSpec`).
 * Before this fix, `if self is Circle { self.radius() }` inside an `extension
 * Shape { ... }` method failed with a METHOD_NOT_FOUND on `Shape.radius()`,
 * even though the identical check already narrows an ordinary local.
 */
public class SelfIsInstanceNarrowingSpec extends ShellTest {
    // is-instance narrowing of self/this in an extension method

    // narrows self in the then-branch of if self is Subtype
    @Test public void test1NarrowsSelfInTheThenBranchOfIfSelfIsSubtype() {
        var result = run("""

            enum Shape {
              case Circle(radius: Double)
              case Square(side: Double)
            }
            extension Shape {
              def area(): Double = if this is Circle {
                this.radius() * this.radius() * 3.14
              } else if this is Square {
                this.side() * this.side()
              } else { 0.0 }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val c: Shape = new Circle(2.0);
                return "" + c.area();
              }
            }
            """, "None");
        assertSuccess("12.56", result);
    }

    // narrows this in the then-branch of if this is Subtype
    @Test public void test2NarrowsThisInTheThenBranchOfIfThisIsSubtype() {
        var result = run("""

            enum Shape {
              case Circle(radius: Double)
              case Square(side: Double)
            }
            extension Shape {
              def describe(): String = if this is Circle {
                "circle r=" + this.radius()
              } else if this is Square {
                "square s=" + this.side()
              } else { "other" }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val s: Shape = new Square(3.0);
                return s.describe();
              }
            }
            """, "None");
        assertSuccess("square s=3.0", result);
    }

    // narrows self in the else-branch of if !(self is Subtype)
    @Test public void test3NarrowsSelfInTheElseBranchOfIfSelfIsSubtype() {
        var result = run("""

            enum Shape {
              case Circle(radius: Double)
              case Square(side: Double)
            }
            extension Shape {
              def area(): Double = if !(this is Circle) {
                0.0
              } else {
                this.radius() * this.radius() * 3.14
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val c: Shape = new Circle(2.0);
                return "" + c.area();
              }
            }
            """, "None");
        assertSuccess("12.56", result);
    }
}
