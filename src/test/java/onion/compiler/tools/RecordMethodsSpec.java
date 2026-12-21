package onion.compiler.tools;

import org.junit.Test;

/**
 * Record bodies: an access section after a record header declares instance
 * and static methods on the record class, exactly like enum bodies. Section
 * methods can read the synthesized accessors and call each other; operator
 * methods back the `+ - * / %` operators.
 */
public class RecordMethodsSpec extends ShellTest {
    // Record methods

    // declares an instance method that reads the accessors, a static factory, and an operator method used via +
    @Test public void test1DeclaresAnInstanceMethodThatReadsTheAccessorsAStaticFactoryAndAnOperatorMethodUsedVia() {
        var result = run("""

            record Fraction(num: Int, den: Int) {
            public:
              def plus(o: Fraction): Fraction = Fraction::of(num*o.den() + o.num()*den, den*o.den())
              def show(): String = num() + "/" + den()
              static def of(n: Int, d: Int): Fraction {
                var a: Int = n
                if a < 0 { a = -a }
                val g: Int = gcd(a, d)
                return new Fraction(n/g, d/g)
              }
            private:
              static def gcd(a: Int, b: Int): Int {
                if b == 0 { return a }
                return gcd(b, a % b)
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val third: Fraction = new Fraction(1, 3)
                val sum: Fraction = third + third + third
                return sum.show()
              }
            }
            """, "RecordFractionMethods.on");
        assertSuccess("1/1", result);
    }

    // returns a computed value from an instance method using the accessors
    @Test public void test2ReturnsAComputedValueFromAnInstanceMethodUsingTheAccessors() {
        var result = run("""

            record Rect(w: Int, h: Int) {
            public:
              def area(): Int = w() * h()
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return "" + new Rect(4, 5).area()
              }
            }
            """, "RecordComputedValue.on");
        assertSuccess("20", result);
    }

    // keeps a record with no body working (accessors, construction)
    @Test public void test3KeepsARecordWithNoBodyWorkingAccessorsConstruction() {
        var result = run("""

            record Point(x: Int, y: Int)
            class Test {
            public:
              static def main(args: String[]): String {
                val p: Point = new Point(2, 3)
                return p.x() + "," + p.y()
              }
            }
            """, "RecordNoBody.on");
        assertSuccess("2,3", result);
    }

    // lets a body method implement a declared interface and call copy
    @Test public void test4LetsABodyMethodImplementADeclaredInterfaceAndCallCopy() {
        var result = run("""

            interface Named { def label(): String }
            record Person(name: String, age: Int) conforms Named {
            public:
              def label(): String = name() + "(" + age() + ")"
              def older(): Person = this.copy(age = age() + 1)
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val alice: Person = new Person("Alice", 30)
                return alice.label() + "|" + alice.older().label()
              }
            }
            """, "RecordInterfaceBody.on");
        assertSuccess("Alice(30)|Alice(31)", result);
    }
}
