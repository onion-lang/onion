package onion.compiler.tools;

import org.junit.Test;

/**
 * Constant narrowing (issue #374): an integer literal (or its negation) that
 * fits a Byte/Short/Char parameter's range should be accepted at a
 * constructor call site, exactly as it already is for `val b: Byte = 100`.
 */
public class ConstructorLiteralNarrowingSpec extends ShellTest {
    // constant narrowing at a constructor call site

    // narrows negative literals to Short/Byte record components
    @Test public void test1NarrowsNegativeLiteralsToShortByteRecordComponents() {
        assertSuccess(-7, run("""

            record All(s: String, sh: Short, by: Byte)
            def main(args: String[]): Int {
              val a = new All("hi", -3, -4)
              return (a.sh() as Int) + (a.by() as Int)
            }
            \s\s\s\s\s\s\s\s\
            """, "None"));
    }

    // narrows a positive literal to a Byte constructor parameter
    @Test public void test2NarrowsAPositiveLiteralToAByteConstructorParameter() {
        assertSuccess(100, run("""

            class C {
              public: val b: Byte
              def this(b: Byte) { this.b = b }
            }
            def main(args: String[]): Int { return new C(100).b as Int }
            \s\s\s\s\s\s\s\s\
            """, "None"));
    }

    // still rejects an out-of-range literal at a constructor call site
    @Test public void test3StillRejectsAnOutOfRangeLiteralAtAConstructorCallSite() {
        assertFailure(-1, run("""

            class C {
              public: val b: Byte
              def this(b: Byte) { this.b = b }
            }
            def main(args: String[]): Int { return new C(200).b as Int }
            \s\s\s\s\s\s\s\s\
            """, "None"));
    }
}
