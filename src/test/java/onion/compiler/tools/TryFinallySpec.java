package onion.compiler.tools;

import org.junit.Test;

public class TryFinallySpec extends ShellTest {
    // Try-Finally

    // executes finally block after normal completion
    @Test public void test1ExecutesFinallyBlockAfterNormalCompletion() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): Int {
                var result: Int = 0;
                try {
                  result = 1;
                } finally {
                  result = result + 10;
                }
                return result;
              }
            }
            """, "Test1.on");
        assertSuccess(11, result);
        // try: 1, finally: +10 = 11
    }

    // executes finally block after exception is caught
    @Test public void test2ExecutesFinallyBlockAfterExceptionIsCaught() {
        var result = run("""

            class Test2 {
            public:
              static def main(args: String[]): Int {
                var result: Int = 0;
                try {
                  result = 1;
                  throw new Exception("test exception");
                } catch e: Exception {
                  result = result + 10;
                } finally {
                  result = result + 100;
                }
                return result;
              }
            }
            """, "Test2.on");
        assertSuccess(111, result);
        // try: 1, catch: +10, finally: +100 = 111
    }

    // executes finally block even when exception is uncaught
    @Test public void test3ExecutesFinallyBlockEvenWhenExceptionIsUncaught() {
        var result = run("""

            class Test3 {
            public:
              static def main(args: String[]): Int {
                var result: Int = 0;
                try {
                  try {
                    result = 1;
                    throw new RuntimeException("test");
                  } finally {
                    result = result + 10;
                  }
                } catch e: RuntimeException {
                  result = result + 100;
                }
                return result;
              }
            }
            """, "Test3.on");
        assertSuccess(111, result);
        // try: 1, finally: +10, catch: +100 = 111
    }

    // executes finally block with return in catch
    @Test public void test4ExecutesFinallyBlockWithReturnInCatch() {
        var result = run("""

            class Test4 {
            public:
              static def main(args: String[]): Int {
                var result: Int = 0;
                try {
                  result = 1;
                  throw new Exception("test");
                } catch e: Exception {
                  result = result + 10;
                  return result;
                } finally {
                  result = result + 100;
                }
              }
            }
            """, "Test4.on");
        assertSuccess(11, result);
        // try: 1, catch: +10 = 11, finally should not affect return value
    }

    // handles nested try-finally correctly
    @Test public void test5HandlesNestedTryFinallyCorrectly() {
        var result = run("""

            class Test5 {
            public:
              static def main(args: String[]): Int {
                var result: Int = 0;
                try {
                  result = 1;
                  try {
                    result = result + 10;
                  } finally {
                    result = result + 100;
                  }
                } finally {
                  result = result + 1000;
                }
                return result;
              }
            }
            """, "Test5.on");
        assertSuccess(1111, result);
        // 1 + 10 + 100 + 1000 = 1111
    }

    // supports resource cleanup pattern
    @Test public void test6SupportsResourceCleanupPattern() {
        var result = run("""

            class Test6 {
            public:
              static def main(args: String[]): Int {
                var result: Int = 0;
                var resource: Int = 0;
                try {
                  resource = 1;
                  result = 10;
                } finally {
                  if (resource != 0) {
                    result = result + resource;
                  }
                }
                return result;
              }
            }
            """, "Test6.on");
        assertSuccess(11, result);
        // 10 + 1 = 11
    }

    // works with try-catch-finally with no exception
    @Test public void test7WorksWithTryCatchFinallyWithNoException() {
        var result = run("""

            class Test7 {
            public:
              static def main(args: String[]): Int {
                var result: Int = 0;
                try {
                  result = 5;
                } catch e: Exception {
                  result = 999;
                } finally {
                  result = result + 3;
                }
                return result;
              }
            }
            """, "Test7.on");
        assertSuccess(8, result);
        // 5 + 3 = 8 (no exception)
    }
}
