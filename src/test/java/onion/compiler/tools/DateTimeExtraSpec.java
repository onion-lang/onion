package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for the duration and display helpers added to `onion.DateTime`:
 * diffHours/diffMinutes/diffSeconds (completing diffDays) and dayName/monthName
 * (English names, locale-independent). Uses a fixed timestamp so the assertions
 * are stable.
 */
public class DateTimeExtraSpec extends ShellTest {
    private onion.tools.ShellOutcome runInt(String body) {
        return run("class Test {\npublic:\n  static def main(args: String[]): Int {\n" + body + "\n  }\n}\n", "DateTimeExtraInt.on");
    }
    private onion.tools.ShellOutcome runStr(String body) {
        return run("class Test {\npublic:\n  static def main(args: String[]): String {\n" + body + "\n  }\n}\n", "DateTimeExtraStr.on");
    }
    // DateTime duration helpers

    // diffHours/diffMinutes/diffSeconds between two timestamps
    @Test public void test1DiffHoursDiffMinutesDiffSecondsBetweenTwoTimestamps() {
        assertSuccess(274, runInt("val t1 = DateTime::of(2024, 3, 15, 14, 30, 0)\n" + "val t2 = DateTime::of(2024, 3, 15, 10, 0, 0)\n" + "return (DateTime::diffHours(t1, t2) as Int) + (DateTime::diffMinutes(t1, t2) as Int)"));
        // 4 + 270
    }
    // DateTime display names (English, locale-independent)

    // dayName and monthName for a fixed date
    @Test public void test2DayNameAndMonthNameForAFixedDate() {
        assertSuccess("Friday March", runStr("val t = DateTime::of(2024, 3, 15, 12, 0, 0)\n" + "return DateTime::dayName(t) + \" \" + DateTime::monthName(t)"));
    }
}
