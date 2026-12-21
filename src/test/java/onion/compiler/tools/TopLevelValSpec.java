package onion.compiler.tools;

import org.junit.Test;

/**
 * Top-level `val`/`var` declarations are translated local-first -- so smart-cast /
 * null narrowing works on them within `start`, exactly like inside a function -- and
 * mirrored into a field of the script's synthetic class (#165) so top-level functions
 * and later statements can still see them. The field is initialised in order; a `val`
 * declared after a function that uses it (forward reference) is still not visible.
 */
public class TopLevelValSpec extends ShellTest {
    // top-level val/var visibility

    // lets a top-level function read a top-level val
    @Test public void test1LetsATopLevelFunctionReadATopLevelVal() {
        var result = run("""

            val counter = 100
            def getIt(): Int = counter
            IO::println(getIt())
            """, "None");
        org.junit.Assert.assertTrue(result.succeeded());
    }

    // lets a top-level function reassign a top-level var
    @Test public void test2LetsATopLevelFunctionReassignATopLevelVar() {
        var result = run("""

            var total = 0
            def add(n: Int): void { total = total + n }
            add(10)
            add(20)
            IO::println(total)
            """, "None");
        org.junit.Assert.assertTrue(result.succeeded());
    }

    // supports a memoizing recursive function over a top-level cache
    @Test public void test3SupportsAMemoizingRecursiveFunctionOverATopLevelCache() {
        var result = run("""

            import { java.util.HashMap }
            val cache = new HashMap[Int, Long]()
            def fib(n: Int): Long {
              if n <= 1 { return n as Long }
              if cache.containsKey(n) { return cache.get(n) }
              val r = fib(n - 1) + fib(n - 2)
              cache.put(n, r)
              return r
            }
            IO::println(fib(50))
            """, "None");
        org.junit.Assert.assertTrue(result.succeeded());
    }

    // initialises dependent top-level vals in order
    @Test public void test4InitialisesDependentTopLevelValsInOrder() {
        var result = run("""

            val a: Int = 5
            val b = a * 2
            def sum(): Int = a + b
            IO::println(sum())
            """, "None");
        org.junit.Assert.assertTrue(result.succeeded());
    }

    // does not see a val declared after the function (forward reference)
    @Test public void test5DoesNotSeeAValDeclaredAfterTheFunctionForwardReference() {
        var result = run("""

            def getIt(): Int = counter
            val counter = 100
            IO::println(getIt())
            """, "None");
        org.junit.Assert.assertFalse(result.succeeded());
    }

    // smart-casts a top-level val after a null check (#165 local-first)
    @Test public void test6SmartCastsATopLevelValAfterANullCheck165LocalFirst() {
        var result = run("""

            val a: String? = "hello"
            if a != null {
              IO::println(a.length)
            }
            """, "None");
        org.junit.Assert.assertTrue(result.succeeded());
    }
}
