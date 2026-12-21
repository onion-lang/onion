package onion.compiler.tools;

import org.junit.Test;

/**
 * A foreach loop variable never reassigned in the body is effectively final, so
 * a null / is check smart-casts it (issue #253, aspect 1) — just like an
 * unassigned method parameter. Before, the loop variable was always mutable, so
 * it was never narrowed: `x + 1` on a `List[Int?]` element silently
 * string-concatenated ("101") and `2 * x` reported E0001. A loop variable that
 * IS reassigned in the body stays mutable and is not narrowed.
 */
public class ForeachNullableSmartCastSpec extends ShellTest {

    // smart-casts a nullable-primitive foreach var after a null check (sum)
    @Test public void test1SmartCastsANullablePrimitiveForeachVarAfterANullCheckSum() {
        assertSuccess(40, run("def main(args: String[]): Int { val xs: List[Int?] = [10, null, 30]\n var sum = 0\n foreach x: Int? in xs { if x != null { sum += x } }\n return sum }", "None"));
    }

    // does numeric addition (not string concat) on a narrowed foreach var
    @Test public void test2DoesNumericAdditionNotStringConcatOnANarrowedForeachVar() {
        assertSuccess(11, run("def main(args: String[]): Int { val xs: List[Int?] = [10]\n var r = 0\n foreach x: Int? in xs { if x != null { r = x + 1 } }\n return r }", "None"));
    }

    // allows multiplication with the narrowed foreach var as the right operand
    @Test public void test3AllowsMultiplicationWithTheNarrowedForeachVarAsTheRightOperand() {
        assertSuccess(20, run("def main(args: String[]): Int { val xs: List[Int?] = [10]\n var r = 0\n foreach x: Int? in xs { if x != null { r = 2 * x } }\n return r }", "None"));
    }

    // smart-casts a foreach var by an is-pattern
    @Test public void test4SmartCastsAForeachVarByAnIsPattern() {
        assertSuccess(2, run("def main(args: String[]): Int { val xs: List[Object] = [\"hi\"]\n var r = 0\n foreach o: Object in xs { if o is String { r = (o as String).length() } }\n return r }", "None"));
    }

    // keeps a reassigned foreach loop variable mutable
    @Test public void test5KeepsAReassignedForeachLoopVariableMutable() {
        assertSuccess(60, run("def main(args: String[]): Int { var s = 0\n foreach x: Int in [1, 2, 3] { x = x * 10\n s += x }\n return s }", "None"));
    }
}
