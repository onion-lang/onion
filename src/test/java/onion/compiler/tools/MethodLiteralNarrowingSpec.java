package onion.compiler.tools;

import org.junit.Test;

/**
 * Constant narrowing at a method call site: an integer literal (or its
 * negation) that fits a Byte/Short/Char parameter's range should be accepted
 * exactly as it already is for a constructor call site (issue #374) and for
 * plain assignment (`val b: Byte = 100`).
 */
public class MethodLiteralNarrowingSpec extends ShellTest {
    // constant narrowing at a method call site

    // narrows negative literals to Short/Byte top-level function parameters
    @Test public void test1NarrowsNegativeLiteralsToShortByteTopLevelFunctionParameters() {
        assertSuccess(-7, run("""

            def takesShort(x: Short): Int { return x as Int }
            def takesByte(x: Byte): Int { return x as Int }
            def main(args: String[]): Int { return takesShort(-3) + takesByte(-4) }
            \s\s\s\s\s\s\s\s\
            """, "None"));
    }

    // narrows a positive literal to a Byte instance method parameter
    @Test public void test2NarrowsAPositiveLiteralToAByteInstanceMethodParameter() {
        assertSuccess(100, run("""

            class C {
            public:
              def takesByte(b: Byte): Int { return b as Int }
            }
            def main(args: String[]): Int { return new C().takesByte(100) }
            \s\s\s\s\s\s\s\s\
            """, "None"));
    }

    // still rejects an out-of-range literal at a method call site
    @Test public void test3StillRejectsAnOutOfRangeLiteralAtAMethodCallSite() {
        assertFailure(-1, run("""

            def takesByte(b: Byte): Int { return b as Int }
            def main(args: String[]): Int { return takesByte(200) }
            \s\s\s\s\s\s\s\s\
            """, "None"));
    }
}
