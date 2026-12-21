package onion.compiler.tools;

import org.junit.Test;

/**
 * A `try`/`catch`/`finally` statement's own `finally` block must run even when the
 * *catch* block itself completes abruptly by throwing (JLS 14.20.2: the finally
 * block executes whenever the try statement completes, however it completes,
 * including a catch clause exiting via an exception). This is the same "any exit
 * path is a candidate for finally" principle already fixed for return/break/continue
 * (`FinallyOnReturnSpec`) and for resource close() failures (0.75.0/0.76.0), applied
 * to an exception raised from within the catch clause itself.
 */
public class CatchThrowsFinallySpec extends ShellTest {
    private static final String log = "class Log { public: static var s: String = \"\" }\n";

    // runs finally when the catch block itself throws
    @Test public void test1RunsFinallyWhenTheCatchBlockItselfThrows() {
        assertSuccess("catch|fin|outer", run(log + "def f(): void { try { throw new RuntimeException(\"x\") } catch e: RuntimeException { Log::s = Log::s + \"catch\"\n throw new IllegalStateException(\"y\") } finally { Log::s = Log::s + \"|fin\" } }\n" + "def main(args: String[]): String { try { f() } catch e: IllegalStateException { Log::s = Log::s + \"|outer\" }\n return Log::s }", "None"));
    }

    // runs finally when a later catch (multi-catch) throws
    @Test public void test2RunsFinallyWhenALaterCatchMultiCatchThrows() {
        assertSuccess("catch2|fin|outer", run(log + "def f(): void { try { throw new IllegalArgumentException(\"x\") } catch e: IllegalArgumentException { Log::s = Log::s + \"catch2\"\n throw new IllegalStateException(\"y\") } catch e: RuntimeException { Log::s = Log::s + \"catch1\"\n return } finally { Log::s = Log::s + \"|fin\" } }\n" + "def main(args: String[]): String { try { f() } catch e: IllegalStateException { Log::s = Log::s + \"|outer\" }\n return Log::s }", "None"));
    }

    // still runs finally when the try body's resource close and catch both succeed normally
    @Test public void test3StillRunsFinallyWhenTheTryBodySResourceCloseAndCatchBothSucceedNormally() {
        // Regression guard: the new catch-body exception guard must not interfere with
        // the already-correct normal-completion path for a resourced try/catch/finally.
        assertSuccess("try|fin", run("import { java.lang.AutoCloseable; }\n" + "class R conforms AutoCloseable { public: def this { }\n def close(): void { } }\n" + log + "def main(args: String[]): String { try (val r = new R()) { Log::s = Log::s + \"try\" } catch e: Exception { Log::s = Log::s + \"catch\" } finally { Log::s = Log::s + \"|fin\" }\n return Log::s }", "None"));
    }
}
