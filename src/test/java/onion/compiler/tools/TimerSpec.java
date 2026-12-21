package onion.compiler.tools;

import org.junit.Test;

public class TimerSpec extends ShellTest {
    // Timing module
    // nanos/elapsedNanos

    // measures elapsed time in nanoseconds
    @Test public void test1MeasuresElapsedTimeInNanoseconds() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val start = Timing::nanos();
                var sum: Int = 0;
                for var i: Int = 0; i < 1000; i = i + 1 {
                  sum = sum + i;
                }
                val elapsed = Timing::elapsedNanos(start);
                return "" + (elapsed > 0L);
              }
            }
            """, "None");
        assertSuccess("true", result);
    }
    // millis/elapsedMillis

    // measures elapsed time in milliseconds
    @Test public void test2MeasuresElapsedTimeInMilliseconds() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val start = Timing::millis();
                Timing::sleep(10L);
                val elapsed = Timing::elapsedMillis(start);
                return "" + (elapsed >= 5L);
              }
            }
            """, "None");
        assertSuccess("true", result);
    }
    // elapsedMs

    // returns elapsed time as double milliseconds
    @Test public void test3ReturnsElapsedTimeAsDoubleMilliseconds() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val start = Timing::nanos();
                Timing::sleep(10L);
                val elapsed: Double = Timing::elapsedMs(start);
                return "" + (elapsed > 5.0);
              }
            }
            """, "None");
        assertSuccess("true", result);
    }
    // formatNanos

    // formats nanoseconds
    @Test public void test4FormatsNanoseconds() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return Timing::formatNanos(500L);
              }
            }
            """, "None");
        assertSuccess("500ns", result);
    }

    // formats microseconds
    @Test public void test5FormatsMicroseconds() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val s = Timing::formatNanos(1500L);
                return "" + s.endsWith("us");
              }
            }
            """, "None");
        assertSuccess("true", result);
    }

    // formats milliseconds
    @Test public void test6FormatsMilliseconds() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val s = Timing::formatNanos(1500000L);
                return "" + s.endsWith("ms");
              }
            }
            """, "None");
        assertSuccess("true", result);
    }

    // formats seconds
    @Test public void test7FormatsSeconds() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val s = Timing::formatNanos(1500000000L);
                return "" + s.endsWith("s");
              }
            }
            """, "None");
        assertSuccess("true", result);
    }
    // formatMillis

    // formats milliseconds
    @Test public void test8FormatsMilliseconds() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return Timing::formatMillis(500L);
              }
            }
            """, "None");
        assertSuccess("500ms", result);
    }

    // formats seconds
    @Test public void test9FormatsSeconds() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val s = Timing::formatMillis(1500L);
                return "" + s.endsWith("s");
              }
            }
            """, "None");
        assertSuccess("true", result);
    }

    // formats minutes and seconds
    @Test public void test10FormatsMinutesAndSeconds() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return Timing::formatMillis(90000L);
              }
            }
            """, "None");
        assertSuccess("1m30s", result);
    }
    // sleep

    // sleeps for specified milliseconds
    @Test public void test11SleepsForSpecifiedMilliseconds() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val start = Timing::millis();
                Timing::sleep(20L);
                val elapsed = Timing::elapsedMillis(start);
                return "" + (elapsed >= 15L);
              }
            }
            """, "None");
        assertSuccess("true", result);
    }
    // measure with function

    // measures function execution and returns result
    @Test public void test12MeasuresFunctionExecutionAndReturnsResult() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val result = Timing::measure(() -> {
                  Timing::sleep(5L);
                  return "done";
                });
                return result;
              }
            }
            """, "None");
        assertSuccess("done", result);
    }

    // measures function with label
    @Test public void test13MeasuresFunctionWithLabel() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val result = Timing::measure("task", () -> {
                  return 42;
                });
                return "" + result;
              }
            }
            """, "None");
        assertSuccess("42", result);
    }

    // time returns elapsed nanoseconds
    @Test public void test14TimeReturnsElapsedNanoseconds() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val elapsed = Timing::time(() -> {
                  Timing::sleep(5L);
                  return "x";
                });
                return "" + (elapsed > 0L);
              }
            }
            """, "None");
        assertSuccess("true", result);
    }
}
