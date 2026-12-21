package onion.compiler.tools;

import org.junit.Test;

public class ThrowsClauseSpec extends ShellTest {
    // throws clause

    // should compile method with throws clause
    @Test public void test1ShouldCompileMethodWithThrowsClause() {
        var result = run("""

            class Test {
            public:
              static def riskyMethod(): Int throws Exception {
                return 42;
              }
              static def main(args: String[]): String {
                return "" + riskyMethod();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("42", result);
    }

    // should compile method with multiple throws types
    @Test public void test2ShouldCompileMethodWithMultipleThrowsTypes() {
        var result = run("""

            class Test {
            public:
              static def multiThrows(): Int throws Exception, RuntimeException {
                return 100;
              }
              static def main(args: String[]): String {
                return "" + multiThrows();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("100", result);
    }

    // should compile interface method with throws clause
    @Test public void test3ShouldCompileInterfaceMethodWithThrowsClause() {
        var result = run("""

            interface Processor {
              def process(): String throws Exception
            }
            class SimpleProcessor conforms Processor {
            public:
              def process(): String throws Exception {
                return "processed";
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val p: Processor = new SimpleProcessor();
                return p.process();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("processed", result);
    }

    // should compile class method calling method with throws clause
    @Test public void test4ShouldCompileClassMethodCallingMethodWithThrowsClause() {
        var result = run("""

            class Helper {
            public:
              static def riskyOp(): String throws RuntimeException {
                return "done";
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return Helper::riskyOp();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("done", result);
    }
}
