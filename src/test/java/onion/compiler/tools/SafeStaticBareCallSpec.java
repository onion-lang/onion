package onion.compiler.tools;

import org.junit.Test;

/** A static method through `?.` without parentheses is a compile error, not an
 *  IncompatibleClassChangeError at run time (#2298). */
public class SafeStaticBareCallSpec extends ShellTest {
    // c?.staticMethod without parentheses

    // is rejected at compile time
    @Test public void test1IsRejectedAtCompileTime() {
        var r = run("""
            class C {
            public:
              static def greet(): String = "hi"
            }
            def main(args: String[]): void {
              val c: C? = new C()
              IO::println(c?.greet)
            }\
            """, "None");
        assertFailure(-1, r);
    }
}
