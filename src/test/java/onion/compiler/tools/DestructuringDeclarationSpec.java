package onion.compiler.tools;

import org.junit.Test;

/**
 * Destructuring declarations: val/var (a, b) = record binds positional
 * components; arity mismatches report E0046 and non-records E0047.
 */
public class DestructuringDeclarationSpec extends ShellTest {
    // Destructuring declarations

    // binds record components positionally
    @Test public void test1BindsRecordComponentsPositionally() {
        var result = run("""

            record Point(x: Int, y: Int)
            class Test {
            public:
              static def main(args: String[]): String {
                val p = new Point(1, 2)
                val (a, b) = p
                return "" + a + "," + b
              }
            }
            """, "DestructureVal.on");
        assertSuccess("1,2", result);
    }

    // var destructuring yields mutable bindings
    @Test public void test2VarDestructuringYieldsMutableBindings() {
        var result = run("""

            record Point(x: Int, y: Int)
            class Test {
            public:
              static def main(args: String[]): String {
                var (mx, my) = new Point(7, 8)
                mx = mx + 1
                return "" + mx + "," + my
              }
            }
            """, "DestructureVar.on");
        assertSuccess("8,8", result);
    }

    // val destructuring bindings reject reassignment
    @Test public void test3ValDestructuringBindingsRejectReassignment() {
        var result = run("""

            record Point(x: Int, y: Int)
            class Test {
            public:
              static def main(args: String[]): String {
                val (a, b) = new Point(1, 2)
                a = 5
                return "no"
              }
            }
            """, "DestructureValImmutable.on");
        assertFailure(-1, result);
    }

    // reports E0046 on arity mismatch
    @Test public void test4ReportsE0046OnArityMismatch() {
        var result = run("""

            record Point(x: Int, y: Int)
            class Test {
            public:
              static def main(args: String[]): String {
                val (a, b, c) = new Point(1, 2)
                return "no"
              }
            }
            """, "DestructureArity.on");
        assertFailure(-1, result);
    }

    // reports an error for non-record initializers
    @Test public void test5ReportsAnErrorForNonRecordInitializers() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val (a, b) = "not a record"
                return "no"
              }
            }
            """, "DestructureNonRecord.on");
        assertFailure(-1, result);
    }

    // evaluates the initializer exactly once
    @Test public void test6EvaluatesTheInitializerExactlyOnce() {
        var result = run("""

            record Point(x: Int, y: Int)
            class Test {
              static var count: Int
            public:
              static def make(): Point {
                Test::count = Test::count + 1
                return new Point(3, 4)
              }
              static def main(args: String[]): String {
                val (a, b) = Test::make()
                return "" + a + b + Test::count
              }
            }
            """, "DestructureOnce.on");
        assertSuccess("341", result);
    }
}
