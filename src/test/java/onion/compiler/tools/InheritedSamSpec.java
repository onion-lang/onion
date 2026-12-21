package onion.compiler.tools;

import org.junit.Test;

/**
 * A lambda converts to a functional interface whose single abstract method is inherited:
 * `UnaryOperator` and `BinaryOperator` declare no method of their own, their `apply` comes
 * from `Function`/`BiFunction` (#2844). Before, every such lambda was E0005 `.call(Object)`.
 */
public class InheritedSamSpec extends ShellTest {
    // a lambda for an interface with an inherited SAM

    // implements UnaryOperator with an untyped and a typed parameter
    @Test public void test1ImplementsUnaryOperatorWithAnUntypedAndATypedParameter() {
        assertSuccess("hi!a?", run("""

            import { java.util.function.UnaryOperator }
            def main(args: String[]): String {
              val f: UnaryOperator[String] = (s) -> s + "!"
              val g: UnaryOperator[String] = (s: String) -> s + "?"
              return f.apply("hi") + g.apply("a")
            }
            """, "None"));
    }

    // implements BinaryOperator over a primitive type argument
    @Test public void test2ImplementsBinaryOperatorOverAPrimitiveTypeArgument() {
        assertSuccess(9, run("""

            import { java.util.function.BinaryOperator }
            def main(args: String[]): Int {
              val m: BinaryOperator[Int] = (a, b) -> if a > b { a } else { b }
              return m.apply(3, 9)
            }
            """, "None"));
    }

    // passes a lambda where a Java method takes a UnaryOperator
    @Test public void test3PassesALambdaWhereAJavaMethodTakesAUnaryOperator() {
        assertSuccess("[ab, cb]", run("""

            import { java.util.ArrayList }
            def main(args: String[]): String {
              val xs: ArrayList[String] = new ArrayList[String]()
              xs.add("a"); xs.add("c")
              xs.replaceAll((s) -> s + "b")
              return xs.toString()
            }
            """, "None"));
    }

    // implements an Onion interface that only extends Function
    @Test public void test4ImplementsAnOnionInterfaceThatOnlyExtendsFunction() {
        assertSuccess("LOUD", run("""

            import { java.util.function.Function }
            interface Shout conforms Function[String, String] {}
            def main(args: String[]): String {
              val sh: Shout = (s) -> s.toUpperCase()
              return sh.apply("loud")
            }
            """, "None"));
    }

    // picks the more specific constructor, UnaryOperator over Function, as Java does
    @Test public void test5PicksTheMoreSpecificConstructorUnaryOperatorOverFunctionAsJavaDoes() {
        assertSuccess("unary:x!/unary:x?", run("""

            import { java.util.function.Function; java.util.function.UnaryOperator }
            class Ov {
            public:
              val tag: String
              def this(g: Function[String, String]) { this.tag = "function:" + g.apply("x") }
              def this(g: UnaryOperator[String]) { this.tag = "unary:" + g.apply("x") }
            }
            def main(args: String[]): String {
              return new Ov((s) -> s + "!").tag + "/" + new Ov((s: String) -> s + "?").tag
            }
            """, "None"));
    }

    // keeps the Function constructor when the lambda does not fit the UnaryOperator one
    @Test public void test6KeepsTheFunctionConstructorWhenTheLambdaDoesNotFitTheUnaryOperatorOne() {
        assertSuccess("function:3/function:3/function:3", run("""

            import { java.util.function.Function; java.util.function.UnaryOperator }
            class Ov {
            public:
              val tag: String
              def this(g: Function[String, Integer]) { this.tag = "function:" + g.apply("xyz") }
              def this(g: UnaryOperator[String]) { this.tag = "unary:" + g.apply("x") }
            }
            def main(args: String[]): String {
              return new Ov((s: String) -> s.length()).tag + "/" + new Ov({ s -> s.length() }).tag + "/" + new Ov((s) -> s.length()).tag
            }
            """, "None"));
    }

    // still rejects a lambda of the wrong arity
    @Test public void test7StillRejectsALambdaOfTheWrongArity() {
        assertFailure(-1, run("""

            import { java.util.function.UnaryOperator }
            val f: UnaryOperator[String] = (a, b) -> a
            """, "None"));
    }
}
