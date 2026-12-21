package onion.compiler.tools;

import org.junit.Test;

/**
 * Essential list operations resolve unambiguously (they were declared in both
 * onion.Colls and onion.Iterables with identical List signatures, causing E0006).
 */
public class ListExtensionUnambiguousSpec extends ShellTest {
    // list take/drop/reverse/first/last

    // take/drop/reverse resolve and compute
    @Test public void test1TakeDropReverseResolveAndCompute() {
        var r = run("def main(args: String[]): String { val xs = [1,2,3,4]\n return \"\" + xs.take(2) + xs.drop(2) + xs.reverse() }", "None");
        assertSuccess("[1, 2][3, 4][4, 3, 2, 1]", r);
    }

    // first/last resolve
    @Test public void test2FirstLastResolve() {
        assertSuccess(50, run("def main(args: String[]): Int { val xs = [10,20,30,40]\n return xs.first() + xs.last() }", "None"));
    }
}
