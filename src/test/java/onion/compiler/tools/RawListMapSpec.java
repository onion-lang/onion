package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for issue #319: `map` on a RAW List (erasure context, unbound element
 * type) must work the same way `filter` already does. Previously `map`
 * self-contradicted with "type Function1[T, Int] is expected, but type
 * Function1[T, Int] is used" because the builtin extension's SAM return
 * position (`R`, inferred to boxed Integer) was compared against the closure's
 * primitive `int` result with a non-boxing-aware terminal comparison.
 */
public class RawListMapSpec extends ShellTest {
    // raw List map (#319)

    // maps over a raw List, treating the element as Object
    @Test public void test1MapsOverARawListTreatingTheElementAsObject() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val raw = [1, 2, 3] as List
                return raw.map { e -> (e as Int) + 1 }.toString()
              }
            }
            """, "RawListMap.on");
        assertSuccess("[2, 3, 4]", result);
    }

    // still maps over a typed List[Int]
    @Test public void test2StillMapsOverATypedListInt() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return ([1, 2, 3] as List[Int]).map { e -> (e as Int) + 1 }.toString()
              }
            }
            """, "TypedListMap.on");
        assertSuccess("[2, 3, 4]", result);
    }

    // maps over an everyday declared List[Int]
    @Test public void test3MapsOverAnEverydayDeclaredListInt() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs: List[Int] = [1, 2, 3]
                return xs.map { x -> x + 1 }.toString()
              }
            }
            """, "EverydayListMap.on");
        assertSuccess("[2, 3, 4]", result);
    }

    // still filters over a raw List
    @Test public void test4StillFiltersOverARawList() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val raw = [1, 2, 3] as List
                return raw.filter { e -> (e as Int) > 1 }.toString()
              }
            }
            """, "RawListFilter.on");
        assertSuccess("[2, 3]", result);
    }
}
