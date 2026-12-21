package onion.compiler.tools;

import org.junit.Test;

/**
 * `Origin` is the runtime counterpart to the compiler's `onion.compiler.Location`:
 * where a value came from, in the text it was read out of.
 *
 * Onion had no such type — `provenance`, `sourceSpan` and `valueOrigin` matched nothing
 * repo-wide — so a parse failure could not say which line it happened on even when the
 * underlying parser knew (`Json.JsonParseException.position`, `Yaml.YamlParseException.line`
 * are both discarded by the generated code). Everything that reports a boundary failure
 * with a position is built on this.
 */
public class OriginSpec extends ShellTest {
    // Origin

    // carries source, line, column and span
    @Test public void test1CarriesSourceLineColumnAndSpan() {
        var result = run("""
            import { onion.Origin; }
            class Test {
            public:
              static def main(args: String[]): String {
                val o = new Origin("access.log", 12, 5, 7)
                return o.source() + "|" + o.line() + "|" + o.column() + "|" + o.span()
              }
            }
            """, "None");
        assertSuccess("access.log|12|5|7", result);
    }

    // renders as file:line:column, the form every compiler prints
    @Test public void test2RendersAsFileLineColumnTheFormEveryCompilerPrints() {
        var result = run("""
            import { onion.Origin; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Origin::at("access.log", 12, 5).describe()
              }
            }
            """, "None");
        assertSuccess("access.log:12:5", result);
    }

    // defaults the span to a single character via at()
    @Test public void test3DefaultsTheSpanToASingleCharacterViaAt() {
        var result = run("""
            import { onion.Origin; }
            class Test {
            public:
              static def main(args: String[]): Int {
                return Origin::at("x.on", 1, 1).span()
              }
            }
            """, "None");
        assertSuccess(1, result);
    }

    // names a line with no column as just file:line
    @Test public void test4NamesALineWithNoColumnAsJustFileLine() {
        // Json reports a character offset and Yaml a line; neither has a column, so an
        // Origin built from them must not invent one.
        var result = run("""
            import { onion.Origin; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Origin::atLine("data.json", 4).describe()
              }
            }
            """, "None");
        assertSuccess("data.json:4", result);
    }

    // compares by value, so defects can be deduplicated
    @Test public void test5ComparesByValueSoDefectsCanBeDeduplicated() {
        var result = run("""
            import { onion.Origin; }
            class Test {
            public:
              static def main(args: String[]): Boolean {
                return Origin::at("a.on", 1, 2) == Origin::at("a.on", 1, 2)
              }
            }
            """, "None");
        assertSuccess(true, result);
    }

    // covers a span of characters via spanning()
    @Test public void test6CoversASpanOfCharactersViaSpanning() {
        var result = run("""
            import { onion.Origin; }
            class Test {
            public:
              static def main(args: String[]): String {
                val o = Origin::spanning("a.on", 3, 8, 4)
                return o.source() + "|" + o.line() + "|" + o.column() + "|" + o.span()
              }
            }
            """, "None");
        assertSuccess("a.on|3|8|4", result);
    }

    // clamps a non-positive span to at least one character via spanning()
    @Test public void test7ClampsANonPositiveSpanToAtLeastOneCharacterViaSpanning() {
        // Origin.spanning(..., span) takes Math.max(1, span); a parser that computed a
        // zero-or-negative span (e.g. an empty match) must still get a valid Origin.
        var result = run("""
            import { onion.Origin; }
            class Test {
            public:
              static def main(args: String[]): Int {
                return Origin::spanning("a.on", 3, 8, 0).span()
              }
            }
            """, "None");
        assertSuccess(1, result);
    }

    // shifts to a line within an enclosing text, for per-line parsing
    @Test public void test8ShiftsToALineWithinAnEnclosingTextForPerLineParsing() {
        // `S.lines` parses each line separately; each sub-parse reports positions relative
        // to its own line and has to be lifted back into the whole document.
        var result = run("""
            import { onion.Origin; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Origin::at("log.txt", 1, 3).onLine(40).describe()
              }
            }
            """, "None");
        assertSuccess("log.txt:40:3", result);
    }

    // knows whether a column is present, as opposed to only a line
    @Test public void test9KnowsWhetherAColumnIsPresentAsOpposedToOnlyALine() {
        var result = run("""
            import { onion.Origin; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Origin::at("x.on", 1, 3).hasColumn() + "|" + Origin::atLine("x.on", 1).hasColumn()
              }
            }
            """, "None");
        assertSuccess("true|false", result);
    }

    // retargets to a different source via inSource(), keeping line, column and span
    @Test public void test10RetargetsToADifferentSourceViaInSourceKeepingLineColumnAndSpan() {
        // A sub-parse may only learn which document it came from after the fact (e.g. an
        // included file); inSource() moves an already-built Origin without re-deriving it.
        var result = run("""
            import { onion.Origin; }
            class Test {
            public:
              static def main(args: String[]): String {
                val o = Origin::at("a.on", 3, 8).inSource("b.on")
                return o.source() + "|" + o.line() + "|" + o.column()
              }
            }
            """, "None");
        assertSuccess("b.on|3|8", result);
    }
}
