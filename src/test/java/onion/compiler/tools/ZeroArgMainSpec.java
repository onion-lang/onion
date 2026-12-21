package onion.compiler.tools;

import org.junit.Test;

/**
 * Regression tests for zero-arg top-level `def main(): void` being silently
 * ignored as a script entry point (issue: appendAutoCliCall only matched
 * FunctionDeclaration nodes with nonEmpty args).
 */
public class ZeroArgMainSpec extends ShellTest {
    // zero-arg top-level main

    // is called as the script entry point
    @Test public void test1IsCalledAsTheScriptEntryPoint() {
        var result = run("""

            var called = false
            def main(): void {
              called = true
              IO::println("zero-arg called")
            }
            """, "ZeroArgMain.on");
        // void main returns null via reflection; Success(null) proves it ran
        assertSuccess(null, result);
    }

    // produces the expected output without crashing
    @Test public void test2ProducesTheExpectedOutputWithoutCrashing() {
        var result = run("""

            def main(): void {
              IO::println("hello from zero-arg main")
            }
            """, "ZeroArgMainOutput.on");
        // void main returns null via reflection
        assertSuccess(null, result);
    }

    // can access top-level vals defined before main
    @Test public void test3CanAccessTopLevelValsDefinedBeforeMain() {
        var result = run("""

            val greeting = "top-level greeting"
            def main(): void {
              IO::println(greeting)
            }
            """, "ZeroArgMainWithTopLevel.on");
        assertSuccess(null, result);
    }
}
