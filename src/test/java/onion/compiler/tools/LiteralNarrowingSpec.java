package onion.compiler.tools;

import org.junit.Test;

/**
 * An integer literal (or its negation) that fits the target range narrows to a
 * Byte/Short/Char assignment target, like Java's `byte b = 100`.
 */
public class LiteralNarrowingSpec extends ShellTest {
    // integer literal narrowing

    // narrows a positive literal to Byte
    @Test public void test1NarrowsAPositiveLiteralToByte() {
        assertSuccess(100, run("def main(args: String[]): Int { val b: Byte = 100\n return b as Int }", "None"));
    }

    // narrows negative boundary literals to Byte/Short
    @Test public void test2NarrowsNegativeBoundaryLiteralsToByteShort() {
        assertSuccess(-128, run("def main(args: String[]): Int { val b: Byte = -128\n return b as Int }", "None"));
        assertSuccess(-32768, run("def main(args: String[]): Int { val s: Short = -32768\n return s as Int }", "None"));
    }

    // narrows an int literal to Char
    @Test public void test3NarrowsAnIntLiteralToChar() {
        assertSuccess('A', run("def main(args: String[]): Char { val c: Char = 65\n return c }", "None"));
    }

    // rejects an out-of-range literal
    @Test public void test4RejectsAnOutOfRangeLiteral() {
        assertFailure(-1, run("def main(args: String[]): Int { val b: Byte = 200\n return b as Int }", "None"));
    }

    // narrows a Byte field initializer and return
    @Test public void test5NarrowsAByteFieldInitializerAndReturn() {
        assertSuccess(42, run("class C { public: var b: Byte\n def this() { b = 7 } }\ndef make(): Byte { return 42 }\ndef main(args: String[]): Int { return (new C().b as Int) + (make() as Int) - 7 }", "None"));
    }
}
