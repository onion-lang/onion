package onion.compiler.tools;

import org.junit.Test;

/**
 * Implicit self method call (#2013): a bare, receiver-less, parens-less
 * reference to another no-arg method of the same class resolves against the
 * implicit `self`/`this`, the same way a bare field reference already does
 * (#162) -- so `greet` inside the class works like `self.greet`/`greet()`.
 * A field of the same name still takes priority, and a truly unresolvable
 * name is still rejected.
 */
public class ImplicitSelfMethodCallSpec extends ShellTest {
    // implicit self method call

    // calls a sibling no-arg method by bare name
    @Test public void test1CallsASiblingNoArgMethodByBareName() {
        var result = run("""

            class C {
            public:
              def greet: String = "hi"
              def wrap: String = greet
              static def main(args: String[]): String = new C().wrap
            }
            """, "None");
        assertSuccess("hi", result);
    }

    // calls a static sibling method by bare name from an instance method
    @Test public void test2CallsAStaticSiblingMethodByBareNameFromAnInstanceMethod() {
        var result = run("""

            class C {
            public:
              static def greet(): String = "hi"
              def wrap: String = greet
              static def main(args: String[]): String = new C().wrap
            }
            """, "None");
        assertSuccess("hi", result);
    }

    // calls an abstract method by bare name from a concrete method (template method)
    @Test public void test3CallsAnAbstractMethodByBareNameFromAConcreteMethodTemplateMethod() {
        var result = run("""

            abstract class Shape {
            public:
              abstract def area: Double
              def describe: String = "area=" + area
            }
            class Square extends Shape {
              val side: Double
            public:
              def this(side: Double) { this.side = side }
              override def area: Double = side * side
            }
            class Launcher {
            public:
              static def main(args: String[]): String = new Square(3.0).describe
            }
            """, "None");
        assertSuccess("area=9.0", result);
    }

    // still lets a field of the same name take priority over a method
    @Test public void test4StillLetsAFieldOfTheSameNameTakePriorityOverAMethod() {
        var result = run("""

            class C {
              val x: Int
            public:
              def this() { this.x = 1 }
              def x(): Int = 2
              def read(): Int = x
              static def main(args: String[]): Int = new C().read()
            }
            """, "None");
        assertSuccess(1, result);
    }

    // still rejects a truly unresolvable bare name
    @Test public void test5StillRejectsATrulyUnresolvableBareName() {
        var result = run("""

            class C {
            public:
              def f(): Int = thisNameDoesNotExistAnywhere
              static def main(args: String[]): Int = new C().f()
            }
            """, "None");
        assertFailure(-1, result);
    }
}
