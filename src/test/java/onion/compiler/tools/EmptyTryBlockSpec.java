package onion.compiler.tools;

import org.junit.Test;

/**
 * An empty `try {}` block must produce valid bytecode. It once emitted an
 * exception-table entry with start_pc == end_pc, which the JVM rejects at
 * class-load time with `ClassFormatError: Illegal exception table range`.
 * ControlFlowEmitter now guarantees the protected region is non-empty.
 */
public class EmptyTryBlockSpec extends ShellTest {
    // empty try block

    // compiles an empty try-catch to valid bytecode and never enters the handler
    @Test public void test1CompilesAnEmptyTryCatchToValidBytecodeAndNeverEntersTheHandler() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var x: Int = 5
                try {
                } catch e: Exception {
                  x = -1
                }
                return x
              }
            }
            """, "None");
        assertSuccess(5, result);
    }

    // compiles an empty try-finally to valid bytecode and still runs finally
    @Test public void test2CompilesAnEmptyTryFinallyToValidBytecodeAndStillRunsFinally() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                var log: String = "start"
                try {
                } finally {
                  log = "cleanup"
                }
                return log
              }
            }
            """, "None");
        assertSuccess("cleanup", result);
    }
}
