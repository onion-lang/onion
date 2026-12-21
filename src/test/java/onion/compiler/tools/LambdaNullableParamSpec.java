package onion.compiler.tools;

import org.junit.Test;

/** `(k, v: Int?) -> ...` takes the null Java passes to `Map.compute`; an un-annotated parameter is unchanged (#3304). */
public class LambdaNullableParamSpec extends ShellTest {
    // a lambda parameter annotated Int?

    // counts with Map.compute, null for an absent key and the old value after
    @Test public void test1CountsWithMapComputeNullForAnAbsentKeyAndTheOldValueAfter() {
        var r = run("""
            import { java.util.HashMap }
            def main(args: String[]): String {
              val m: HashMap[String, Int] = new HashMap[String, Int]()
              m.compute("b", (k, v: Int?) -> if v == null { 1 } else { v + 1 })
              m.compute("b", (k, v: Int?) -> if v == null { 1 } else { v + 1 })
              return "" + m
            }\
            """, "None");
        assertSuccess("{b=2}", r);
    }

    // leaves an un-annotated parameter unboxed
    @Test public void test2LeavesAnUnAnnotatedParameterUnboxed() {
        var r = run("""
            import { java.util.ArrayList }
            def main(args: String[]): Int {
              val xs = new ArrayList[Int]()
              xs.add(1); xs.add(5); xs.add(9)
              xs.removeIf(x -> x > 3)
              return xs.size
            }\
            """, "None");
        assertSuccess(1, r);
    }

    // is still an error against a primitive slot
    @Test public void test3IsStillAnErrorAgainstAPrimitiveSlot() {
        var r = run("""
            import { java.util.function.IntPredicate }
            def main(args: String[]): Int {
              val p: IntPredicate = (x: Int?) -> true
              return 0
            }\
            """, "None");
        assertFailure(-1, r);
    }
}
