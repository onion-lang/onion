package onion.compiler.tools;

import org.junit.Test;

/**
 * An untyped lambda passed to a constructor whose later parameters take their defaults is
 * typed against that constructor's parameter, as the same call on a method is (#2919).
 */
public class ConstructorLambdaDefaultSpec extends ShellTest {
    // a lambda argument with a defaulted constructor parameter

    // types the lambda against the only candidate
    @Test public void test1TypesTheLambdaAgainstTheOnlyCandidate() {
        var result = run("""

            class A {
            public:
              val r: Int
              def this(f: Int -> Int, k: Int = 1) { this.r = f(k) }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return "" + new A(x -> x * 2).r + "," + new A(x -> x * 2, 5).r
              }
            }
            """, "ld.on");
        assertSuccess("2,10", result);
    }

    // types a lambda that follows another argument
    @Test public void test2TypesALambdaThatFollowsAnotherArgument() {
        var result = run("""

            class A {
            public:
              val r: Int
              def this(n: Int, f: Int -> Int, k: Int = 1) { this.r = n + f(k) }
            }
            class Test {
            public:
              static def main(args: String[]): String { return "" + new A(10, x -> x * 2).r }
            }
            """, "ld2.on");
        assertSuccess("12", result);
    }

    // still types the lambda when an unrelated constructor has the same arity
    @Test public void test3StillTypesTheLambdaWhenAnUnrelatedConstructorHasTheSameArity() {
        var result = run("""

            class A {
            public:
              val r: Int
              def this(f: Int -> Int, k: Int = 1) { this.r = f(k) }
              def this(s: String) { this.r = s.length() }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return "" + new A(x -> x * 2).r + "," + new A("abc").r
              }
            }
            """, "ld3.on");
        assertSuccess("2,3", result);
    }

    // keeps an Object overload with more defaults for a zero-parameter lambda
    @Test public void test4KeepsAnObjectOverloadWithMoreDefaultsForAZeroParameterLambda() {
        var result = run("""

            class A {
            public:
              val tag: String
              def this(f: Int -> Int, k: Int = 1) { tag = "fn" + f(k) }
              def this(o: Object, k: Int = 2, j: Int = 3) { tag = "obj" + k }
            }
            class Test {
            public:
              static def main(args: String[]): String { return new A(() -> 5).tag }
            }
            """, "ld4.on");
        assertSuccess("obj2", result);
    }

    // keeps an Object overload with more defaults for a typed lambda
    @Test public void test5KeepsAnObjectOverloadWithMoreDefaultsForATypedLambda() {
        var result = run("""

            class A {
            public:
              val tag: String
              def this(f: (String) -> Int, k: Int = 1) { tag = "fn" + f("ab") }
              def this(o: Object, k: Int = 2, j: Int = 3) { tag = "obj" + k + j }
            }
            class Test {
            public:
              static def main(args: String[]): String { return new A((x: Int) -> x * 10).tag }
            }
            """, "ld5.on");
        assertSuccess("obj23", result);
    }

    // stays E0052 when an Object constructor takes the same call, so an annotation cannot switch constructors
    @Test public void test6StaysE0052WhenAnObjectConstructorTakesTheSameCallSoAnAnnotationCannotSwitchConstructo() {
        var result = run("""

            class A {
            public:
              def this(f: Int -> Int, k: Int = 1) { println("fn") }
              def this(o: Object) { println("obj") }
            }
            new A(x -> x)
            """, "ld9.on");
        assertFailure(-1, result);
    }

    // keeps a typed lambda on the Object constructor, as on main
    @Test public void test7KeepsATypedLambdaOnTheObjectConstructorAsOnMain() {
        var result = run("""

            class A {
            public:
              val tag: String
              def this(f: Int -> Int, k: Int = 1) { tag = "fn" }
              def this(o: Object) { tag = "obj" }
            }
            class Test {
            public:
              static def main(args: String[]): String { return new A((x: Int) -> x).tag }
            }
            """, "ld10.on");
        assertSuccess("obj", result);
    }

    // stays E0052 when an Object? constructor takes the same call
    @Test public void test8StaysE0052WhenAnObjectConstructorTakesTheSameCall() {
        var result = run("""

            class A {
            public:
              def this(f: Int -> Int, k: Int = 1) { println("fn") }
              def this(o: Object?) { println("obj?") }
            }
            new A(x -> x)
            """, "ld11.on");
        assertFailure(-1, result);
    }

    // stays E0052 when a type-parameter constructor instantiated at Object takes the call
    @Test public void test9StaysE0052WhenATypeParameterConstructorInstantiatedAtObjectTakesTheCall() {
        var result = run("""

            class A[T] {
            public:
              def this(f: Int -> Int, k: Int = 1) { println("fn") }
              def this(o: T) { println("T") }
            }
            new A[Object](x -> x)
            """, "ld12.on");
        assertFailure(-1, result);
    }

    // stays E0052 when Object competes at only one of two lambda positions
    @Test public void test10StaysE0052WhenObjectCompetesAtOnlyOneOfTwoLambdaPositions() {
        var result = run("""

            class A {
            public:
              def this(f: Int -> Int, g: Int -> Int, k: Int = 1) { println("fn") }
              def this(o: Object, g: Int -> Int) { println("objfn") }
            }
            new A(x -> x, y -> y)
            """, "ld13.on");
        assertFailure(-1, result);
    }

    // takes the exact-arity nullable function-typed constructor, as a typed lambda does (#3514)
    @Test public void test11TakesTheExactArityNullableFunctionTypedConstructorAsATypedLambdaDoes3514() {
        var result = run("""

            class A {
            public:
              val r: String
              def this(f: Int -> Int, k: Int = 1) { this.r = "default-fn" }
              def this(g: Function1[Int, Int]?) { this.r = "nullable-fn " + g!!.call(5) }
            }
            class Test {
            public:
              static def main(args: String[]): String { return new A(x -> x * 2).r }
            }
            """, "ld14.on");
        assertSuccess("nullable-fn 10", result);
    }

    // takes the exact-arity T? constructor instantiated at a function type (#3514)
    @Test public void test12TakesTheExactArityTConstructorInstantiatedAtAFunctionType3514() {
        var result = run("""

            class A[T] {
            public:
              val r: String
              def this(f: Int -> Int, k: Int = 1) { this.r = "default-fn" }
              def this(o: T?) { this.r = "T?" }
            }
            class Test {
            public:
              static def main(args: String[]): String { return new A[Function1[Int, Int]](x -> x * 2).r }
            }
            """, "ld15.on");
        assertSuccess("T?", result);
    }

    // keeps a typed lambda on the nullable function-typed constructor, as on main
    @Test public void test13KeepsATypedLambdaOnTheNullableFunctionTypedConstructorAsOnMain() {
        var result = run("""

            class A {
            public:
              val r: String
              def this(f: Int -> Int, k: Int = 1) { this.r = "default-fn" }
              def this(g: Function1[Int, Int]?) { this.r = "nullable-fn" }
            }
            class Test {
            public:
              static def main(args: String[]): String { return new A((x: Int) -> x * 2).r }
            }
            """, "ld16.on");
        assertSuccess("nullable-fn", result);
    }
}
