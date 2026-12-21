package onion.compiler.tools;

import org.junit.Test;

// #3110: named arguments to a callable declared later outside one class body (a top-level
// function, a later class, a record, enum or interface method) were E0043 "unknown parameter
// name", because the callee's parameter names were not known until its own body was typed.
public class NamedArgumentForwardDeclarationSpec extends ShellTest {
    // Named arguments to a callable declared later

    // binds a top-level function by name
    @Test public void test1BindsATopLevelFunctionByName() {
        assertSuccess(41, run("""
            def a(k: Int): Int = b(y = 1, x = k)
            def b(x: Int, y: Int): Int = x * 10 + y
            def main(args: String[]): Int = a(4)
            """, "None"));
    }

    // binds a static method of a class declared later in the file
    @Test public void test2BindsAStaticMethodOfAClassDeclaredLaterInTheFile() {
        assertSuccess(41, run("""
            class A { public: static def main(args: String[]): Int = B::b(y = 1, x = 4) }
            class B { public: static def b(x: Int, y: Int): Int = x * 10 + y }
            """, "None"));
    }

    // binds an instance method of a class declared later in the file
    @Test public void test3BindsAnInstanceMethodOfAClassDeclaredLaterInTheFile() {
        assertSuccess(41, run("""
            class A { public: static def main(args: String[]): Int = new B().b(y = 1, x = 4) }
            class B { public: def this {} def b(x: Int, y: Int): Int = x * 10 + y }
            """, "None"));
    }

    // binds a later method in a record body
    @Test public void test4BindsALaterMethodInARecordBody() {
        assertSuccess(41, run("""
            record R(v: Int) {
            public:
              def a(): Int = b(y = 1, x = v)
              def b(x: Int, y: Int): Int = x * 10 + y
            }
            def main(args: String[]): Int = new R(4).a()
            """, "None"));
    }

    // binds a later method in an enum body
    @Test public void test5BindsALaterMethodInAnEnumBody() {
        assertSuccess(41, run("""
            enum E {
              ONE
            public:
              def a(k: Int): Int = b(y = 1, x = k)
              def b(x: Int, y: Int): Int = x * 10 + y
            }
            def main(args: String[]): Int = E::ONE.a(4)
            """, "None"));
    }

    // binds a later interface default method
    @Test public void test6BindsALaterInterfaceDefaultMethod() {
        assertSuccess(41, run("""
            interface I {
              def a(k: Int): Int = b(y = 1, x = k)
              def b(x: Int, y: Int): Int = x * 10 + y
            }
            class C conforms I { public: def this {} }
            def main(args: String[]): Int = new C().a(4)
            """, "None"));
    }

    // still rejects an unknown name on a later top-level function
    @Test public void test7StillRejectsAnUnknownNameOnALaterTopLevelFunction() {
        assertFailure(-1, run("""
            def a(k: Int): Int = b(z = 1, x = k)
            def b(x: Int, y: Int): Int = x * 10 + y
            def main(args: String[]): Int = a(4)
            """, "None"));
    }
    // #3261: a callee whose default reads a later top-level `val` is held back until that
    // `val`; its parameter names are known before that, so a call above it can name them.

    // binds a later function whose default reads a later top-level val
    @Test public void test8BindsALaterFunctionWhoseDefaultReadsALaterTopLevelVal() {
        assertSuccess(21, run("""
            def a(): Int = b(y = 1, x = 2)
            val base: Int = 100
            def b(x: Int, y: Int = base): Int = x * 10 + y
            def main(args: String[]): Int = a()
            """, "None"));
    }

    // still cannot omit that held-back default above its val
    @Test public void test9StillCannotOmitThatHeldBackDefaultAboveItsVal() {
        assertFailure(-1, run("""
            def a(): Int = b(x = 2)
            val base: Int = 100
            def b(x: Int, y: Int = base): Int = x * 10 + y
            def main(args: String[]): Int = a()
            """, "None"));
    }

    // still rejects an unknown name on a held-back function
    @Test public void test10StillRejectsAnUnknownNameOnAHeldBackFunction() {
        assertFailure(-1, run("""
            def a(): Int = b(z = 1, x = 2)
            val base: Int = 100
            def b(x: Int, y: Int = base): Int = x * 10 + y
            def main(args: String[]): Int = a()
            """, "None"));
    }
}
