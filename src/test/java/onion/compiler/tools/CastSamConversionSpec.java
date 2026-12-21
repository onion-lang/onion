package onion.compiler.tools;

import org.junit.Test;

/**
 * A lambda cast to a functional interface with `as` is SAM-converted, e.g.
 * `(() -> ...) as Runnable`.
 */
public class CastSamConversionSpec extends ShellTest {
    // SAM conversion in an as-cast

    // casts a zero-arg lambda to Runnable
    @Test public void test1CastsAZeroArgLambdaToRunnable() {
        var r = run("""

            def main(args: String[]): String {
              val r = (() -> { IO::println("ran") }) as Runnable
              r.run()
              return "ok"
            }
            """, "None");
        assertSuccess("ok", r);
    }

    // casts a two-arg lambda to Comparator and uses it
    @Test public void test2CastsATwoArgLambdaToComparatorAndUsesIt() {
        var r = run("""

            import { java.util.ArrayList; java.util.Collections; java.util.Comparator; }
            def main(args: String[]): Int {
              val xs: ArrayList[Int] = new ArrayList[Int]
              xs.add(3); xs.add(1); xs.add(2)
              val c = ((a: Int, b: Int) -> a - b) as Comparator[Int]
              Collections::sort(xs, c)
              return xs.get(0)
            }
            """, "None");
        assertSuccess(1, r);
    }
}
