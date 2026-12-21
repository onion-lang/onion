package onion.compiler.tools;

import org.junit.Test;

/** `w2[B, T extends B]` accepts a caller's own `X` and `Y extends X` (#2987). */
public class ChainedBoundCallerVariablesSpec extends ShellTest {
    // a chained-bound generic called with the caller's own type variables

    // compiles and runs
    @Test public void test1CompilesAndRuns() {
        var r = run("""
            def w2[B, T extends B](b: B, t: T): B = t
            def outer[X, Y extends X](x: X, y: Y): X = w2(x, y)
            def main(args: String[]): Int { val s: String = outer("q", "ab"); return s.length() }\
            """, "None");
        assertSuccess(2, r);
    }

    // still rejects an unrelated argument for T
    @Test public void test2StillRejectsAnUnrelatedArgumentForT() {
        var r = run("""
            def w2[B, T extends B](b: B, t: T): B = t
            def outer[X, Z](x: X, z: Z): X = w2(x, z)
            def main(args: String[]): Int { return 0 }\
            """, "None");
        assertFailure(-1, r);
    }
}
