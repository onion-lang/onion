package onion.compiler.tools;

import org.junit.Test;

/** A `@TailRecursive` method of a `final` class or a record cannot be overridden, so it becomes a loop (#3256). */
public class FinalOwnerTailRecursiveSpec extends ShellTest {
    // @TailRecursive in a class that cannot be extended (#3256)

    // becomes a loop in a final class
    @Test public void test1BecomesALoopInAFinalClass() {
        var result = run("""

            final class C {
            public:
              def this { }
              @TailRecursive
              def sum(n: Int, acc: Long): Long = if n == 0 { acc } else { sum(n - 1, acc + n) }
              static def main(args: String[]): Long = new C().sum(1000000, 0L)
            }
            """, "None");
        assertSuccess(500000500000L, result);
    }

    // becomes a loop in a record
    @Test public void test2BecomesALoopInARecord() {
        var result = run("""

            record R(x: Int) {
            public:
              @TailRecursive
              def sum(n: Int, acc: Long): Long = if n == 0 { acc } else { sum(n - 1, acc + n) }
              static def main(args: String[]): Long = new R(1).sum(1000000, 0L)
            }
            """, "None");
        assertSuccess(500000500000L, result);
    }
}
