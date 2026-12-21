package onion.compiler.tools;

import org.junit.Test;

/**
 * Primitive-exact overload selection (Java most-specific tiebreak).
 *
 * `java.util.List` declares both `remove(int)` (remove by index) and
 * `remove(Object)` (remove by value). Calling `list.remove(1)` with an Onion
 * `Int` is applicable to both, and the subtype rule leaves them incomparable.
 * The resolver now prefers the candidate whose formal parameter is the exact
 * matching primitive, mirroring Java: `remove(1)` removes index 1.
 */
public class PrimitiveOverloadSpec extends ShellTest {
    // primitive-exact overload selection

    // selects remove(int) over remove(Object) for an Int argument
    @Test public void test1SelectsRemoveIntOverRemoveObjectForAnIntArgument() {
        var result = run("""

            import { java.util.* }
            class Test {
            public:
              static def main(args: String[]): String {
                val list = new ArrayList[String]()
                list.add("a")
                list.add("b")
                list.add("c")
                list.remove(1)
                return list.size() + ":" + list.get(0) + list.get(1)
              }
            }
            """, "None");
        // remove(1) removes index 1 ("b"), leaving ["a", "c"]
        assertSuccess("2:ac", result);
    }

    // removes by value when given a non-primitive Object
    @Test public void test2RemovesByValueWhenGivenANonPrimitiveObject() {
        var result = run("""

            import { java.util.* }
            class Test {
            public:
              static def main(args: String[]): String {
                val list = new ArrayList[String]()
                list.add("a")
                list.add("b")
                list.add("c")
                list.remove("b")
                return list.size() + ":" + list.get(0) + list.get(1)
              }
            }
            """, "None");
        // remove("b") removes the value "b", leaving ["a", "c"]
        assertSuccess("2:ac", result);
    }

    // resolves a user-defined primitive vs Object overload to the primitive
    @Test public void test3ResolvesAUserDefinedPrimitiveVsObjectOverloadToThePrimitive() {
        var result = run("""

            class Over {
            public:
              def pick(x: Int): String { return "int" }
              def pick(x: Object): String { return "object" }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val o = new Over()
                return o.pick(7)
              }
            }
            """, "None");
        assertSuccess("int", result);
    }
}
