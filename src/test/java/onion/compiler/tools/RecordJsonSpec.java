package onion.compiler.tools;

import org.junit.Test;

/**
 * Bidirectional `derive!(Json)`: a record's shape derives both directions of JSON
 * serialization. `derive!` is a macro-style code derivation (the `!` marks expansion at
 * the use site), not a type class. Two static methods are synthesized:
 *
 *   Name::fromJson(s: String): Name?   - parses JSON, fills components by name; null on
 *                                        parse failure or a missing/wrong-typed numeric key.
 *   Name::toJson(v: Name): String      - renders the record as a JSON object string.
 *
 * They round-trip: fromJson(toJson(v)) == v for scalar components. Unsupported component
 * types are E0062; unknown markers are E0063. Coexists with a `from re"..."` clause.
 */
public class RecordJsonSpec extends ShellTest {
    // record ... derive!(Json)

    // round-trips scalar components (String/Int/Long/Double/Boolean)
    @Test public void test1RoundTripsScalarComponentsStringIntLongDoubleBoolean() {
        var result = run("""

            record Rec(name: String, age: Int, big: Long, ratio: Double, flag: Boolean) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val v = new Rec("ko", 3, 100L, 3.5, true)
                val v2 = Rec::fromJson(Rec::toJson(v))
                if v2 == null { return "null" }
                if v2 == v { return "ok" } else { return "mismatch" }
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // round-trips a Float component read from JSON
    @Test public void test2RoundTripsAFloatComponentReadFromJSON() {
        var result = run("""

            record F(ratio: Float) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val v = F::fromJson("{\\"ratio\\": 2.5}")
                if v == null { return "null" }
                val v2 = F::fromJson(F::toJson(v))
                if v2 != null && v2 == v { return "ok" } else { return "ng" }
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // round-trips a Float component built from a literal `f`/`F` suffix
    @Test public void test3RoundTripsAFloatComponentBuiltFromALiteralFFSuffix() {
        var result = run("""

            record F(ratio: Float) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val v1 = new F(2.5f)
                val v2 = new F(3.5F)
                val r1 = F::fromJson(F::toJson(v1))
                val r2 = F::fromJson(F::toJson(v2))
                if r1 != null && r1 == v1 && r2 != null && r2 == v2 { return "ok" } else { return "ng" }
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // reads Short and Byte components from JSON
    @Test public void test4ReadsShortAndByteComponentsFromJSON() {
        var result = run("""

            record S(a: Short, b: Byte) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val v = S::fromJson("{\\"a\\": 1, \\"b\\": 2}")
                if v == null { return "null" }
                return "" + (v.a() + v.b())
              }
            }
            """, "None");
        assertSuccess("3", result);
    }

    // toJson renders fields the parser reads back (real values, not strings)
    @Test public void test5ToJsonRendersFieldsTheParserReadsBackRealValuesNotStrings() {
        var result = run("""

            record Pt(x: Int, y: Int) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val p = Pt::fromJson(Pt::toJson(new Pt(3, 4)))
                if p == null { return "null" }
                return "" + (p.x() + p.y())
              }
            }
            """, "None");
        assertSuccess("7", result);
    }

    // fromJson returns null on malformed JSON
    @Test public void test6FromJsonReturnsNullOnMalformedJSON() {
        var result = run("""

            record Pt(x: Int, y: Int) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val p = Pt::fromJson("not json at all")
                if p == null { return "null" } else { return "got" }
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // fromJson returns null when a numeric key is missing
    @Test public void test7FromJsonReturnsNullWhenANumericKeyIsMissing() {
        var result = run("""

            record Pt(x: Int, y: Int) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val p = Pt::fromJson("{\\"x\\": 1}")
                if p == null { return "null" } else { return "got" }
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // fromJson returns null when a String key is missing
    @Test public void test8FromJsonReturnsNullWhenAStringKeyIsMissing() {
        // The numeric case above fails via an unboxing NPE that fromMap's try/catch already
        // catches. A missing String key has no such NPE -- Json::getString just returns Java
        // null -- so fromMap must check for it explicitly, or a record declared with a
        // non-nullable `String` component silently ends up holding a null field.
        var result = run("""

            record Pt(name: String, x: Int) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val p = Pt::fromJson("{\\"x\\": 1}")
                if p == null { return "null" } else { return "got" }
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // rejects an unsupported component type (E0062)
    @Test public void test9RejectsAnUnsupportedComponentTypeE0062() {
        var result = run("""

            record Inner(z: Int)
            record Bad(a: String, b: Inner) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String { return "x" }
            }
            """, "None");
        org.junit.Assert.assertFalse(result.succeeded());
    }

    // round-trips a present nullable scalar component (String?) (#1969)
    @Test public void test10RoundTripsAPresentNullableScalarComponentString1969() {
        var result = run("""

            record Person(name: String, nickname: String?) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val v = new Person("Ko", "ko-chan")
                val v2 = Person::fromJson(Person::toJson(v))
                if v2 == null { return "null" }
                if v2 == v { return "ok" } else { return "mismatch" }
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // round-trips a nullable scalar component that is null, as a real JSON null (#1969)
    @Test public void test11RoundTripsANullableScalarComponentThatIsNullAsARealJSONNull1969() {
        var result = run("""

            record Person(name: String, nickname: String?) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val v = new Person("Ko", null)
                val j = Person::toJson(v)
                if !j.contains("\\"nickname\\":null") { return "not-null-literal: " + j }
                val v2 = Person::fromJson(j)
                if v2 == null { return "null" }
                if v2 == v { return "ok" } else { return "mismatch" }
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // reads an absent key as null for a nullable scalar component (#1969)
    @Test public void test12ReadsAnAbsentKeyAsNullForANullableScalarComponent1969() {
        var result = run("""

            record Person(name: String, nickname: String?) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val v = Person::fromJson("{\\"name\\": \\"Ko\\"}")
                if v == null { return "null" }
                if v.nickname() == null { return "ok" } else { return "not-null: " + v.nickname() }
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // a nullable Int? component present with the wrong JSON type still fails the whole record (#1969)
    @Test public void test13ANullableIntComponentPresentWithTheWrongJSONTypeStillFailsTheWholeRecord1969() {
        var result = run("""

            record Person(name: String, age: Int?) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val v = Person::fromJson("{\\"name\\": \\"Ko\\", \\"age\\": \\"not-a-number\\"}")
                if v == null { return "null" } else { return "built" }
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // rejects an unknown derive! marker (E0063)
    @Test public void test14RejectsAnUnknownDeriveMarkerE0063() {
        var result = run("""

            record U(a: String) derive!(Bogus)
            class Test {
            public:
              static def main(args: String[]): String { return "x" }
            }
            """, "None");
        org.junit.Assert.assertFalse(result.succeeded());
    }

    // coexists with a from re\"...\" clause (parse + fromJson + toJson)
    @Test public void test15CoexistsWithAFromReClauseParseFromJsonToJson() {
        var result = run("""

            record Access(host: String, status: Int)
              from re"(\\S+) (\\d+)" derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val a = Access::parse("1.2.3.4 200")
                if a == null { return "noparse" }
                val a2 = Access::fromJson(Access::toJson(a))
                if a2 != null && a2 == a { return "ok" } else { return "ng" }
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // fromJsonList parses a JSON array into a List[R]
    @Test public void test16FromJsonListParsesAJSONArrayIntoAListR() {
        var result = run("""

            record Pt(x: Int, y: Int) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val pts = Pt::fromJsonList("[{\\"x\\": 1, \\"y\\": 2}, {\\"x\\": 3, \\"y\\": 4}]")
                if pts.size != 2 { return "size=" + pts.size }
                val p0: Pt = pts[0]
                val p1: Pt = pts[1]
                return "" + (p0.x() + p0.y() + p1.x() + p1.y())
              }
            }
            """, "None");
        assertSuccess("10", result);
    }

    // fromJsonList skips elements that don't fit, rather than failing the whole array
    @Test public void test17FromJsonListSkipsElementsThatDonTFitRatherThanFailingTheWholeArray() {
        var result = run("""

            record Pt(x: Int, y: Int) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val pts = Pt::fromJsonList("[{\\"x\\": 1, \\"y\\": 2}, {\\"x\\": 1}, \\"not an object\\"]")
                return "" + pts.size
              }
            }
            """, "None");
        assertSuccess("1", result);
    }

    // fromJsonList skips an element missing a String key, not just a numeric one
    @Test public void test18FromJsonListSkipsAnElementMissingAStringKeyNotJustANumericOne() {
        var result = run("""

            record Item(name: String, qty: Int) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val items = Item::fromJsonList("[{\\"name\\": \\"apple\\", \\"qty\\": 3}, {\\"qty\\": 5}, {\\"name\\": \\"plum\\", \\"qty\\": 2}]")
                return "" + items.size
              }
            }
            """, "None");
        assertSuccess("2", result);
    }

    // fromJsonList returns an empty List on malformed JSON or a non-array top level
    @Test public void test19FromJsonListReturnsAnEmptyListOnMalformedJSONOrANonArrayTopLevel() {
        var result = run("""

            record Pt(x: Int, y: Int) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val a = Pt::fromJsonList("not json at all")
                val b = Pt::fromJsonList("{\\"x\\": 1, \\"y\\": 2}")
                return "" + a.size + "," + b.size
              }
            }
            """, "None");
        assertSuccess("0,0", result);
    }

    // keeps `derive` usable as an ordinary identifier
    @Test public void test20KeepsDeriveUsableAsAnOrdinaryIdentifier() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val derive = 41
                return "" + (derive + 1)
              }
            }
            """, "None");
        assertSuccess("42", result);
    }
}
