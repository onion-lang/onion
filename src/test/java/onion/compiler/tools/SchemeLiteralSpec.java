package onion.compiler.tools;

import org.junit.Test;

/**
 * Scheme-prefixed raw string literals: re"..." / file"..." / http"..." desugar
 * to the unqualified calls re(...) / file(...) / http(...), resolved through
 * the default static imports (onion.Resources). The body is raw — backslashes
 * pass through verbatim, so regex patterns need no double escaping.
 */
public class SchemeLiteralSpec extends ShellTest {
    // scheme-prefixed literals

    // re\"...\" yields a compiled Pattern with raw backslashes
    @Test public void test1ReYieldsACompiledPatternWithRawBackslashes() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Boolean {
                val p = re"\\d+-\\d+"
                return p.matcher("12-34").matches()
              }
            }
            """, "None");
        assertSuccess(true, result);
    }

    // file\"...\" yields a FileResource equal to the function form
    @Test public void test2FileYieldsAFileResourceEqualToTheFunctionForm() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val a = file"/tmp/does-not-exist-xyz"
                val b = file("/tmp/does-not-exist-xyz")
                return a.path() + ":" + b.path() + ":" + a.exists()
              }
            }
            """, "None");
        assertSuccess("/tmp/does-not-exist-xyz:/tmp/does-not-exist-xyz:false", result);
    }

    // http\"...\" yields an HttpResource carrying the URL
    @Test public void test3HttpYieldsAnHttpResourceCarryingTheURL() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return http"https://example.com/x".url()
              }
            }
            """, "None");
        assertSuccess("https://example.com/x", result);
    }

    // identifiers named re/file/http still work
    @Test public void test4IdentifiersNamedReFileHttpStillWork() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val file = "name"
                val re = 42
                return file.length() + re
              }
            }
            """, "None");
        assertSuccess(46, result);
    }
    // Csv stdlib

    // parses RFC4180 quoting and maps header rows
    @Test public void test5ParsesRFC4180QuotingAndMapsHeaderRows() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val rows = Csv::parse("a,b\\n1,\\"x,\\"\\"y\\"\\"\\"\\n")
                val recs = Csv::parseWithHeader("name,amount\\nA,10\\n")
                return rows[1][1] + "|" + recs[0].get("amount")
              }
            }
            """, "None");
        assertSuccess("x,\"y\"|10", result);
    }
}
