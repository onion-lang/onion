package onion.compiler.tools;

import org.junit.Test;

public class SealedInterfaceSpec extends ShellTest {
    // Sealed interface with record subtypes

    // creates sealed interface with record implementations
    @Test public void test1CreatesSealedInterfaceWithRecordImplementations() {
        var result = run("""

            sealed interface Result {}
            record Success(value: String) conforms Result;
            record Error(code: Int) conforms Result;
            class Test {
            public:
              static def main(args: String[]): String {
                val ok: Result = new Success("Hello");
                val err: Result = new Error(404);
                return "ok";
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // allows method calls through interface type
    @Test public void test2AllowsMethodCallsThroughInterfaceType() {
        var result = run("""

            sealed interface Shape {}
            record Circle(radius: Int) conforms Shape;
            record Rectangle(width: Int, height: Int) conforms Shape;
            class Test {
            public:
              static def process(s: Shape): String {
                return s.toString();
              }
              static def main(args: String[]): String {
                val c = new Circle(10);
                val r = new Rectangle(5, 3);
                process(c);
                process(r);
                return "ok";
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // supports multiple interface implementations
    @Test public void test3SupportsMultipleInterfaceImplementations() {
        var result = run("""

            sealed interface Message {}
            sealed interface Notification {}
            record Alert(text: String) conforms Message, Notification;
            class Test {
            public:
              static def main(args: String[]): String {
                val a = new Alert("Warning!");
                val m: Message = a;
                val n: Notification = a;
                return "ok";
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // accesses record getters through cast
    @Test public void test4AccessesRecordGettersThroughCast() {
        var result = run("""

            sealed interface Result {}
            record Success(value: String) conforms Result;
            class Test {
            public:
              static def main(args: String[]): String {
                val r: Result = new Success("Hello");
                val s = r as Success;
                return s.value();
              }
            }
            """, "None");
        assertSuccess("Hello", result);
    }
}
