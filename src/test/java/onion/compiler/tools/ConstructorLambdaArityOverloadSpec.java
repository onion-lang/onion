package onion.compiler.tools;

import org.junit.Test;

/**
 * Constructors overloaded only by the arity of their function parameter are picked
 * by the lambda's parameter count, as overloaded methods are (#2917).
 */
public class ConstructorLambdaArityOverloadSpec extends ShellTest {
    private onion.tools.ShellOutcome run(String script) {
        return run(script, "None");
    }

    private static final String header = """

            class A {
              val tag: String
            public:
              def this(f: (Int) -> Int) { this.tag = "one" + f(1) }
              def this(f: (Int, Int) -> Int) { this.tag = "two" + f(1, 2) }
              def show(): String = tag
            }
            """;
    // an untyped lambda against constructors overloaded by lambda arity

    // picks the two-parameter constructor for a two-parameter lambda
    @Test public void test1PicksTheTwoParameterConstructorForATwoParameterLambda() {
        assertSuccess("two3", run(header + """

            def main(args: String[]): String { return (new A((x, y) -> x + y)).show() }
            """));
    }

    // picks the one-parameter constructor for a one-parameter lambda
    @Test public void test2PicksTheOneParameterConstructorForAOneParameterLambda() {
        assertSuccess("one11", run(header + """

            def main(args: String[]): String { return (new A((x) -> x + 10)).show() }
            """));
    }

    // stays an error when no constructor takes that many parameters
    @Test public void test3StaysAnErrorWhenNoConstructorTakesThatManyParameters() {
        assertFailure(-1, run(header + """

            def main(args: String[]): String { return (new A((x, y, z) -> x)).show() }
            """));
    }
}
