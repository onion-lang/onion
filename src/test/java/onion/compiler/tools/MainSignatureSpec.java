package onion.compiler.tools;

import org.junit.Test;

/**
 * A top-level `main` whose parameter list fits none of the supported shapes —
 * a single `String[]` (argv), all scalars (auto-CLI), or a scalar prefix plus a
 * trailing `String[]` rest collector — used to compile to a SILENT no-op (the
 * body landed on an unreachable overload). It must now be a clean error.
 */
public class MainSignatureSpec extends ShellTest {

    // rejects main with String[] first and an extra parameter (was a silent no-op)
    @Test public void test1RejectsMainWithStringFirstAndAnExtraParameterWasASilentNoOp() {
        var result = run("""

             def main(args: String[], flag: Boolean = false): void {
               IO::println("BODY RAN")
             }
            \s\s\s\s\s\s\
            """, "None", "x");
        assertFailure(-1, result);
    }

    // still accepts the conventional single String[] main
    @Test public void test2StillAcceptsTheConventionalSingleStringMain() {
        var result = run("""

             def main(args: String[]): String {
               return "ok"
             }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess("ok", result);
    }
}
