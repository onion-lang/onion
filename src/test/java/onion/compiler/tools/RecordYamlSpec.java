package onion.compiler.tools;

import org.junit.Test;

/**
 * `derive!(Yaml)` — the same record⇄Map core as `derive!(Json)`, projected through the
 * Yaml stdlib (`toYaml = Yaml::stringify(toMap(v))`, `fromYaml = fromMap(Yaml::parse(s))`).
 * `fromYaml(toYaml(v)) == v` round-trips for scalar components. Coexists with
 * `derive!(Json)` on one record (toMap/fromMap shared, no duplicate synthesis). Yaml is a
 * flat block-mapping subset with Json-compatible scalar type inference.
 */
public class RecordYamlSpec extends ShellTest {
    // record ... derive!(Yaml)

    // round-trips scalar components (String/Int/Long/Double/Boolean)
    @Test public void test1RoundTripsScalarComponentsStringIntLongDoubleBoolean() {
        var result = run("""

            record Rec(name: String, age: Int, big: Long, ratio: Double, flag: Boolean) derive!(Yaml)
            class Test {
            public:
              static def main(args: String[]): String {
                val v = new Rec("ko", 3, 100L, 3.5, true)
                val v2 = Rec::fromYaml(Rec::toYaml(v))
                if v2 == null { return "null" }
                if v2 == v { return "ok" } else { return "mismatch" }
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // reads Float / Short / Byte from YAML and round-trips
    @Test public void test2ReadsFloatShortByteFromYAMLAndRoundTrips() {
        var result = run("""

            record N(f: Float, sh: Short, by: Byte) derive!(Yaml)
            class Test {
            public:
              static def main(args: String[]): String {
                val v = N::fromYaml("f: 2.5\\nsh: 9\\nby: 4")
                if v == null { return "null" }
                val v2 = N::fromYaml(N::toYaml(v))
                if v2 != null && v2 == v { return "ok" } else { return "ng" }
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // fromYaml returns null on malformed YAML
    @Test public void test3FromYamlReturnsNullOnMalformedYAML() {
        var result = run("""

            record Pt(x: Int, y: Int) derive!(Yaml)
            class Test {
            public:
              static def main(args: String[]): String {
                val p = Pt::fromYaml("this has no colon")
                if p == null { return "null" } else { return "got" }
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // fromYaml returns null when a numeric key is missing
    @Test public void test4FromYamlReturnsNullWhenANumericKeyIsMissing() {
        var result = run("""

            record Pt(x: Int, y: Int) derive!(Yaml)
            class Test {
            public:
              static def main(args: String[]): String {
                val p = Pt::fromYaml("x: 1")
                if p == null { return "null" } else { return "got" }
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // fromYaml returns null when a String key is missing
    @Test public void test5FromYamlReturnsNullWhenAStringKeyIsMissing() {
        // The numeric case above fails via an unboxing NPE that fromMap's try/catch already
        // catches. A missing String key has no such NPE -- Json::getString (shared by the
        // Yaml path too) just returns Java null -- so fromMap must check for it explicitly.
        var result = run("""

            record Pt(name: String, x: Int) derive!(Yaml)
            class Test {
            public:
              static def main(args: String[]): String {
                val p = Pt::fromYaml("x: 1")
                if p == null { return "null" } else { return "got" }
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // keeps number-looking and bool-looking strings as String (quote round-trip)
    @Test public void test6KeepsNumberLookingAndBoolLookingStringsAsStringQuoteRoundTrip() {
        var result = run("""

            record W(a: String, b: String) derive!(Yaml)
            class Test {
            public:
              static def main(args: String[]): String {
                val w = new W("123", "true")
                val w2 = W::fromYaml(W::toYaml(w))
                if w2 == null { return "null" }
                return w2.a() + "," + w2.b()
              }
            }
            """, "None");
        assertSuccess("123,true", result);
    }

    // rejects an unsupported component type (E0062)
    @Test public void test7RejectsAnUnsupportedComponentTypeE0062() {
        // RecordJsonSpec covers this for derive!(Json); derive!(Yaml) shares the same
        // TypingOutlinePass.isDataDerivableType check (both markers reuse one toMap/fromMap
        // core), but had no direct regression here before this test.
        var result = run("""

            record Inner(z: Int)
            record Bad(a: String, b: Inner) derive!(Yaml)
            class Test {
            public:
              static def main(args: String[]): String { return "x" }
            }
            """, "None");
        org.junit.Assert.assertFalse(result.succeeded());
    }

    // round-trips a nullable scalar component (String?), present and null (#1969)
    @Test public void test8RoundTripsANullableScalarComponentStringPresentAndNull1969() {
        var result = run("""

            record Person(name: String, nickname: String?) derive!(Yaml)
            class Test {
            public:
              static def main(args: String[]): String {
                val v1 = new Person("Ko", "ko-chan")
                val v1b = Person::fromYaml(Person::toYaml(v1))
                if v1b == null || v1b != v1 { return "present-mismatch" }
                val v2 = new Person("Ko", null)
                val v2b = Person::fromYaml(Person::toYaml(v2))
                if v2b == null || v2b != v2 { return "null-mismatch" }
                if v2b.nickname() != null { return "not-null: " + v2b.nickname() }
                return "ok"
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // coexists with derive!(Json) — all four methods on one record
    @Test public void test9CoexistsWithDeriveJsonAllFourMethodsOnOneRecord() {
        var result = run("""

            record U(name: String, age: Int) derive!(Json, Yaml)
            class Test {
            public:
              static def main(args: String[]): String {
                val u = new U("ko", 3)
                val viaJson = U::fromJson(U::toJson(u))
                val viaYaml = U::fromYaml(U::toYaml(u))
                if viaJson != null && viaYaml != null && viaJson == u && viaYaml == u { return "ok" } else { return "ng" }
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // fromYamlList parses a YAML sequence of flat mappings into a List[R]
    @Test public void test10FromYamlListParsesAYAMLSequenceOfFlatMappingsIntoAListR() {
        var result = run("""

            record Pt(x: Int, y: Int) derive!(Yaml)
            class Test {
            public:
              static def main(args: String[]): String {
                val pts = Pt::fromYamlList("- x: 1\\n  y: 2\\n- x: 3\\n  y: 4\\n")
                if pts.size != 2 { return "size=" + pts.size }
                val p0: Pt = pts[0]
                val p1: Pt = pts[1]
                return "" + (p0.x() + p0.y() + p1.x() + p1.y())
              }
            }
            """, "None");
        assertSuccess("10", result);
    }

    // fromYamlList skips elements that don't fit, rather than failing the whole sequence
    @Test public void test11FromYamlListSkipsElementsThatDonTFitRatherThanFailingTheWholeSequence() {
        var result = run("""

            record Pt(x: Int, y: Int) derive!(Yaml)
            class Test {
            public:
              static def main(args: String[]): String {
                val pts = Pt::fromYamlList("- x: 1\\n  y: 2\\n- x: 1\\n- name: not a point\\n")
                return "" + pts.size
              }
            }
            """, "None");
        assertSuccess("1", result);
    }

    // fromYamlList skips an element missing a String key, not just a numeric one
    @Test public void test12FromYamlListSkipsAnElementMissingAStringKeyNotJustANumericOne() {
        var result = run("""

            record Item(name: String, qty: Int) derive!(Yaml)
            class Test {
            public:
              static def main(args: String[]): String {
                val items = Item::fromYamlList("- name: apple\\n  qty: 3\\n- qty: 5\\n- name: plum\\n  qty: 2\\n")
                return "" + items.size
              }
            }
            """, "None");
        assertSuccess("2", result);
    }

    // fromYamlList returns an empty List on malformed YAML or a non-sequence top level
    @Test public void test13FromYamlListReturnsAnEmptyListOnMalformedYAMLOrANonSequenceTopLevel() {
        var result = run("""

            record Pt(x: Int, y: Int) derive!(Yaml)
            class Test {
            public:
              static def main(args: String[]): String {
                val a = Pt::fromYamlList("x: 1\\ny: 2\\n")
                val b = Pt::fromYamlList("no colon here")
                return "" + a.size + "," + b.size
              }
            }
            """, "None");
        assertSuccess("0,0", result);
    }
}
