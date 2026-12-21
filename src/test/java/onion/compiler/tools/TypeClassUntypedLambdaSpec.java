package onion.compiler.tools;

import org.junit.Test;

// #3228: a `[T: Trait]` method called with an untyped lambda compiled, then ran with a null
// instance ("null value used"), because that call path never injected the dictionary.
public class TypeClassUntypedLambdaSpec extends ShellTest {
    private onion.tools.ShellOutcome run(String script) {
        return run(script, "None");
    }

    private static final String prelude = """
            trait Show[T] { def show(x: T): String }
            instance Show[Integer] { def show(x: Integer): String = "I" + x }
            """;
    // An untyped lambda passed to a type-class constrained method

    // gets the instance for a static method with a trailing lambda
    @Test public void test1GetsTheInstanceForAStaticMethodWithATrailingLambda() {
        assertSuccess("I3!", run(prelude + """
            class C { public: static def k[T: Show](x: T, f: (String) -> String): String = f(Show[T]::show(x)) }
            def main(args: String[]): String = C::k(3) { s -> s + "!" }
            """));
    }

    // gets the instance for a top-level function
    @Test public void test2GetsTheInstanceForATopLevelFunction() {
        assertSuccess("I5", run(prelude + """
            def g[T: Show](f: Int -> T): String = Show[T]::show(f(4))
            def main(args: String[]): String = g { x -> x + 1 }
            """));
    }

    // gets the instance for an instance method
    @Test public void test3GetsTheInstanceForAnInstanceMethod() {
        assertSuccess("I3?", run(prelude + """
            class D {
            public:
              def this { }
              def k[T: Show](x: T, f: (String) -> String): String = f(Show[T]::show(x))
            }
            def main(args: String[]): String = new D().k(3) { s -> s + "?" }
            """));
    }
}
