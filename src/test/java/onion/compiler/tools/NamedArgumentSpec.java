package onion.compiler.tools;

import org.junit.Test;

public class NamedArgumentSpec extends ShellTest {
    // named arguments

    // should support named arguments in order
    @Test public void test1ShouldSupportNamedArgumentsInOrder() {
        var result = run("""

            class Test {
            public:
              static def greet(name: String, greeting: String): String {
                return greeting + ", " + name;
              }
              static def main(args: String[]): String {
                return greet(name = "World", greeting = "Hello");
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("Hello, World", result);
    }

    // should support named arguments out of order
    @Test public void test2ShouldSupportNamedArgumentsOutOfOrder() {
        var result = run("""

            class Test {
            public:
              static def greet(name: String, greeting: String): String {
                return greeting + ", " + name;
              }
              static def main(args: String[]): String {
                return greet(greeting = "Hi", name = "Alice");
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("Hi, Alice", result);
    }

    // should support mixed positional and named arguments
    @Test public void test3ShouldSupportMixedPositionalAndNamedArguments() {
        var result = run("""

            class Test {
            public:
              static def format(a: Int, b: Int, c: Int): String {
                return "" + a + "," + b + "," + c;
              }
              static def main(args: String[]): String {
                return format(1, c = 3, b = 2);
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("1,2,3", result);
    }

    // should work with named arguments and default values
    @Test public void test4ShouldWorkWithNamedArgumentsAndDefaultValues() {
        var result = run("""

            class Test {
            public:
              static def greet(name: String, greeting: String = "Hello", punctuation: String = "!"): String {
                return greeting + ", " + name + punctuation;
              }
              static def main(args: String[]): String {
                val r1 = greet(name = "World");
                val r2 = greet("Alice", punctuation = "?");
                val r3 = greet(punctuation = "...", name = "Bob");
                return r1 + "|" + r2 + "|" + r3;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("Hello, World!|Hello, Alice?|Hello, Bob...", result);
    }

    // should work with instance methods
    @Test public void test5ShouldWorkWithInstanceMethods() {
        var result = run("""

            class Calculator {
            public:
              def compute(x: Int, y: Int, op: String): Int {
                if (op == "+") { return x + y; }
                if (op == "*") { return x * y; }
                return 0;
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val calc = new Calculator();
                val r1 = calc.compute(y = 5, x = 3, op = "+");
                val r2 = calc.compute(op = "*", x = 4, y = 6);
                return "" + r1 + "," + r2;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("8,24", result);
    }

    // should work with unqualified instance methods
    @Test public void test6ShouldWorkWithUnqualifiedInstanceMethods() {
        var result = run("""

            class Test {
            public:
              def format(a: Int, b: Int, c: Int = 3): String {
                return "" + a + "," + b + "," + c;
              }

              def run(): String {
                return format(b = 2, a = 1);
              }

              static def main(args: String[]): String {
                return (new Test()).run();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("1,2,3", result);
    }
    // constructor named arguments

    // should support named arguments in constructor
    @Test public void test7ShouldSupportNamedArgumentsInConstructor() {
        var result = run("""

            class Person {
            public:
              var name: String
              var age: Int
              def this(name: String, age: Int) {
                this.name = name;
                this.age = age;
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val p = new Person(age = 30, name = "Alice");
                return p.name + ":" + p.age;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("Alice:30", result);
    }

    // should support mixed positional and named args in constructor
    @Test public void test8ShouldSupportMixedPositionalAndNamedArgsInConstructor() {
        var result = run("""

            class Point {
            public:
              var x: Int
              var y: Int
              var z: Int
              def this(x: Int, y: Int, z: Int) {
                this.x = x;
                this.y = y;
                this.z = z;
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val p = new Point(1, z = 3, y = 2);
                return "" + p.x + "," + p.y + "," + p.z;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("1,2,3", result);
    }

    // should support default values with named args in constructor
    @Test public void test9ShouldSupportDefaultValuesWithNamedArgsInConstructor() {
        var result = run("""

            class Config {
            public:
              var host: String
              var port: Int
              var timeout: Int
              def this(host: String, port: Int = 8080, timeout: Int = 30) {
                this.host = host;
                this.port = port;
                this.timeout = timeout;
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val c1 = new Config(host = "localhost");
                val c2 = new Config("example.com", timeout = 60);
                val c3 = new Config(timeout = 10, host = "server");
                return c1.host + ":" + c1.port + ":" + c1.timeout + "|" +
                       c2.host + ":" + c2.port + ":" + c2.timeout + "|" +
                       c3.host + ":" + c3.port + ":" + c3.timeout;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("localhost:8080:30|example.com:8080:60|server:8080:10", result);
    }

    // should work with record constructors
    @Test public void test10ShouldWorkWithRecordConstructors() {
        var result = run("""

            record Person(name: String, age: Int);
            class Test {
            public:
              static def main(args: String[]): String {
                val p = new Person(age = 25, name = "Bob");
                return p.name() + ":" + p.age();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("Bob:25", result);
    }
}
