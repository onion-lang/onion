package onion.compiler.tools;

import org.junit.Test;

/**
 * Compound assignment on a byte/short/char local implicitly narrows the result, so
 * `b += 5` works (Java defines `E1 op= E2` as `E1 = (T)(E1 op E2)`). A plain
 * assignment still requires an explicit cast.
 */
public class CompoundAssignNarrowingSpec extends ShellTest {

    // narrows a Byte compound assignment
    @Test public void test1NarrowsAByteCompoundAssignment() {
        assertSuccess(15, run("def main(args: String[]): Int { var b: Byte = 10\n b += 5\n return (b as Int) }", "None"));
    }

    // narrows a Short compound assignment through several ops
    @Test public void test2NarrowsAShortCompoundAssignmentThroughSeveralOps() {
        assertSuccess(600, run("def main(args: String[]): Int { var s: Short = 100\n s += 200\n s *= 2\n return (s as Int) }", "None"));
    }

    // wraps a Byte compound assignment like Java
    @Test public void test3WrapsAByteCompoundAssignmentLikeJava() {
        assertSuccess(-56, run("def main(args: String[]): Int { var b: Byte = 100\n b += 100\n return (b as Int) }", "None"));
    }

    // still rejects a plain narrowing assignment without a cast
    @Test public void test4StillRejectsAPlainNarrowingAssignmentWithoutACast() {
        assertFailure(-1, run("def main(args: String[]): void { var b: Byte = 10\n b = b + 5 }", "None"));
    }

    // does not affect an Int compound assignment
    @Test public void test5DoesNotAffectAnIntCompoundAssignment() {
        assertSuccess(15, run("def main(args: String[]): Int { var x = 10\n x += 5\n return x }", "None"));
    }
}
