package onion.compiler.tools;

import org.junit.Test;

/**
 * Flow-sensitive smart cast for reassignable `var` locals (issues #288 / #289).
 *
 * A `var` narrows in the then-branch of `if v != null` (and the else of
 * `if v == null`) as long as `v` is not reassigned in the condition; inside the
 * branch the narrowing lasts until `v` is reassigned. A reassignment AFTER the
 * branch does not invalidate the narrowing inside it (#288). For `while ((v = e) != null) { body }`, `v` is
 * non-null at the top of every iteration, so it narrows at the start of the body
 * until reassigned there (#289). A reassignment between the check and the use
 * (in the condition or before the use) keeps `v` non-narrowed (unsafe). The
 * whole-scope effectively-final narrowing of #273 must keep working.
 *
 * Assertions are on Shell.Success/Failure (compile outcome + return value),
 * which are locale-independent — no localized error text.
 */
public class FlowSensitiveVarNarrowingSpec extends ShellTest {
    // ---- #288: reassignment AFTER the guarded branch does not invalidate it ----

    // #288: narrows a var in the then-branch even though it is reassigned later
    @Test public void test1288NarrowsAVarInTheThenBranchEvenThoughItIsReassignedLater() {
        // `s` is reassigned to null AFTER the if, but the use inside the branch is
        // provably safe. Previously E0041 (String? target); now it compiles to 2.
        assertSuccess(2, run("def main(args: String[]): Int { var s: String? = \"hi\"\n" + " var out: Int = -1\n" + " if s != null { out = s.length() }\n" + " s = null\n" + " return out }", "None"));
    }

    // #288: narrows a var in the else-branch of an == null check reassigned later
    @Test public void test2288NarrowsAVarInTheElseBranchOfAnNullCheckReassignedLater() {
        assertSuccess(3, run("def main(args: String[]): Int { var s: String? = \"abc\"\n" + " var out: Int = -1\n" + " if s == null { out = -1 } else { out = s.length() }\n" + " s = null\n" + " return out }", "None"));
    }
    // ---- #289: while ((v = e) != null) narrows v in the loop body ----

    // #289: narrows the assigned var at the top of a while-assign-in-condition body
    @Test public void test3289NarrowsTheAssignedVarAtTheTopOfAWhileAssignInConditionBody() {
        // nextLine yields "aa","bbb","c" then null; sum of lengths is 6.
        assertSuccess(6, run("class Src { public: var i: Int\n var data: String[]\n" + " def this { this.i = 0\n this.data = new String[3]\n data[0] = \"aa\"\n data[1] = \"bbb\"\n data[2] = \"c\" }\n" + " def nextLine(): String? { if i < 3 { var r: String? = data[i]\n i = i + 1\n return r } else { return null } } }\n" + "def main(args: String[]): Int { var src: Src = new Src()\n" + " var line: String? = \"\"\n var total: Int = 0\n" + " while (line = src.nextLine()) != null { total = total + line.length() }\n" + " return total }", "None"));
    }
    // ---- unsafe: reassignment BETWEEN the check and the use stays non-narrowed --

    // #288: a var reassigned to null WITHIN the branch before the use stays rejected
    @Test public void test4288AVarReassignedToNullWITHINTheBranchBeforeTheUseStaysRejected() {
        assertFailure(-1, run("def main(args: String[]): Int { var s: String? = \"hi\"\n" + " if s != null { s = null\n return s.length() }\n" + " return -1 }", "None"));
    }

    // #289: a var reassigned to null in the loop body before the use stays rejected
    @Test public void test5289AVarReassignedToNullInTheLoopBodyBeforeTheUseStaysRejected() {
        assertFailure(-1, run("def next(): String? { return \"x\" }\n" + "def main(args: String[]): Int { var line: String? = \"\"\n" + " while (line = next()) != null { line = null\n return line.length() }\n" + " return -1 }", "None"));
    }

    // an unchecked use of a nullable var is not narrowed (no guarding check)
    @Test public void test6AnUncheckedUseOfANullableVarIsNotNarrowedNoGuardingCheck() {
        // No null check guards the use, so the var stays String? and the call is
        // rejected — a flow narrowing only ever comes from an actual check.
        assertFailure(-1, run("def main(args: String[]): Int { var s: String? = \"hi\"\n" + " return s.length() }", "None"));
    }

    // a var narrowed in the then-branch is NOT narrowed after the branch
    @Test public void test7AVarNarrowedInTheThenBranchIsNOTNarrowedAfterTheBranch() {
        // The narrowing is bounded to the guarded region; the later unchecked use of
        // s stays String? and is rejected even though an earlier branch narrowed it.
        assertFailure(-1, run("def main(args: String[]): Int { var s: String? = \"hi\"\n" + " if s != null { return s.length() }\n" + " return s.length() }", "None"));
    }
    // ---- #273 regression: a never-reassigned var still narrows whole-scope ------

    // #273: a never-reassigned var still narrows after a null check
    @Test public void test8273ANeverReassignedVarStillNarrowsAfterANullCheck() {
        assertSuccess(2, run("def main(args: String[]): Int { var s: String? = \"hi\"\n" + " if s != null { return s.length() }\n" + " return -1 }", "None"));
    }
    // ---- a branch that reassigns the var keeps the narrowing up to the reassignment ----

    // narrows a var in a branch up to the point where the branch reassigns it
    @Test public void test9NarrowsAVarInABranchUpToThePointWhereTheBranchReassignsIt() {
        // The shape Java code takes when it starts a local at null and fills it in a
        // loop. The whole else branch used to lose the narrowing because it assigns
        // `common` further down.
        assertSuccess(2, run("def main(args: String[]): Int { var common: String? = null\n" + " foreach s: String in [\"abc\", \"de\", \"fgh\"] {\n" + "  if common == null { common = s }\n" + "  else { if common.length() > s.length() { common = s } }\n" + " }\n" + " return if common == null { -1 } else { common.length() } }", "None"));
    }

    // a var may be reassigned from its own narrowed value
    @Test public void test10AVarMayBeReassignedFromItsOwnNarrowedValue() {
        assertSuccess(2, run("def main(args: String[]): Int { var s: String? = \" hi \"\n" + " var n: Int = -1\n" + " if s != null { s = s.trim() }\n" + " if s != null { n = s.length() }\n" + " return n }", "None"));
    }

    // a use after a nested branch that reassigns the var is not narrowed
    @Test public void test11AUseAfterANestedBranchThatReassignsTheVarIsNotNarrowed() {
        assertFailure(-1, run("def main(args: String[]): Int { var s: String? = \"hi\"\n" + " if s != null { if args.length == 0 { s = null }\n" + "  return s.length() }\n" + " return -1 }", "None"));
    }

    // a while body does not keep the narrowing past a nested reassignment
    @Test public void test12AWhileBodyDoesNotKeepTheNarrowingPastANestedReassignment() {
        // This compiled and failed at run time with a NullPointerException.
        assertFailure(-1, run("def main(args: String[]): Int { var p: String? = \"a\"\n" + " var n: Int = 0\n" + " while p != null { if args.length == 0 { p = null }\n" + "  n = n + p.length()\n" + "  p = null }\n" + " return n }", "None"));
    }

    // a loop inside the guarded region that reassigns the var is not narrowed
    @Test public void test13ALoopInsideTheGuardedRegionThatReassignsTheVarIsNotNarrowed() {
        // The second pass of the inner loop runs after `p = null`.
        assertFailure(-1, run("def main(args: String[]): Int { var p: String? = \"a\"\n" + " var n: Int = 0\n" + " if p != null { var i: Int = 0\n" + "  while i < 2 { n = n + p.length(); p = null; i = i + 1 } }\n" + " return n }", "None"));
    }
}
