package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for issue #133/#135 fixes: ?. with primitive-returning methods
 * keeps its nullable type (no unbox on the null path), nullable values
 * are accepted where Object is expected, and onion.IO wins over
 * java.lang.IO (Java 25+).
 */
public class SafeNavigationPrimitiveSpec extends ShellTest {
    // Safe navigation with primitive returns

    // yields null instead of NPE when the target is null
    @Test public void test1YieldsNullInsteadOfNPEWhenTheTargetIsNull() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val s: String? = null
                val n = s?.length()
                val t: String? = "hello"
                val m = t?.length()
                return "n=" + n + ",m=" + m
              }
            }
            """, "SafeNavPrimitive.on");
        assertSuccess("n=null,m=5", result);
    }

    // supports ?. on void-returning methods as a statement
    @Test public void test2SupportsOnVoidReturningMethodsAsAStatement() {
        var result = run("""

            class Greeter {
              var out: StringBuffer
            public:
              def this { this.out = new StringBuffer() }
              def hello(): void { this.out.append("hi") }
              def text(): String { return this.out.toString() }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val g: Greeter? = new Greeter()
                g?.hello()
                val none: Greeter? = null
                none?.hello()
                if g != null { return g.text() } else { return "?" }
              }
            }
            """, "SafeNavVoid.on");
        assertSuccess("hi", result);
    }

    // rejects indexing on a nullable receiver instead of crashing
    @Test public void test3RejectsIndexingOnANullableReceiverInsteadOfCrashing() {
        var result = run("""

            import { java.util.* }
            class Test {
            public:
              static def main(args: String[]): String {
                val xs: List? = new ArrayList()
                return "" + xs[0]
              }
            }
            """, "NullableIndexing.on");
        assertFailure(-1, result);
    }

    // passes nullable values where Object is expected
    @Test public void test4PassesNullableValuesWhereObjectIsExpected() {
        var result = run("""

            class Test {
            public:
              static def fmt(o: Object): String { return "" + o }
              static def main(args: String[]): String {
                val s: String? = null
                return fmt(s?.length())
              }
            }
            """, "NullableToObject.on");
        assertSuccess("null", result);
    }
}
