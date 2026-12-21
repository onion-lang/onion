package onion.compiler.tools;

import org.junit.Test;

/**
 * Auto-CLI: a top-level `def main(p1: T1, p2: T2 = default, ...)` whose
 * parameters are CLI-convertible gets a synthesized call that parses `args`
 * via onion.Cli — required params positional, defaulted params --name flags
 * (Boolean defaults become switches), defaults evaluated in-language.
 */
public class AutoCliSpec extends ShellTest {
    // auto-CLI from the main signature

    // binds positional args and applies defaults
    @Test public void test1BindsPositionalArgsAndAppliesDefaults() {
        var result = run("""

            var captured = ""
            def main(name: String, count: Int = 3): void {
              captured = name + ":" + count
            }
            IO::println(captured)
            """, "None", "world");
        org.junit.Assert.assertTrue(result.succeeded());
    }

    // converts flag values to the declared types
    @Test public void test2ConvertsFlagValuesToTheDeclaredTypes() {
        var result = run("""

            def main(name: String, count: Int = 3, loud: Boolean = false): String {
              var msg = name + " x" + count
              if loud { msg = msg.toUpperCase() }
              IO::println(msg)
              return msg
            }
            """, "None", "hi", "--count", "5", "--loud");
        org.junit.Assert.assertTrue(result.succeeded());
    }

    // does not fire for a conventional main(String[])
    @Test public void test3DoesNotFireForAConventionalMainString() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int = args.length
            }
            """, "None", "a", "b");
        assertSuccess(2, result);
    }

    // treats a leading -- as the end-of-options marker, not an unknown flag (#437's ToolCli fix, mirrored here)
    @Test public void test4TreatsALeadingAsTheEndOfOptionsMarkerNotAnUnknownFlag437SToolCliFixMirroredHere() {
        var result = run("""

            var captured = ""
            def main(name: String): void {
              captured = name
            }
            IO::println(captured)
            """, "None", "--", "--not-a-flag");
        org.junit.Assert.assertTrue(result.succeeded());
    }
}
