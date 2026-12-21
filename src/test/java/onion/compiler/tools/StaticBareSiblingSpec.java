package onion.compiler.tools;

import org.junit.Test;

/** A bare name in a static method reaches a zero-arg static sibling, like `greet()` (#2299). */
public class StaticBareSiblingSpec extends ShellTest {
    // a bare static sibling in a static method

    // calls the zero-arg static method
    @Test public void test1CallsTheZeroArgStaticMethod() {
        var r = run("""
            class C {
            public:
              static def seven(): Int = 7
              static def s(): Int = seven + 1
              static def main(args: String[]): Int = C::s()
            }\
            """, "None");
        assertSuccess(8, r);
    }

    // still reports an unknown name
    @Test public void test2StillReportsAnUnknownName() {
        var r = run("""
            class C {
            public:
              static def s(): Int = nope
              static def main(args: String[]): Int = C::s()
            }\
            """, "None");
        assertFailure(-1, r);
    }
}
