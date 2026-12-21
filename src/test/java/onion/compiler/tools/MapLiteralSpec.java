package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for map literals: ["key": value, ...] and the empty map [:].
 * Map literals build a java.util.LinkedHashMap (insertion order preserved)
 * typed as Map[K, V].
 */
public class MapLiteralSpec extends ShellTest {
    // Map literals

    // creates a map and reads values back
    @Test public void test1CreatesAMapAndReadsValuesBack() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val ages = ["a": 1, "b": 2, "c": 3]
                return (ages.get("a") as Integer) + (ages.get("c") as Integer) + ages.size()
              }
            }
            """, "MapLiteralBasic.on");
        assertSuccess(7, result);
    }

    // creates an empty map with [:]
    @Test public void test2CreatesAnEmptyMapWith() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val empty = [:]
                return empty.size()
              }
            }
            """, "EmptyMapLiteral.on");
        assertSuccess(0, result);
    }

    // preserves insertion order
    @Test public void test3PreservesInsertionOrder() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val m = ["one": 1, "two": 2, "three": 3]
                var keys = ""
                foreach k: String in m.keySet() {
                  keys = keys + k + ","
                }
                return keys
              }
            }
            """, "MapLiteralOrder.on");
        assertSuccess("one,two,three,", result);
    }

    // supports nested collection literals
    @Test public void test4SupportsNestedCollectionLiterals() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val m = ["xs": [1, 2, 3], "ys": [4, 5]]
                val xs = m.get("xs") as List
                val ys = m.get("ys") as List
                return xs.size() + ys.size()
              }
            }
            """, "NestedMapLiteral.on");
        assertSuccess(5, result);
    }

    // can be declared with an explicit Map type
    @Test public void test5CanBeDeclaredWithAnExplicitMapType() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val m: Map[String, Int] = ["k": 42]
                return m.get("k") as Integer
              }
            }
            """, "TypedMapLiteral.on");
        assertSuccess(42, result);
    }

    // boxes primitive keys and values
    @Test public void test6BoxesPrimitiveKeysAndValues() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val squares = [1: 1, 2: 4, 3: 9]
                return squares.get(3) as Integer
              }
            }
            """, "PrimitiveMapLiteral.on");
        assertSuccess(9, result);
    }

    // does not break list literals
    @Test public void test7DoesNotBreakListLiterals() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val xs = [1, 2, 3]
                val empty = []
                return xs.size() + empty.size()
              }
            }
            """, "ListLiteralStillWorks.on");
        assertSuccess(3, result);
    }
}
