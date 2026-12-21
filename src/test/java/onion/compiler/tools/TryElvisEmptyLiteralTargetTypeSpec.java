package onion.compiler.tools;

import org.junit.Test;

/**
 * An empty collection literal (`[]` / `[:]`) in a `try`/`catch`/`finally` branch
 * or as the right (fallback) operand of the elvis operator `?:` is target-typed
 * from the expected result type (issue #301, the same class of gap as #300 which
 * covered if/else and select branches). Previously the empty literal there erased
 * to `Object`, so the try-branch join failed with E0000 and the elvis failed with
 * E0001. The expected type is now threaded into the try body, each catch body, and
 * the elvis right operand, mirroring argument and block-trailing positions. When no
 * expected type is present, typing is unchanged, and a genuine type mismatch is
 * still an error. Locale-independent: asserts only on Shell.Success values / codes.
 */
public class TryElvisEmptyLiteralTargetTypeSpec extends ShellTest {
    // empty literal in try/catch/finally branches and elvis right operand

    // try/catch: empty list in try branch target-types (a)
    @Test public void test1TryCatchEmptyListInTryBranchTargetTypesA() {
        assertSuccess(0, run("def f(): List[Int] = try { [] } catch e: Exception { [1] }\n" + "def main(args: String[]): Int { return f().size() }", "None"));
    }

    // try/catch: empty list in catch branch target-types
    @Test public void test2TryCatchEmptyListInCatchBranchTargetTypes() {
        // The try body succeeds, so the try value (size 1) is returned; the empty
        // catch branch still had to type-check against List[Int] for this to compile.
        assertSuccess(1, run("def f(): List[Int] = try { [1] } catch e: Exception { [] }\n" + "def main(args: String[]): Int { return f().size() }", "None"));
    }

    // try/catch/finally: empty branch target-types with a finally block (b)
    @Test public void test3TryCatchFinallyEmptyBranchTargetTypesWithAFinallyBlockB() {
        assertSuccess(0, run("def f(): List[Int] = try { [] } catch e: Exception { [1] } finally { IO::println(\"fin\") }\n" + "def main(args: String[]): Int { return f().size() }", "None"));
    }

    // try/catch: empty map branch target-types
    @Test public void test4TryCatchEmptyMapBranchTargetTypes() {
        assertSuccess(0, run("def f(): Map[String, Int] = try { [:] } catch e: Exception { [\"a\": 1] }\n" + "def main(args: String[]): Int { return f().size() }", "None"));
    }

    // elvis: empty list right operand target-types (c)
    @Test public void test5ElvisEmptyListRightOperandTargetTypesC() {
        assertSuccess(0, run("def f(o: List[Int]?): List[Int] = o ?: []\n" + "def main(args: String[]): Int { return f(null).size() }", "None"));
    }

    // elvis: empty map right operand target-types
    @Test public void test6ElvisEmptyMapRightOperandTargetTypes() {
        assertSuccess(0, run("def f(o: Map[String, Int]?): Map[String, Int] = o ?: [:]\n" + "def main(args: String[]): Int { return f(null).size() }", "None"));
    }

    // elvis: non-empty list fallback still works (d)
    @Test public void test7ElvisNonEmptyListFallbackStillWorksD() {
        assertSuccess(1, run("def f(o: List[Int]?): List[Int] = o ?: [1]\n" + "def main(args: String[]): Int { return f(null).size() }", "None"));
        // present value bypasses the fallback
        assertSuccess(2, run("def f(o: List[Int]?): List[Int] = o ?: [1]\n" + "def main(args: String[]): Int { return f([9, 8]).size() }", "None"));
    }

    // elvis: primitive fallback still works (x ?: 0)
    @Test public void test8ElvisPrimitiveFallbackStillWorksX0() {
        assertSuccess(0, run("def f(o: Int?): Int = o ?: 0\n" + "def main(args: String[]): Int { return f(null) }", "None"));
        assertSuccess(7, run("def f(o: Int?): Int = o ?: 0\n" + "def main(args: String[]): Int { return f(7) }", "None"));
    }

    // elvis: string fallback still works (s ?: \"\")
    @Test public void test9ElvisStringFallbackStillWorksS() {
        assertSuccess(0, run("def f(s: String?): String = s ?: \"\"\n" + "def main(args: String[]): Int { return f(null).length() }", "None"));
    }

    // chained elvis with empty fallback target-types (a ?: b ?: [])
    @Test public void test10ChainedElvisWithEmptyFallbackTargetTypesAB() {
        assertSuccess(0, run("def f(a: List[Int]?, b: List[Int]?): List[Int] = a ?: b ?: []\n" + "def main(args: String[]): Int { return f(null, null).size() }", "None"));
    }

    // try-with-resources still works (e)
    @Test public void test11TryWithResourcesStillWorksE() {
        assertSuccess(42, run("class R conforms java.lang.AutoCloseable {\n" + "public:\n" + "  def this { }\n" + "  def close(): void { }\n" + "  def value(): Int { return 42 }\n" + "}\n" + "def main(args: String[]): Int {\n" + "  try (val r = new R()) { return r.value() }\n}", "None"));
    }

    // multi-catch with empty catch branch target-types (e)
    @Test public void test12MultiCatchWithEmptyCatchBranchTargetTypesE() {
        // try body succeeds -> returns the try value (size 1); the empty multi-catch
        // branch still type-checks against List[Int].
        assertSuccess(1, run("def f(): List[Int] = try { [1] } catch e: RuntimeException | IllegalStateException { [] }\n" + "def main(args: String[]): Int { return f().size() }", "None"));
    }

    // a genuine try-branch type mismatch is still an error (f)
    @Test public void test13AGenuineTryBranchTypeMismatchIsStillAnErrorF() {
        assertFailure(-1, run("def f(): List[Int] = try { \"hello\" } catch e: Exception { [1] }\n" + "def main(args: String[]): Int { return f().size() }", "None"));
    }

    // a genuine elvis type mismatch is still an error
    @Test public void test14AGenuineElvisTypeMismatchIsStillAnError() {
        assertFailure(-1, run("def f(o: List[Int]?): List[String] = o ?: [\"a\"]\n" + "def main(args: String[]): Int { return 0 }", "None"));
    }

    // no expected type: elvis fallback typing unchanged
    @Test public void test15NoExpectedTypeElvisFallbackTypingUnchanged() {
        assertSuccess(5, run("def main(args: String[]): Int { val o: Int? = null\n val x = o ?: 5\n return x }", "None"));
    }
}
