package onion.compiler.tools;

import org.junit.Test;

/**
 * A reassignable `var` narrowed by the left operand of `&&` is non-null in the
 * right operand too — the common `while (p != null && p.method())` loop (issue
 * #294). A var used in `&&` without a preceding null check is still rejected.
 */
public class AndOperandVarNarrowSpec extends ShellTest {

    // narrows a reassignable var in the && right operand of a while
    @Test public void test1NarrowsAReassignableVarInTheRightOperandOfAWhile() {
        assertSuccess(3, run("def main(args: String[]): Int { var p: String? = \"abc\"\n var n = 0\n while p != null && p.length() > n { n = n + 1\n if n >= 3 { p = null } }\n return n }", "None"));
    }

    // narrows a reassignable var in the && right operand of an if
    @Test public void test2NarrowsAReassignableVarInTheRightOperandOfAnIf() {
        assertSuccess(2, run("def main(args: String[]): Int { var p: String? = \"hi\"\n if p != null && p.length() > 0 { return p.length() }\n return -1 }", "None"));
    }

    // still rejects a var used in && without a null check
    @Test public void test3StillRejectsAVarUsedInWithoutANullCheck() {
        assertFailure(-1, run("def main(args: String[]): void { var p: String? = \"hi\"\n var n = 0\n while n < 3 && p.length() > 0 { n = n + 1 } }", "None"));
    }
}
