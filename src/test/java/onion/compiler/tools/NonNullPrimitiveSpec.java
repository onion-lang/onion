package onion.compiler.tools;

import org.junit.Test;

/**
 * The `!!` not-null assertion on a nullable primitive unboxes to the primitive
 * (it was previously typed as the primitive but left the boxed value, a VerifyError).
 */
public class NonNullPrimitiveSpec extends ShellTest {
    // !! on a nullable primitive

    // unboxes an Int? to int for return
    @Test public void test1UnboxesAnIntToIntForReturn() {
        assertSuccess(5, run("def main(args: String[]): Int { val n: Int? = 5\n return n!! }", "None"));
    }

    // unboxes a Double? for arithmetic
    @Test public void test2UnboxesADoubleForArithmetic() {
        assertSuccess(4.5, run("def main(args: String[]): Double { val d: Double? = 3.5\n return d!! + 1.0 }", "None"));
    }

    // unboxes a Boolean? for a condition
    @Test public void test3UnboxesABooleanForACondition() {
        assertSuccess("yes", run("def main(args: String[]): String { val b: Boolean? = true\n if b!! { return \"yes\" } else { return \"no\" } }", "None"));
    }
    // A null primitive assertion throws at runtime (NPE); that path is exercised
    // via the CLI rather than in-process here.
}
