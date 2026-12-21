package onion.compiler.tools;

import org.junit.Test;

public class ExtensionMethodSpec extends ShellTest {
    // Extension methods

    // fills default arguments of an extension method, plain and safe call
    @Test public void test1FillsDefaultArgumentsOfAnExtensionMethodPlainAndSafeCall() {
        var result = run("""

            extension String {
              def tag(a: String = "x", b: Int = 2): String = this + a + b
            }

            class Main {
            public:
              static def main(args: String[]): String {
                val s: String? = "q"
                return "ab".tag() + "," + "ab".tag("y") + "," + "ab".tag("y", 9) + "," + s?.tag("z")
              }
            }
            """, "None");
        assertSuccess("abx2,aby2,aby9,qz2", result);
    }

    // still rejects an extension call that omits a parameter with no default
    @Test public void test2StillRejectsAnExtensionCallThatOmitsAParameterWithNoDefault() {
        var result = run("""

            extension String {
              def tag(a: String, b: Int = 2): String = this + a + b
            }

            class Main {
            public:
              static def main(args: String[]): String = "ab".tag()
            }
            """, "None");
        assertFailure(-1, result);
    }

    // can add methods to String
    @Test public void test3CanAddMethodsToString() {
        var result = run("""

            extension String {
              def twice(): String {
                return this + this
              }
            }

            class Main {
            public:
              static def main(args: String[]): String {
                val s: String = "hello"
                return s.twice()
              }
            }
            """, "None");
        assertSuccess("hellohello", result);
    }

    // can add methods with parameters
    @Test public void test4CanAddMethodsWithParameters() {
        var result = run("""

            extension String {
              def repeat(n: Int): String {
                var result: String = ""
                var i: Int = 0
                while i < n {
                  result = result + this
                  i = i + 1
                }
                return result
              }
            }

            class Main {
            public:
              static def main(args: String[]): String {
                return "ab".repeat(3)
              }
            }
            """, "None");
        assertSuccess("ababab", result);
    }

    // can add methods to primitive Int
    @Test public void test5CanAddMethodsToPrimitiveInt() {
        var result = run("""

            extension Int {
              def double(): Int {
                return this * 2
              }
            }

            class Main {
            public:
              static def main(args: String[]): String {
                return "" + (5).double()
              }
            }
            """, "None");
        assertSuccess("10", result);
    }

    // can add methods to Integer
    @Test public void test6CanAddMethodsToInteger() {
        var result = run("""

            extension JInteger {
              def doubled(): Int {
                return this.intValue() * 2
              }
            }

            class Main {
            public:
              static def main(args: String[]): String {
                val n: JInteger = JInteger::valueOf(21)
                return "" + n.doubled()
              }
            }
            """, "None");
        assertSuccess("42", result);
    }

    // extension methods can call other methods on receiver
    @Test public void test7ExtensionMethodsCanCallOtherMethodsOnReceiver() {
        var result = run("""

            extension String {
              def shout(): String {
                return this.toUpperCase() + "!"
              }
            }

            class Main {
            public:
              static def main(args: String[]): String {
                return "hello".shout()
              }
            }
            """, "None");
        assertSuccess("HELLO!", result);
    }

    // finds extension methods defined on receiver supertypes
    @Test public void test8FindsExtensionMethodsDefinedOnReceiverSupertypes() {
        var result = run("""

            extension Object {
              def describe(): String {
                return "Object(" + this.toString() + ")"
              }
            }

            class Main {
            public:
              static def main(args: String[]): String {
                return "hello".describe()
              }
            }
            """, "None");
        assertSuccess("Object(hello)", result);
    }

    // supports a single-line expression-bodied method (closing brace on the same line)
    @Test public void test9SupportsASingleLineExpressionBodiedMethodClosingBraceOnTheSameLine() {
        var result = run("""

            extension String { def shout(): String = this.toUpperCase() }

            class Main {
            public:
              static def main(args: String[]): String {
                return "hi".shout()
              }
            }
            """, "None");
        assertSuccess("HI", result);
    }

    // lets a user extension method shadow a builtin Colls extension of the same name
    @Test public void test10LetsAUserExtensionMethodShadowABuiltinCollsExtensionOfTheSameName() {
        var result = run("""

            extension List[String] {
              def first(): String { return "user:" + this.get(0) }
            }

            class Main {
            public:
              static def main(args: String[]): String {
                return ["A", "B"].first()
              }
            }
            """, "None");
        assertSuccess("user:A", result);
    }

    // can call extension method on Int with a typed-closure argument
    @Test public void test11CanCallExtensionMethodOnIntWithATypedClosureArgument() {
        var result = run("""

            extension Int {
              def applyFn(f: Int -> Int): Int = f(this)
            }

            class Main {
            public:
              static def main(args: String[]): String {
                val x: Int = 5
                return "" + x.applyFn({ (n: Int) -> n * n })
              }
            }
            """, "None");
        assertSuccess("25", result);
    }

    // lets a user extension method shadow a builtin Strings extension of the same name
    @Test public void test12LetsAUserExtensionMethodShadowABuiltinStringsExtensionOfTheSameName() {
        // Colls and Strings are two of several containers listed in
        // ExtensionMethodFallbackSupport.BuiltinExtensionContainers -- the single list
        // that both registers builtin extensions (Typing.registerBuiltinExtensions) and
        // decides which extensions a user `extension` block is allowed to shadow
        // (isBuiltinExtension). Exercising a second container here, not just Colls,
        // guards against that list losing an entry on just one of its two use sites: if
        // it did, this shadowing would fail with an ambiguous-extension-method error
        // instead of returning the user's implementation.
        var result = run("""

            extension String {
              def upper(): String { return "user:" + this }
            }

            class Main {
            public:
              static def main(args: String[]): String {
                return "a".upper()
              }
            }
            """, "None");
        assertSuccess("user:a", result);
    }

    // zero-arg extension method on String accessed without parentheses (property-style)
    @Test public void test13ZeroArgExtensionMethodOnStringAccessedWithoutParenthesesPropertyStyle() {
        var result = run("""

            extension String {
              def rev: String = new StringBuilder(this).reverse().toString()
            }

            class Main {
            public:
              static def main(args: String[]): String {
                return "hello".rev
              }
            }
            """, "None");
        assertSuccess("olleh", result);
    }

    // zero-arg extension method on Int accessed without parentheses (property-style)
    @Test public void test14ZeroArgExtensionMethodOnIntAccessedWithoutParenthesesPropertyStyle() {
        var result = run("""

            extension Int {
              def tripled: Int = this * 3
            }

            class Main {
            public:
              static def main(args: String[]): String {
                val n: Int = 4
                return "" + n.tripled
              }
            }
            """, "None");
        assertSuccess("12", result);
    }

    // block-wrapped lambda { x -> ... } in non-trailing position infers parameter type (regression: E0052)
    @Test public void test15BlockWrappedLambdaXInNonTrailingPositionInfersParameterTypeRegressionE0052() {
        var result = run("""

            extension String {
              def myMapIf(f: Function1[String, String], cond: Boolean): String =
                if cond { f(this) } else { this }
            }
            class Main {
            public:
              static def main(args: String[]): String {
                return "hello".myMapIf({ x -> x.toUpperCase() }, true)
              }
            }
            """, "None");
        assertSuccess("HELLO", result);
    }

    // runs the right body for overloads with the same arity (#2435)
    @Test public void test16RunsTheRightBodyForOverloadsWithTheSameArity2435() {
        var result = run("""

            extension String {
              def ez(i: Int): String = "int:" + i
              def ez(s: String): String = "str:" + s
            }

            class Main {
            public:
              static def main(args: String[]): String {
                return "x".ez(1) + "," + "x".ez("a")
              }
            }
            """, "None");
        assertSuccess("int:1,str:a", result);
    }
}
