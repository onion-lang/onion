package onion.compiler.tools;

import org.junit.Test;

/**
 * `Yaml::stringify` quotes a String *value* that would be misread on parse-back
 * (contains `:`, `#`, a newline, or looks like a number/boolean — see
 * docs/reference/stdlib.md's Yaml::stringify section) but historically left the
 * map *key* unquoted. A key containing `": "` collided with the `key: value`
 * separator the parser looks for, silently losing part of the key into the value
 * instead of failing — the same "misread on parse-back" hazard the value side
 * already guards against.
 */
public class YamlKeyQuotingSpec extends ShellTest {
    // Yaml::stringify key quoting

    // round-trips a key containing a colon-space delimiter
    @Test public void test1RoundTripsAKeyContainingAColonSpaceDelimiter() {
        var result = run("""

            import { onion.Yaml::*; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val m = ["a: b": 1L]
                val y = Yaml::stringify(m)
                val back = (Yaml::parse(y) as Map)
                if !back.containsKey("a: b") { return "key lost" }
                val v = (back.get("a: b") as Long)
                if v != 1L { return "value corrupted: " + v }
                return "ok"
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // round-trips a key with leading/trailing whitespace
    @Test public void test2RoundTripsAKeyWithLeadingTrailingWhitespace() {
        var result = run("""

            import { onion.Yaml::*; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val m = [" pad ": 1L]
                val y = Yaml::stringify(m)
                val back = (Yaml::parse(y) as Map)
                if !back.containsKey(" pad ") { return "key lost" }
                return "ok"
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // round-trips a key and a value containing an inner double quote
    @Test public void test3RoundTripsAKeyAndAValueContainingAnInnerDoubleQuote() {
        var result = run("""

            import { onion.Yaml::*; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val m = ["5\\" tv": "a\\"b"]
                val back = (Yaml::parse(Yaml::stringify(m)) as Map)
                if !back.containsKey("5\\" tv") { return "key lost" }
                if back.get("5\\" tv") != "a\\"b" { return "value corrupted" }
                return "ok"
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // still renders a plain identifier-like key unquoted
    @Test public void test4StillRendersAPlainIdentifierLikeKeyUnquoted() {
        var result = run("""

            import { onion.Yaml::*; }
            class Test {
            public:
              static def main(args: String[]): String {
                val m = ["name": "Alice"]
                return Yaml::stringify(m)
              }
            }
            """, "None");
        assertSuccess("name: Alice\n", result);
    }
}
