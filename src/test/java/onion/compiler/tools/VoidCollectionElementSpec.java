package onion.compiler.tools;

import org.junit.Test;

/**
 * A `void`-typed expression cannot be a collection element/key/value. It must be
 * reported as an ordinary type error rather than crashing the compiler, which it
 * previously did (I0000 "unknown boxed type" when Boxing tried to box `void`).
 * Found by the mutation fuzzer.
 */
public class VoidCollectionElementSpec extends ShellTest {

    // rejects a void expression as a list element
    @Test public void test1RejectsAVoidExpressionAsAListElement() {
        assertFailure(-1, run("def main(args: String[]): void { val xs = [IO::println(\"x\")] }", "None"));
    }

    // rejects a void expression as a map value
    @Test public void test2RejectsAVoidExpressionAsAMapValue() {
        assertFailure(-1, run("def main(args: String[]): void { val m = [\"k\": IO::println(\"v\")] }", "None"));
    }

    // rejects a void expression as a map key
    @Test public void test3RejectsAVoidExpressionAsAMapKey() {
        assertFailure(-1, run("def main(args: String[]): void { val m = [IO::println(\"k\"): 1] }", "None"));
    }

    // still accepts a normal list and map
    @Test public void test4StillAcceptsANormalListAndMap() {
        assertSuccess(3, run("def main(args: String[]): Int { val xs = [1, 2, 3]\n return xs.size() }", "None"));
    }
}
