package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for lambda ergonomics (issue #120): expression bodies,
 * parameter type inference from the expected function type, the bare
 * single-parameter form, and function-call syntax on function values.
 */
public class LambdaErgonomicsSpec extends ShellTest {
    // Lambda expression bodies

    // supports an expression body with typed parameters
    @Test public void test1SupportsAnExpressionBodyWithTypedParameters() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val f = (x: Int) -> x * 2
                return f(21)
              }
            }
            """, "ExprBodyLambda.on");
        assertSuccess(42, result);
    }

    // supports multi-parameter expression bodies
    @Test public void test2SupportsMultiParameterExpressionBodies() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val add = (a: Int, b: Int) -> a + b
                return add(40, 2)
              }
            }
            """, "MultiParamExprBody.on");
        assertSuccess(42, result);
    }

    // still supports block bodies
    @Test public void test3StillSupportsBlockBodies() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val f = (x: Int) -> { return x + 1; }
                return f(41)
              }
            }
            """, "BlockBodyLambda.on");
        assertSuccess(42, result);
    }
    // Lambda parameter type inference

    // infers parenthesized parameter types from the expected function type
    @Test public void test4InfersParenthesizedParameterTypesFromTheExpectedFunctionType() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val f: Int -> Int = (x) -> x + 1
                return f(41)
              }
            }
            """, "InferredParamLambda.on");
        assertSuccess(42, result);
    }

    // supports the bare single-parameter form
    @Test public void test5SupportsTheBareSingleParameterForm() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val f: Int -> Int = x -> x * 10
                return f(5)
              }
            }
            """, "BareParamLambda.on");
        assertSuccess(50, result);
    }

    // infers a constructor-argument lambda's parameter types (issue #164)
    @Test public void test6InfersAConstructorArgumentLambdaSParameterTypesIssue164() {
        var result = run("""

            class Calculator {
              val op: Function2[Int, Int, Int]
            public:
              def this(f: Function2[Int, Int, Int]) { this.op = f }
              def apply(a: Int, b: Int): Int = this.op.call(a, b)
              static def main(args: String[]): Int {
                val add = new Calculator((x, y) -> x + y)
                return add.apply(3, 4)
              }
            }
            """, "CtorLambdaInfer.on");
        assertSuccess(7, result);
    }

    // infers a constructor lambda for a generic class
    @Test public void test7InfersAConstructorLambdaForAGenericClass() {
        var result = run("""

            class Holder[T] {
              val value: T
              val transform: Function1[T, String]
            public:
              def this(v: T, t: Function1[T, String]) { this.value = v; this.transform = t }
              def show(): String = this.transform.call(this.value)
              static def main(args: String[]): String {
                val h = new Holder[Int](42, n -> "val=" + n)
                return h.show()
              }
            }
            """, "CtorLambdaGeneric.on");
        assertSuccess("val=42", result);
    }
    // Function call syntax on values

    // calls function values directly and passes them to functions
    @Test public void test8CallsFunctionValuesDirectlyAndPassesThemToFunctions() {
        var result = run("""

            class Test {
            public:
              static def apply(g: Int -> Int, v: Int): Int { return g(v) }
              static def main(args: String[]): Int {
                val f = (x: Int) -> x * 2
                return f(20) + apply(f, 1)
              }
            }
            """, "CallableValue.on");
        assertSuccess(42, result);
    }
}
