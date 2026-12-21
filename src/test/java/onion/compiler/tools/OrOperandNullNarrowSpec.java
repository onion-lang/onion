package onion.compiler.tools;

import org.junit.Test;

/**
 * Null narrowing through `||`, the De Morgan dual of the `&&` narrowing (#294).
 *
 * In `a || b` the right operand `b` is only evaluated when `a` is false, so if
 * `a` is `x == null` then `x != null` holds while typing `b`. Likewise after a
 * `if x == null || cond { return }` guard, the fall-through implies `x != null`
 * (issue #302). Soundness: `x != null || ...` must NOT narrow x in the right
 * operand (there x could still be null).
 */
public class OrOperandNullNarrowSpec extends ShellTest {
    // (a) right operand of || is narrowed by a `x == null` left operand

    // narrows a null-checked value in the || right operand
    @Test public void test1NarrowsANullCheckedValueInTheRightOperand() {
        assertSuccess(false, run("def f(x: String?): Boolean = x == null || x.length() == 0\n" + "def main(args: String[]): Boolean { return f(\"hi\") }", "None"));
    }
    // (b) the ||-guard fall-through narrows x to non-null

    // narrows x to non-null after a ||-guard that returns
    @Test public void test2NarrowsXToNonNullAfterAGuardThatReturns() {
        assertSuccess(2, run("def g(x: String?): Int {\n" + "  if x == null || x.length() == 0 { return -1 }\n" + "  return x.length()\n" + "}\n" + "def main(args: String[]): Int { return g(\"hi\") }", "None"));
    }
    // (b') a three-operand ||-guard still narrows the null-checked value

    // narrows through a chained ||-guard with an extra condition
    @Test public void test3NarrowsThroughAChainedGuardWithAnExtraCondition() {
        assertSuccess(3, run("def g(x: String?, flag: Boolean): Int {\n" + "  if x == null || flag || x.length() == 0 { return -1 }\n" + "  return x.length()\n" + "}\n" + "def main(args: String[]): Int { return g(\"abc\", false) }", "None"));
    }
    // (c) && narrowing (#294) is unaffected

    // still narrows in the && right operand
    @Test public void test4StillNarrowsInTheRightOperand() {
        assertSuccess(true, run("def f(x: String?): Boolean = x != null && x.length() == 0\n" + "def main(args: String[]): Boolean { return f(\"\") }", "None"));
    }
    // (d) SOUNDNESS: `x != null || ...` must NOT narrow x (x may be null there)

    // does NOT narrow x in the || right operand when the left is x != null
    @Test public void test5DoesNOTNarrowXInTheRightOperandWhenTheLeftIsXNull() {
        assertFailure(-1, run("def h(x: String?): Boolean = x != null || x.length() == 0\n" + "def main(args: String[]): Boolean { return h(\"hi\") }", "None"));
    }
    // (d') SOUNDNESS: a `(x == null && cond)` left operand of || does NOT narrow
    // (its falseness does not imply x is non-null)

    // does NOT narrow x when the || left operand is (x == null && cond)
    @Test public void test6DoesNOTNarrowXWhenTheLeftOperandIsXNullCond() {
        assertFailure(-1, run("def g(x: String?, flag: Boolean): Boolean = (x == null && flag) || x.length() == 0\n" + "def main(args: String[]): Boolean { return g(\"a\", false) }", "None"));
    }
    // (e) plain `if x != null { }` and early-return still work

    // still narrows in a plain if x != null block
    @Test public void test7StillNarrowsInAPlainIfXNullBlock() {
        assertSuccess(3, run("def f(x: String?): Int {\n" + "  if x != null { return x.length() }\n" + "  return -1\n" + "}\n" + "def main(args: String[]): Int { return f(\"abc\") }", "None"));
    }
}
