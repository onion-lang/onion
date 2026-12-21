package onion.compiler.tools;

import org.junit.Test;

/**
 * Regression for #2361: a lambda inside a constructor that assigns a captured
 * `var` local must share that variable with the constructor body, as it does
 * inside a method. The constructor used to capture the local by value, so the
 * lambda's write was silently lost.
 */
public class ConstructorClosureCaptureSpec extends ShellTest {
    // a lambda in a constructor

    // writes a captured var local back to the constructor (#2361)
    @Test public void test1WritesACapturedVarLocalBackToTheConstructor2361() {
        var result = run("""

            class C {
              var v: Int
            public:
              def this(m: Int) {
                var n = m
                val f: () -> Int = () -> { n = n * 3; n }
                val r = f()
                v = n * 100 + r
              }
              def get: Int = v
            }
            class Test {
            public:
              static def main(args: String[]): Int = new C(2).get
            }
            """, "CtorClosureVar.on");
        assertSuccess(606, result);
    }

    // sees a write the constructor makes after the lambda is created
    @Test public void test2SeesAWriteTheConstructorMakesAfterTheLambdaIsCreated() {
        var result = run("""

            class C {
              var v: String
            public:
              def this {
                var s = "a"
                val f: () -> String = () -> s
                s = s + "b"
                v = f()
              }
              def get: String = v
            }
            class Test {
            public:
              static def main(args: String[]): String = new C().get
            }
            """, "CtorClosureLaterWrite.on");
        assertSuccess("ab", result);
    }

    // keeps working when the constructor delegates with this(...)
    @Test public void test3KeepsWorkingWhenTheConstructorDelegatesWithThis() {
        var result = run("""

            class C {
              var tag: String
              var count: Int
            public:
              def this(t: String) { tag = t }
              def this : this("x") {
                var k = 0
                val inc: () -> Int = () -> { k = k + 1; k }
                inc(); inc()
                count = k
              }
              def get: String = tag + count
            }
            class Test {
            public:
              static def main(args: String[]): String = new C().get
            }
            """, "CtorClosureDelegate.on");
        assertSuccess("x2", result);
    }
}
