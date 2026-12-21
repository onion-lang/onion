package onion.compiler.tools;

import org.junit.Test;

/**
 * #3323: `Json::parse` failed with "Invalid number format" on an integer beyond `Long`,
 * and read `1e400` as Infinity, which `Json::stringify` then wrote as `null`.
 * An integer beyond `Long` is now read as a `BigInteger` (the value round-trips);
 * a number whose magnitude is beyond `Double` is a parse error saying so.
 */
public class JsonBigNumberSpec extends ShellTest {

    // keeps an integer beyond Long through parse and stringify
    @Test public void test1KeepsAnIntegerBeyondLongThroughParseAndStringify() {
        var result = run("""

            import { onion.Json; }
             static def main(args: String[]): String {
               return Json::stringify(Json::parse("[18446744073709551615, -12345678901234567890, 7]"))
             }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess("[18446744073709551615,-12345678901234567890,7]", result);
    }

    // rejects a number beyond Double instead of reading it as Infinity
    @Test public void test2RejectsANumberBeyondDoubleInsteadOfReadingItAsInfinity() {
        var result = run("""

            import { onion.Json; }
             static def main(args: String[]): String {
               var out = ""
               foreach s in ["1e400", "[-1e400]"] {
                 try { out = out + Json::stringify(Json::parse(s)) + ";" }
                 catch e: Exception { out = out + (if e.message().contains("out of range") { "range" } else { e.message() }) + ";" }
               }
               return out
             }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess("range;range;", result);
    }
}
