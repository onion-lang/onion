package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for issue #135: nested class references (Map.Entry resolves to
 * java.util.Map$Entry through imports) and dotted type names in type
 * positions like foreach.
 */
public class NestedClassSpec extends ShellTest {
    // Nested class references

    // uses Map.Entry as the foreach element type
    @Test public void test1UsesMapEntryAsTheForeachElementType() {
        var result = run("""

            import { java.util.Map }
            class Test {
            public:
              static def main(args: String[]): String {
                val m = ["a": 1, "b": 2]
                var s = ""
                foreach e: Map.Entry in m.entrySet() {
                  s = s + e.getKey() + "=" + e.getValue() + ";"
                }
                return s
              }
            }
            """, "MapEntryForeach.on");
        assertSuccess("a=1;b=2;", result);
    }
}
