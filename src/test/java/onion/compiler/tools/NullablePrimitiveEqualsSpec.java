package onion.compiler.tools;

import org.junit.Test;

/**
 * A nullable primitive compares by value against a plain primitive with `==`
 * (`Int? == Int`), symmetric with `String? == String`. It used to be rejected with
 * E0001 because one operand was primitive and the other was not.
 */
public class NullablePrimitiveEqualsSpec extends ShellTest {

    // compares a nullable primitive to a primitive
    @Test public void test1ComparesANullablePrimitiveToAPrimitive() {
        assertSuccess(true, run("def main(args: String[]): Boolean { val n: Int? = 5\n return n == 5 }", "None"));
    }

    // is symmetric
    @Test public void test2IsSymmetric() {
        assertSuccess(true, run("def main(args: String[]): Boolean { val n: Int? = 5\n return 5 == n }", "None"));
    }

    // is false when the nullable side is null
    @Test public void test3IsFalseWhenTheNullableSideIsNull() {
        assertSuccess(false, run("def main(args: String[]): Boolean { val n: Int? = null\n return n == 3 }", "None"));
    }
}
