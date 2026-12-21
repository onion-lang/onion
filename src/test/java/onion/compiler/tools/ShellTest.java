package onion.compiler.tools;

import java.io.StringReader;
import java.util.List;
import java.util.stream.Collectors;
import onion.compiler.CompilationOutcome;
import onion.compiler.CompileError;
import onion.compiler.CompilerConfig;
import onion.compiler.OnionCompiler;
import onion.compiler.StreamInputSource;
import onion.tools.OnionShell;
import onion.tools.ShellOutcome;

import static org.junit.Assert.*;

/** Run real Onion programs, keeping compiler failures distinct from successful null results. */
public abstract class ShellTest {
    protected final OnionShell shell = OnionShell.forClasspath(List.of());

    protected ShellOutcome run(String script, String file, String... args) {
        return shell.run(script, file, args, System.err);
    }

    protected static String messages(String source, String file, int limit, String separator) {
        var config = new CompilerConfig(List.of("."), null, "UTF-8", "", limit);
        var input = new StreamInputSource(() -> new StringReader(source), file);
        var result = new OnionCompiler(config).compile(List.of(input));
        if (result instanceof CompilationOutcome.Failure failure) {
            return failure.errors().stream().map(CompileError::message).collect(Collectors.joining(separator));
        }
        return "";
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
