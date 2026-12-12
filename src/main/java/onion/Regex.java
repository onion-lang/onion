package onion;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Regular expression utilities for Onion programs.
 * All methods are static and can be used without import.
 */
public final class Regex {
    private Regex() {} // Prevent instantiation

    /** Compiled-pattern cache for matchGroups (patterns come from literals, so this stays small). */
    private static final java.util.concurrent.ConcurrentHashMap<String, Pattern> MATCH_CACHE =
        new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Anchored pattern match used by the {@code case re"..."} select pattern:
     * if the WHOLE input matches, returns the capture groups (index 0 is
     * group 1); otherwise returns null. A group that did not participate in
     * the match yields "".
     */
    public static List<String> matchGroups(String input, String pattern) {
        if (input == null || pattern == null) return null;
        Matcher m = MATCH_CACHE.computeIfAbsent(pattern, p -> compile("matchGroups", p)).matcher(input);
        if (!m.matches()) return null;
        List<String> result = new ArrayList<String>();
        for (int i = 1; i <= m.groupCount(); i++) {
            String g = m.group(i);
            result.add(g != null ? g : "");
        }
        return result;
    }

    /**
     * Anchored match, like {@link #matchGroups}, but for a single group and without the
     * "" substitution: returns the group's captured text, or null both when the whole
     * match fails and when the group did not participate in it. Used by
     * {@code record ... from re"..."} synthesis to give a nullable (`T?`) component a
     * real null for an unmatched optional group, rather than the non-null sentinel
     * {@code matchGroups} uses for the (non-nullable) {@code case re"..." (a, b):} bindings.
     */
    public static String captureGroup(String input, String pattern, int group) {
        if (input == null || pattern == null) return null;
        Matcher m = MATCH_CACHE.computeIfAbsent(pattern, p -> compile("captureGroup", p)).matcher(input);
        if (group < 0 || group > m.groupCount()) {
            throw new IllegalArgumentException("Regex::captureGroup: group " + group
                + " does not exist; pattern \"" + pattern + "\" has " + m.groupCount() + " group(s)");
        }
        if (!m.matches()) return null;
        return m.group(group);
    }

    // ========== Matching ==========

    /**
     * Returns true if the entire input matches the pattern.
     */
    public static boolean matches(String input, String pattern) {
        if (input == null || pattern == null) return false;
        try {
            return input.matches(pattern);
        } catch (PatternSyntaxException e) {
            throw invalidPattern("matches", pattern, e);
        }
    }

    /**
     * Returns true if the pattern is found anywhere in the input.
     */
    public static boolean find(String input, String pattern) {
        if (input == null || pattern == null) return false;
        return compile("find", pattern).matcher(input).find();
    }

    // ========== Extraction ==========

    /**
     * Returns all matches of the pattern in the input.
     */
    public static List<String> findAll(String input, String pattern) {
        if (input == null || pattern == null) return new ArrayList<String>();
        List<String> matches = new ArrayList<>();
        Matcher matcher = compile("findAll", pattern).matcher(input);
        while (matcher.find()) {
            matches.add(matcher.group());
        }
        return matches;
    }

    /**
     * Returns the first match of the pattern, or empty string if not found.
     */
    public static String findFirst(String input, String pattern) {
        if (input == null || pattern == null) return "";
        Matcher matcher = compile("findFirst", pattern).matcher(input);
        if (matcher.find()) {
            return matcher.group();
        }
        return "";
    }

    /**
     * Returns all capturing groups from the first match.
     * Index 0 is the entire match, index 1+ are the groups.
     */
    public static List<String> groups(String input, String pattern) {
        if (input == null || pattern == null) return new ArrayList<String>();
        Matcher matcher = compile("groups", pattern).matcher(input);
        if (matcher.find()) {
            List<String> result = new ArrayList<String>();
            for (int i = 0; i <= matcher.groupCount(); i++) {
                String group = matcher.group(i);
                result.add(group != null ? group : "");
            }
            return result;
        }
        return new ArrayList<String>();
    }

    /**
     * Returns all capturing groups from all matches.
     * Each element is an array where index 0 is the entire match.
     */
    public static List<List<String>> groupsAll(String input, String pattern) {
        List<List<String>> allGroups = new ArrayList<List<String>>();
        if (input == null || pattern == null) return allGroups;
        Matcher matcher = compile("groupsAll", pattern).matcher(input);
        while (matcher.find()) {
            List<String> groups = new ArrayList<String>();
            for (int i = 0; i <= matcher.groupCount(); i++) {
                String group = matcher.group(i);
                groups.add(group != null ? group : "");
            }
            allGroups.add(groups);
        }
        return allGroups;
    }

    // ========== Replacement ==========

    /**
     * Replaces all occurrences of the pattern with the replacement.
     */
    public static String replace(String input, String pattern, String replacement) {
        if (input == null) return "";
        if (pattern == null || replacement == null) return input;
        try {
            return replaceAll("replace", compile("replace", pattern), input, replacement);
        } catch (PatternSyntaxException e) {
            throw invalidPattern("replace", pattern, e);
        }
    }

    /**
     * Replaces the first occurrence of the pattern with the replacement.
     */
    public static String replaceFirst(String input, String pattern, String replacement) {
        if (input == null) return "";
        if (pattern == null || replacement == null) return input;
        try {
            return replaceOnce("replaceFirst", compile("replaceFirst", pattern), input, replacement);
        } catch (PatternSyntaxException e) {
            throw invalidPattern("replaceFirst", pattern, e);
        }
    }

    // ========== Splitting ==========

    /**
     * Splits the input by the pattern. Trailing empty fields are kept:
     * {@code split("a;b;;", ";")} is {@code [a, b, , ]}.
     */
    public static List<String> split(String input, String pattern) {
        if (input == null || pattern == null) return new ArrayList<String>();
        try {
            return splitKeepingTrailing(input, Pattern.compile(pattern));
        } catch (PatternSyntaxException e) {
            throw invalidPattern("split", pattern, e);
        }
    }

    /**
     * Java's {@code Pattern.split(input, -1)}, except that a zero-width match at the
     * end of the input is not a split point (as in JavaScript): {@code split("abc", "")}
     * is {@code [a, b, c]}, while {@code split("a;b;;", ";")} keeps its two trailing
     * empty fields. Shared with {@link Strings#split} and {@link Strings#splitRegex}.
     */
    static List<String> splitKeepingTrailing(String input, Pattern pattern) {
        List<String> parts = new ArrayList<String>();
        Matcher m = pattern.matcher(input);
        int index = 0;
        while (m.find()) {
            boolean zeroWidth = m.start() == m.end();
            if (zeroWidth && (m.start() == 0 || m.start() == input.length())) continue;
            parts.add(input.substring(index, m.start()));
            index = m.end();
        }
        parts.add(input.substring(index));
        return parts;
    }

    /**
     * Splits the input by the pattern with a limit on the number of parts.
     */
    public static List<String> split(String input, String pattern, int limit) {
        if (input == null || pattern == null) return new ArrayList<String>();
        try {
            return new ArrayList<String>(Arrays.asList(input.split(pattern, limit)));
        } catch (PatternSyntaxException e) {
            throw invalidPattern("split", pattern, e);
        }
    }

    // ========== Pattern overloads (interop with re"..." literals) ==========
    // A re"..." literal is a java.util.regex.Pattern; these overloads let the
    // shape-first regex literals be used with the Regex helpers directly.

    public static boolean matches(String input, Pattern pattern) {
        if (input == null || pattern == null) return false;
        return pattern.matcher(input).matches();
    }

    public static boolean find(String input, Pattern pattern) {
        if (input == null || pattern == null) return false;
        return pattern.matcher(input).find();
    }

    public static List<String> findAll(String input, Pattern pattern) {
        if (input == null || pattern == null) return new ArrayList<String>();
        List<String> matches = new ArrayList<>();
        Matcher matcher = pattern.matcher(input);
        while (matcher.find()) matches.add(matcher.group());
        return matches;
    }

    public static String findFirst(String input, Pattern pattern) {
        if (input == null || pattern == null) return "";
        Matcher matcher = pattern.matcher(input);
        return matcher.find() ? matcher.group() : "";
    }

    public static List<String> groups(String input, Pattern pattern) {
        if (input == null || pattern == null) return new ArrayList<String>();
        Matcher matcher = pattern.matcher(input);
        if (matcher.find()) {
            List<String> result = new ArrayList<String>();
            for (int i = 0; i <= matcher.groupCount(); i++) {
                String group = matcher.group(i);
                result.add(group != null ? group : "");
            }
            return result;
        }
        return new ArrayList<String>();
    }

    public static List<List<String>> groupsAll(String input, Pattern pattern) {
        List<List<String>> allGroups = new ArrayList<List<String>>();
        if (input == null || pattern == null) return allGroups;
        Matcher matcher = pattern.matcher(input);
        while (matcher.find()) {
            List<String> groups = new ArrayList<String>();
            for (int i = 0; i <= matcher.groupCount(); i++) {
                String group = matcher.group(i);
                groups.add(group != null ? group : "");
            }
            allGroups.add(groups);
        }
        return allGroups;
    }

    public static String replace(String input, Pattern pattern, String replacement) {
        if (input == null) return "";
        if (pattern == null || replacement == null) return input;
        return replaceAll("replace", pattern, input, replacement);
    }

    public static String replaceFirst(String input, Pattern pattern, String replacement) {
        if (input == null) return "";
        if (pattern == null || replacement == null) return input;
        return replaceOnce("replaceFirst", pattern, input, replacement);
    }

    public static List<String> split(String input, Pattern pattern) {
        if (input == null || pattern == null) return new ArrayList<String>();
        return splitKeepingTrailing(input, pattern);
    }

    public static List<String> split(String input, Pattern pattern, int limit) {
        if (input == null || pattern == null) return new ArrayList<String>();
        return new ArrayList<String>(Arrays.asList(pattern.split(input, limit)));
    }

    // ========== Utility ==========

    /**
     * Returns a literal pattern string for the given string.
     * Special regex characters are escaped.
     */
    public static String quote(String literal) {
        if (literal == null) return "";
        return Pattern.quote(literal);
    }

    /**
     * Compiles {@code pattern}, rethrowing a syntax error with an Onion-prefixed message
     * (naming the {@code Regex::} call that produced it) instead of the JDK's bare,
     * multi-line {@link PatternSyntaxException} text.
     */
    private static Pattern compile(String caller, String pattern) {
        try {
            return Pattern.compile(pattern);
        } catch (PatternSyntaxException e) {
            throw invalidPattern(caller, pattern, e);
        }
    }

    private static String replaceAll(String caller, Pattern pattern, String input, String replacement) {
        try {
            return pattern.matcher(input).replaceAll(replacement);
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            throw invalidReplacement(caller, replacement, e);
        }
    }

    private static String replaceOnce(String caller, Pattern pattern, String input, String replacement) {
        try {
            return pattern.matcher(input).replaceFirst(replacement);
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            throw invalidReplacement(caller, replacement, e);
        }
    }

    /**
     * A replacement string with a bad {@code $} group reference or a trailing backslash: names
     * the Onion function and the literal-dollar escape instead of leaking the JDK's message.
     */
    private static IllegalArgumentException invalidReplacement(String caller, String replacement, RuntimeException e) {
        return new IllegalArgumentException(
            "Regex::" + caller + ": invalid replacement \"" + replacement + "\" (" + e.getMessage()
                + "); $1, $2, ... insert groups, and a literal $ is written \\\\$ in an Onion string", e);
    }

    private static IllegalArgumentException invalidPattern(String caller, String pattern, PatternSyntaxException e) {
        return new IllegalArgumentException(
            "Regex::" + caller + ": invalid pattern \"" + pattern + "\" (" + e.getDescription() + ")", e);
    }

    /**
     * Returns true if the pattern is a valid regular expression.
     */
    public static boolean isValid(String pattern) {
        if (pattern == null) return false;
        try {
            Pattern.compile(pattern);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
