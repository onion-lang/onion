package onion.compiler.tools;

import org.junit.Test;

/**
 * A safe call on a nullable primitive (o?.method() where o: Int?/Double?/...)
 * compiles and runs — it used to crash the compiler (I0000).
 */
public class SafeCallNullablePrimitiveSpec extends ShellTest {
    // safe call on a nullable primitive

    // returns the fallback when the receiver is null
    @Test public void test1ReturnsTheFallbackWhenTheReceiverIsNull() {
        assertSuccess("none", run("def main(args: String[]): String { val o: Int? = null\n return o?.toString() ?: \"none\" }", "None"));
    }

    // calls through when the receiver is non-null
    @Test public void test2CallsThroughWhenTheReceiverIsNonNull() {
        assertSuccess("42", run("def main(args: String[]): String { val o: Int? = 42\n return o?.toString() ?: \"none\" }", "None"));
    }

    // works for Double? and Boolean?
    @Test public void test3WorksForDoubleAndBoolean() {
        assertSuccess("3.5", run("def main(args: String[]): String { val d: Double? = 3.5\n return d?.toString() ?: \"n\" }", "None"));
        assertSuccess("true", run("def main(args: String[]): String { val b: Boolean? = true\n return b?.toString() ?: \"n\" }", "None"));
    }
}
