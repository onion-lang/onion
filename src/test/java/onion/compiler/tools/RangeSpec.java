package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for range literals a..b / a..<b (issue #121), desugared to
 * onion.Range (Iterable[Integer]).
 */
public class RangeSpec extends ShellTest {
    // Range equality (#3068)

    // compares ranges by the values they produce
    @Test public void test1ComparesRangesByTheValuesTheyProduce() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val same = (1..3) == (1..3)
                val inclusiveVsExclusive = (1..3) == (1..<4)
                val differ = (1..3) == (1..4)
                val empties = (5..1) == (2..<2)
                val hashes = (1..3).hashCode() == (1..<4).hashCode()
                return "" + same + inclusiveVsExclusive + differ + empties + hashes
              }
            }
            """, "RangeEquality.on");
        assertSuccess("truetruefalsetruetrue", result);
    }
    // Range literals

    // iterates an inclusive range
    @Test public void test2IteratesAnInclusiveRange() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var sum = 0
                foreach i: Int in 1..5 { sum += i }
                return sum
              }
            }
            """, "InclusiveRange.on");
        assertSuccess(15, result);
    }

    // iterates an exclusive range
    @Test public void test3IteratesAnExclusiveRange() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                var s = ""
                foreach i: Int in 0..<3 { s = s + i }
                return s
              }
            }
            """, "ExclusiveRange.on");
        assertSuccess("012", result);
    }

    // supports expression endpoints for index iteration
    @Test public void test4SupportsExpressionEndpointsForIndexIteration() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val xs = [10, 20, 30]
                var total = 0
                foreach i: Int in 0..<xs.size() { total += xs[i] }
                return total
              }
            }
            """, "RangeIndexIteration.on");
        assertSuccess(60, result);
    }

    // is a first-class value with size and contains
    @Test public void test5IsAFirstClassValueWithSizeAndContains() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val r = 2..4
                return r.size() + ":" + r.contains(3) + ":" + r.contains(5)
              }
            }
            """, "RangeValue.on");
        assertSuccess("3:true:false", result);
    }

    // treats a descending range as empty
    @Test public void test6TreatsADescendingRangeAsEmpty() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var count = 0
                foreach i: Int in 5..1 { count += 1 }
                return count
              }
            }
            """, "EmptyRange.on");
        assertSuccess(0, result);
    }

    // pipelines through toList
    @Test public void test7PipelinesThroughToList() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val sum = (1..100).toList().fold(0) { a, x -> (a as Int) + (x as Int) }
                return (sum as Int)
              }
            }
            """, "RangePipeline.on");
        assertSuccess(5050, result);
    }

    // does not break floating point literals
    @Test public void test8DoesNotBreakFloatingPointLiterals() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val d = 1.5 + 0.5
                val e = 2.0
                return "" + (d == e)
              }
            }
            """, "FloatStillWorks.on");
        assertSuccess("true", result);
    }
    // ranges at the Int limits

    // keeps the last value of an inclusive range ending at Int.MAX_VALUE
    @Test public void test9KeepsTheLastValueOfAnInclusiveRangeEndingAtIntMAXVALUE() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val r = 2147483646..2147483647
                return "" + r.size + " " + r.toList()
              }
            }
            """, "RangeIntMax.on");
        assertSuccess("2 [2147483646, 2147483647]", result);
    }

    // never reports a negative size for a range wider than Int.MAX_VALUE
    @Test public void test10NeverReportsANegativeSizeForARangeWiderThanIntMAXVALUE() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Boolean {
                val r = -2000000000..2000000000
                return r.size > 0 && !r.isEmpty
              }
            }
            """, "RangeWide.on");
        assertSuccess(true, result);
    }
}
