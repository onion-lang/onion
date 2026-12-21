package onion.compiler.tools;

import org.junit.Test;

public class TopLevelStaticValSpec extends ShellTest {
    // top-level static val / static var

    // initializes a static Int val at the top level
    @Test public void test1InitializesAStaticIntValAtTheTopLevel() {
        var result = run("""

            static val X: Int = 42
            def main(args: String[]): Int = X
            """, "None");
        assertSuccess(42, result);
    }

    // initializes a static String val at the top level
    @Test public void test2InitializesAStaticStringValAtTheTopLevel() {
        var result = run("""

            static val MSG: String = "hello"
            def main(args: String[]): String = MSG
            """, "None");
        assertSuccess("hello", result);
    }

    // initializes a static val with a list literal
    @Test public void test3InitializesAStaticValWithAListLiteral() {
        var result = run("""

            import { java.util.List; }
            static val ITEMS: List[String] = ["a", "b", "c"]
            def main(args: String[]): Int = ITEMS.size()
            """, "None");
        assertSuccess(3, result);
    }

    // initializes a static val with enum constants
    @Test public void test4InitializesAStaticValWithEnumConstants() {
        var result = run("""

            import { java.util.List; }
            enum Color { Red, Green, Blue }
            static val PRIMARIES: List[Color] = [Color::Red, Color::Green, Color::Blue]
            def main(args: String[]): Int = PRIMARIES.size()
            """, "None");
        assertSuccess(3, result);
    }

    // static val is accessible from a top-level function
    @Test public void test5StaticValIsAccessibleFromATopLevelFunction() {
        var result = run("""

            static val GREETING: String = "world"
            static def greet(): String = "Hello, " + GREETING + "!"
            def main(args: String[]): String = greet()
            """, "None");
        assertSuccess("Hello, world!", result);
    }

    // initializes a static var and allows assignment
    @Test public void test6InitializesAStaticVarAndAllowsAssignment() {
        var result = run("""

            static var counter: Int = 10
            static def bump(): void { counter = counter + 5 }
            def main(args: String[]): Int {
              bump()
              return counter
            }
            """, "None");
        assertSuccess(15, result);
    }

    // two static vals are independently initialized
    @Test public void test7TwoStaticValsAreIndependentlyInitialized() {
        var result = run("""

            static val A: Int = 3
            static val B: Int = 7
            def main(args: String[]): Int = A + B
            """, "None");
        assertSuccess(10, result);
    }
}
