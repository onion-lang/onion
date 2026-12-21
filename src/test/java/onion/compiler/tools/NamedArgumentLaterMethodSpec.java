package onion.compiler.tools;

import org.junit.Test;

// #3105: a call with named arguments to a method declared later in the class was
// E0043 "unknown parameter name", because the later method's names were not known yet.
public class NamedArgumentLaterMethodSpec extends ShellTest {
    // Named arguments to a method declared later in the class

    // binds a static call by name
    @Test public void test1BindsAStaticCallByName() {
        assertSuccess(41, run("""
            class C {
            public:
              static def a(k: Int): Int = b(y = 1, x = k)
              static def b(x: Int, y: Int): Int = x * 10 + y
              static def main(args: String[]): Int = a(4)
            }
            """, "None"));
    }

    // binds a qualified call and a block body by name
    @Test public void test2BindsAQualifiedCallAndABlockBodyByName() {
        assertSuccess(41, run("""
            class C {
            public:
              static def a(k: Int): Int { return C::b(y = 1, x = k) }
              static def b(x: Int, y: Int): Int = x * 10 + y
              static def main(args: String[]): Int = a(4)
            }
            """, "None"));
    }

    // binds an instance call by name
    @Test public void test3BindsAnInstanceCallByName() {
        assertSuccess(41, run("""
            class C {
            public:
              def a(k: Int): Int = b(y = 1, x = k)
              def b(x: Int, y: Int): Int = x * 10 + y
              static def main(args: String[]): Int = new C().a(4)
            }
            """, "None"));
    }

    // still rejects an unknown name
    @Test public void test4StillRejectsAnUnknownName() {
        assertFailure(-1, run("""
            class C {
            public:
              static def a(k: Int): Int = b(z = 1, x = k)
              static def b(x: Int, y: Int): Int = x * 10 + y
              static def main(args: String[]): Int = a(4)
            }
            """, "None"));
    }
}
