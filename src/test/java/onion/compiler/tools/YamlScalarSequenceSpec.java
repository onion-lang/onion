package onion.compiler.tools;

import org.junit.Test;

/** A top-level sequence of scalars is out of Yaml's scope, and the error says so (#3274). */
public class YamlScalarSequenceSpec extends ShellTest {

    // a sequence of scalars is reported as out of scope, not as a missing colon
    @Test public void test1ASequenceOfScalarsIsReportedAsOutOfScopeNotAsAMissingColon() {
        var result = run("""

             static def main(args: String[]): Int {
               try {
                 Yaml::parse("- 1\\n- 2\\n")
                 return -1
               } catch e: Yaml.YamlParseException {
                 if e.message().contains("out of scope") && e.message().contains("Json") && !e.message().contains("no colon") {
                   return e.getLine()
                 }
                 return -2
               }
             }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess(1, result);
    }

    // a sequence of mappings still parses
    @Test public void test2ASequenceOfMappingsStillParses() {
        var result = run("""

             static def main(args: String[]): Int {
               val xs = Yaml::parse("- a: 1\\n- a: 2\\n") as java.util.List
               return xs.size()
             }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess(2, result);
    }
}
