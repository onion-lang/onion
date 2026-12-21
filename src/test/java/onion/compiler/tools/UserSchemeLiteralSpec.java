package onion.compiler.tools;

import org.junit.Test;

/**
 * User-definable scheme-prefixed raw literals: for ANY identifier prefix,
 * {@code prefix"..."} desugars to the unqualified call {@code prefix("...")}
 * with the body kept RAW (backslashes verbatim, no escape processing) — the
 * same behavior the built-in re/file/http prefixes have. A user defines a
 * custom prefix simply by defining a function of that name.
 */
public class UserSchemeLiteralSpec extends ShellTest {
    // user-defined scheme-prefixed literals

    // a user prefix desugars to prefix(\"raw\")
    @Test public void test1AUserPrefixDesugarsToPrefixRaw() {
        var result = run("""

            class Test {
            public:
              static def sql(q: String): String = "[SQL] " + q
              static def main(args: String[]): String {
                return sql"SELECT * FROM t"
              }
            }
            """, "None");
        assertSuccess("[SQL] SELECT * FROM t", result);
    }

    // multiple user prefixes coexist
    @Test public void test2MultipleUserPrefixesCoexist() {
        var result = run("""

            class Test {
            public:
              static def money(m: String): String = "money=" + m
              static def slug(s: String): String = s.replace(" ", "-")
              static def main(args: String[]): String {
                return money"$19.99" + "|" + slug"hello world"
              }
            }
            """, "None");
        assertSuccess("money=$19.99|hello-world", result);
    }

    // the body is RAW — backslashes and escaped quotes pass through verbatim
    @Test public void test3TheBodyIsRAWBackslashesAndEscapedQuotesPassThroughVerbatim() {
        // Onion source raw"a\d\"b": the raw body is the 6 chars a \ d \ " b.
        // (In this Scala string, \\ is one backslash and \" is one double-quote.)
        var result = run("""

            class Test {
            public:
              static def raw(s: String): Int = s.length()
              static def main(args: String[]): Int {
                return raw"a\\d\\"b"
              }
            }
            """, "None");
        assertSuccess(6, result);
    }

    // an undefined prefix is a clean method-not-found, not a crash
    @Test public void test4AnUndefinedPrefixIsACleanMethodNotFoundNotACrash() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return nope"hi"
              }
            }
            """, "None");
        assertFailure(-1, result);
    }
}
