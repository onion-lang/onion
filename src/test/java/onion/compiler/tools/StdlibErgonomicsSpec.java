package onion.compiler.tools;

import org.junit.Test;

/** Round-4 audit fixes: Rand accepting List, enum constant args rejected. */
public class StdlibErgonomicsSpec extends ShellTest {
    // Rand with list literals

    // accepts a list literal in choice and shuffle
    @Test public void test1AcceptsAListLiteralInChoiceAndShuffle() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = ["a", "b", "c"]
                val c = Rand::choice(xs)
                val s = Rand::shuffle(xs)
                return "" + (c != null) + ":" + s.size()
              }
            }
            """, "RandList.on");
        assertSuccess("true:3", result);
    }
    // Enum constant arguments

    // rejects constant arguments when the enum declares no parameters
    @Test public void test2RejectsConstantArgumentsWhenTheEnumDeclaresNoParameters() {
        var result = run("""

            enum Planet { MERCURY(1.0), EARTH(2.0) }
            class Test {
            public:
              static def main(args: String[]): String { return Planet::EARTH.name() }
            }
            """, "EnumArgs.on");
        assertFailure(-1, result);
    }
    // Files glob and list

    // globs files and pipelines the result
    @Test public void test3GlobsFilesAndPipelinesTheResult() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                new java.io.File("/tmp/onion-glob-test").mkdirs()
                Files::writeText("/tmp/onion-glob-test/a.on", "x")
                Files::writeText("/tmp/onion-glob-test/b.on", "y")
                Files::writeText("/tmp/onion-glob-test/c.txt", "z")
                val found = Files::glob("/tmp/onion-glob-test", "*.on")
                Files::delete("/tmp/onion-glob-test/a.on")
                Files::delete("/tmp/onion-glob-test/b.on")
                Files::delete("/tmp/onion-glob-test/c.txt")
                return found.toString()
              }
            }
            """, "GlobBasic.on");
        assertSuccess("[a.on, b.on]", result);
    }
    // Json values

    // navigates JSON with indexing and as-conversions
    @Test public void test4NavigatesJSONWithIndexingAndAsConversions() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val v = Json::value("{\\"name\\": \\"onion\\", \\"tags\\": [\\"jvm\\"], \\"meta\\": {\\"stars\\": 30}}")
                return v["name"].asString() + ":" + v["tags"][0].asString() +
                  ":" + (v["meta"]["stars"].asInt() + 1) + ":" + v["missing"].isNull()
              }
            }
            """, "JsonValueNav.on");
        assertSuccess("onion:jvm:31:true", result);
    }
}
