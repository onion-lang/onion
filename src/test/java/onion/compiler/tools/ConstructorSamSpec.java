package onion.compiler.tools;

import org.junit.Test;

/**
 * SAM conversion applies to constructor arguments, including a zero-parameter
 * lambda, and disambiguates overloaded constructors by the functional-interface
 * parameter (e.g. Thread(Runnable) vs Thread(String)).
 */
public class ConstructorSamSpec extends ShellTest {
    // constructor SAM conversion

    // converts a lambda passed to new Thread(Runnable)
    @Test public void test1ConvertsALambdaPassedToNewThreadRunnable() {
        var r = run("""

            def main(args: String[]): String {
              val t: Thread = new Thread(() -> { IO::println("ran") })
              t.start()
              t.join()
              return "ok"
            }
            """, "None");
        assertSuccess("ok", r);
    }

    // still accepts a lambda for an Onion function-typed constructor parameter
    @Test public void test2StillAcceptsALambdaForAnOnionFunctionTypedConstructorParameter() {
        var r = run("""

            class Box[T] { val v: T
            public: def this(x: T) { v = x }
              def get(): T = v }
            def main(args: String[]): Int {
              val b = new Box[Function1[Int, Int]]((x: Int) -> x + 1)
              return b.get().call(4)
            }
            """, "None");
        assertSuccess(5, r);
    }
}
