package onion.compiler.tools;

import org.junit.Test;

/**
 * Regex patterns in select: `case re"..." (g1, g2)` matches a String subject
 * against an ANCHORED regex literal and binds its capture groups. The literal
 * is validated at compile time: a malformed pattern is E0059 and a group
 * count / binding count mismatch is E0060.
 */
public class RegexPatternSpec extends ShellTest {
    // re\"...\" patterns in select

    // matches and binds capture groups
    @Test public void test1MatchesAndBindsCaptureGroups() {
        var result = run("""

            class Test {
            public:
              static def route(request: String): String {
                return select request {
                  case re"GET (\\S+) HTTP/(\\S+)" (path, ver): "get " + path + " v" + ver
                  case re"POST (\\S+)" (path): "post " + path
                  case re"PING": "pong"
                  else: "bad"
                }
              }
              static def main(args: String[]): String {
                return route("GET /a HTTP/1.1") + ";" + route("POST /u") + ";" + route("PING") + ";" + route("zzz")
              }
            }
            """, "None");
        assertSuccess("get /a v1.1;post /u;pong;bad", result);
    }

    // supports guards over the bound groups
    @Test public void test2SupportsGuardsOverTheBoundGroups() {
        var result = run("""

            class Test {
            public:
              static def classify(s: String): String {
                return select s {
                  case re"(\\d+)-(\\d+)" (lo, hi) when Integer::parseInt(lo) < 20: "low " + lo + ".." + hi
                  case re"(\\d+)-(\\d+)" (lo, hi): "high " + lo
                  else: "other"
                }
              }
              static def main(args: String[]): String {
                return classify("12-34") + ";" + classify("99-1") + ";" + classify("xx")
              }
            }
            """, "None");
        assertSuccess("low 12..34;high 99;other", result);
    }

    // is anchored: a substring match does not count
    @Test public void test3IsAnchoredASubstringMatchDoesNotCount() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return select "abc123def" {
                  case re"\\d+": "digits"
                  else: "no"
                }
              }
            }
            """, "None");
        assertSuccess("no", result);
    }

    // rejects a group/binding count mismatch at compile time (E0060)
    @Test public void test4RejectsAGroupBindingCountMismatchAtCompileTimeE0060() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return select "x" {
                  case re"(\\d+)-(\\d+)" (a): a
                  else: "no"
                }
              }
            }
            """, "None");
        org.junit.Assert.assertFalse(result.succeeded());
    }

    // rejects a malformed regex literal at compile time (E0059)
    @Test public void test5RejectsAMalformedRegexLiteralAtCompileTimeE0059() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return select "x" {
                  case re"([unclosed" (a): a
                  else: "no"
                }
              }
            }
            """, "None");
        org.junit.Assert.assertFalse(result.succeeded());
    }
}
