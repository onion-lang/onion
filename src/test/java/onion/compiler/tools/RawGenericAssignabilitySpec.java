package onion.compiler.tools;

import org.junit.Test;

/**
 * Onion forbids raw generic types: a generic type used without type arguments
 * (e.g. `new ArrayList()` or a `List` annotation) is a compile error (E0066).
 * An applied type such as `ArrayList[String]` is still assignable where
 * `List[String]` is expected, per the usual subtype rule.
 */
public class RawGenericAssignabilitySpec extends ShellTest {
    // raw generic types are forbidden

    // rejects a raw `new ArrayList()`
    @Test public void test1RejectsARawNewArrayList() {
        var result = run("""

            import { java.util.* }
            class Test {
            public:
              static def make(): List[String] {
                val list = new ArrayList()
                list.add("hello")
                return list
              }
              static def main(args: String[]): String {
                return make().get(0)
              }
            }
            """, "None");
        assertFailure(-1, result);
    }

    // rejects a raw `List` annotation
    @Test public void test2RejectsARawListAnnotation() {
        var result = run("""

            import { java.util.* }
            class Test {
            public:
              static def size(xs: List): Int {
                return xs.size()
              }
              static def main(args: String[]): Int {
                val raw: List[String] = ["a", "b"]
                return size(raw)
              }
            }
            """, "None");
        assertFailure(-1, result);
    }

    // accepts an applied ArrayList[String] where List[String] is expected
    @Test public void test3AcceptsAnAppliedArrayListStringWhereListStringIsExpected() {
        var result = run("""

            import { java.util.* }
            class Test {
            public:
              static def main(args: String[]): String {
                val list: List[String] = new ArrayList[String]()
                list.add("ok")
                return list.get(0)
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }
}
