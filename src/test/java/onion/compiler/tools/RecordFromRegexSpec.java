package onion.compiler.tools;

import org.junit.Test;

/**
 * Pattern-attached records: `record Name(c1: T1, ...) from re"..."` derives a typed
 * parser from the record shape. Two static methods are synthesized:
 *
 *   Name::parse(s: String): Name?        - ANCHORED match; converts each capture group
 *                                          to its component type; null on no-match or
 *                                          conversion failure (e.g. NumberFormatException).
 *   Name::parseAll(text: String): List   - splits text into lines, parses each, drops
 *                                          the nulls, returns the matches.
 *
 * Compile-time checks reuse the regex select-pattern machinery: a malformed regex is
 * E0059 and a capture-group / component-count mismatch is E0060. An unsupported
 * component type is E0061.
 */
public class RecordFromRegexSpec extends ShellTest {
    // record ... from re\"...\"

    // parses with mixed component types (String + Int)
    @Test public void test1ParsesWithMixedComponentTypesStringInt() {
        var result = run("""

            record Access(time: String, method: String, path: String, status: Int)
              from re"(\\S+) (\\w+) (\\S+) (\\d+)"
            class Test {
            public:
              static def main(args: String[]): String {
                val a: Access? = Access::parse("127.0.0.1 GET /index 200")
                if a != null {
                  return a.method() + " " + a.path() + " " + (a.status() + 1)
                } else {
                  return "FAIL"
                }
              }
            }
            """, "None");
        // status() + 1 == 201 proves status is a real Int, not a String
        assertSuccess("GET /index 201", result);
    }

    // returns null when the whole string does not match
    @Test public void test2ReturnsNullWhenTheWholeStringDoesNotMatch() {
        var result = run("""

            record Access(time: String, method: String, path: String, status: Int)
              from re"(\\S+) (\\w+) (\\S+) (\\d+)"
            class Test {
            public:
              static def main(args: String[]): String {
                val a: Access? = Access::parse("garbage line without enough fields")
                if a == null { return "no-match" } else { return "unexpected" }
              }
            }
            """, "None");
        assertSuccess("no-match", result);
    }

    // returns null when a capture cannot be converted to the component type
    @Test public void test3ReturnsNullWhenACaptureCannotBeConvertedToTheComponentType() {
        var result = run("""

            record Access(time: String, method: String, path: String, status: Int)
              from re"(\\S+) (\\w+) (\\S+) (\\w+)"
            class Test {
            public:
              static def main(args: String[]): String {
                // status capture "OK" is not a number -> NumberFormatException -> null
                val a: Access? = Access::parse("t GET /p OK")
                if a == null { return "convFail" } else { return "unexpected" }
              }
            }
            """, "None");
        assertSuccess("convFail", result);
    }

    // parseAll parses each line and skips the non-matching ones
    @Test public void test4ParseAllParsesEachLineAndSkipsTheNonMatchingOnes() {
        var result = run("""

            record Access(time: String, method: String, path: String, status: Int)
              from re"(\\S+) (\\w+) (\\S+) (\\d+)"
            class Test {
            public:
              static def main(args: String[]): String {
                val text: String = "1.1.1.1 GET /a 200\\nbadline\\n2.2.2.2 POST /b 404"
                val all: List[Access] = Access::parseAll(text)
                var sum: Int = 0
                foreach r: Access in all { sum = sum + r.status() }
                return all.size + ":" + sum
              }
            }
            """, "None");
        // 2 matches, statuses 200 + 404 = 604
        assertSuccess("2:604", result);
    }

    // supports all numeric/boolean component types
    @Test public void test5SupportsAllNumericBooleanComponentTypes() {
        var result = run("""

            record Row(s: String, i: Int, l: Long, d: Double, f: Float, b: Boolean, sh: Short, by: Byte)
              from re"(\\w+) (\\d+) (\\d+) ([\\d.]+) ([\\d.]+) (true|false) (\\d+) (\\d+)"
            class Test {
            public:
              static def main(args: String[]): String {
                val r: Row? = Row::parse("hi 42 9999999999 3.5 2.5 true 7 100")
                if r != null {
                  return r.s() + "|" + r.i() + "|" + r.l() + "|" + r.d() + "|" + r.f() + "|" + r.b() + "|" + r.sh() + "|" + r.by()
                } else {
                  return "FAIL"
                }
              }
            }
            """, "None");
        assertSuccess("hi|42|9999999999|3.5|2.5|true|7|100", result);
    }

    // rejects a capture-group / component-count mismatch at compile time (E0060)
    @Test public void test6RejectsACaptureGroupComponentCountMismatchAtCompileTimeE0060() {
        var result = run("""

            record R(a: String, b: String, c: String) from re"(\\S+) (\\S+)"
            class Test {
            public:
              static def main(args: String[]): String { return "x" }
            }
            """, "None");
        org.junit.Assert.assertFalse(result.succeeded());
    }

    // rejects a malformed regex literal at compile time (E0059)
    @Test public void test7RejectsAMalformedRegexLiteralAtCompileTimeE0059() {
        var result = run("""

            record R(a: String) from re"([unclosed"
            class Test {
            public:
              static def main(args: String[]): String { return "x" }
            }
            """, "None");
        org.junit.Assert.assertFalse(result.succeeded());
    }

    // rejects an unsupported component type at compile time (E0061)
    @Test public void test8RejectsAnUnsupportedComponentTypeAtCompileTimeE0061() {
        var result = run("""

            record Inner(x: Int);
            record R(a: String, b: Inner) from re"(\\S+) (\\S+)"
            class Test {
            public:
              static def main(args: String[]): String { return "x" }
            }
            """, "None");
        org.junit.Assert.assertFalse(result.succeeded());
    }

    // still rejects a nullable component whose inner type is unsupported (E0061)
    @Test public void test9StillRejectsANullableComponentWhoseInnerTypeIsUnsupportedE0061() {
        var result = run("""

            record Inner(x: Int);
            record R(a: String, b: Inner?) from re"(\\S+) (\\S+)"
            class Test {
            public:
              static def main(args: String[]): String { return "x" }
            }
            """, "None");
        org.junit.Assert.assertFalse(result.succeeded());
    }

    // accepts a nullable (T?) component and gives null for an unmatched optional group (#1967)
    @Test public void test10AcceptsANullableTComponentAndGivesNullForAnUnmatchedOptionalGroup1967() {
        var result = run("""

            record C(kind: String, scope: String?, subject: String)
              from re"(\\w+)(?:\\(([^)]*)\\))?: (.*)"
            class Test {
            public:
              static def main(args: String[]): String {
                val noScope: C? = C::parse("fix: no scope here")
                val withScope: C? = C::parse("fix(api): change api")
                val emptyScope: C? = C::parse("fix(): empty but present")
                if noScope == null || withScope == null || emptyScope == null { return "FAIL" }
                return (noScope.scope() == null) + "|" + withScope.scope() + "|" + (emptyScope.scope() == "")
              }
            }
            """, "None");
        // unmatched optional group -> real null; matched group still converts normally,
        // including a present-but-empty capture, which stays "" rather than becoming null
        assertSuccess("true|api|true", result);
    }

    // still gives \"\" (not null) for a non-nullable String component's unmatched optional group
    @Test public void test11StillGivesNotNullForANonNullableStringComponentSUnmatchedOptionalGroup() {
        var result = run("""

            record C(kind: String, scope: String, subject: String)
              from re"(\\w+)(?:\\(([^)]*)\\))?: (.*)"
            class Test {
            public:
              static def main(args: String[]): String {
                val c: C? = C::parse("fix: no scope here")
                if c == null { return "FAIL" }
                return "[" + c.scope() + "]"
              }
            }
            """, "None");
        assertSuccess("[]", result);
    }

    // accepts a nullable Int? component and gives null for an unmatched optional group
    @Test public void test12AcceptsANullableIntComponentAndGivesNullForAnUnmatchedOptionalGroup() {
        var result = run("""

            record Entry(name: String, retries: Int?)
              from re"(\\w+)(?: retries=(\\d+))?"
            class Test {
            public:
              static def main(args: String[]): String {
                val withRetries: Entry? = Entry::parse("task retries=3")
                val withoutRetries: Entry? = Entry::parse("task")
                if withRetries == null || withoutRetries == null { return "FAIL" }
                return withRetries.retries() + "|" + (withoutRetries.retries() == null)
              }
            }
            """, "None");
        assertSuccess("3|true", result);
    }

    // still allows `from` as an ordinary identifier
    @Test public void test13StillAllowsFromAsAnOrdinaryIdentifier() {
        var result = run("""

            class Test {
            public:
              static def from(x: Int): Int { return x + 1 }
              static def main(args: String[]): String {
                val from: Int = 41
                return "" + Test::from(from)
              }
            }
            """, "None");
        assertSuccess("42", result);
    }
}
