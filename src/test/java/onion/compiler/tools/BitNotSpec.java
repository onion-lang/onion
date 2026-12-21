package onion.compiler.tools;

import org.junit.Test;

/** Bitwise complement ~x for integral operands. */
public class BitNotSpec extends ShellTest {
    // Bitwise complement

    // complements int, long and promoted byte operands
    @Test public void test1ComplementsIntLongAndPromotedByteOperands() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val b = 5B
                return "" + ~5 + " " + ~0L + " " + ~b + " " + ~~7
              }
            }
            """, "BitNot.on");
        assertSuccess("-6 -1 -6 7", result);
    }

    // rejects non-integral operands
    @Test public void test2RejectsNonIntegralOperands() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return "" + ~1.5
              }
            }
            """, "BitNotDouble.on");
        assertFailure(-1, result);
    }
}
