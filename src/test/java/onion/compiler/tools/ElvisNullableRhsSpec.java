package onion.compiler.tools;

import org.junit.Test;

/**
 * The elvis operator `?:` accepts a nullable right operand: `a ?: b` where both
 * are `T?` yields `T?`, which also makes the chained `a ?: b ?: c` idiom work.
 */
public class ElvisNullableRhsSpec extends ShellTest {
    // elvis with a nullable right operand

    // returns the fallback when the left is null (both nullable)
    @Test public void test1ReturnsTheFallbackWhenTheLeftIsNullBothNullable() {
        var r = run("""
            def main(args: String[]): String {
              val a: String? = null
              val b: String? = "B"
              val r: String? = a ?: b
              return r!!
            }\
            """, "None");
        assertSuccess("B", r);
    }

    // returns the left when it is non-null (both nullable)
    @Test public void test2ReturnsTheLeftWhenItIsNonNullBothNullable() {
        var r = run("""
            def main(args: String[]): String {
              val a: String? = "A"
              val b: String? = null
              return (a ?: b)!!
            }\
            """, "None");
        assertSuccess("A", r);
    }

    // supports a right-associative chain of nullable fallbacks
    @Test public void test3SupportsARightAssociativeChainOfNullableFallbacks() {
        var r = run("""
            def main(args: String[]): String {
              val a: String? = null
              val b: String? = null
              return a ?: (b ?: "X")
            }\
            """, "None");
        assertSuccess("X", r);
    }

    // still yields a non-null result with a non-null fallback
    @Test public void test4StillYieldsANonNullResultWithANonNullFallback() {
        var r = run("""
            def main(args: String[]): String {
              val a: String? = null
              val r: String = a ?: "def"
              return r
            }\
            """, "None");
        assertSuccess("def", r);
    }

    // works for nullable primitives
    @Test public void test5WorksForNullablePrimitives() {
        var r = run("""
            def main(args: String[]): Int {
              val n: Int? = null
              val m: Int? = 7
              return (n ?: m)!!
            }\
            """, "None");
        assertSuccess(7, r);
    }
}
