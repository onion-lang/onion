package onion.compiler.tools;

import org.junit.Test;

/** A class that meets a bound is accepted when it is declared further down the file (#3087). */
public class ForwardClassBoundSpec extends ShellTest {
    private static final String num = """
            class MyNum2 extends Number {
            public:
              def this { }
              def intValue: Int = 0
              def longValue: Long = 0L
              def floatValue: Float = 0.0f
              def doubleValue: Double = 0.0
            }
            class Box[T extends Number] { }
            """;
    // a bound met by a class declared later

    // is accepted in a method bound
    @Test public void test1IsAcceptedInAMethodBound() {
        var r = run("class Y { public: def f[U extends Box[MyNum2]](u: U): void { } }\n" + num + "def main(args: String[]): Int { return 1 }", "None");
        assertSuccess(1, r);
    }

    // is accepted in a field type
    @Test public void test2IsAcceptedInAFieldType() {
        var r = run("class Y { public: var b: Box[MyNum2] }\n" + num + "def main(args: String[]): Int { return 2 }", "None");
        assertSuccess(2, r);
    }

    // is accepted in a superclass argument
    @Test public void test3IsAcceptedInASuperclassArgument() {
        var r = run("class Y extends Box[MyNum2] { }\n" + num + "def main(args: String[]): Int { return 3 }", "None");
        assertSuccess(3, r);
    }

    // still rejects a class that does not meet the bound
    @Test public void test4StillRejectsAClassThatDoesNotMeetTheBound() {
        var r = run("class Y { public: var b: Box[String] }\n" + num + "def main(args: String[]): Int { return 4 }", "None");
        assertFailure(-1, r);
    }
}
