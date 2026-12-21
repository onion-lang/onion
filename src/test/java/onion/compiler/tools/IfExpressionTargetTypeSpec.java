package onion.compiler.tools;

import org.junit.Test;

/**
 * An if-expression target-types to the expected type: when its branches are
 * distinct subtypes (or a value and null) whose join is wider than the expected
 * type but each branch fits it, the expression adopts the expected type instead of
 * producing an unassignable join.
 */
public class IfExpressionTargetTypeSpec extends ShellTest {
    private static final String decls = "sealed interface Event\nrecord Click(x: Int) conforms Event\nrecord Key(c: Int) conforms Event\n";

    // adopts the expected supertype for mixed-subtype branches
    @Test public void test1AdoptsTheExpectedSupertypeForMixedSubtypeBranches() {
        assertSuccess("click1", run(decls + "def main(args: String[]): String { val e: Event = if true { new Click(1) } else { new Key(2) }\n return select e { case Click(x): \"click\" + x\n case Key(c): \"key\" + c } }", "None"));
    }

    // adopts a nullable expected type for a value/null pair
    @Test public void test2AdoptsANullableExpectedTypeForAValueNullPair() {
        assertSuccess("n", run("def main(args: String[]): String { val x: String? = if false { \"a\" } else { null }\n return x ?: \"n\" }", "None"));
    }

    // still infers a common type with no expected type
    @Test public void test3StillInfersACommonTypeWithNoExpectedType() {
        assertSuccess(11, run("def main(args: String[]): Int { val x = if true { 1 } else { 2 }\n return x + 10 }", "None"));
    }

    // still works as a method body expression
    @Test public void test4StillWorksAsAMethodBodyExpression() {
        assertSuccess(1, run("def f(b: Boolean): Int = if b { 1 } else { 2 }\ndef main(args: String[]): Int { return f(true) }", "None"));
    }
}
