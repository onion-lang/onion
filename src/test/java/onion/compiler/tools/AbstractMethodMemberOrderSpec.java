package onion.compiler.tools;

import org.junit.Test;

/**
 * A body-less (abstract) method in a class/abstract-class body may be followed by
 * another member. This used to be a syntax error unless the abstract method was
 * last (the no-body method_decl branch did not enter statement mode before its
 * terminator).
 */
public class AbstractMethodMemberOrderSpec extends ShellTest {

    // allows a member after a body-less abstract method
    @Test public void test1AllowsAMemberAfterABodyLessAbstractMethod() {
        var r = run("""

            abstract class Shape {
            public:
              abstract def area(): Double
              abstract def perimeter(): Double
            }
            class Square extends Shape {
            public:
              def this {}
              def area(): Double = 4.0
              def perimeter(): Double = 8.0
            }
            def main(args: String[]): Double { val s: Shape = new Square()
              return s.area() }
            """, "None");
        assertSuccess(4.0, r);
    }
}
