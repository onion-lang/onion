package onion.compiler.tools;

import org.junit.Test;

/**
 * Type classes: a `[T: Trait]` context bound is now resolved during typing. A
 * constraint that names an unknown trait is rejected (previously silently
 * accepted); a real trait constraint still compiles. The resolved traits are
 * stored for the eventual dictionary-parameter derivation.
 */
public class TypeClassConstraintResolutionSpec extends ShellTest {
    // [T: Trait] constraint resolution

    // rejects a constraint naming an unknown trait
    @Test public void test1RejectsAConstraintNamingAnUnknownTrait() {
        assertFailure(-1, run("def f[T: Unknown](x: T): T = x\ndef main(args: String[]): Int { return f(3) }", "None"));
    }

    // accepts a real trait constraint
    @Test public void test2AcceptsARealTraitConstraint() {
        assertSuccess(3, run("trait Numeric[T] { def z(): T }\ninstance Numeric[Integer] { def z(): Integer = 0 }\ndef f[T: Numeric](x: T): T = x\ndef main(args: String[]): Int { return f(3) }", "None"));
    }

    // accepts multiple constraints and an upper bound together
    @Test public void test3AcceptsMultipleConstraintsAndAnUpperBoundTogether() {
        assertSuccess("ok", run("trait A[X] { def a(x: X): Int }\ntrait B[X] { def b(x: X): Int }\ninstance A[String] { def a(x: String): Int = 1 }\ninstance B[String] { def b(x: String): Int = 2 }\ndef f[T extends Object: A + B](x: T): Int = 0\ndef main(args: String[]): String { f(\"z\")\n return \"ok\" }", "None"));
    }
}
