package onion.compiler.tools;

import org.junit.Test;

/**
 * The right operand of `*`, `/`, `%` may be a unary-prefixed expression, so
 * `7 * -3`, `7 / -3`, and `7 % -3` parse (they used to be syntax errors; only the
 * additive operators accepted a unary-minus operand). Left-associativity and
 * precedence are unchanged.
 */
public class UnaryMultiplicativeOperandSpec extends ShellTest {

    // parses a negative right operand of %
    @Test public void test1ParsesANegativeRightOperandOf() {
        assertSuccess(1, run("def main(args: String[]): Int { return 7 % -3 }", "None"));
    }

    // parses a negative right operand of * and /
    @Test public void test2ParsesANegativeRightOperandOfAnd() {
        assertSuccess(-21, run("def main(args: String[]): Int { return 7 * -3 }", "None"));
        assertSuccess(-2, run("def main(args: String[]): Int { return 7 / -3 }", "None"));
    }

    // keeps * / % left-associative
    @Test public void test3KeepsLeftAssociative() {
        assertSuccess(5, run("def main(args: String[]): Int { return 100 / 10 / 2 }", "None"));
        assertSuccess(2, run("def main(args: String[]): Int { return 20 % 7 % 4 }", "None"));
    }

    // keeps multiplicative-over-additive precedence
    @Test public void test4KeepsMultiplicativeOverAdditivePrecedence() {
        assertSuccess(14, run("def main(args: String[]): Int { return 2 + 3 * 4 }", "None"));
    }
}
