package onion.compiler.tools;

import org.junit.Test;

public class DateTimeSpec extends ShellTest {
    // DateTime library
    // current time

    // returns current epoch milliseconds
    @Test public void test1ReturnsCurrentEpochMilliseconds() {
        var result = run("""

            import { onion.DateTime; }
            class Test {
            public:
              static def main(args: String[]): String {
                val now: Long = DateTime::now();
                if (now > 0L) {
                  return "positive";
                } else {
                  return "zero or negative";
                }
              }
            }
            """, "None");
        assertSuccess("positive", result);
    }
    // factory methods

    // creates date from year, month, day
    @Test public void test2CreatesDateFromYearMonthDay() {
        var result = run("""

            import { onion.DateTime; }
            class Test {
            public:
              static def main(args: String[]): String {
                val date: Long = DateTime::of(2024, 1, 15);
                val year: Int = DateTime::year(date);
                val month: Int = DateTime::month(date);
                val day: Int = DateTime::day(date);
                return year.toString() + "-" + month.toString() + "-" + day.toString();
              }
            }
            """, "None");
        assertSuccess("2024-1-15", result);
    }

    // creates datetime from year, month, day, hour, minute, second
    @Test public void test3CreatesDatetimeFromYearMonthDayHourMinuteSecond() {
        var result = run("""

            import { onion.DateTime; }
            class Test {
            public:
              static def main(args: String[]): String {
                val dt: Long = DateTime::of(2024, 6, 15, 10, 30, 45);
                val hour: Int = DateTime::hour(dt);
                val minute: Int = DateTime::minute(dt);
                val second: Int = DateTime::second(dt);
                return hour.toString() + ":" + minute.toString() + ":" + second.toString();
              }
            }
            """, "None");
        assertSuccess("10:30:45", result);
    }
    // components

    // extracts year
    @Test public void test4ExtractsYear() {
        var result = run("""

            import { onion.DateTime; }
            class Test {
            public:
              static def main(args: String[]): String {
                val date: Long = DateTime::of(2025, 3, 20);
                return DateTime::year(date).toString();
              }
            }
            """, "None");
        assertSuccess("2025", result);
    }

    // extracts month (1-12)
    @Test public void test5ExtractsMonth112() {
        var result = run("""

            import { onion.DateTime; }
            class Test {
            public:
              static def main(args: String[]): String {
                val date: Long = DateTime::of(2025, 12, 1);
                return DateTime::month(date).toString();
              }
            }
            """, "None");
        assertSuccess("12", result);
    }

    // extracts day (1-31)
    @Test public void test6ExtractsDay131() {
        var result = run("""

            import { onion.DateTime; }
            class Test {
            public:
              static def main(args: String[]): String {
                val date: Long = DateTime::of(2025, 1, 31);
                return DateTime::day(date).toString();
              }
            }
            """, "None");
        assertSuccess("31", result);
    }

    // extracts dayOfWeek (1=Monday, 7=Sunday)
    @Test public void test7ExtractsDayOfWeek1Monday7Sunday() {
        var result = run("""

            import { onion.DateTime; }
            class Test {
            public:
              static def main(args: String[]): String {
                // 2024-01-01 is Monday
                val date: Long = DateTime::of(2024, 1, 1);
                return DateTime::dayOfWeek(date).toString();
              }
            }
            """, "None");
        assertSuccess("1", result);
    }
    // arithmetic

    // adds days
    @Test public void test8AddsDays() {
        var result = run("""

            import { onion.DateTime; }
            class Test {
            public:
              static def main(args: String[]): String {
                val date: Long = DateTime::of(2024, 1, 1);
                val later: Long = DateTime::addDays(date, 10);
                return DateTime::day(later).toString();
              }
            }
            """, "None");
        assertSuccess("11", result);
    }

    // adds months
    @Test public void test9AddsMonths() {
        var result = run("""

            import { onion.DateTime; }
            class Test {
            public:
              static def main(args: String[]): String {
                val date: Long = DateTime::of(2024, 1, 15);
                val later: Long = DateTime::addMonths(date, 2);
                return DateTime::month(later).toString();
              }
            }
            """, "None");
        assertSuccess("3", result);
    }

    // adds years
    @Test public void test10AddsYears() {
        var result = run("""

            import { onion.DateTime; }
            class Test {
            public:
              static def main(args: String[]): String {
                val date: Long = DateTime::of(2024, 6, 15);
                val later: Long = DateTime::addYears(date, 5);
                return DateTime::year(later).toString();
              }
            }
            """, "None");
        assertSuccess("2029", result);
    }
    // comparison

    // compares isBefore
    @Test public void test11ComparesIsBefore() {
        var result = run("""

            import { onion.DateTime; }
            class Test {
            public:
              static def main(args: String[]): String {
                val d1: Long = DateTime::of(2024, 1, 1);
                val d2: Long = DateTime::of(2024, 12, 31);
                if (DateTime::isBefore(d1, d2)) {
                  return "before";
                } else {
                  return "not before";
                }
              }
            }
            """, "None");
        assertSuccess("before", result);
    }

    // compares isAfter
    @Test public void test12ComparesIsAfter() {
        var result = run("""

            import { onion.DateTime; }
            class Test {
            public:
              static def main(args: String[]): String {
                val d1: Long = DateTime::of(2024, 12, 31);
                val d2: Long = DateTime::of(2024, 1, 1);
                if (DateTime::isAfter(d1, d2)) {
                  return "after";
                } else {
                  return "not after";
                }
              }
            }
            """, "None");
        assertSuccess("after", result);
    }

    // calculates diffDays
    @Test public void test13CalculatesDiffDays() {
        var result = run("""

            import { onion.DateTime; }
            class Test {
            public:
              static def main(args: String[]): String {
                val d1: Long = DateTime::of(2024, 1, 1);
                val d2: Long = DateTime::of(2024, 1, 11);
                return DateTime::diffDays(d2, d1).toString();
              }
            }
            """, "None");
        assertSuccess("10", result);
    }
    // formatting

    // formats with pattern
    @Test public void test14FormatsWithPattern() {
        var result = run("""

            import { onion.DateTime; }
            class Test {
            public:
              static def main(args: String[]): String {
                val date: Long = DateTime::of(2024, 3, 15);
                return DateTime::format(date, "yyyy-MM-dd");
              }
            }
            """, "None");
        assertSuccess("2024-03-15", result);
    }
}
