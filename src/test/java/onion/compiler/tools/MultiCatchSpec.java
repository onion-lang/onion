package onion.compiler.tools;

import org.junit.Test;

/** Multi-catch: catch e: A | B handles both exception types in one body. */
public class MultiCatchSpec extends ShellTest {
    // Multi-catch

    // handles each listed exception type with the shared body
    @Test public void test1HandlesEachListedExceptionTypeWithTheSharedBody() {
        var result = run("""

            class Test {
            public:
              static def f(mode: Int): String {
                try {
                  if mode == 0 { throw new IllegalStateException("ise") }
                  if mode == 1 { throw new IllegalArgumentException("iae") }
                  return "none"
                } catch e: IllegalArgumentException | IllegalStateException {
                  return "caught:" + e.getMessage()
                }
              }
              static def main(args: String[]): String {
                return Test::f(0) + "/" + Test::f(1) + "/" + Test::f(2)
              }
            }
            """, "MultiCatch.on");
        assertSuccess("caught:ise/caught:iae/none", result);
    }

    // combines with following catch clauses and finally
    @Test public void test2CombinesWithFollowingCatchClausesAndFinally() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                var log = ""
                try {
                  throw new RuntimeException("re")
                } catch e: IllegalArgumentException | IllegalStateException {
                  log = log + "multi"
                } catch e: Exception {
                  log = log + "general"
                } finally {
                  log = log + "+fin"
                }
                return log
              }
            }
            """, "MultiCatchFallthrough.on");
        assertSuccess("general+fin", result);
    }
}
