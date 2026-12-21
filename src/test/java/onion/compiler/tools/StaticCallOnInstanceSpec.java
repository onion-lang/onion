package onion.compiler.tools;

import org.junit.Test;

/**
 * `s::m()` where `s` is a local variable is the Java/Kotlin habit of using the
 * static-member operator for an instance call. Instead of the generic
 * "type s not found" (E0003), the compiler points at `.` (E0071). A genuine
 * static call on a type name is unaffected.
 */
public class StaticCallOnInstanceSpec extends ShellTest {

    // reports E0071 for :: on a local variable
    @Test public void test1ReportsE0071ForOnALocalVariable() {
        var result = run("""

             static def main(args: String[]): void {
               val s: String = "hi"
               IO::println(s::length())
             }
            \s\s\s\s\s\s\
            """, "None");
        assertFailure(-1, result);
    }

    // reports the E0071 code specifically (not just a generic failure)
    @Test public void test2ReportsTheE0071CodeSpecificallyNotJustAGenericFailure() {
        org.junit.Assert.assertTrue(errorCodes("""

            class Test {
            public:
              static def main(args: String[]): void {
                val s: String = "hi"
                IO::println(s::length())
              }
            }
            """, "test.on", 10).contains("E0071"));
    }

    // still allows a genuine static call on a type
    @Test public void test3StillAllowsAGenuineStaticCallOnAType() {
        var result = run("""

             static def main(args: String[]): String {
               return Long::toString(42L)
             }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess("42", result);
    }

    // a real type wins over a like-named local (no E0071 misfire)
    @Test public void test4ARealTypeWinsOverALikeNamedLocalNoE0071Misfire() {
        var result = run("""

             class Helper { public: static def greet(): String = "hi" }
             class Main { public: static def main(args: String[]): String {
               val Helper = "shadow"
               return Helper::greet()
             }}
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess("hi", result);
    }
}
