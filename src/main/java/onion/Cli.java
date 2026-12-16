package onion;

import java.util.ArrayList;
import java.util.List;

/**
 * Runtime support for Onion's auto-CLI: when a script defines a top-level
 * {@code def main(path: String, top: Int = 10, verbose: Boolean = false)},
 * the compiler synthesizes a call to {@link #parse} and then invokes main
 * with the converted values — argument parsing, type conversion and usage
 * output are all derived from the signature.
 *
 * Spec string format (comma-separated, one entry per parameter):
 *   "name"   required positional argument
 *   "name="  optional value flag (--name VALUE)
 *   "name?"  optional boolean switch (--name)
 *
 * Returns raw string values aligned with the specs: null where an optional
 * entry is absent, "true" for a present switch. On any error prints a usage
 * line to stderr and exits with status 1.
 *
 * A camelCase parameter is also reachable by its kebab-case spelling
 * ({@code makeSample} answers to both {@code --make-sample} and
 * {@code --makeSample}); usage text shows the kebab-case one. See {@link #kebab}.
 */
public final class Cli {
    private Cli() {
    }

    /**
     * The kebab-case spelling of a parameter name, the form a command line conventionally
     * uses: {@code makeSample} becomes {@code make-sample}, {@code parseURL} becomes
     * {@code parse-url}, {@code URLPath} becomes {@code url-path}, {@code level2Name}
     * becomes {@code level2-name}. A name with no upper-case letter is returned unchanged,
     * and so are underscores. A hyphen goes before an upper-case letter that follows a
     * lower-case letter or a digit, or that starts a new word after an acronym (an
     * upper-case letter followed by a lower-case one); every letter is lower-cased.
     *
     * <p>Shared by the auto-CLI ({@code def main}), {@link ToolCli}, and the compiler's
     * check that two parameters of one command line do not answer to the same flag.
     */
    public static String kebab(String name) {
        if (name == null) return null;
        StringBuilder sb = new StringBuilder(name.length() + 4);
        int n = name.length();
        for (int i = 0; i < n; i++) {
            char c = name.charAt(i);
            if (Character.isUpperCase(c)) {
                if (i > 0) {
                    char prev = name.charAt(i - 1);
                    boolean afterWord = Character.isLowerCase(prev) || Character.isDigit(prev);
                    boolean startsWord = Character.isUpperCase(prev)
                        && i + 1 < n && Character.isLowerCase(name.charAt(i + 1));
                    if (afterWord || startsWord) sb.append('-');
                }
                sb.append(Character.toLowerCase(c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Whether {@code given} (the part after {@code --}) names the parameter {@code name}. */
    static boolean flagMatches(String name, String given) {
        return name.equals(given) || kebab(name).equals(given);
    }

    /**
     * The note for a flag spelled like a positional parameter (`--src` for a positional
     * `src`): "; `src` is positional: pass the value without `--src`", or "" if none is.
     */
    static String positionalNote(String[] names, char[] kinds, String given) {
        for (int j = 0; j < names.length; j++) {
            if (kinds[j] == 'p' && flagMatches(names[j], given)) {
                return "; `" + names[j] + "` is positional: pass the value without `--" + given + "`";
            }
        }
        return "";
    }

    /**
     * The same parse as {@link #parse}, reporting problems instead of exiting.
     *
     * <p>Every failure path in this class used to call {@link System#exit}, which made a
     * CLI error uncatchable, unrecoverable and untestable in-process -- the specs for this
     * file say so out loud, and route around it by testing only the happy paths or by
     * spawning a process. The decision to exit belongs to the entry point, not to argument
     * parsing, so the logic lives here and {@link #parse} is the thin exiting wrapper the
     * generated code still uses (issue #353).
     */
    public static Outcome<String[]> tryParse(String[] args, String specString) {
        String[] specs = specString.isEmpty() ? new String[0] : specString.split(",");
        String[] names = new String[specs.length];
        char[] kinds = new char[specs.length];
        for (int i = 0; i < specs.length; i++) {
            String sp = specs[i];
            if (sp.endsWith("=")) { names[i] = sp.substring(0, sp.length() - 1); kinds[i] = 'v'; }
            else if (sp.endsWith("?")) { names[i] = sp.substring(0, sp.length() - 1); kinds[i] = 's'; }
            else { names[i] = sp; kinds[i] = 'p'; }
        }
        String[] result = new String[specs.length];
        List<String> positionals = new ArrayList<>();
        int argCount = args == null ? 0 : args.length;
        // A bare `--` is the POSIX end-of-options marker: everything after it is a
        // literal positional value, however it is spelled (even `--help`), mirroring
        // the same convention ToolCli already has for a `tool` CLI (issue #437).
        int endOfOptions = argCount;
        for (int k = 0; k < argCount; k++) {
            if (args[k].equals("--")) { endOfOptions = k; break; }
        }
        int i = 0;
        while (i < endOfOptions) {
            String a = args[i];
            if (a.equals("--help") || a.equals("-h")) {
                return Outcome.bad(Defect.of("--help", "arguments", usageString(names, kinds)));
            }
            if (a.startsWith("--")) {
                String name = a.substring(2);
                String inlineValue = null;
                int eq = name.indexOf('=');
                if (eq >= 0) { inlineValue = name.substring(eq + 1); name = name.substring(0, eq); }
                int idx = -1;
                for (int j = 0; j < names.length; j++) {
                    if (flagMatches(names[j], name) && kinds[j] != 'p') { idx = j; break; }
                }
                if (idx < 0) return Outcome.bad(Defect.of(a, "a known option", "unknown" + positionalNote(names, kinds, name)));
                if (kinds[idx] == 's') {
                    result[idx] = inlineValue != null ? inlineValue : "true";
                    i++;
                } else if (inlineValue != null) {
                    result[idx] = inlineValue;
                    i++;
                } else {
                    if (i + 1 >= endOfOptions) return Outcome.bad(Defect.of(a, "a value", "nothing"));
                    result[idx] = args[i + 1];
                    i += 2;
                }
            } else {
                positionals.add(a);
                i++;
            }
        }
        for (int k = endOfOptions + 1; k < argCount; k++) {
            positionals.add(args[k]);
        }
        int p = 0;
        List<Defect> problems = new ArrayList<>();
        for (int j = 0; j < names.length; j++) {
            if (kinds[j] == 'p') {
                if (p >= positionals.size()) problems.add(Defect.of(names[j], "an argument", "absent"));
                else { result[j] = positionals.get(p); p++; }
            }
        }
        if (p < positionals.size()) {
            problems.add(Defect.of(positionals.get(p), "no further arguments", "an extra argument"));
        }
        return problems.isEmpty() ? Outcome.ok(result) : Outcome.bad(problems);
    }

    public static String[] parse(String[] args, String specString) {
        String[] specs = specString.isEmpty() ? new String[0] : specString.split(",");
        String[] names = new String[specs.length];
        char[] kinds = new char[specs.length]; // 'p' positional, 'v' value flag, 's' switch
        for (int i = 0; i < specs.length; i++) {
            String s = specs[i];
            if (s.endsWith("=")) {
                names[i] = s.substring(0, s.length() - 1);
                kinds[i] = 'v';
            } else if (s.endsWith("?")) {
                names[i] = s.substring(0, s.length() - 1);
                kinds[i] = 's';
            } else {
                names[i] = s;
                kinds[i] = 'p';
            }
        }
        currentUsage = usageString(names, kinds);
        String[] result = new String[specs.length];
        List<String> positionals = new ArrayList<>();
        int argCount = args == null ? 0 : args.length;
        // A bare `--` is the POSIX end-of-options marker: everything after it is a
        // literal positional value, however it is spelled (even `--help`), mirroring
        // the same convention ToolCli already has for a `tool` CLI (issue #437).
        int endOfOptions = argCount;
        for (int k = 0; k < argCount; k++) {
            if (args[k].equals("--")) { endOfOptions = k; break; }
        }
        int i = 0;
        while (i < endOfOptions) {
            String a = args[i];
            if (a.equals("--help") || a.equals("-h")) {
                System.out.println(usageString(names, kinds));
                System.exit(0);
            }
            if (a.startsWith("--")) {
                // Accept the GNU `--name=value` form in addition to `--name value`.
                String name = a.substring(2);
                String inlineValue = null;
                int eq = name.indexOf('=');
                if (eq >= 0) {
                    inlineValue = name.substring(eq + 1);
                    name = name.substring(0, eq);
                }
                int idx = -1;
                for (int j = 0; j < names.length; j++) {
                    if (flagMatches(names[j], name) && kinds[j] != 'p') {
                        idx = j;
                        break;
                    }
                }
                if (idx < 0) die(names, kinds, "unknown option: " + a + positionalNote(names, kinds, name));
                if (kinds[idx] == 's') {
                    // A switch is true when present; `--flag=false` may set it explicitly.
                    result[idx] = inlineValue != null ? inlineValue : "true";
                    i++;
                } else if (inlineValue != null) {
                    result[idx] = inlineValue;
                    i++;
                } else {
                    if (i + 1 >= endOfOptions) die(names, kinds, "missing value for " + a);
                    result[idx] = args[i + 1];
                    i += 2;
                }
            } else {
                positionals.add(a);
                i++;
            }
        }
        for (int k = endOfOptions + 1; k < argCount; k++) {
            positionals.add(args[k]);
        }
        int p = 0;
        for (int j = 0; j < names.length; j++) {
            if (kinds[j] == 'p') {
                if (p >= positionals.size()) die(names, kinds, "missing argument: " + names[j]);
                result[j] = positionals.get(p);
                p++;
            }
        }
        if (p < positionals.size()) die(names, kinds, "unexpected argument: " + positionals.get(p));
        return result;
    }

    // ---- Type-safe parse helpers used by auto-CLI generated code ----

    public static int parseInt(String name, String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            die("invalid value for " + label(name) + ": '" + value + "' (expected Int)");
            return 0; // unreachable
        }
    }

    public static char parseChar(String name, String value) {
        if (value.length() != 1) {
            die("invalid value for " + label(name) + ": '" + value + "' (expected Char, one character)");
            return 0; // unreachable
        }
        return value.charAt(0);
    }

    /** An enum flag: the constant named {@code value}, matched without regard to case; a bad one lists the choices. */
    public static String choice(String name, String value, java.util.List<String> choices) {
        for (String c : choices) if (c.equalsIgnoreCase(value)) return c;
        die("invalid value for " + label(name) + ": '" + value + "' (expected one of " + String.join(", ", choices) + ")");
        return null; // unreachable
    }

    public static long parseLong(String name, String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            die("invalid value for " + label(name) + ": '" + value + "' (expected Long)");
            return 0L; // unreachable
        }
    }

    public static double parseDouble(String name, String value) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            die("invalid value for " + label(name) + ": '" + value + "' (expected Double)");
            return 0.0; // unreachable
        }
    }

    public static float parseFloat(String name, String value) {
        try {
            return Float.parseFloat(value);
        } catch (NumberFormatException e) {
            die("invalid value for " + label(name) + ": '" + value + "' (expected Float)");
            return 0.0f; // unreachable
        }
    }

    public static short parseShort(String name, String value) {
        try {
            return Short.parseShort(value);
        } catch (NumberFormatException e) {
            die("invalid value for " + label(name) + ": '" + value + "' (expected Short)");
            return 0; // unreachable
        }
    }

    public static byte parseByte(String name, String value) {
        try {
            return Byte.parseByte(value);
        } catch (NumberFormatException e) {
            die("invalid value for " + label(name) + ": '" + value + "' (expected Byte)");
            return 0; // unreachable
        }
    }

    public static boolean parseBoolean(String name, String value) {
        // Every other parseX here rejects malformed input; this one used to be a bare
        // Boolean.parseBoolean, so `--count=maybe` exited with an error while
        // `--loud=maybe` silently became false (issue #349).
        if (!Scalars.isBoolean(value)) {
            die("invalid value for " + label(name) + ": '" + value + "' (expected true or false)");
        }
        return Scalars.toBoolean(value);
    }

    /**
     * The trailing positional arguments from index {@code from} onward, as the
     * rest for a `main(..., xs: String[])` parameter. Empty when there are none.
     */
    public static String[] rest(String[] args, int from) {
        if (args == null || from >= args.length) return new String[0];
        return java.util.Arrays.copyOfRange(args, from, args.length);
    }

    /**
     * Fail with a usage message when fewer than {@code required} arguments were
     * given, for a main with required leading parameters plus a String[] rest.
     */
    /** The running script's file name for usage messages, or a generic placeholder. */
    private static String scriptName() {
        return System.getProperty("onion.cli.script", "<script>");
    }

    public static void requireArgs(String[] args, int required, String usage) {
        currentUsage = "usage: " + scriptName() + " " + usage;
        int n = args == null ? 0 : args.length;
        // `--help` used to be handled only on the all-scalar path, so on the
        // rest-collector path it was silently consumed as a positional (#358).
        // Recognize it here with the same behavior the scalar path has.
        for (int i = 0; i < n; i++) {
            if ("--help".equals(args[i]) || "-h".equals(args[i])) {
                System.out.println("usage: " + scriptName() + " " + usage);
                System.exit(0);
            }
        }
        if (n < required) {
            System.err.println("error: expected at least " + required + " argument(s)");
            System.err.println("usage: " + scriptName() + " " + usage);
            System.exit(1);
        }
    }

    /**
     * The usage line of the command line being parsed, set by {@link #parse} and
     * {@link #requireArgs}, so a bad value reported by a conversion helper shows the
     * usage too, as every other auto-CLI error does (#3591). Null when neither ran.
     */
    private static volatile String currentUsage;

    /**
     * How an error names a parameter: a positional one arrives as {@code <name>}, spelled as
     * the usage line shows it; a flag as {@code --kebab-name} (#3591).
     */
    static String label(String name) {
        if (name.startsWith("<")) return name;
        return "--" + kebab(name);
    }

    private static void die(String message) {
        System.err.println("error: " + message);
        String usage = currentUsage;
        if (usage != null) System.err.println(usage);
        System.exit(1);
    }

    private static String usageString(String[] names, char[] kinds) {
        StringBuilder usage = new StringBuilder("usage: " + scriptName());
        for (int j = 0; j < names.length; j++) {
            switch (kinds[j]) {
                case 'p': usage.append(" <").append(names[j]).append('>'); break;
                case 'v': usage.append(" [--").append(kebab(names[j])).append(" VALUE]"); break;
                default:  usage.append(" [--").append(kebab(names[j])).append(']'); break;
            }
        }
        usage.append(" [--help]");
        return usage.toString();
    }

    private static void die(String[] names, char[] kinds, String message) {
        System.err.println("error: " + message);
        System.err.println(usageString(names, kinds));
        System.exit(1);
    }
}
