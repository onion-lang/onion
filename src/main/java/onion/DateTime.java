package onion;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Date and time utilities for Onion programs.
 * Uses epoch milliseconds as the primary time representation.
 * All methods are static; call them qualified, e.g. {@code DateTime::now()}
 * (DateTime is not in the default static import set).
 */
public final class DateTime {
    private DateTime() {} // Prevent instantiation

    private static final ZoneId UTC = ZoneId.of("UTC");
    private static final ZoneId LOCAL = ZoneId.systemDefault();
    private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    // ========== Current Time ==========

    /**
     * Returns the current time as epoch milliseconds.
     */
    public static long now() {
        return System.currentTimeMillis();
    }

    /**
     * Returns the current time as an ISO-formatted string (local timezone).
     */
    public static String nowString() {
        return LocalDateTime.now().format(ISO_FORMAT);
    }

    /**
     * Returns the current time formatted with the given pattern.
     */
    public static String nowString(String pattern) {
        if (pattern == null) return nowString();
        return ZonedDateTime.now(LOCAL).format(patternFormatter(pattern));
    }

    // ========== Parsing ==========

    /**
     * Parses an ISO-formatted date-time string to epoch milliseconds.
     * Accepts {@code 2026-11-11}, {@code 2026-11-11T10:00[:00]} (local zone) and a
     * value with an offset, {@code 2026-11-11T10:00:00Z} or {@code ...+09:00}, which
     * names an exact instant whatever the local zone is.
     */
    public static long parse(String dateTime) {
        if (dateTime == null || dateTime.isEmpty())
            throw new IllegalArgumentException("cannot parse an empty date-time string");
        try {
            return LocalDateTime.parse(dateTime, ISO_FORMAT).atZone(LOCAL).toInstant().toEpochMilli();
        } catch (java.time.format.DateTimeParseException dt) {
            // A value with a zone or offset names an exact instant.
            try {
                return java.time.OffsetDateTime.parse(dateTime, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                    .toInstant().toEpochMilli();
            } catch (java.time.format.DateTimeParseException o) {
                // Fall back to a date-only value (midnight, local zone).
                try {
                    return LocalDate.parse(dateTime, DateTimeFormatter.ISO_LOCAL_DATE)
                        .atStartOfDay(LOCAL).toInstant().toEpochMilli();
                } catch (java.time.format.DateTimeParseException d) {
                    throw new IllegalArgumentException("cannot parse date-time \"" + dateTime
                        + "\"; expected 2026-11-11, 2026-11-11T10:00[:00] or 2026-11-11T10:00:00Z / +09:00", d);
                }
            }
        }
    }

    /**
     * Parses a date-time string with the given pattern to epoch milliseconds.
     * A date-only pattern (no time component) resolves to midnight in the local
     * zone; an offset or zone in the text (`XXX`, `z`) is honoured, not read as local time. Throws IllegalArgumentException if the input does not match, rather
     * than silently returning epoch 0.
     */
    public static long parse(String dateTime, String pattern) {
        if (dateTime == null || dateTime.isEmpty())
            throw new IllegalArgumentException("cannot parse an empty date-time string");
        if (pattern == null) return parse(dateTime);
        DateTimeFormatter formatter = patternFormatter(pattern);
        try {
            // An offset or zone in the text wins over the local zone, as in parse(String).
            java.time.temporal.TemporalAccessor t = formatter.parseBest(dateTime,
                java.time.ZonedDateTime::from, java.time.OffsetDateTime::from,
                LocalDateTime::from, LocalDate::from);
            if (t instanceof java.time.ZonedDateTime z) return z.toInstant().toEpochMilli();
            if (t instanceof java.time.OffsetDateTime o) return o.toInstant().toEpochMilli();
            if (t instanceof LocalDateTime l) return l.atZone(LOCAL).toInstant().toEpochMilli();
            // Date only: midnight at the offset or zone written in the text, else local.
            java.time.temporal.TemporalAccessor parsed = formatter.parse(dateTime);
            // A time field that never became a time (`hh` or `K` with no `a`) must not be dropped.
            for (java.time.temporal.ChronoField f : new java.time.temporal.ChronoField[] {
                    java.time.temporal.ChronoField.CLOCK_HOUR_OF_AMPM, java.time.temporal.ChronoField.HOUR_OF_AMPM,
                    java.time.temporal.ChronoField.MINUTE_OF_HOUR, java.time.temporal.ChronoField.SECOND_OF_MINUTE})
                if (parsed.isSupported(f))
                    throw new IllegalArgumentException("cannot parse \"" + dateTime + "\" with pattern \"" + pattern
                        + "\": the time is not complete (a 12-hour field `hh`/`h`/`K` needs an am/pm field `a`)");
            java.time.ZoneId zone = parsed.query(java.time.temporal.TemporalQueries.zone());
            return ((LocalDate) t).atStartOfDay(zone != null ? zone : LOCAL).toInstant().toEpochMilli();
        } catch (java.time.format.DateTimeParseException d) {
            throw new IllegalArgumentException(
                "cannot parse \"" + dateTime + "\" with pattern \"" + pattern + "\"", d);
        }
    }

    // ========== Formatting ==========

    /**
     * Formats epoch milliseconds as an ISO date-time string.
     */
    public static String format(long epochMillis) {
        LocalDateTime ldt = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), LOCAL);
        return ldt.format(ISO_FORMAT);
    }

    /**
     * Formats epoch milliseconds with the given pattern.
     */
    public static String format(long epochMillis, String pattern) {
        if (pattern == null) return format(epochMillis);
        // A zoned value, so zone and offset letters (z, XXX, VV) work as well.
        return ZonedDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), LOCAL).format(patternFormatter(pattern));
    }

    private static DateTimeFormatter patternFormatter(String pattern) {
        rejectWeekYearWithoutWeek(pattern);
        try {
            return DateTimeFormatter.ofPattern(pattern, java.util.Locale.ENGLISH);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("invalid date-time pattern \"" + pattern + "\"", e);
        }
    }

    /**
     * `Y` is the week-based year, which differs from the calendar year `y` in the last
     * days of December and the first of January. Without a week field (`w`) it is
     * almost always a typo for `y`, right for 51 weeks a year, so it is refused (#3566).
     */
    private static void rejectWeekYearWithoutWeek(String pattern) {
        boolean quoted = false, weekYear = false, week = false;
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '\'') quoted = !quoted;
            else if (!quoted && c == 'Y') weekYear = true;
            else if (!quoted && c == 'w') week = true;
        }
        if (weekYear && !week)
            throw new IllegalArgumentException("date-time pattern \"" + pattern
                + "\" uses Y, the week-based year (2026-12-28 prints as 2027); did you mean yyyy, the calendar year?");
    }

    // ========== Components ==========

    private static LocalDateTime toLocalDateTime(long epochMillis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), LOCAL);
    }

    /**
     * Returns the year component.
     */
    public static int year(long epochMillis) {
        return toLocalDateTime(epochMillis).getYear();
    }

    /**
     * Returns the month component (1-12).
     */
    public static int month(long epochMillis) {
        return toLocalDateTime(epochMillis).getMonthValue();
    }

    /**
     * Returns the day of month component (1-31).
     */
    public static int day(long epochMillis) {
        return toLocalDateTime(epochMillis).getDayOfMonth();
    }

    /**
     * Returns the hour component (0-23).
     */
    public static int hour(long epochMillis) {
        return toLocalDateTime(epochMillis).getHour();
    }

    /**
     * Returns the minute component (0-59).
     */
    public static int minute(long epochMillis) {
        return toLocalDateTime(epochMillis).getMinute();
    }

    /**
     * Returns the second component (0-59).
     */
    public static int second(long epochMillis) {
        return toLocalDateTime(epochMillis).getSecond();
    }

    /**
     * Returns the day of week (1=Monday, 7=Sunday).
     */
    public static int dayOfWeek(long epochMillis) {
        return toLocalDateTime(epochMillis).getDayOfWeek().getValue();
    }

    /**
     * Returns the day of year (1-366).
     */
    public static int dayOfYear(long epochMillis) {
        return toLocalDateTime(epochMillis).getDayOfYear();
    }

    // ========== Arithmetic ==========

    /**
     * Adds calendar days to the given time, keeping its local wall-clock time,
     * so a 23- or 25-hour DST day still moves the date by one.
     */
    public static long addDays(long epochMillis, int days) {
        return addDays(epochMillis, days, LOCAL);
    }

    static long addDays(long epochMillis, int days, ZoneId zone) {
        // ZonedDateTime keeps the offset when it is still valid, so the second 01:30 of a
        // fall-back night stays the second 01:30 (a LocalDateTime round trip picked the first).
        return Instant.ofEpochMilli(epochMillis).atZone(zone).plusDays(days).toInstant().toEpochMilli();
    }

    /**
     * Adds hours to the given time.
     */
    public static long addHours(long epochMillis, int hours) {
        return epochMillis + (long) hours * 60 * 60 * 1000;
    }

    /**
     * Adds minutes to the given time.
     */
    public static long addMinutes(long epochMillis, int minutes) {
        return epochMillis + (long) minutes * 60 * 1000;
    }

    /**
     * Adds seconds to the given time.
     */
    public static long addSeconds(long epochMillis, int seconds) {
        return epochMillis + (long) seconds * 1000;
    }

    /**
     * Adds months to the given time.
     */
    public static long addMonths(long epochMillis, int months) {
        return addMonths(epochMillis, months, LOCAL);
    }

    static long addMonths(long epochMillis, int months, ZoneId zone) {
        return Instant.ofEpochMilli(epochMillis).atZone(zone).plusMonths(months).toInstant().toEpochMilli();
    }

    /**
     * Adds years to the given time.
     */
    public static long addYears(long epochMillis, int years) {
        return addYears(epochMillis, years, LOCAL);
    }

    static long addYears(long epochMillis, int years, ZoneId zone) {
        return Instant.ofEpochMilli(epochMillis).atZone(zone).plusYears(years).toInstant().toEpochMilli();
    }

    // ========== Comparison ==========

    /**
     * Returns the difference in milliseconds (time1 - time2).
     */
    public static long diff(long time1, long time2) {
        return time1 - time2;
    }

    /**
     * Returns the difference in days (time1 - time2).
     */
    public static int diffDays(long time1, long time2) {
        return diffDays(time1, time2, LOCAL);
    }

    // Whole calendar days in the given zone, so a 23- or 25-hour DST day still counts as one.
    static int diffDays(long time1, long time2, ZoneId zone) {
        LocalDateTime a = LocalDateTime.ofInstant(Instant.ofEpochMilli(time1), zone);
        LocalDateTime b = LocalDateTime.ofInstant(Instant.ofEpochMilli(time2), zone);
        return (int) java.time.temporal.ChronoUnit.DAYS.between(b, a);
    }

    /**
     * Returns true if time1 is before time2.
     */
    public static boolean isBefore(long time1, long time2) {
        return time1 < time2;
    }

    /**
     * Returns true if time1 is after time2.
     */
    public static boolean isAfter(long time1, long time2) {
        return time1 > time2;
    }

    // ========== Factory ==========

    /**
     * Creates epoch milliseconds from date components.
     */
    public static long of(int year, int month, int day) {
        return of(year, month, day, 0, 0, 0);
    }

    /**
     * Creates epoch milliseconds from date and time components.
     */
    public static long of(int year, int month, int day, int hour, int minute, int second) {
        checkRange("month", month, 1, 12);
        checkRange("day", day, 1, 31);
        checkRange("hour", hour, 0, 23);
        checkRange("minute", minute, 0, 59);
        checkRange("second", second, 0, 59);
        if (year < Year.MIN_VALUE || year > Year.MAX_VALUE) {
            throw new IllegalArgumentException("DateTime::of: year " + year + " is out of range");
        }
        YearMonth ym = YearMonth.of(year, month);
        if (day < 1 || day > ym.lengthOfMonth()) {
            String monthName = ym.getMonth().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH);
            throw new IllegalArgumentException(String.format(java.util.Locale.ROOT,
                "DateTime::of: %04d-%02d-%02d is not a date (%s %d has %d days)",
                year, month, day, monthName, year, ym.lengthOfMonth()));
        }
        LocalDateTime ldt = LocalDateTime.of(year, month, day, hour, minute, second);
        return ldt.atZone(LOCAL).toInstant().toEpochMilli();
    }

    private static void checkRange(String field, int value, int min, int max) {
        if (value < min || value > max) {
            throw new IllegalArgumentException(
                "DateTime::of: " + field + " " + value + " is out of range (" + min + "-" + max + ")");
        }
    }

    // ========== Utility ==========

    /**
     * Returns the start of today (00:00:00), i.e. {@code startOfDay(now())}.
     */
    public static long today() {
        return startOfDay(now());
    }

    /**
     * Returns the start of the day (00:00:00) for the given time.
     */
    public static long startOfDay(long epochMillis) {
        LocalDateTime ldt = toLocalDateTime(epochMillis).toLocalDate().atStartOfDay();
        return ldt.atZone(LOCAL).toInstant().toEpochMilli();
    }

    /**
     * Returns the end of the day (23:59:59.999) for the given time.
     */
    public static long endOfDay(long epochMillis) {
        LocalDateTime ldt = toLocalDateTime(epochMillis).toLocalDate().atTime(23, 59, 59, 999_000_000);
        return ldt.atZone(LOCAL).toInstant().toEpochMilli();
    }

    /** Whole hours between two timestamps ({@code time1 - time2}). */
    public static long diffHours(long time1, long time2) {
        return (time1 - time2) / (60L * 60 * 1000);
    }

    /** Whole minutes between two timestamps ({@code time1 - time2}). */
    public static long diffMinutes(long time1, long time2) {
        return (time1 - time2) / (60L * 1000);
    }

    /** Whole seconds between two timestamps ({@code time1 - time2}). */
    public static long diffSeconds(long time1, long time2) {
        return (time1 - time2) / 1000L;
    }

    /** English day-of-week name, e.g. "Monday". */
    public static String dayName(long epochMillis) {
        return toLocalDateTime(epochMillis).getDayOfWeek()
            .getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH);
    }

    /** English month name, e.g. "January". */
    public static String monthName(long epochMillis) {
        return toLocalDateTime(epochMillis).getMonth()
            .getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH);
    }
}
