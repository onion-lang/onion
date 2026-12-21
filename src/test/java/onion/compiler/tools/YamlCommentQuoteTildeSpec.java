package onion.compiler.tools;

import org.junit.Test;

/**
 * `Yaml::parse` scalar handling for three real-config shapes it previously missed (#2081):
 * a trailing ` #comment` kept as part of the value instead of stripped, a single-quoted
 * `'...'` string left with its quotes instead of unquoted, and `~` read back as the literal
 * string `"~"` instead of `null`. A comment or quote char inside a quoted value must still
 * survive untouched.
 */
public class YamlCommentQuoteTildeSpec extends ShellTest {
    // Yaml::parse trailing comments, single-quoted strings, and ~

    // strips a trailing # comment and still infers the value's real type
    @Test public void test1StripsATrailingCommentAndStillInfersTheValueSRealType() {
        var result = run("""

            import { onion.Yaml::*; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val m = (Yaml::parse("a: 1 # note\\n") as Map)
                val v = m.get("a")
                if v.getClass().getName() != "java.lang.Long" { return "wrong type: " + v }
                return v.toString()
              }
            }
            """, "None");
        assertSuccess("1", result);
    }

    // unquotes a single-quoted string value
    @Test public void test2UnquotesASingleQuotedStringValue() {
        var result = run("""

            import { onion.Yaml::*; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val m = (Yaml::parse("b: 'hello'\\n") as Map)
                return (m.get("b") as String)
              }
            }
            """, "None");
        assertSuccess("hello", result);
    }

    // keeps a # inside a single-quoted value, not treating it as a comment
    @Test public void test3KeepsAInsideASingleQuotedValueNotTreatingItAsAComment() {
        var result = run("""

            import { onion.Yaml::*; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val m = (Yaml::parse("b: 'q # no'\\n") as Map)
                return (m.get("b") as String)
              }
            }
            """, "None");
        assertSuccess("q # no", result);
    }

    // unescapes a doubled '' inside a single-quoted value to one literal '
    @Test public void test4UnescapesADoubledInsideASingleQuotedValueToOneLiteral() {
        var result = run("""

            import { onion.Yaml::*; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val m = (Yaml::parse("b: 'it''s here'\\n") as Map)
                return (m.get("b") as String)
              }
            }
            """, "None");
        assertSuccess("it's here", result);
    }

    // parses ~ as null
    @Test public void test5ParsesAsNull() {
        var result = run("""

            import { onion.Yaml::*; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val m = (Yaml::parse("c: ~\\n") as Map)
                if m.get("c") == null { return "null" } else { return "not-null: " + m.get("c") }
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // still keeps a trailing comment, a # inside quotes, and ~ unquoted together, matching the filed repro
    @Test public void test6StillKeepsATrailingCommentAInsideQuotesAndUnquotedTogetherMatchingTheFiledRepro() {
        var result = run("""

            import { onion.Yaml::*; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val m = (Yaml::parse("a: 1 # note\\nb: 'q # no'\\nc: ~\\n") as Map)
                return m.get("a") + "|" + m.get("b") + "|" + (if m.get("c") == null { "null" } else { "not-null" })
              }
            }
            """, "None");
        assertSuccess("1|q # no|null", result);
    }

    // still quotes a double-quoted string containing a # unchanged
    @Test public void test7StillQuotesADoubleQuotedStringContainingAUnchanged() {
        var result = run("""

            import { onion.Yaml::*; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val m = (Yaml::parse("b: \\"q # no\\"\\n") as Map)
                return (m.get("b") as String)
              }
            }
            """, "None");
        assertSuccess("q # no", result);
    }
}
