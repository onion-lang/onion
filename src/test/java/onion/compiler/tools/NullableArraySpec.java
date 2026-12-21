package onion.compiler.tools;

import org.junit.Test;

/**
 * Arrays whose element type is nullable (`T?[]`). The component is a NullableType, not a
 * plain ClassType, which used to crash member-selection accessibility checking
 * (`arr.length` on a `String?[]` raised an internal compiler error). Element access and
 * the `length` property must both work.
 */
public class NullableArraySpec extends ShellTest {
    // nullable-element arrays (T?[])

    // reads .length without an ICE (regression)
    @Test public void test1ReadsLengthWithoutAnICERegression() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val arr = new String?[3]
                arr[0] = "x"
                return arr[0] + "/" + arr.length
              }
            }
            """, "None");
        assertSuccess("x/3", result);
    }

    // leaves unset nullable elements as null
    @Test public void test2LeavesUnsetNullableElementsAsNull() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val arr = new String?[2]
                if arr[0] == null { return "null" } else { return "set" }
              }
            }
            """, "None");
        assertSuccess("null", result);
    }
}
