package onion.compiler.tools;

import org.junit.Test;

public class JavaGenericsInteropSpec extends ShellTest {
    // Java generics interop

    // accepts type arguments on Java generic classes
    @Test public void test1AcceptsTypeArgumentsOnJavaGenericClasses() {
        var result = run("""

            class JavaList {
            public:
              static def main(args: String[]): String {
                val list: ArrayList[String] = new ArrayList[String]
                list.add("ok")
                return list.get(0)
              }
            }
            """, "JavaList.on");
        assertSuccess("ok", result);
    }

    // accepts primitive type arguments using boxing
    @Test public void test2AcceptsPrimitiveTypeArgumentsUsingBoxing() {
        var result = run("""

            class JavaListInt {
            public:
              static def main(args: String[]): Int {
                val list: ArrayList[Int] = new ArrayList[Int]
                list.add(1)
                list.add(2)
                return list.get(0) + list.get(1)
              }
            }
            """, "JavaListInt.on");
        assertSuccess(3, result);
    }

    // handles Java generic methods
    @Test public void test3HandlesJavaGenericMethods() {
        var result = run("""

            class JavaGenericMethod {
            public:
              static def main(args: String[]): String {
                val list: List[String] = Collections::singletonList[String]("x")
                return list.get(0)
              }
            }
            """, "JavaGenericMethod.on");
        assertSuccess("x", result);
    }

    // handles multiple type arguments
    @Test public void test4HandlesMultipleTypeArguments() {
        var result = run("""

            class JavaMap {
            public:
              static def main(args: String[]): String {
                val map: HashMap[String, String] = new HashMap[String, String]
                map.put("k", "v")
                return map.get("k")
              }
            }
            """, "JavaMap.on");
        assertSuccess("v", result);
    }

    // preserves generic supertypes for applied Java classes
    @Test public void test5PreservesGenericSupertypesForAppliedJavaClasses() {
        var result = run("""

            class JavaListAsSuper {
            public:
              static def main(args: String[]): String {
                val impl: ArrayList[String] = new ArrayList[String]
                impl.add("ok")
                val asList: List[String] = impl
                return asList.get(0)
              }
            }
            """, "JavaListAsSuper.on");
        assertSuccess("ok", result);
    }

    // supports Collections.copy with wildcards
    @Test public void test6SupportsCollectionsCopyWithWildcards() {
        var result = run("""

            class JavaCollectionsCopy {
            public:
              static def main(args: String[]): String {
                val src: ArrayList[String] = new ArrayList[String]
                src.add("x")
                val dest: ArrayList[Object] = new ArrayList[Object]
                dest.add("y")

                Collections::copy[String](dest, src)
                return "" + dest.get(0)
              }
            }
            """, "JavaCollectionsCopy.on");
        assertSuccess("x", result);
    }

    // supports Collections.sort with inferred type arguments
    @Test public void test7SupportsCollectionsSortWithInferredTypeArguments() {
        var result = run("""

            class JavaCollectionsSort {
            public:
              static def main(args: String[]): String {
                val list: ArrayList[String] = new ArrayList[String]
                list.add("b")
                list.add("a")
                Collections::sort(list)
                return list.get(0)
              }
            }
            """, "JavaCollectionsSort.on");
        assertSuccess("a", result);
    }

    // supports Collections.max
    @Test public void test8SupportsCollectionsMax() {
        var result = run("""

            class JavaCollectionsMax {
            public:
              static def main(args: String[]): String {
                val list: ArrayList[String] = new ArrayList[String]
                list.add("b")
                list.add("a")
                return Collections::max(list)
              }
            }
            """, "JavaCollectionsMax.on");
        assertSuccess("b", result);
    }

    // supports Collections.binarySearch
    @Test public void test9SupportsCollectionsBinarySearch() {
        var result = run("""

            class JavaCollectionsBinarySearch {
            public:
              static def main(args: String[]): String {
                val list: ArrayList[String] = new ArrayList[String]
                list.add("b")
                list.add("a")
                Collections::sort(list)
                val idx: Int = Collections::binarySearch(list, "b")
                return "" + idx
              }
            }
            """, "JavaCollectionsBinarySearch.on");
        assertSuccess("1", result);
    }

    // supports Collections.reverse with wildcard parameter
    @Test public void test10SupportsCollectionsReverseWithWildcardParameter() {
        var result = run("""

            class JavaCollectionsReverse {
            public:
              static def main(args: String[]): String {
                val list: ArrayList[String] = new ArrayList[String]
                list.add("a")
                list.add("b")
                Collections::reverse(list)
                return list.get(0)
              }
            }
            """, "JavaCollectionsReverse.on");
        assertSuccess("b", result);
    }

    // infers generic return type for Collections.emptyList
    @Test public void test11InfersGenericReturnTypeForCollectionsEmptyList() {
        var result = run("""

            class JavaCollectionsEmptyListInferred {
            public:
              static def main(args: String[]): String {
                val list: List[String] = Collections::emptyList()
                return "" + list.isEmpty()
              }
            }
            """, "JavaCollectionsEmptyListInferred.on");
        assertSuccess("true", result);
    }

    // supports Collections.unmodifiableList
    @Test public void test12SupportsCollectionsUnmodifiableList() {
        var result = run("""

            class JavaCollectionsUnmodifiableList {
            public:
              static def main(args: String[]): String {
                val src: ArrayList[String] = new ArrayList[String]
                src.add("ok")
                val v: List[String] = Collections::unmodifiableList(src)
                return v.get(0)
              }
            }
            """, "JavaCollectionsUnmodifiableList.on");
        assertSuccess("ok", result);
    }

    // supports Collections.min
    @Test public void test13SupportsCollectionsMin() {
        var result = run("""

            class JavaCollectionsMin {
            public:
              static def main(args: String[]): String {
                val list: ArrayList[String] = new ArrayList[String]
                list.add("b")
                list.add("a")
                return Collections::min(list)
              }
            }
            """, "JavaCollectionsMin.on");
        assertSuccess("a", result);
    }

    // supports Collections.swap
    @Test public void test14SupportsCollectionsSwap() {
        var result = run("""

            class JavaCollectionsSwap {
            public:
              static def main(args: String[]): String {
                val list: ArrayList[String] = new ArrayList[String]
                list.add("a")
                list.add("b")
                Collections::swap(list, 0, 1)
                return list.get(0)
              }
            }
            """, "JavaCollectionsSwap.on");
        assertSuccess("b", result);
    }

    // supports Collections.fill with lower-bounded wildcard
    @Test public void test15SupportsCollectionsFillWithLowerBoundedWildcard() {
        var result = run("""

            class JavaCollectionsFill {
            public:
              static def main(args: String[]): String {
                val list: ArrayList[Object] = new ArrayList[Object]
                list.add(new Object)
                list.add(new Object)
                Collections::fill(list, "x")
                return "" + list.get(0)
              }
            }
            """, "JavaCollectionsFill.on");
        assertSuccess("x", result);
    }

    // supports Collections.replaceAll
    @Test public void test16SupportsCollectionsReplaceAll() {
        var result = run("""

            class JavaCollectionsReplaceAll {
            public:
              static def main(args: String[]): String {
                val list: ArrayList[String] = new ArrayList[String]
                list.add("a")
                list.add("b")
                Collections::replaceAll(list, "a", "x")
                return list.get(0)
              }
            }
            """, "JavaCollectionsReplaceAll.on");
        assertSuccess("x", result);
    }

    // supports Collections.frequency
    @Test public void test17SupportsCollectionsFrequency() {
        var result = run("""

            class JavaCollectionsFrequency {
            public:
              static def main(args: String[]): String {
                val list: ArrayList[String] = new ArrayList[String]
                list.add("a")
                list.add("b")
                list.add("a")
                return "" + Collections::frequency(list, "a")
              }
            }
            """, "JavaCollectionsFrequency.on");
        assertSuccess("2", result);
    }

    // supports Collections.disjoint
    @Test public void test18SupportsCollectionsDisjoint() {
        var result = run("""

            class JavaCollectionsDisjoint {
            public:
              static def main(args: String[]): String {
                val a: ArrayList[String] = new ArrayList[String]
                a.add("a")
                val b: ArrayList[String] = new ArrayList[String]
                b.add("b")
                b.add("a")
                return "" + Collections::disjoint(a, b)
              }
            }
            """, "JavaCollectionsDisjoint.on");
        assertSuccess("false", result);
    }

    // supports Collections.indexOfSubList
    @Test public void test19SupportsCollectionsIndexOfSubList() {
        var result = run("""

            class JavaCollectionsIndexOfSubList {
            public:
              static def main(args: String[]): String {
                val list: ArrayList[String] = new ArrayList[String]
                list.add("a")
                list.add("b")
                list.add("c")
                val sub: ArrayList[String] = new ArrayList[String]
                sub.add("b")
                sub.add("c")
                return "" + Collections::indexOfSubList(list, sub)
              }
            }
            """, "JavaCollectionsIndexOfSubList.on");
        assertSuccess("1", result);
    }

    // supports Collections.lastIndexOfSubList
    @Test public void test20SupportsCollectionsLastIndexOfSubList() {
        var result = run("""

            class JavaCollectionsLastIndexOfSubList {
            public:
              static def main(args: String[]): String {
                val list: ArrayList[String] = new ArrayList[String]
                list.add("a")
                list.add("b")
                list.add("c")
                list.add("b")
                list.add("c")
                val sub: ArrayList[String] = new ArrayList[String]
                sub.add("b")
                sub.add("c")
                return "" + Collections::lastIndexOfSubList(list, sub)
              }
            }
            """, "JavaCollectionsLastIndexOfSubList.on");
        assertSuccess("3", result);
    }

    // supports Collections.rotate
    @Test public void test21SupportsCollectionsRotate() {
        var result = run("""

            class JavaCollectionsRotate {
            public:
              static def main(args: String[]): String {
                val list: ArrayList[String] = new ArrayList[String]
                list.add("a")
                list.add("b")
                list.add("c")
                Collections::rotate(list, 1)
                return list.get(0) + list.get(1) + list.get(2)
              }
            }
            """, "JavaCollectionsRotate.on");
        assertSuccess("cab", result);
    }

    // supports Collections.synchronizedList
    @Test public void test22SupportsCollectionsSynchronizedList() {
        var result = run("""

            class JavaCollectionsSynchronizedList {
            public:
              static def main(args: String[]): String {
                val src: ArrayList[String] = new ArrayList[String]
                src.add("ok")
                val v: List[String] = Collections::synchronizedList(src)
                return v.get(0)
              }
            }
            """, "JavaCollectionsSynchronizedList.on");
        assertSuccess("ok", result);
    }

    // supports Collections.emptyList
    @Test public void test23SupportsCollectionsEmptyList() {
        var result = run("""

            class JavaCollectionsEmptyList {
            public:
              static def main(args: String[]): String {
                val v: List[String] = Collections::emptyList[String]()
                return "" + v.isEmpty
              }
            }
            """, "JavaCollectionsEmptyList.on");
        assertSuccess("true", result);
    }

    // infers type arguments for Collections.emptyList from the expected type
    @Test public void test24InfersTypeArgumentsForCollectionsEmptyListFromTheExpectedType() {
        var result = run("""

            class JavaCollectionsEmptyListInferred {
            public:
              static def main(args: String[]): String {
                val v: List[String] = Collections::emptyList()
                return "" + v.isEmpty
              }
            }
            """, "JavaCollectionsEmptyListInferred.on");
        assertSuccess("true", result);
    }

    // supports Collections.nCopies
    @Test public void test25SupportsCollectionsNCopies() {
        var result = run("""

            class JavaCollectionsNCopies {
            public:
              static def main(args: String[]): String {
                val v: List[String] = Collections::nCopies(3, "x")
                return v.get(2)
              }
            }
            """, "JavaCollectionsNCopies.on");
        assertSuccess("x", result);
    }

    // supports Collections.singletonMap
    @Test public void test26SupportsCollectionsSingletonMap() {
        var result = run("""

            class JavaCollectionsSingletonMap {
            public:
              static def main(args: String[]): String {
                val m: Map[String, String] = Collections::singletonMap("k", "v")
                return m.get("k")
              }
            }
            """, "JavaCollectionsSingletonMap.on");
        assertSuccess("v", result);
    }

    // supports Collections.emptyMap with explicit type args
    @Test public void test27SupportsCollectionsEmptyMapWithExplicitTypeArgs() {
        var result = run("""

            class JavaCollectionsEmptyMap {
            public:
              static def main(args: String[]): String {
                val m: Map[String, String] = Collections::emptyMap[String, String]()
                val v: String = m.get("missing")
                if v == null { return "null"; }
                return v
              }
            }
            """, "JavaCollectionsEmptyMap.on");
        assertSuccess("null", result);
    }

    // infers type arguments for Collections.emptyMap from the expected type
    @Test public void test28InfersTypeArgumentsForCollectionsEmptyMapFromTheExpectedType() {
        var result = run("""

            class JavaCollectionsEmptyMapInferred {
            public:
              static def main(args: String[]): String {
                val m: Map[String, String] = Collections::emptyMap()
                val v: String = m.get("missing")
                if v == null { return "null"; }
                return v
              }
            }
            """, "JavaCollectionsEmptyMapInferred.on");
        assertSuccess("null", result);
    }

    // supports Collections.enumeration and list
    @Test public void test29SupportsCollectionsEnumerationAndList() {
        var result = run("""

            class JavaCollectionsEnumeration {
            public:
              static def main(args: String[]): String {
                val list: ArrayList[String] = new ArrayList[String]
                list.add("a")
                val e: Enumeration[String] = Collections::enumeration(list)
                val list2: ArrayList[String] = Collections::list(e)
                return list2.get(0)
              }
            }
            """, "JavaCollectionsEnumeration.on");
        assertSuccess("a", result);
    }

    // supports Comparator[Int] implemented with primitive Int parameters
    @Test public void test30SupportsComparatorIntImplementedWithPrimitiveIntParameters() {
        var result = run("""

            class IntComparator conforms Comparator[Int] {
            public:
              def compare(a: Int, b: Int): Int {
                return a - b
              }
            }

            class ComparatorIntTest {
            public:
              static def main(args: String[]): String {
                val list: ArrayList[Int] = new ArrayList[Int]
                list.add(5)
                list.add(1)
                list.add(3)
                Collections::sort(list, new IntComparator())
                return "" + list.get(0) + "," + list.get(1) + "," + list.get(2)
              }
            }
            """, "ComparatorIntTest.on");
        assertSuccess("1,3,5", result);
    }

    // supports Comparator[Double] implemented with primitive Double parameters
    @Test public void test31SupportsComparatorDoubleImplementedWithPrimitiveDoubleParameters() {
        var result = run("""

            class DoubleComparator conforms Comparator[Double] {
            public:
              def compare(a: Double, b: Double): Int {
                if a < b { return -1 }
                if a > b { return 1 }
                return 0
              }
            }

            class ComparatorDoubleTest {
            public:
              static def main(args: String[]): String {
                val list: ArrayList[Double] = new ArrayList[Double]
                list.add(3.14)
                list.add(1.5)
                list.add(2.0)
                Collections::sort(list, new DoubleComparator())
                return "" + list.get(0) + "," + list.get(1) + "," + list.get(2)
              }
            }
            """, "ComparatorDoubleTest.on");
        assertSuccess("1.5,2.0,3.14", result);
    }

    // supports Collections.newSetFromMap
    @Test public void test32SupportsCollectionsNewSetFromMap() {
        var result = run("""

            class JavaCollectionsNewSetFromMap {
            public:
              static def main(args: String[]): String {
                val m: HashMap[String, JBoolean] = new HashMap[String, JBoolean]
                val s: Set[String] = Collections::newSetFromMap(m)
                s.add("x")
                return "" + s.contains("x")
              }
            }
            """, "JavaCollectionsNewSetFromMap.on");
        assertSuccess("true", result);
    }
}
