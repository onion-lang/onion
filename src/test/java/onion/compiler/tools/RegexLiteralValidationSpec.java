package onion.compiler.tools;

import org.junit.Test;

/**
 * An invalid `re"..."` literal must be rejected at compile time (E0059) in any
 * position, matching `case re"..."` / `from re"..."`. Previously an invalid
 * pattern in a val/expression position threw a raw PatternSyntaxException at run
 * time (with internal compiler frames in the trace).
 */
public class RegexLiteralValidationSpec extends ShellTest {
    // regex literal validation

    // rejects an invalid re\"...\" in a val binding at compile time
    @Test public void test1RejectsAnInvalidReInAValBindingAtCompileTime() {
        var r = run("val p = re\"(unclosed\"\nIO::println(\"x\")", "None");
        assertFailure(-1, r);
    }

    // rejects an invalid re\"...\" passed as an argument
    @Test public void test2RejectsAnInvalidRePassedAsAnArgument() {
        var r = run("IO::println(re\"[a-\")", "None");
        assertFailure(-1, r);
    }

    // accepts a valid re\"...\" literal
    @Test public void test3AcceptsAValidReLiteral() {
        var r = run("""

            class Test {
            public:
              static def main(args: String[]): Boolean {
                val p = re"\\d+-\\d+"
                return p.matcher("12-34").matches()
              }
            }
            """, "None");
        assertSuccess(true, r);
    }
}
