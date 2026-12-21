package onion.compiler.tools;

import org.junit.Test;

/**
 * Issue #260: assigning a lambda to a function type whose result is exactly
 * `Object` must succeed. Return-type inference re-specializes the closure's
 * result (e.g. Object -> Int), but because generic type arguments are invariant
 * the resulting `Function1[String, Int]` must still be usable where the declared
 * `Function1[String, Object]` target is expected.
 */
public class FunctionObjectResultSpec extends ShellTest {
    // Function type with an Object result

    // accepts a primitive-returning lambda for a Function1[String, Object] target
    @Test public void test1AcceptsAPrimitiveReturningLambdaForAFunction1StringObjectTarget() {
        var result = run("""

            class ObjResultPrimitive {
            public:
              static def main(args: String[]): String {
                val f: Function1[String, Object] = (s: String) -> 42
                return f.call("x").toString()
              }
            }
            """, "ObjResultPrimitive.on");
        assertSuccess("42", result);
    }

    // accepts a String-returning lambda for a Function1[String, Object] target
    @Test public void test2AcceptsAStringReturningLambdaForAFunction1StringObjectTarget() {
        var result = run("""

            class ObjResultString {
            public:
              static def main(args: String[]): String {
                val g: Function1[String, Object] = (s: String) -> s + "!"
                return g.call("y").toString()
              }
            }
            """, "ObjResultString.on");
        assertSuccess("y!", result);
    }

    // still allows widening to a concrete reference supertype (CharSequence)
    @Test public void test3StillAllowsWideningToAConcreteReferenceSupertypeCharSequence() {
        var result = run("""

            class ResultCharSequence {
            public:
              static def main(args: String[]): String {
                val h: Function1[String, CharSequence] = (s: String) -> s + "!"
                return h.call("z").toString()
              }
            }
            """, "ResultCharSequence.on");
        assertSuccess("z!", result);
    }

    // still allows boxing widening to Number
    @Test public void test4StillAllowsBoxingWideningToNumber() {
        var result = run("""

            class ResultNumber {
            public:
              static def main(args: String[]): String {
                val n: Function1[String, Number] = (s: String) -> 7
                return n.call("w").toString()
              }
            }
            """, "ResultNumber.on");
        assertSuccess("7", result);
    }

    // still rejects a genuinely incompatible concrete result type
    @Test public void test5StillRejectsAGenuinelyIncompatibleConcreteResultType() {
        var result = run("""

            class BadResult {
            public:
              static def main(args: String[]): String {
                val bad: Function1[String, Number] = (s: String) -> s + "!"
                return "no"
              }
            }
            """, "BadResult.on");
        assertFailure(-1, result);
    }
}
