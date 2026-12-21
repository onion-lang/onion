package onion.compiler.tools;

import org.junit.Test;

/**
 * Regression tests for issue #128: boxed captured variables are stored as
 * Object in the box; reads must checkcast back to the declared type or the
 * JVM verifier rejects the enclosing method (Bad return type / Bad type on
 * operand stack).
 */
public class CapturedVariableSpec extends ShellTest {
    // Captured variables

    // returns a mutated captured var from the enclosing method
    @Test public void test1ReturnsAMutatedCapturedVarFromTheEnclosingMethod() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                var seen = ""
                val f = () -> { seen = "captured"; }
                f()
                return seen
              }
            }
            """, "CapturedVarReturn.on");
        assertSuccess("captured", result);
    }

    // calls methods on a captured val inside a closure in a static method
    @Test public void test2CallsMethodsOnACapturedValInsideAClosureInAStaticMethod() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val sb = new StringBuffer()
                val f = () -> { sb.append("a").append("b"); }
                f()
                f()
                return sb.toString()
              }
            }
            """, "CapturedValMethodCall.on");
        assertSuccess("abab", result);
    }

    // passes a mutated captured var as a typed argument
    @Test public void test3PassesAMutatedCapturedVarAsATypedArgument() {
        var result = run("""

            class Test {
            public:
              static def shout(s: String): String { return s + "!" }
              static def main(args: String[]): String {
                var word = "hi"
                val f = () -> { word = "yo"; }
                f()
                return shout(word)
              }
            }
            """, "CapturedVarAsArgument.on");
        assertSuccess("yo!", result);
    }
}
