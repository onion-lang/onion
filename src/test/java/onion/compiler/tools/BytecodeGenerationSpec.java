package onion.compiler.tools;

import org.junit.Test;

public class BytecodeGenerationSpec extends ShellTest {
    // Bytecode generation helpers

    // handles loops with local context tracking
    @Test public void test1HandlesLoopsWithLocalContextTracking() {
        var result = run("""

            class BytecodeHelperSample {
            public:
              static def sum(args: String[]): Int {
                var total = 0
                var i = 0
                while (i < 4) {
                  total += i
                  i += 1
                }
                return total
              }

              static def main(args: String[]): Int {
                return BytecodeHelperSample::sum(args)
              }
            }
            """, "BytecodeHelperSample.on");
        assertSuccess(6, result);
    }
}
