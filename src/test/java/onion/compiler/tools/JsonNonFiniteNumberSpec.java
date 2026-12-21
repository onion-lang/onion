package onion.compiler.tools;

import org.junit.Test;

/**
 * `Json::stringify` wrote a `Double`/`Float` NaN or +/-Infinity as the bare word
 * (`NaN`, `Infinity`, `-Infinity`), which is not a JSON number -- no conformant parser,
 * `Json::parse` included, can read it back. JSON (RFC 8259) has no token for a
 * non-finite number at all, so the only values that round-trip are the ones `Json::parse`
 * itself can ever produce: `null`, a finite double, or a string. Mirroring
 * `JSON.stringify`'s well-known JS behavior, a non-finite number now stringifies as the
 * JSON literal `null` instead.
 */
public class JsonNonFiniteNumberSpec extends ShellTest {

    // stringifies a Double NaN as the JSON literal null
    @Test public void test1StringifiesADoubleNaNAsTheJSONLiteralNull() {
        var result = run("""

            import { onion.Json; }
             static def main(args: String[]): String {
               return Json::stringify(0.0d / 0.0d)
             }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess("null", result);
    }

    // stringifies Double positive and negative infinity as the JSON literal null
    @Test public void test2StringifiesDoublePositiveAndNegativeInfinityAsTheJSONLiteralNull() {
        var result = run("""

            import { onion.Json; }
             static def main(args: String[]): String {
               return Json::stringify(1.0d / 0.0d) + "|" + Json::stringify(-1.0d / 0.0d)
             }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess("null|null", result);
    }

    // stringifies a Float NaN/Infinity as the JSON literal null too
    @Test public void test3StringifiesAFloatNaNInfinityAsTheJSONLiteralNullToo() {
        var result = run("""

            import { onion.Json; }
             static def main(args: String[]): String {
               return Json::stringify(0.0f / 0.0f) + "|" + Json::stringify(1.0f / 0.0f)
             }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess("null|null", result);
    }

    // leaves a finite double untouched
    @Test public void test4LeavesAFiniteDoubleUntouched() {
        var result = run("""

            import { onion.Json; }
             static def main(args: String[]): String {
               return Json::stringify(3.5)
             }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess("3.5", result);
    }

    // round-trips a map with a NaN value through parse(stringify(...)) as a real null
    @Test public void test5RoundTripsAMapWithANaNValueThroughParseStringifyAsARealNull() {
        var result = run("""

            import { onion.Json; }
             static def main(args: String[]): String {
               val m = ["a": 0.0d / 0.0d, "b": 3.5]
               val s = Json::stringify(m)
               val back = Json::parse(s) as Map
               return back["a"] + "|" + back["b"]
             }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess("null|3.5", result);
    }
}
