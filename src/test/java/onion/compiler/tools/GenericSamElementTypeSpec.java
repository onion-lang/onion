package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for issue #232: when a lambda with untyped parameters is passed to a
 * Java generic functional interface whose SAM parameter is a type variable
 * bound to a wildcard (e.g. Consumer<? super E>, Predicate<? super E>,
 * Comparator<? super E>), the receiver's concrete element type must propagate
 * to the lambda parameter. Previously the parameter was inferred as Object
 * (the wildcard's upper bound), so element method calls failed with E0005.
 */
public class GenericSamElementTypeSpec extends ShellTest {
    // generic SAM element type propagation

    // propagates element type into a bare Consumer lambda (forEach)
    @Test public void test1PropagatesElementTypeIntoABareConsumerLambdaForEach() {
        var result = run("""

            import { java.util.* }
            class Test {
            public:
              static def main(args: String[]): String {
                val list = new ArrayList[String]()
                list.add("hi")
                val sb = new StringBuffer()
                list.forEach((x) -> sb.append(x.toUpperCase()))
                return sb.toString()
              }
            }
            """, "SamForEach.on");
        assertSuccess("HI", result);
    }

    // propagates element type into a bare Predicate lambda (removeIf)
    @Test public void test2PropagatesElementTypeIntoABarePredicateLambdaRemoveIf() {
        var result = run("""

            import { java.util.* }
            class Test {
            public:
              static def main(args: String[]): String {
                val list = new ArrayList[String]()
                list.add("bb")
                list.add("c")
                list.add("ddd")
                list.removeIf((x) -> x.length() > 2)
                return list.toString()
              }
            }
            """, "SamRemoveIf.on");
        assertSuccess("[bb, c]", result);
    }

    // propagates element type into a bare Comparator lambda (List.sort)
    @Test public void test3PropagatesElementTypeIntoABareComparatorLambdaListSort() {
        var result = run("""

            import { java.util.* }
            class Test {
            public:
              static def main(args: String[]): String {
                val list = new ArrayList[String]()
                list.add("bb")
                list.add("aaa")
                list.add("c")
                list.sort((a, b) -> a.compareTo(b))
                return list.toString()
              }
            }
            """, "SamListSort.on");
        assertSuccess("[aaa, bb, c]", result);
    }

    // propagates element type into a bare Comparator lambda (Collections.sort)
    @Test public void test4PropagatesElementTypeIntoABareComparatorLambdaCollectionsSort() {
        var result = run("""

            import { java.util.* }
            class Test {
            public:
              static def main(args: String[]): String {
                val list = new ArrayList[String]()
                list.add("bb")
                list.add("aaa")
                list.add("c")
                Collections::sort(list, (a, b) -> a.compareTo(b))
                return list.toString()
              }
            }
            """, "SamCollectionsSort.on");
        assertSuccess("[aaa, bb, c]", result);
    }

    // still honors an explicit lambda parameter type
    @Test public void test5StillHonorsAnExplicitLambdaParameterType() {
        var result = run("""

            import { java.util.* }
            class Test {
            public:
              static def main(args: String[]): String {
                val list = new ArrayList[String]()
                list.add("hi")
                val sb = new StringBuffer()
                list.forEach((x: String) -> sb.append(x.toUpperCase()))
                return sb.toString()
              }
            }
            """, "SamExplicit.on");
        assertSuccess("HI", result);
    }

    // still infers element type for the builtin extension pipeline
    @Test public void test6StillInfersElementTypeForTheBuiltinExtensionPipeline() {
        var result = run("""

            import { java.util.* }
            class Test {
            public:
              static def main(args: String[]): String {
                val list = new ArrayList[String]()
                list.add("hi")
                return list.map { s -> s.toUpperCase() }.toString()
              }
            }
            """, "SamBuiltinMap.on");
        assertSuccess("[HI]", result);
    }
}
