package onion.compiler.tools;

import org.junit.Test;

/**
 * Indexed assignment on a Map uses `put`, so `m[k] = v` and `m[k] += v` work
 * (List/array indexed assignment continues to use `set`).
 */
public class MapIndexAssignmentSpec extends ShellTest {
    // map indexed assignment

    // assigns and inserts via m[k] = v
    @Test public void test1AssignsAndInsertsViaMKV() {
        var r = run("""
            def main(args: String[]): Int {
              val m = ["a": 1]
              m["a"] = 5
              m["b"] = 9
              return m.get("a") + m.get("b")
            }\
            """, "None");
        assertSuccess(14, r);
    }

    // supports compound assignment m[k] += v
    @Test public void test2SupportsCompoundAssignmentMKV() {
        var r = run("""
            def main(args: String[]): Int {
              val m = ["a": 1]
              m["a"] += 5
              return m.get("a")
            }\
            """, "None");
        assertSuccess(6, r);
    }

    // still uses set for List indexed assignment
    @Test public void test3StillUsesSetForListIndexedAssignment() {
        var r = run("""
            def main(args: String[]): Int {
              val xs = [10, 20]
              xs[1] = 99
              xs[0] += 5
              return xs[0] + xs[1]
            }\
            """, "None");
        assertSuccess(114, r);
    }
}
