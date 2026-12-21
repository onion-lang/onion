package onion.compiler.tools;

import org.junit.Test;

/** #2864: an explicit method type argument meets an F-bound by its type arguments, not by
  * erasure: a `Cat` that is an `Animal[Dog]` is no `Animal[Cat]`. */
public class ExplicitMethodTypeArgFBoundSpec extends ShellTest {
    private onion.tools.ShellOutcome run(String script) {
        return run(script, "None");
    }

    private static final String animals = """
            interface Animal[A] { def me(): A }
            class Dog conforms Animal[Dog] { public: def me(): Dog = this }
            class Cat conforms Animal[Dog] { public: def me(): Dog = new Dog() }
            class G { public: static def f[C extends Animal[C]](c: C): C = c.me() }
            """;
    // an explicit method type argument against an F-bound

    // is rejected when the argument's view of the bound's class names another type
    @Test public void test1IsRejectedWhenTheArgumentSViewOfTheBoundSClassNamesAnotherType() {
        assertFailure(-1, run(animals + "def main(args: String[]): Int { val c = G::f[Cat](new Cat()); return 1 }"));
    }

    // is accepted when the argument is its own bound's type argument
    @Test public void test2IsAcceptedWhenTheArgumentIsItsOwnBoundSTypeArgument() {
        assertSuccess(1, run(animals + "def main(args: String[]): Int { val d = G::f[Dog](new Dog()); return 1 }"));
    }
}
