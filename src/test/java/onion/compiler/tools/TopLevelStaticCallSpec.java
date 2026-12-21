package onion.compiler.tools;

import org.junit.Test;

/**
 * Top-level functions and val/var become static members of the synthetic
 * top-level class, so a method of ANY class can call a top-level function by
 * bare name (and reach top-level val/var). Previously this raised E0005.
 */
public class TopLevelStaticCallSpec extends ShellTest {
    // top-level static resolution from other classes

    // lets a class method call a bare top-level function (value checked)
    @Test public void test1LetsAClassMethodCallABareTopLevelFunctionValueChecked() {
        var result = run("""

            def helper(n: Int): Int = n * 2
            class C {
            public:
              def use(): Int { return helper(21) }
            }
            class Main {
            public:
              static def main(args: String[]): String { return "" + new C().use() }
            }
            """, "None");
        assertSuccess("42", result);
    }

    // lets a class method call a top-level fn that reads a top-level val
    @Test public void test2LetsAClassMethodCallATopLevelFnThatReadsATopLevelVal() {
        var result = run("""

            val base = 100
            def withBase(n: Int): Int = base + n
            class D {
            public:
              def go(): Int { return withBase(23) }
            }
            IO::println(new D().go())
            """, "None");
        org.junit.Assert.assertTrue(result.succeeded());
    }

    // lets a class method reassign a top-level var
    @Test public void test3LetsAClassMethodReassignATopLevelVar() {
        var result = run("""

            var counter = 0
            def bump(): void { counter = counter + 1 }
            class E {
            public:
              def tick(): void { bump() }
            }
            new E().tick()
            new E().tick()
            IO::println(counter)
            """, "None");
        org.junit.Assert.assertTrue(result.succeeded());
    }
}
