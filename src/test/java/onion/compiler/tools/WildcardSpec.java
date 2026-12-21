package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for wildcard type support in generics.
 * Tests cover:
 * - Wildcard syntax parsing (?, ? extends T, ? super T)
 * - Type compatibility with wildcards
 * - Passing wildcard-typed values to methods
 */
public class WildcardSpec extends ShellTest {
    // Wildcard types
    // basic wildcard syntax

    // accepts unbounded wildcard in type declaration
    @Test public void test1AcceptsUnboundedWildcardInTypeDeclaration() {
        var result = run("""

            import { java.util.List; java.util.ArrayList; }
            class Test {
            public:
              static def main(args: String[]): Int {
                val list: List[?] = new ArrayList[String]()
                return list.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(0, result);
    }

    // accepts upper bounded wildcard
    @Test public void test2AcceptsUpperBoundedWildcard() {
        var result = run("""

            import { java.util.List; java.util.ArrayList; }
            class Test {
            public:
              static def main(args: String[]): Int {
                val list: List[? extends Number] = new ArrayList[Integer]()
                return list.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(0, result);
    }

    // accepts lower bounded wildcard
    @Test public void test3AcceptsLowerBoundedWildcard() {
        var result = run("""

            import { java.util.List; java.util.ArrayList; }
            class Test {
            public:
              static def main(args: String[]): Int {
                val list: List[? super Integer] = new ArrayList[Number]()
                return list.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(0, result);
    }
    // wildcard type compatibility - covariance (? extends)

    // List[Integer] is assignable to List[? extends Number]
    @Test public void test4ListIntegerIsAssignableToListExtendsNumber() {
        var result = run("""

            import { java.util.List; java.util.ArrayList; }
            class Test {
            public:
              static def main(args: String[]): Int {
                val intList: List[Integer] = new ArrayList[Integer]()
                val numList: List[? extends Number] = intList
                return numList.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(0, result);
    }

    // List[? extends Integer] is assignable to List[? extends Number]
    @Test public void test5ListExtendsIntegerIsAssignableToListExtendsNumber() {
        var result = run("""

            import { java.util.List; java.util.ArrayList; }
            class Test {
            public:
              static def main(args: String[]): Int {
                val intList: List[? extends Integer] = new ArrayList[Integer]()
                val numList: List[? extends Number] = intList
                return numList.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(0, result);
    }

    // List[? extends T] is assignable to List[?]
    @Test public void test6ListExtendsTIsAssignableToList() {
        var result = run("""

            import { java.util.List; java.util.ArrayList; }
            class Test {
            public:
              static def main(args: String[]): Int {
                val intList: List[? extends Integer] = new ArrayList[Integer]()
                val anyList: List[?] = intList
                return anyList.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(0, result);
    }
    // wildcard type compatibility - contravariance (? super)

    // List[Number] is assignable to List[? super Integer]
    @Test public void test7ListNumberIsAssignableToListSuperInteger() {
        var result = run("""

            import { java.util.List; java.util.ArrayList; }
            class Test {
            public:
              static def main(args: String[]): Int {
                val numList: List[Number] = new ArrayList[Number]()
                val superList: List[? super Integer] = numList
                return superList.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(0, result);
    }

    // List[? super Number] is assignable to List[? super Integer]
    @Test public void test8ListSuperNumberIsAssignableToListSuperInteger() {
        var result = run("""

            import { java.util.List; java.util.ArrayList; }
            class Test {
            public:
              static def main(args: String[]): Int {
                val superNum: List[? super Number] = new ArrayList[Object]()
                val superInt: List[? super Integer] = superNum
                return superInt.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(0, result);
    }
    // passing wildcard-typed values to methods

    // passes List[Integer] to method expecting List[? extends Number]
    @Test public void test9PassesListIntegerToMethodExpectingListExtendsNumber() {
        var result = run("""

            import { java.util.List; java.util.ArrayList; }
            class Test {
            public:
              static def sumList(list: List[? extends Number]): Int {
                var sum = 0
                val iter = list.iterator()
                while(iter.hasNext()) {
                  val n = iter.next()
                  sum = sum + n.intValue()
                }
                return sum
              }
              static def main(args: String[]): Int {
                val list = new ArrayList[Integer]()
                list.add(1)
                list.add(2)
                list.add(3)
                return sumList(list)
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(6, result);
    }

    // passes List[? extends Integer] to method expecting List[? extends Number]
    @Test public void test10PassesListExtendsIntegerToMethodExpectingListExtendsNumber() {
        var result = run("""

            import { java.util.List; java.util.ArrayList; }
            class Test {
            public:
              static def processNumbers(list: List[? extends Number]): Int {
                return list.size()
              }
              static def main(args: String[]): Int {
                val list: List[? extends Integer] = new ArrayList[Integer]()
                return processNumbers(list)
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(0, result);
    }

    // passes List[Number] to method expecting List[? super Integer]
    @Test public void test11PassesListNumberToMethodExpectingListSuperInteger() {
        var result = run("""

            import { java.util.List; java.util.ArrayList; }
            class Test {
            public:
              static def addIntegers(list: List[? super Integer]): Unit {
                list.add(1)
                list.add(2)
              }
              static def main(args: String[]): Int {
                val list = new ArrayList[Number]()
                addIntegers(list)
                return list.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(2, result);
    }
    // wildcard with Java interop

    // calls Java method returning wildcard type
    @Test public void test12CallsJavaMethodReturningWildcardType() {
        var result = run("""

            import { java.util.Collections; java.util.ArrayList; }
            class Test {
            public:
              static def main(args: String[]): Int {
                val list = new ArrayList[Integer]()
                list.add(3)
                list.add(1)
                list.add(2)
                Collections::sort(list)
                return list.get(0)
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(1, result);
    }
    // nested wildcards

    // handles List[List[? extends Number]]
    @Test public void test13HandlesListListExtendsNumber() {
        var result = run("""

            import { java.util.List; java.util.ArrayList; }
            class Test {
            public:
              static def main(args: String[]): Int {
                val innerList = new ArrayList[Integer]()
                innerList.add(42)
                val outerList = new ArrayList[List[? extends Number]]()
                outerList.add(innerList)
                return outerList.size()
              }
            }
            \s\s\s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(1, result);
    }
}
