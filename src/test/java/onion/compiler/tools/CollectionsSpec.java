package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for the Collections standard library module.
 * Note: Tests using lambda/closure functions are commented out due to
 * compatibility issues with static method generic inference.
 */
public class CollectionsSpec extends ShellTest {
    // Collections module
    // list creation

    // creates a list with listOf3
    @Test public void test1CreatesAListWithListOf3() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val list = Colls::listOf3(1, 2, 3)
                return list.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(3, result);
    }

    // creates range
    @Test public void test2CreatesRange() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val list = Colls::range(1, 5)
                return list.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(4, result);
    }

    // returns an empty list when the end is below the start
    @Test public void test3ReturnsAnEmptyListWhenTheEndIsBelowTheStart() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                return Colls::range(5, 0).size() + Colls::range(3, 3).size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(0, result);
    }

    // accesses range elements
    @Test public void test4AccessesRangeElements() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val list = Colls::range(10, 15)
                return list.get(2)
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(12, result);
    }

    // creates range with step
    @Test public void test5CreatesRangeWithStep() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val list = Colls::rangeWithStep(0, 10, 2)
                return list.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(5, result);
    }

    // stops rangeWithStep instead of wrapping past Int.MAX_VALUE
    @Test public void test6StopsRangeWithStepInsteadOfWrappingPastIntMAXVALUE() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val list = Colls::rangeWithStep(2147483600, 2147483647, 30)
                return list.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(2, result);
    }

    // stops rangeWithStep instead of wrapping past Int.MIN_VALUE
    @Test public void test7StopsRangeWithStepInsteadOfWrappingPastIntMINVALUE() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val list = Colls::rangeWithStep(-2147483600, -2147483648, -30)
                return list.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(2, result);
    }
    // set creation

    // creates a set with setOf3
    @Test public void test8CreatesASetWithSetOf3() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val set = Colls::setOf3("a", "b", "c")
                return set.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(3, result);
    }

    // set eliminates duplicates
    @Test public void test9SetEliminatesDuplicates() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val set = Colls::mutableSetOf3("a", "a", "b")
                return set.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(2, result);
    }
    // map creation

    // creates a map with mapOf
    @Test public void test10CreatesAMapWithMapOf() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val e1 = Colls::entry("name", "Alice")
                val e2 = Colls::entry("city", "Tokyo")
                val map = Colls::mapOf2(e1, e2)
                return map.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(2, result);
    }

    // gets value from map
    @Test public void test11GetsValueFromMap() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val e1 = Colls::entry("name", "Alice")
                val map = Colls::mapOf1(e1)
                return map.get("name")
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("Alice", result);
    }
    // take and drop

    // takes first n elements
    @Test public void test12TakesFirstNElements() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val list = Colls::listOf5(1, 2, 3, 4, 5)
                val taken = Colls::take(list, 3)
                return taken.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(3, result);
    }

    // drops first n elements
    @Test public void test13DropsFirstNElements() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val list = Colls::listOf5(1, 2, 3, 4, 5)
                val dropped = Colls::drop(list, 2)
                return dropped.get(0)
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(3, result);
    }
    // reverse and sorted

    // reverses a list
    @Test public void test14ReversesAList() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val list = Colls::listOf3(1, 2, 3)
                val reversed = Colls::reverse(list)
                return reversed.get(0)
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(3, result);
    }

    // sorts a list
    @Test public void test15SortsAList() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val list = Colls::listOf3(3, 1, 2)
                val sorted = Colls::sorted(list)
                return sorted.get(0)
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(1, result);
    }
    // distinct

    // removes duplicates
    @Test public void test16RemovesDuplicates() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val list = Colls::listOf6(1, 2, 2, 3, 3, 3)
                val unique = Colls::distinct(list)
                return unique.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(3, result);
    }
    // concat

    // concatenates two lists
    @Test public void test17ConcatenatesTwoLists() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val list1 = Colls::listOf2(1, 2)
                val list2 = Colls::listOf2(3, 4)
                val combined = Colls::concat(list1, list2)
                return combined.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(4, result);
    }
    // first and last

    // gets first element
    @Test public void test18GetsFirstElement() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val list = Colls::listOf3(1, 2, 3)
                return Colls::first(list)
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(1, result);
    }

    // gets last element
    @Test public void test19GetsLastElement() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val list = Colls::listOf3(1, 2, 3)
                return Colls::last(list)
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(3, result);
    }
    // size and empty checks

    // checks size
    @Test public void test20ChecksSize() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val list = Colls::listOf3(1, 2, 3)
                return Colls::size(list)
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(3, result);
    }

    // checks isEmpty for non-empty list
    @Test public void test21ChecksIsEmptyForNonEmptyList() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Boolean {
                val list = Colls::listOf1(1)
                return Colls::isEmpty(list)
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(false, result);
    }
    // map operations

    // gets keys from map
    @Test public void test22GetsKeysFromMap() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val e1 = Colls::entry("a", 1)
                val e2 = Colls::entry("b", 2)
                val map = Colls::mapOf2(e1, e2)
                val keys = Colls::keys(map)
                return keys.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(2, result);
    }

    // gets values from map
    @Test public void test23GetsValuesFromMap() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val e1 = Colls::entry("a", 1)
                val e2 = Colls::entry("b", 2)
                val map = Colls::mapOf2(e1, e2)
                val vals = Colls::values(map)
                return vals.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(2, result);
    }
    // set operations

    // computes union
    @Test public void test24ComputesUnion() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val set1 = Colls::setOf3(1, 2, 3)
                val set2 = Colls::setOf3(3, 4, 5)
                val u = Colls::union(set1, set2)
                return u.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(5, result);
    }

    // computes intersection
    @Test public void test25ComputesIntersection() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val set1 = Colls::setOf3(1, 2, 3)
                val set2 = Colls::setOf3(2, 3, 4)
                val i = Colls::intersection(set1, set2)
                return i.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(2, result);
    }

    // computes difference
    @Test public void test26ComputesDifference() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val set1 = Colls::setOf3(1, 2, 3)
                val set2 = Colls::setOf2(2, 3)
                val d = Colls::difference(set1, set2)
                return d.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(1, result);
    }
    // conversion

    // converts list to set
    @Test public void test27ConvertsListToSet() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val list = Colls::listOf6(1, 2, 2, 3, 3, 3)
                val set = Colls::toSet(list)
                return set.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(3, result);
    }

    // converts set to list
    @Test public void test28ConvertsSetToList() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val set = Colls::setOf3(1, 2, 3)
                val list = Colls::toList(set)
                return list.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(3, result);
    }
}
