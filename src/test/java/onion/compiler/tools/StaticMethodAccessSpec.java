package onion.compiler.tools;

import org.junit.Test;

/**
 * Static method access control is checked at compile time. A private static method
 * used via `C::m()` from another class used to compile and throw IllegalAccessError
 * at runtime; it is now a compile error, mirroring instance-method and constructor
 * access (E0013).
 */
public class StaticMethodAccessSpec extends ShellTest {

    // rejects a private static method called from another class
    @Test public void test1RejectsAPrivateStaticMethodCalledFromAnotherClass() {
        assertFailure(-1, run("class C { private: static def s(): Int = 1 }\ndef main(args: String[]): void { IO::println(C::s()) }", "None"));
    }

    // allows a public static method
    @Test public void test2AllowsAPublicStaticMethod() {
        assertSuccess(1, run("class C { public: static def pub(): Int = 1 }\ndef main(args: String[]): Int { return C::pub() }", "None"));
    }

    // allows a private static method from within the same class
    @Test public void test3AllowsAPrivateStaticMethodFromWithinTheSameClass() {
        assertSuccess(42, run("class C { public: static def pub(): Int = priv()\n private: static def priv(): Int = 42 }\ndef main(args: String[]): Int { return C::pub() }", "None"));
    }
}
