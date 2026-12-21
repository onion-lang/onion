package onion.compiler.tools;

import org.junit.Test;

/**
 * A static call/member on a fully-qualified (dotted) class name, e.g.
 * `java.lang.Math::max(...)`, works without an import. (Basic-type keyword
 * receivers such as `Long::` are a separate matter — Long/Int/etc. are keywords,
 * not identifiers.)
 */
public class FullyQualifiedStaticCallSpec extends ShellTest {
    // fully-qualified static call

    // calls a static method on a dotted class name
    @Test public void test1CallsAStaticMethodOnADottedClassName() {
        assertSuccess(7, run("def main(args: String[]): Int { return java.lang.Math::max(3, 7) }", "None"));
    }

    // calls a static method returning a value
    @Test public void test2CallsAStaticMethodReturningAValue() {
        assertSuccess("255", run("def main(args: String[]): String { return java.lang.Integer::toString(255) }", "None"));
    }

    // reads a static field on a dotted class name
    @Test public void test3ReadsAStaticFieldOnADottedClassName() {
        assertSuccess(2147483647, run("def main(args: String[]): Int { return java.lang.Integer::MAX_VALUE }", "None"));
    }

    // does not disturb member access or imported static calls
    @Test public void test4DoesNotDisturbMemberAccessOrImportedStaticCalls() {
        assertSuccess(3, run("def main(args: String[]): Int { val s = \"abc\"\n return s.length() }", "None"));
        assertSuccess(7, run("def main(args: String[]): Int { return Math::max(3, 7) }", "None"));
    }
}
