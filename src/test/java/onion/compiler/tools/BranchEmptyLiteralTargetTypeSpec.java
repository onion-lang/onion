package onion.compiler.tools;

import org.junit.Test;

/**
 * An empty collection literal (`[]` / `[:]`) in an `if`/`else` or `select`
 * BRANCH is target-typed from the expected result type (issue #300). Previously
 * the empty literal there erased to `Object`, so the branch join (`Object` vs
 * `List[Int]`) failed with E0000. The expected type is now threaded into each
 * branch, mirroring argument and block-trailing positions. When no expected type
 * is present, branch typing is unchanged (a plain `if b { 1 } else { 2 }` still
 * infers `Int`), and a genuine branch type mismatch is still an error.
 */
public class BranchEmptyLiteralTargetTypeSpec extends ShellTest {
    // empty literal in if/else and select branches

    // if/else method-body: empty list branch target-types
    @Test public void test1IfElseMethodBodyEmptyListBranchTargetTypes() {
        assertSuccess(0, run("def f(b: Boolean): List[Int] = if b { [] } else { [1] }\n" + "def main(args: String[]): Int { return f(true).size() }", "None"));
        assertSuccess(1, run("def f(b: Boolean): List[Int] = if b { [] } else { [1] }\n" + "def main(args: String[]): Int { return f(false).size() }", "None"));
    }

    // select method-body: empty list branch target-types
    @Test public void test2SelectMethodBodyEmptyListBranchTargetTypes() {
        assertSuccess(0, run("def g(n: Int): List[Int] = select n {\n  case 0: []\n  else: [1]\n}\n" + "def main(args: String[]): Int { return g(0).size() }", "None"));
        assertSuccess(1, run("def g(n: Int): List[Int] = select n {\n  case 0: []\n  else: [1]\n}\n" + "def main(args: String[]): Int { return g(9).size() }", "None"));
    }

    // if/else: empty map branch target-types
    @Test public void test3IfElseEmptyMapBranchTargetTypes() {
        assertSuccess(0, run("def h(b: Boolean): Map[String, Int] = if b { [:] } else { [\"a\": 1] }\n" + "def main(args: String[]): Int { return h(true).size() }", "None"));
        assertSuccess(1, run("def h(b: Boolean): Map[String, Int] = if b { [:] } else { [\"a\": 1] }\n" + "def main(args: String[]): Int { return h(false).size() }", "None"));
    }

    // else-if chain: empty branch target-types
    @Test public void test4ElseIfChainEmptyBranchTargetTypes() {
        assertSuccess(0, run("def f(n: Int): List[Int] = if n == 0 { [] } else if n == 1 { [1] } else { [1, 2] }\n" + "def main(args: String[]): Int { return f(0).size() }", "None"));
        assertSuccess(2, run("def f(n: Int): List[Int] = if n == 0 { [] } else if n == 1 { [1] } else { [1, 2] }\n" + "def main(args: String[]): Int { return f(5).size() }", "None"));
    }

    // val-annotated if/else: empty branch target-types
    @Test public void test5ValAnnotatedIfElseEmptyBranchTargetTypes() {
        assertSuccess(0, run("def main(args: String[]): Int { val o: List[Int] = if true { [] } else { [1] }\n return o.size() }", "None"));
    }

    // a range value from the non-empty branch is usable (a..b)
    @Test public void test6ARangeValueFromTheNonEmptyBranchIsUsableAB() {
        assertSuccess(6, run("def f(b: Boolean): List[Int] = if b { [] } else { [1, 2, 3] }\n" + "def main(args: String[]): Int {\n" + "  var total: Int = 0\n" + "  foreach i: Int in 0..2 { total = total + f(false).get(i) }\n" + "  return total\n}", "None"));
    }

    // no expected type still infers Int (behaviour unchanged)
    @Test public void test7NoExpectedTypeStillInfersIntBehaviourUnchanged() {
        assertSuccess(11, run("def main(args: String[]): Int { val x = if true { 1 } else { 2 }\n return x + 10 }", "None"));
    }

    // a genuine branch type mismatch is still an error
    @Test public void test8AGenuineBranchTypeMismatchIsStillAnError() {
        assertFailure(-1, run("def f(b: Boolean): List[Int] = if b { \"hello\" } else { [1] }\n" + "def main(args: String[]): Int { return f(true).size() }", "None"));
    }

    // statement-position select with mixed value/void branches still works (#297)
    @Test public void test9StatementPositionSelectWithMixedValueVoidBranchesStillWorks297() {
        assertSuccess(0, run("def f(n: Int): void {\n" + "  select n {\n" + "    case 0: IO::println(\"zero\")\n" + "    case 1: 42\n" + "    else: IO::println(\"other\")\n" + "  }\n}\n" + "def main(args: String[]): Int { f(0)\n f(1)\n f(2)\n return 0 }", "None"));
    }

    // exhaustive sealed select still type-checks
    @Test public void test10ExhaustiveSealedSelectStillTypeChecks() {
        assertSuccess(13, run("sealed interface Shape\nrecord Circle(r: Int) conforms Shape\nrecord Square(s: Int) conforms Shape\n" + "def area(sh: Shape): Int = select sh {\n" + "  case c is Circle: c.r() * c.r()\n" + "  case s is Square: s.s() * s.s()\n}\n" + "def main(args: String[]): Int { return area(new Circle(2)) + area(new Square(3)) }", "None"));
    }

    // non-exhaustive sealed select is still rejected (E0042)
    @Test public void test11NonExhaustiveSealedSelectIsStillRejectedE0042() {
        assertFailure(-1, run("sealed interface Shape\nrecord Circle(r: Int) conforms Shape\nrecord Square(s: Int) conforms Shape\n" + "def area(sh: Shape): Int = select sh {\n  case c is Circle: c.r()\n}\n" + "def main(args: String[]): Int { return area(new Circle(2)) }", "None"));
    }
}
