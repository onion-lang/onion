package onion.compiler.tools;

import org.junit.Test;

public class SuperNamedArgumentSpec extends ShellTest {
    private onion.tools.ShellOutcome run(String body) {
        return run("""

            class A {
            public:
              def this {}
              def d(a: Int = 1, b: Int = 2, c: Int = 3): String = "" + a + b + c
            }
            class B extends A {
            public:
              def this {}
              def go(): String = $body
            }
            class Main {
            public:
              static def main(args: String[]): String = new B().go()
            }
            """.replace("$body", body), "None");
    }
    // Named arguments on a super call

    // binds by name, as the same call on this does
    @Test public void test1BindsByNameAsTheSameCallOnThisDoes() {
        assertSuccess("153", run("super.d(b = 5)"));
    }

    // accepts named arguments out of declaration order
    @Test public void test2AcceptsNamedArgumentsOutOfDeclarationOrder() {
        assertSuccess("425", run("super.d(c = 5, a = 4)"));
    }

    // mixes positional and named arguments
    @Test public void test3MixesPositionalAndNamedArguments() {
        assertSuccess("925", run("super.d(9, c = 5)"));
    }

    // rejects an unknown name
    @Test public void test4RejectsAnUnknownName() {
        assertFailure(-1, run("super.d(z = 5)"));
    }
}
