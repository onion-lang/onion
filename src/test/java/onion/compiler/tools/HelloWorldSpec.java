package onion.compiler.tools;

import org.junit.Test;

public class HelloWorldSpec extends ShellTest {
    // HelloWorld class

    // shows 'Hello, World'
    @Test public void test1ShowsHelloWorld() {
        var resultHelloWorld = run("""

            class HelloWorld {
            public:
              static def main(args: String[]): String {
                return "Hello, World"
              }
            }
            """, "None");
        assertSuccess("Hello, World", resultHelloWorld);
    }
}
