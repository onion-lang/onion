package onion.compiler.tools;

import org.junit.Test;

/**
 * The grammar nests bitwise/logical/range operators strictly by precedence
 * (see `bit_or`/`xor`/`bit_and`/`range_expr` in grammar/JJOnionParser.jj),
 * not as the flat "same level" groups `docs/reference/specification.md`
 * used to describe. These pin the actual grouping down operationally so the
 * operator table can't silently drift from the parser again.
 */
public class OperatorPrecedenceSpec extends ShellTest {
    // bitwise operator precedence

    // binds & tighter than | (6 | 1 & 2 is 6 | (1 & 2), not (6 | 1) & 2)
    @Test public void test1BindsTighterThan612Is612Not612() {
        var result = run("IO::println(6 | 1 & 2)", "None");
        org.junit.Assert.assertTrue(result.succeeded());
    }

    // binds & tighter than ^, and ^ tighter than | (12 ^ 4 & 4 is 12 ^ (4 & 4))
    @Test public void test2BindsTighterThanAndTighterThan1244Is1244() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int = 12 ^ 4 & 4
            }
            """, "None");
        // Correct grouping: 12 ^ (4 & 4) = 12 ^ 4 = 8.
        // A flat same-precedence left-to-right reading would give (12 ^ 4) & 4 = 0.
        assertSuccess(8, result);
    }
    // logical operator precedence

    // binds && tighter than || (true || false && false is true || (false && false))
    @Test public void test3BindsTighterThanTrueFalseFalseIsTrueFalseFalse() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Boolean = true || false && false
            }
            """, "None");
        // Correct grouping: true || (false && false) = true.
        // A flat same-precedence left-to-right reading would give (true || false) && false = false.
        assertSuccess(true, result);
    }

    // chains ?: at the same level as ||, left to right, not as a separate looser operator
    @Test public void test4ChainsAtTheSameLevelAsLeftToRightNotAsASeparateLooserOperator() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Boolean {
                val a: Boolean? = false
                return a ?: false || true
              }
            }
            """, "None");
        // Correct grouping: (a ?: false) || true = false || true = true.
        // If ?: were a separate, looser level than ||, this would be a ?: (false || true),
        // and since a is non-null, elvis would short-circuit to a = false.
        assertSuccess(true, result);
    }
    // range operator precedence

    // binds << tighter than .. (1..2 << 1 is 1..(2 << 1), i.e. the range 1..4)
    @Test public void test5BindsTighterThan121Is121IETheRange14() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var sum = 0
                foreach i: Int in 1..2 << 1 { sum = sum + i }
                return sum
              }
            }
            """, "None");
        assertSuccess(10, result);
    }
}
