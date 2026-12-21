package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for collection pipelines: paren-less trailing lambdas plus the
 * builtin extension methods that back java.util.List/Iterable with
 * onion.Colls statics and the prelude's Iterable methods, with closure parameter types
 * inferred from the extension's signature.
 */
public class CollectionPipelineSpec extends ShellTest {
    // Collection pipelines

    // maps with a paren-less trailing lambda
    @Test public void test1MapsWithAParenLessTrailingLambda() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = ["a", "b"]
                return xs.map { s -> s.toUpperCase() }.toString()
              }
            }
            """, "PipelineMap.on");
        assertSuccess("[A, B]", result);
    }

    // chains filter and map
    @Test public void test2ChainsFilterAndMap() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = ["alpha beta", "gamma", "alpha delta"]
                return xs.filter { s -> s.contains("alpha") }.map { s -> s.length() }.toString()
              }
            }
            """, "PipelineChain.on");
        assertSuccess("[10, 11]", result);
    }

    // joins elements with mkString
    @Test public void test3JoinsElementsWithMkString() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = ["a", "b", "c"]
                return xs.mkString(", ")
              }
            }
            """, "PipelineMkString.on");
        assertSuccess("a, b, c", result);
    }

    // computes min and max of a comparable list
    @Test public void test4ComputesMinAndMaxOfAComparableList() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = [3, 1, 4, 1, 5]
                return (xs.min() as Int) + ":" + (xs.max() as Int)
              }
            }
            """, "PipelineMinMax.on");
        assertSuccess("1:5", result);
    }

    // takes and drops a leading run with takeWhile/dropWhile
    @Test public void test5TakesAndDropsALeadingRunWithTakeWhileDropWhile() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = [1, 2, 3, 8, 1]
                return xs.takeWhile { x -> x < 5 }.toString() + xs.dropWhile { x -> x < 5 }.toString()
              }
            }
            """, "PipelineTakeWhile.on");
        assertSuccess("[1, 2, 3][8, 1]", result);
    }

    // returns head and tail
    @Test public void test6ReturnsHeadAndTail() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = [10, 20, 30]
                return (xs.head() as Int) + ":" + xs.tail().toString()
              }
            }
            """, "PipelineHeadTail.on");
        assertSuccess("10:[20, 30]", result);
    }

    // keeps explicit Colls:: calls working
    @Test public void test7KeepsExplicitCollsCallsWorking() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = [1, 2, 3]
                return Colls::map(xs, (x: Integer) -> (x as Int) * 2).toString()
              }
            }
            """, "PipelineExplicit.on");
        assertSuccess("[2, 4, 6]", result);
    }

    // does not shadow real instance methods
    @Test public void test8DoesNotShadowRealInstanceMethods() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val xs = [1, 2, 3]
                return xs.size()
              }
            }
            """, "PipelineNoShadow.on");
        assertSuccess(3, result);
    }

    // maps over arrays (String.split pipeline)
    @Test public void test9MapsOverArraysStringSplitPipeline() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val parts = "a,bb,ccc".split(",")
                return parts.map { s -> s.length() }.toString()
              }
            }
            """, "ArrayPipeline.on");
        assertSuccess("[1, 2, 3]", result);
    }

    // destructures map entries with foreach (k, v)
    @Test public void test10DestructuresMapEntriesWithForeachKV() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val ages = ["alice": 12, "bob": 34]
                var s = ""
                foreach (name, age) in ages {
                  s = s + name + "=" + age + ";"
                }
                return s
              }
            }
            """, "ForeachKV.on");
        assertSuccess("alice=12;bob=34;", result);
    }

    // partitions a list into [matching, non-matching]
    @Test public void test11PartitionsAListIntoMatchingNonMatching() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = ["a", "bb", "ccc"]
                return xs.partition { s -> s.length() > 1 }.toString()
              }
            }
            """, "PipelinePartition.on");
        assertSuccess("[[bb, ccc], [a]]", result);
    }

    // partitions with an empty matching side
    @Test public void test12PartitionsWithAnEmptyMatchingSide() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = ["a", "b"]
                return xs.partition { s -> s.length() > 5 }.toString()
              }
            }
            """, "PipelinePartitionEmpty.on");
        assertSuccess("[[], [a, b]]", result);
    }

    // removes duplicates with distinct (preserving first-occurrence order)
    @Test public void test13RemovesDuplicatesWithDistinctPreservingFirstOccurrenceOrder() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = ["a", "b", "a", "c", "b"]
                return xs.distinct().toString()
              }
            }
            """, "PipelineDistinct.on");
        assertSuccess("[a, b, c]", result);
    }

    // sorts by a key with sortedBy
    @Test public void test14SortsByAKeyWithSortedBy() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = ["ccc", "a", "bb"]
                return xs.sortedBy { s -> s.length() }.toString()
              }
            }
            """, "PipelineSortedBy.on");
        assertSuccess("[a, bb, ccc]", result);
    }

    // reduces a list with reduce (no initial value)
    @Test public void test15ReducesAListWithReduceNoInitialValue() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = [1, 2, 3, 4]
                val total = xs.reduce { a, b -> (a as Int) + (b as Int) }
                return "" + (total as Int)
              }
            }
            """, "PipelineReduce.on");
        assertSuccess("10", result);
    }

    // reduces a single-element list to that element
    @Test public void test16ReducesASingleElementListToThatElement() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = [42]
                val only = xs.reduce { a, b -> (a as Int) + (b as Int) }
                return "" + (only as Int)
              }
            }
            """, "PipelineReduceSingle.on");
        assertSuccess("42", result);
    }

    // transforms map values with mapValues
    @Test public void test17TransformsMapValuesWithMapValues() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val m = ["a": 1, "b": 2]
                return m.mapValues { v -> (v as Int) * 10 }.toString()
              }
            }
            """, "PipelineMapValues.on");
        assertSuccess("{a=10, b=20}", result);
    }

    // filters map entries with filterMap
    @Test public void test18FiltersMapEntriesWithFilterMap() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val m = ["a": 1, "b": 2, "c": 3]
                return m.filterMap { k, v -> (v as Int) > 1 }.toString()
              }
            }
            """, "PipelineFilterMap.on");
        assertSuccess("{b=2, c=3}", result);
    }

    // any/all/none on a matching list
    @Test public void test19AnyAllNoneOnAMatchingList() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = ["a", "bb", "ccc"]
                val a = xs.any { s -> s.length() > 2 }
                val b = xs.all { s -> s.length() > 0 }
                val c = xs.none { s -> s.length() > 5 }
                return "" + a + "," + b + "," + c
              }
            }
            """, "PipelineQuantTrue.on");
        assertSuccess("true,true,true", result);
    }

    // any/all/none on a non-matching list
    @Test public void test20AnyAllNoneOnANonMatchingList() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = ["a", "bb"]
                val a = xs.any { s -> s.length() > 5 }
                val b = xs.all { s -> s.length() > 1 }
                val c = xs.none { s -> s.length() > 0 }
                return "" + a + "," + b + "," + c
              }
            }
            """, "PipelineQuantFalse.on");
        assertSuccess("false,false,false", result);
    }

    // zips two lists into pairs, truncating to the shorter
    @Test public void test21ZipsTwoListsIntoPairsTruncatingToTheShorter() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = ["a", "b", "c"]
                val ys = ["x", "y"]
                return xs.zip(ys).toString()
              }
            }
            """, "PipelineZip.on");
        assertSuccess("[[a, x], [b, y]]", result);
    }

    // concatenates two lists
    @Test public void test22ConcatenatesTwoLists() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = ["a", "b"]
                val ys = ["c", "d"]
                return xs.concat(ys).toString()
              }
            }
            """, "PipelineConcat.on");
        assertSuccess("[a, b, c, d]", result);
    }

    // flattens a list of lists
    @Test public void test23FlattensAListOfLists() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xss = [["a", "b"], ["c"]]
                return xss.flatten().toString()
              }
            }
            """, "PipelineFlatten.on");
        assertSuccess("[a, b, c]", result);
    }

    // lists a map's keys in insertion order
    @Test public void test24ListsAMapSKeysInInsertionOrder() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val m = ["a": 1, "b": 2, "c": 3]
                return m.keys().toString()
              }
            }
            """, "PipelineKeys.on");
        assertSuccess("[a, b, c]", result);
    }

    // lists a map's values in insertion order
    @Test public void test25ListsAMapSValuesInInsertionOrder() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val m = ["a": 1, "b": 2, "c": 3]
                return m.values().toString()
              }
            }
            """, "PipelineValues.on");
        assertSuccess("[1, 2, 3]", result);
    }

    // folds from the left with foldl
    @Test public void test26FoldsFromTheLeftWithFoldl() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = [1, 2, 3, 4]
                val total = xs.foldl(0) { acc, x -> (acc as Int) + (x as Int) }
                return "" + (total as Int)
              }
            }
            """, "PipelineFoldl.on");
        assertSuccess("10", result);
    }

    // checks a universal predicate with forAll
    @Test public void test27ChecksAUniversalPredicateWithForAll() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = ["a", "bb", "ccc"]
                val a = xs.forAll { s -> s.length() > 0 }
                val b = xs.forAll { s -> s.length() > 1 }
                return "" + a + "," + b
              }
            }
            """, "PipelineForAll.on");
        assertSuccess("true,false", result);
    }
}
