package onion.compiler.tools;

import org.junit.Test;

/**
 * `Yaml::parse`/`Yaml::stringify` now also handle a top-level YAML sequence of flat
 * block mappings (`- key: value` items), the shape `derive!(Yaml)`'s `fromYamlList`
 * needs (#1978). An element itself stays a flat mapping — no nested maps/sequences
 * within an item, same "flat" scope the mapping format already had.
 */
public class YamlSequenceSpec extends ShellTest {
    // Yaml::parse / Yaml::stringify on a top-level sequence

    // parses a sequence of flat mappings into a List of LinkedHashMap
    @Test public void test1ParsesASequenceOfFlatMappingsIntoAListOfLinkedHashMap() {
        var result = run("""

            import { onion.Yaml::*; java.util.List; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val parsed = Yaml::parse("- name: Alice\\n  age: 30\\n- name: Bob\\n  age: 25\\n")
                val list = (parsed as List)
                if list.size != 2 { return "size=" + list.size }
                val m0 = (list.get(0) as Map)
                val m1 = (list.get(1) as Map)
                return m0.get("name") + "," + m0.get("age") + "," + m1.get("name") + "," + m1.get("age")
              }
            }
            """, "None");
        assertSuccess("Alice,30,Bob,25", result);
    }

    // stringifies a List of Maps into a YAML sequence of flat mappings
    @Test public void test2StringifiesAListOfMapsIntoAYAMLSequenceOfFlatMappings() {
        var result = run("""

            import { onion.Yaml::*; java.util.ArrayList; java.util.List; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val m0: Map[String, Object] = ["x": 1L, "y": 2L]
                val m1: Map[String, Object] = ["x": 3L, "y": 4L]
                val list: List[Object] = new ArrayList[Object]() as List[Object]
                list.add(m0)
                list.add(m1)
                return Yaml::stringify(list)
              }
            }
            """, "None");
        assertSuccess("- x: 1\n  y: 2\n- x: 3\n  y: 4\n", result);
    }

    // round-trips a sequence through stringify then parse
    @Test public void test3RoundTripsASequenceThroughStringifyThenParse() {
        var result = run("""

            import { onion.Yaml::*; java.util.ArrayList; java.util.List; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val m0: Map[String, Object] = ["name": "Alice", "age": 30L]
                val m1: Map[String, Object] = ["name": "Bob", "age": 25L]
                val list: List[Object] = new ArrayList[Object]() as List[Object]
                list.add(m0)
                list.add(m1)
                val back = (Yaml::parse(Yaml::stringify(list)) as List)
                if back.size != 2 { return "size=" + back.size }
                if back.get(0) == m0 && back.get(1) == m1 { return "ok" } else { return "mismatch" }
              }
            }
            """, "None");
        assertSuccess("ok", result);
    }

    // still parses a flat mapping (non-sequence) the same as before
    @Test public void test4StillParsesAFlatMappingNonSequenceTheSameAsBefore() {
        var result = run("""

            import { onion.Yaml::*; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val parsed = (Yaml::parse("name: Alice\\nage: 30\\n") as Map)
                return parsed.get("name") + "," + parsed.get("age")
              }
            }
            """, "None");
        assertSuccess("Alice,30", result);
    }
}
