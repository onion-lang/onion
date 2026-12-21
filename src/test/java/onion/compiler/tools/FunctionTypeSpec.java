package onion.compiler.tools;

import org.junit.Test;

public class FunctionTypeSpec extends ShellTest {
    // Function type syntax

    // allows function call syntax sugar
    @Test public void test1AllowsFunctionCallSyntaxSugar() {
        var result = run("""

            class FunctionCallSugar {
            public:
              static def main(args: String[]): Int {
                val f: Int -> Int = (x: Int) -> { return x + 1; }
                return f(100)
              }
            }
            """, "FunctionCallSugar.on");
        assertSuccess(101, result);
    }

    // accepts shorthand single-argument function types
    @Test public void test2AcceptsShorthandSingleArgumentFunctionTypes() {
        var result = run("""

            class FunctionTypeArrowShorthand {
            public:
              static def main(args: String[]): String {
                val f: String -> String = (x: String) -> { return x.toUpperCase(); }
                return f.call("a")
              }
            }
            """, "FunctionTypeArrowShorthand.on");
        assertSuccess("A", result);
    }

    // accepts arrow function types in variable declarations
    @Test public void test3AcceptsArrowFunctionTypesInVariableDeclarations() {
        var result = run("""

            class FunctionTypeArrowLocal {
            public:
              static def main(args: String[]): String {
                val f: (String) -> String = (x: String) -> { return x.toUpperCase(); }
                return f.call("a")
              }
            }
            """, "FunctionTypeArrowLocal.on");
        assertSuccess("A", result);
    }

    // accepts arrow function types in method parameters
    @Test public void test4AcceptsArrowFunctionTypesInMethodParameters() {
        var result = run("""

            class FunctionTypeArrowParam {
            public:
              static def applyTwice(f: (String) -> String, x: String): String {
                return f.call(f.call(x))
              }

              static def main(args: String[]): String {
                val f: (String) -> String = (x: String) -> { return x + "!"; }
                return FunctionTypeArrowParam::applyTwice(f, "a")
              }
            }
            """, "FunctionTypeArrowParam.on");
        assertSuccess("a!!", result);
    }

    // accepts (args) -> { ... } lambda syntax
    @Test public void test5AcceptsArgsLambdaSyntax() {
        var result = run("""

            class ArrowLambdaSyntax {
            public:
              static def main(args: String[]): String {
                val f: (String) -> String = (x: String) -> { return x + "!"; }
                return f.call("a")
              }
            }
            """, "ArrowLambdaSyntax.on");
        assertSuccess("a!", result);
    }

    // infers lambda return types without an explicit function annotation
    @Test public void test6InfersLambdaReturnTypesWithoutAnExplicitFunctionAnnotation() {
        var result = run("""

            class LambdaInference {
            public:
              static def main(args: String[]): Int {
                val f = (x: Int) -> {
                  x + 1
                }
                return f(41)
              }
            }
            """, "LambdaInference.on");
        assertSuccess(42, result);
    }

    // infers lambda return types with explicit return
    @Test public void test7InfersLambdaReturnTypesWithExplicitReturn() {
        var result = run("""

            class LambdaReturnInference {
            public:
              static def main(args: String[]): String {
                val f = (x: String) -> { return x + "!"; }
                return f("a")
              }
            }
            """, "LambdaReturnInference.on");
        assertSuccess("a!", result);
    }

    // infers lambda parameter types from expected function type
    @Test public void test8InfersLambdaParameterTypesFromExpectedFunctionType() {
        var result = run("""

            class LambdaParamInference {
            public:
              static def main(args: String[]): Int {
                val add: (Int, Int) -> Int = (x, y) -> { return x + y; }
                return add(1, 2)
              }
            }
            """, "LambdaParamInference.on");
        assertSuccess(3, result);
    }

    // prefers the more specific overload for instance method lambdas
    @Test public void test9PrefersTheMoreSpecificOverloadForInstanceMethodLambdas() {
        var result = run("""

            import { java.lang.Object; }
            class Picker {
            public:
              def choose(seed: String, f: (String) -> Int): Int {
                return 100 + f(seed)
              }

              def choose(seed: Object, f: (Object) -> Int): Int {
                return 200 + f(seed)
              }
            }

            class Test {
            public:
              static def main(args: String[]): Int {
                val picker = new Picker()
                return picker.choose("a") { x -> x.toString().length() }
              }
            }
            """, "None");
        assertSuccess(101, result);
    }

    // allows function call syntax sugar on implicit this fields
    @Test public void test10AllowsFunctionCallSyntaxSugarOnImplicitThisFields() {
        var result = run("""

            class FieldCallableSugar {
            public:
              var f: Int -> Int

              def applyTo(x: Int): Int {
                return f(x)
              }

              static def main(args: String[]): Int {
                val sample = new FieldCallableSugar()
                sample.f = (x: Int) -> { return x + 1; }
                return sample.applyTo(41)
              }
            }
            """, "FieldCallableSugar.on");
        assertSuccess(42, result);
    }
}
