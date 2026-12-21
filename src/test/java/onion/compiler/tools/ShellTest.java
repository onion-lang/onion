package onion.compiler.tools;

import java.util.List;
import onion.compiler.CompilerTest;
import onion.tools.OnionShell;
import onion.tools.ShellOutcome;

import static org.junit.Assert.*;

/** Run real Onion programs, keeping compiler failures distinct from successful null results. */
public abstract class ShellTest extends CompilerTest {
    protected final OnionShell shell = OnionShell.forClasspath(List.of());

    protected ShellOutcome run(String script, String file, String... args) {
        return shell.run(script, file, args, System.err);
    }

    protected static void assertSuccess(Object expected, ShellOutcome result) {
        assertTrue("Shell failed with code " + result.code(), result.succeeded());
        assertEquals(expected, result.value());
    }

    protected static void assertFailure(int expected, ShellOutcome result) {
        assertFalse("Unexpected successful result: " + result.value(), result.succeeded());
        assertEquals(expected, result.code());
    }
}
