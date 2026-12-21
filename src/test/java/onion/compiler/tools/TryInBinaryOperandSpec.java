package onion.compiler.tools;

import org.junit.Test;

/**
 * A `try`/`catch` expression used as the right-hand operand of a binary
 * operator (arithmetic, bitwise, or comparison) crashed the compiler with an
 * `[I0000]` internal error during bytecode verification -- another sibling of
 * issue #669/#745/#747/#750: the JVM clears the operand stack when it
 * dispatches to an exception handler, so a left-hand operand already pushed
 * before the `try` was silently discarded on the exceptional path, desyncing
 * the merged stack shape from the normal path.
 *
 * `TermEmitter.emitBinaryTerm`/`emitComparison` now spill an already-pushed
 * left-hand operand into a local before evaluating a right-hand operand that
 * may run its own `try`, and reload it afterward -- mirroring
 * `AsmCodeGenerationVisitor.visitSetField`/`visitSetArray`.
 */
public class TryInBinaryOperandSpec extends ShellTest {
    // try/catch expression as the right-hand operand of a binary operator

    // does not corrupt the left operand of an arithmetic expression
    @Test public void test1DoesNotCorruptTheLeftOperandOfAnArithmeticExpression() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val ok: Int = 1 + (try { Integer::parseInt("7") } catch _: Exception { -1 })
                val caught: Int = 1 + (try { Integer::parseInt("nope") } catch _: Exception { -1 })
                return ok + "|" + caught
              }
            }
            """, "TryInBinaryArithmetic.on");
        assertSuccess("8|0", result);
    }

    // does not corrupt the left operand of a comparison expression
    @Test public void test2DoesNotCorruptTheLeftOperandOfAComparisonExpression() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val ok: Boolean = 5 < (try { Integer::parseInt("7") } catch _: Exception { -1 })
                val caught: Boolean = 5 < (try { Integer::parseInt("nope") } catch _: Exception { -1 })
                return ok + "|" + caught
              }
            }
            """, "TryInBinaryComparison.on");
        assertSuccess("true|false", result);
    }

    // does not corrupt a Long left operand across a try'd right operand
    @Test public void test3DoesNotCorruptALongLeftOperandAcrossATryDRightOperand() {
        var result = run("""

            import {
              java.lang.Long as JLong;
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val ok: Long = 10L + (try { JLong::parseLong("7") } catch _: Exception { -1L })
                val caught: Long = 10L + (try { JLong::parseLong("nope") } catch _: Exception { -1L })
                return ok + "|" + caught
              }
            }
            """, "TryInBinaryLong.on");
        assertSuccess("17|9", result);
    }

    // preserves left-to-right evaluation order around the spilled left operand
    @Test public void test4PreservesLeftToRightEvaluationOrderAroundTheSpilledLeftOperand() {
        var result = run("""

            class Test {
            public:
              static var log: String = ""

              static def note(tag: String): Int {
                Test::log = Test::log + tag
                return 1
              }

              static def boom(): Int {
                throw new Exception("boom")
              }

              static def main(args: String[]): String {
                val total: Int = Test::note("L") + (try { Test::note("R"); Test::boom() } catch _: Exception { 42 })
                return Test::log + ":" + total
              }
            }
            """, "TryInBinaryOrder.on");
        assertSuccess("LR:43", result);
    }
}
