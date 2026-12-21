package onion.compiler.tools;

import org.junit.Test;

public class DefaultArgumentSpec extends ShellTest {
    // default arguments

    // still allows a default that calls a static method of the class
    @Test public void test1StillAllowsADefaultThatCallsAStaticMethodOfTheClass() {
        var result = run("""

            class C {
            public:
              static def g(n: Int): Int = n
              def f(n: Int, m: Int = g(2)): Int = n + m
              static def main(args: String[]): String = "" + new C().f(1)
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("3", result);
    }

    // should use default value when argument is omitted
    @Test public void test2ShouldUseDefaultValueWhenArgumentIsOmitted() {
        var result = run("""

            class Test {
            public:
              static def greet(name: String, greeting: String = "Hello"): String {
                return greeting + ", " + name;
              }
              static def main(args: String[]): String {
                return greet("World");
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("Hello, World", result);
    }

    // should use provided value when argument is given
    @Test public void test3ShouldUseProvidedValueWhenArgumentIsGiven() {
        var result = run("""

            class Test {
            public:
              static def greet(name: String, greeting: String = "Hello"): String {
                return greeting + ", " + name;
              }
              static def main(args: String[]): String {
                return greet("World", "Hi");
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("Hi, World", result);
    }

    // should support multiple default arguments
    @Test public void test4ShouldSupportMultipleDefaultArguments() {
        var result = run("""

            class Test {
            public:
              static def format(a: Int, b: Int = 10, c: Int = 100): Int {
                return a + b + c;
              }
              static def main(args: String[]): String {
                val r1 = format(1);
                val r2 = format(1, 20);
                val r3 = format(1, 20, 300);
                return "" + r1 + "," + r2 + "," + r3;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("111,121,321", result);
    }

    // should work with instance methods
    @Test public void test5ShouldWorkWithInstanceMethods() {
        var result = run("""

            class Greeter {
            public:
              def greet(name: String, greeting: String = "Hello"): String {
                return greeting + ", " + name + "!";
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val g = new Greeter();
                return g.greet("Alice");
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("Hello, Alice!", result);
    }

    // should work with different types of default values
    @Test public void test6ShouldWorkWithDifferentTypesOfDefaultValues() {
        var result = run("""

            class Test {
            public:
              static def compute(x: Int, multiplier: Int = 2, enabled: Boolean = true): String {
                if (enabled) {
                  val result: Int = x * multiplier;
                  return "" + result;
                } else {
                  return "disabled";
                }
              }
              static def main(args: String[]): String {
                val r1 = compute(10);
                val r2 = compute(10, 3);
                val r3 = compute(10, 3, false);
                return r1 + "," + r2 + "," + r3;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("20,30,disabled", result);
    }

    // should work with string default values
    @Test public void test7ShouldWorkWithStringDefaultValues() {
        var result = run("""

            class Test {
            public:
              static def wrap(s: String, prefix: String = "[", suffix: String = "]"): String {
                return prefix + s + suffix;
              }
              static def main(args: String[]): String {
                val r1 = wrap("test");
                val r2 = wrap("test", "<");
                val r3 = wrap("test", "<", ">");
                return r1 + "," + r2 + "," + r3;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        // r1 = [test] (both defaults)
        // r2 = <test] (prefix="<", suffix defaults to "]")
        // r3 = <test> (both provided)
        assertSuccess("[test],<test],<test>", result);
    }
    // #2358 asked for this not to crash with VerifyError. #2360 made it E0002; a default now
    // runs in the callee (#2375), so the earlier parameter is in scope and g(1) is 1 + 2.

    // accepts a default that uses an earlier parameter instead of crashing with VerifyError
    @Test public void test8AcceptsADefaultThatUsesAnEarlierParameterInsteadOfCrashingWithVerifyError() {
        var result = run("""

            class Test {
            public:
              static def g(n: Int, m: Int = n + 1): Int { return n + m; }
              static def main(args: String[]): Int { return g(1); }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(3, result);
    }
}
