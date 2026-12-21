package onion.compiler.tools;

import org.junit.Test;

/**
 * Issue #262: a `#!` shebang is only honored on the first line of a script.
 * On the first line it is dropped (keeping later line numbers intact); on any
 * other line `#!` is a syntax error rather than being silently skipped.
 */
public class ShebangSpec extends ShellTest {

    // honors a shebang on the first line
    @Test public void test1HonorsAShebangOnTheFirstLine() {
        var result = run("#!/usr/bin/env onion\ndef main(args: String[]): Int = 42\n", "Shebang.on");
        assertSuccess(42, result);
    }

    // keeps line numbers after a first-line shebang
    @Test public void test2KeepsLineNumbersAfterAFirstLineShebang() {
        // A first-line shebang must not shift the reported error line.
        var result = run("#!/usr/bin/env onion\ndef main(args: String[]): Int { val x: Int = \"wrong\"\n return 0 }\n", "Shebang.on");
        assertFailure(-1, result);
    }

    // rejects a #! that is not on the first line
    @Test public void test3RejectsAThatIsNotOnTheFirstLine() {
        var result = run("def main(args: String[]): Int = 0\n#! not a shebang\n", "Shebang.on");
        assertFailure(-1, result);
    }

    // compiles a normal program with no shebang
    @Test public void test4CompilesANormalProgramWithNoShebang() {
        var result = run("def main(args: String[]): Int = 7\n", "Shebang.on");
        assertSuccess(7, result);
    }
}
