package onion.compiler.tools;

import org.junit.Test;

public class AbstractClassSpec extends ShellTest {
    // Abstract class and method support

    // allows concrete subclass to override abstract method
    @Test public void test1AllowsConcreteSubclassToOverrideAbstractMethod() {
        var result = run("""

            abstract class Animal {
            public:
              abstract def speak(): String;
            }
            class Dog extends Animal {
            public:
              def speak(): String { return "Woof!"; }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val dog: Animal = new Dog();
                return dog.speak();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("Woof!", result);
    }

    // allows abstract class with concrete methods
    @Test public void test2AllowsAbstractClassWithConcreteMethods() {
        var result = run("""

            abstract class Shape {
            public:
              abstract def area(): Int;
            }
            class Square extends Shape {
              var side: Int;
            public:
              def this(s: Int) { this.side = s; }
              def area(): Int { return this.side * this.side; }
            }
            class Test {
            public:
              static def main(args: String[]): Int {
                val s: Shape = new Square(5);
                return s.area();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(25, result);
    }

    // supports multiple levels of abstract inheritance
    @Test public void test3SupportsMultipleLevelsOfAbstractInheritance() {
        var result = run("""

            abstract class Base {
            public:
              abstract def getValue(): Int;
            }
            abstract class Middle extends Base {
            public:
              def getDoubleValue(): Int { return getValue() * 2; }
            }
            class Concrete extends Middle {
            public:
              def getValue(): Int { return 10; }
            }
            class Test {
            public:
              static def main(args: String[]): Int {
                val c: Middle = new Concrete();
                return c.getDoubleValue();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(20, result);
    }
}
