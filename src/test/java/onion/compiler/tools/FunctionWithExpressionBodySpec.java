package onion.compiler.tools;

import org.junit.Test;

public class FunctionWithExpressionBodySpec extends ShellTest {
    // ExpressionBody class

    // returns String a value
    @Test public void test1ReturnsStringAValue() {
        var resultExpressionBody = run("""

            class ExpressionBody {
            public:
              static def main(args: String[]): String = "ExpressionBody"
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("ExpressionBody", resultExpressionBody);
    }
    // top-level function with an expression body
    // Regression: the expression-body branch named the function after the
    // `def` keyword instead of its identifier, so it was registered as "def"
    // and any call by its real name failed to resolve (E0005).

    // is callable by its declared name (not misnamed 'def')
    @Test public void test2IsCallableByItsDeclaredNameNotMisnamedDef() {
        var result = run("""

            def greet(name: String): String = "hi " + name
            IO::println(greet("bob"))
            \s\s\s\s\s\s\s\s\
            """, "None");
        org.junit.Assert.assertTrue(result.succeeded());
    }

    // works with a generic (List) parameter type
    @Test public void test3WorksWithAGenericListParameterType() {
        var result = run("""

            def firstOf(list: List[String]): String = list[0]
            IO::println(firstOf(["a", "b", "c"]))
            \s\s\s\s\s\s\s\s\
            """, "None");
        org.junit.Assert.assertTrue(result.succeeded());
    }
    // top-level generic function (issue #163)

    // declares and calls a type parameter with an explicit type argument
    @Test public void test4DeclaresAndCallsATypeParameterWithAnExplicitTypeArgument() {
        var result = run("""

            def first[T](list: List[T]): T = list[0]
            IO::println(first[String](["a", "b", "c"]))
            \s\s\s\s\s\s\s\s\
            """, "None");
        org.junit.Assert.assertTrue(result.succeeded());
    }

    // infers the type argument from the call
    @Test public void test5InfersTheTypeArgumentFromTheCall() {
        var result = run("""

            def first[T](list: List[T]): T = list[0]
            IO::println(first(["p", "q"]))
            \s\s\s\s\s\s\s\s\
            """, "None");
        org.junit.Assert.assertTrue(result.succeeded());
    }

    // supports multiple type parameters
    @Test public void test6SupportsMultipleTypeParameters() {
        var result = run("""

            def pairUp[A, B](a: A, b: B): String = a + ":" + b
            IO::println(pairUp[String, Int]("x", 5))
            \s\s\s\s\s\s\s\s\
            """, "None");
        org.junit.Assert.assertTrue(result.succeeded());
    }
}
