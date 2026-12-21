package onion.compiler.tools;

import org.junit.Test;

/** `new Box(1, 2, 3)` infers T from the spread arguments of a `T...` constructor (#2868). */
public class CtorVarargsInferSpec extends ShellTest {
    // a generic varargs constructor

    // infers the class type argument from the spread arguments
    @Test public void test1InfersTheClassTypeArgumentFromTheSpreadArguments() {
        var r = run("""
            class Box[T] {
            public:
              val n: Int
              def this(xs: T...) { this.n = xs.length }
            }
            def main(args: String[]): Int = new Box(1, 2, 3).n\
            """, "None");
        assertSuccess(3, r);
    }

    // still rejects a bare generic nothing pins
    @Test public void test2StillRejectsABareGenericNothingPins() {
        var r = run("""
            class Box[T] {
            public:
              def this { }
            }
            def main(args: String[]): Int { val b = new Box(); return 0 }\
            """, "None");
        assertFailure(-1, r);
    }
}
