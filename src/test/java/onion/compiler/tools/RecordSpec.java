package onion.compiler.tools;

import org.junit.Test;

public class RecordSpec extends ShellTest {
    // Record type

    // creates record with components and getters
    @Test public void test1CreatesRecordWithComponentsAndGetters() {
        var result = run("""

            record Person(name: String, age: Int);
            class Test {
            public:
              static def main(args: String[]): String {
                val p = new Person("Alice", 30);
                return p.name() + ":" + p.age();
              }
            }
            """, "None");
        assertSuccess("Alice:30", result);
    }

    // supports nested records
    @Test public void test2SupportsNestedRecords() {
        var result = run("""

            record Point(x: Int, y: Int);
            record Line(start: Point, end: Point);
            class Test {
            public:
              static def main(args: String[]): String {
                val line = new Line(new Point(0, 0), new Point(10, 20));
                return line.start().x() + "," + line.start().y() + "-" + line.end().x() + "," + line.end().y();
              }
            }
            """, "None");
        assertSuccess("0,0-10,20", result);
    }
    // Data Class functionality: equals, hashCode, toString, copy
    // Record Data Class methods

    // auto-generates equals method
    @Test public void test3AutoGeneratesEqualsMethod() {
        var result = run("""

            record Point(x: Int, y: Int);
            class Test {
            public:
              static def main(args: String[]): String {
                val p1 = new Point(1, 2);
                val p2 = new Point(1, 2);
                val p3 = new Point(3, 4);
                return "" + p1.equals(p2) + "," + p1.equals(p3);
              }
            }
            """, "None");
        assertSuccess("true,false", result);
    }

    // equals returns true for same instance
    @Test public void test4EqualsReturnsTrueForSameInstance() {
        var result = run("""

            record Point(x: Int, y: Int);
            class Test {
            public:
              static def main(args: String[]): String {
                val p1 = new Point(1, 2);
                return "" + p1.equals(p1);
              }
            }
            """, "None");
        assertSuccess("true", result);
    }

    // equals returns false for null
    @Test public void test5EqualsReturnsFalseForNull() {
        var result = run("""

            record Point(x: Int, y: Int);
            class Test {
            public:
              static def main(args: String[]): String {
                val p1 = new Point(1, 2);
                return "" + p1.equals(null);
              }
            }
            """, "None");
        assertSuccess("false", result);
    }

    // equals works with object fields
    @Test public void test6EqualsWorksWithObjectFields() {
        var result = run("""

            record Person(name: String, age: Int);
            class Test {
            public:
              static def main(args: String[]): String {
                val p1 = new Person("Alice", 30);
                val p2 = new Person("Alice", 30);
                val p3 = new Person("Bob", 30);
                return "" + p1.equals(p2) + "," + p1.equals(p3);
              }
            }
            """, "None");
        assertSuccess("true,false", result);
    }

    // auto-generates hashCode method
    @Test public void test7AutoGeneratesHashCodeMethod() {
        var result = run("""

            record Point(x: Int, y: Int);
            class Test {
            public:
              static def main(args: String[]): String {
                val p1 = new Point(1, 2);
                val p2 = new Point(1, 2);
                return "" + (p1.hashCode() == p2.hashCode());
              }
            }
            """, "None");
        assertSuccess("true", result);
    }

    // hashCode is different for different values
    @Test public void test8HashCodeIsDifferentForDifferentValues() {
        var result = run("""

            record Point(x: Int, y: Int);
            class Test {
            public:
              static def main(args: String[]): String {
                val p1 = new Point(1, 2);
                val p2 = new Point(3, 4);
                return "" + (p1.hashCode() != p2.hashCode());
              }
            }
            """, "None");
        assertSuccess("true", result);
    }

    // auto-generates toString method
    @Test public void test9AutoGeneratesToStringMethod() {
        var result = run("""

            record Person(name: String, age: Int);
            class Test {
            public:
              static def main(args: String[]): String {
                val p = new Person("Alice", 30);
                return p.toString();
              }
            }
            """, "None");
        assertSuccess("Person(name=Alice, age=30)", result);
    }

    // toString works with multiple primitive types
    @Test public void test10ToStringWorksWithMultiplePrimitiveTypes() {
        var result = run("""

            record Data(x: Int, y: Long, z: Double, flag: Boolean);
            class Test {
            public:
              static def main(args: String[]): String {
                val d = new Data(42, 100L, 3.14, true);
                return d.toString();
              }
            }
            """, "None");
        assertSuccess("Data(x=42, y=100, z=3.14, flag=true)", result);
    }

    // auto-generates copy method
    @Test public void test11AutoGeneratesCopyMethod() {
        var result = run("""

            record Person(name: String, age: Int);
            class Test {
            public:
              static def main(args: String[]): String {
                val p1 = new Person("Alice", 30);
                val p2 = p1.copy("Alice", 31);
                return p2.toString();
              }
            }
            """, "None");
        assertSuccess("Person(name=Alice, age=31)", result);
    }

    // copy creates new instance
    @Test public void test12CopyCreatesNewInstance() {
        var result = run("""

            record Point(x: Int, y: Int);
            class Test {
            public:
              static def main(args: String[]): String {
                val p1 = new Point(1, 2);
                val p2 = p1.copy(1, 2);
                return "" + (p1 === p2) + "," + p1.equals(p2);
              }
            }
            """, "None");
        assertSuccess("false,true", result);
    }

    // all Data Class methods work together
    @Test public void test13AllDataClassMethodsWorkTogether() {
        var result = run("""

            record Person(name: String, age: Int);
            class Test {
            public:
              static def main(args: String[]): String {
                val p1 = new Person("Alice", 30);
                val p2 = p1.copy("Alice", 30);
                val p3 = p1.copy("Bob", 25);
                val eq = p1.equals(p2);
                val hash = p1.hashCode() == p2.hashCode();
                val neq = !p1.equals(p3);
                val str = p1.toString();
                return "" + eq + "," + hash + "," + neq + "," + str;
              }
            }
            """, "None");
        assertSuccess("true,true,true,Person(name=Alice, age=30)", result);
    }
}
