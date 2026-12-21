package onion.compiler.tools;

import org.junit.Test;

/**
 * Bidirectional pattern-attached records: when a `record ... from re"..."`
 * pattern is invertible (purely literal text + flat top-level capture groups),
 * a `format(v: Name): String` method is synthesized alongside parse/parseAll —
 * the inverse direction. It renders each component into its group's slot, so
 * `parse(format(x)) == x` holds for data that doesn't collide with the
 * literals. Non-invertible patterns (non-literal separators such as `\s+`,
 * `.`, alternation, quantified/nested groups) get no `format`.
 */
public class RecordFormatSpec extends ShellTest {
    // derived format (the inverse direction)

    // reconstructs the exact source string
    @Test public void test1ReconstructsTheExactSourceString() {
        var result = run("""

            record Access(time: String, method: String, path: String, status: Int)
              from re"(\\S+) (\\w+) (\\S+) (\\d+)"
            class Test {
            public:
              static def main(args: String[]): String {
                val a = Access::parse("1.2.3.4 GET /index 200")
                if a != null { return Access::format(a) }
                return "?"
              }
            }
            """, "None");
        assertSuccess("1.2.3.4 GET /index 200", result);
    }

    // round-trips parse . format for typed components
    @Test public void test2RoundTripsParseFormatForTypedComponents() {
        var result = run("""

            record Pt(x: Int, y: Int) from re"(\\d+),(\\d+)"
            class Test {
            public:
              static def main(args: String[]): String {
                val p = Pt::parse("3,4")
                if p == null { return "no-parse" }
                val s = Pt::format(p)
                val q = Pt::parse(s)
                if q == null { return "no-roundtrip" }
                return s + ";" + (q.x() + q.y())
              }
            }
            """, "None");
        assertSuccess("3,4;7", result);
    }

    // formats with literal fragments around groups
    @Test public void test3FormatsWithLiteralFragmentsAroundGroups() {
        var result = run("""

            record Kv(key: String, value: String) from re"(\\w+)=(\\w+);"
            class Test {
            public:
              static def main(args: String[]): String {
                val k = Kv::parse("name=onion;")
                if k != null { return Kv::format(k) }
                return "?"
              }
            }
            """, "None");
        assertSuccess("name=onion;", result);
    }

    // does NOT derive format for a non-literal separator (\\s+)
    @Test public void test4DoesNOTDeriveFormatForANonLiteralSeparatorS() {
        var result = run("""

            record Span(a: Int, b: Int) from re"(\\d+)\\s+(\\d+)"
            class Test {
            public:
              static def main(args: String[]): String {
                val s = Span::parse("1   2")
                if s != null { return Span::format(s) }
                return "?"
              }
            }
            """, "None");
        org.junit.Assert.assertFalse(result.succeeded());
    }

    // still parses fine even when format is not derivable
    @Test public void test5StillParsesFineEvenWhenFormatIsNotDerivable() {
        var result = run("""

            record Span(a: Int, b: Int) from re"(\\d+)\\s+(\\d+)"
            class Test {
            public:
              static def main(args: String[]): Int {
                val s = Span::parse("10   20")
                if s == null { return -1 }
                return s.a() + s.b()
              }
            }
            """, "None");
        assertSuccess(30, result);
    }
}
