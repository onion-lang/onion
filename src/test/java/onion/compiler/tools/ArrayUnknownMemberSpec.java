package onion.compiler.tools;

import org.junit.Test;

/**
 * An undefined member on an array (anything but `length`/`size`) must be a proper
 * type error, not silently accepted (which miscompiled to invalid bytecode — a
 * java.lang.VerifyError). Found by the mutation fuzzer.
 */
public class ArrayUnknownMemberSpec extends ShellTest {

    // rejects an undefined array member instead of miscompiling
    @Test public void test1RejectsAnUndefinedArrayMemberInsteadOfMiscompiling() {
        assertFailure(-1, run("def main(args: String[]): void { val chars = \"abc\".toCharArray()\n var j: Int = chars.lengt\n IO::println(j) }", "None"));
    }

    // still allows array.length
    @Test public void test2StillAllowsArrayLength() {
        assertSuccess(3, run("def main(args: String[]): Int { val chars = \"abc\".toCharArray()\n return chars.length }", "None"));
    }

    // still allows array.size
    @Test public void test3StillAllowsArraySize() {
        assertSuccess(5, run("def main(args: String[]): Int { val a = new Int[5]\n return a.size }", "None"));
    }
}
