package onion.compiler.tools;

import org.junit.Test;

/**
 * `++`/`--` work on every numeric lvalue. A Long/Double/Float local or field used
 * to crash codegen (I0000) because the literal 1 was an int; the increment now
 * matches the operand type. Array elements (`a[i]++`) are also supported and
 * evaluate the index once.
 */
public class IncrementDecrementSpec extends ShellTest {

    // increments a Long local (previously crashed)
    @Test public void test1IncrementsALongLocalPreviouslyCrashed() {
        assertSuccess(7L, run("def main(args: String[]): Long { var x = 5L\n x++\n x++\n return x }", "None"));
    }

    // decrements a Double local (previously crashed)
    @Test public void test2DecrementsADoubleLocalPreviouslyCrashed() {
        assertSuccess(4.0, run("def main(args: String[]): Double { var d = 5.0\n d--\n return d }", "None"));
    }

    // increments a Long field (previously crashed)
    @Test public void test3IncrementsALongFieldPreviouslyCrashed() {
        assertSuccess(11L, run("class C { public: var big: Long = 10L\n def this{} }\ndef main(args: String[]): Long { val c = new C()\n c.big++\n return c.big }", "None"));
    }

    // increments an array element
    @Test public void test4IncrementsAnArrayElement() {
        assertSuccess(6, run("def main(args: String[]): Int { val a = new Int[1]\n a[0] = 5\n a[0]++\n return a[0] }", "None"));
    }

    // post-increment yields the old element value
    @Test public void test5PostIncrementYieldsTheOldElementValue() {
        assertSuccess("10,11", run("def main(args: String[]): String { val a = new Int[1]\n a[0] = 10\n val old = a[0]++\n return old + \",\" + a[0] }", "None"));
    }

    // evaluates a side-effecting array index only once
    @Test public void test6EvaluatesASideEffectingArrayIndexOnlyOnce() {
        assertSuccess("1,6", run("class Log { public: static var n: Int = 0 }\ndef idx(): Int { Log::n = Log::n + 1\n return 0 }\ndef main(args: String[]): String { val a = new Int[1]\n a[0] = 5\n a[idx()]++\n return Log::n + \",\" + a[0] }", "None"));
    }

    // still increments an Int local
    @Test public void test7StillIncrementsAnIntLocal() {
        assertSuccess(6, run("def main(args: String[]): Int { var x = 5\n x++\n return x }", "None"));
    }
}
