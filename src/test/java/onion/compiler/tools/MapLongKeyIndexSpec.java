package onion.compiler.tools;

import org.junit.Test;

/** `m[1]` on a `Map[Long, V]` widens the index to the key type (#2825). */
public class MapLongKeyIndexSpec extends ShellTest {
    // map index widening

    // finds a Long key with an Int index
    @Test public void test1FindsALongKeyWithAnIntIndex() {
        var r = run("""
            def main(args: String[]): Int {
              val m: Map[Long, Int] = [1L: 7]
              return m[1]
            }\
            """, "None");
        assertSuccess(7, r);
    }

    // finds a Long? key written as an Int literal
    @Test public void test2FindsALongKeyWrittenAsAnIntLiteral() {
        var r = run("""
            def main(args: String[]): Int {
              val m: Map[Long?, Int] = [1: 5]
              return m[1]
            }\
            """, "None");
        assertSuccess(5, r);
    }

    // leaves an Int-keyed map alone
    @Test public void test3LeavesAnIntKeyedMapAlone() {
        var r = run("""
            def main(args: String[]): Int {
              val m: Map[Int, Int] = [1: 3]
              return m[1]
            }\
            """, "None");
        assertSuccess(3, r);
    }
}
