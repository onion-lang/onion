package onion;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class IO {
    /**
     * The system property naming the charset standard input is decoded with. Onion's
     * launchers set it (see {@code onion.tools.ConsoleEncoding}): UTF-8 for a pipe or a file,
     * the console's code page for a Windows console. A value given with {@code -D} wins.
     */
    static final String STDIN_ENCODING_PROPERTY = "onion.stdin.encoding";

    private static java.io.InputStream stdinSource;
    private static BufferedReader stdinReader;

    // Re-wraps System.in when it has been swapped out (e.g. System.setIn in a test
    // or an embedding host) since the last read, instead of latching onto whatever
    // System.in was the first time this class happened to load.
    private static synchronized BufferedReader stdin() {
        java.io.InputStream current = System.in;
        if (stdinReader == null || stdinSource != current) {
            stdinSource = current;
            stdinReader = new BufferedReader(new BomSkippingReader(new InputStreamReader(current, stdinCharset())));
        }
        return stdinReader;
    }

    /** Drops a leading U+FEFF (a UTF-8 byte order mark), as the file readers do. */
    private static final class BomSkippingReader extends java.io.FilterReader {
        private boolean first = true;

        BomSkippingReader(java.io.Reader in) {
            super(in);
        }

        @Override
        public int read() throws IOException {
            int c = in.read();
            if (first) {
                first = false;
                if (c == 0xFEFF) return in.read();
            }
            return c;
        }

        @Override
        public int read(char[] buf, int off, int len) throws IOException {
            if (len == 0) return 0;
            int n = in.read(buf, off, len);
            if (first && n > 0) {
                first = false;
                if (buf[off] == 0xFEFF) {
                    System.arraycopy(buf, off + 1, buf, off, n - 1);
                    n--;
                    if (n == 0) return read(buf, off, len);
                }
            }
            return n;
        }
    }

    /**
     * The charset standard input is decoded with: {@link #STDIN_ENCODING_PROPERTY} when it
     * names a supported charset, UTF-8 otherwise. UTF-8 is what JDK 18+ already used (JEP 400);
     * on JDK 17 the platform charset (MS932 under a Japanese Windows locale) would otherwise
     * garble UTF-8 piped in.
     */
    static Charset stdinCharset() {
        String name = System.getProperty(STDIN_ENCODING_PROPERTY);
        if (name != null && !name.isBlank()) {
            try {
                return Charset.forName(name.trim());
            } catch (IllegalArgumentException unsupported) {
                // fall back to UTF-8 below
            }
        }
        return StandardCharsets.UTF_8;
    }

    public static void print(Object o) {
        System.out.print(render(o));
    }

    public static void println(Object o) {
        System.out.println(render(o));
    }

    /** An array prints the way a List does ({@code [a, b, c]}), not as {@code [Ljava.lang.String;@1b6d3586}. */
    private static Object render(Object o) {
        if (o == null || !o.getClass().isArray()) return o;
        if (o instanceof Object[] a) return java.util.Arrays.deepToString(a);
        if (o instanceof int[] a) return java.util.Arrays.toString(a);
        if (o instanceof long[] a) return java.util.Arrays.toString(a);
        if (o instanceof double[] a) return java.util.Arrays.toString(a);
        if (o instanceof boolean[] a) return java.util.Arrays.toString(a);
        if (o instanceof char[] a) return java.util.Arrays.toString(a);
        if (o instanceof byte[] a) return java.util.Arrays.toString(a);
        if (o instanceof short[] a) return java.util.Arrays.toString(a);
        if (o instanceof float[] a) return java.util.Arrays.toString(a);
        return o;
    }

    public static String readLine() {
        try {
            return stdin().readLine();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static String readln() {
        return readLine();
    }

    public static String readln(String prompt) {
        return input(prompt);
    }

    public static String input(String prompt) {
        System.out.print(prompt);
        try {
            return stdin().readLine();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static String readAll() throws IOException {
        // Through the same reader as readLine, so input it has already buffered is not lost.
        BufferedReader reader = stdin();
        StringBuilder sb = new StringBuilder();
        char[] buffer = new char[8192];
        int n;
        while ((n = reader.read(buffer)) != -1) {
            sb.append(buffer, 0, n);
        }
        return sb.toString();
    }

    // Formatted output
    public static void printf(String format, Object... args) {
        System.out.printf(format, args);
    }

    public static String format(String format, Object... args) {
        return String.format(format, args);
    }

    // Error output (stderr)
    public static void eprint(Object o) {
        System.err.print(o);
    }

    public static void eprintln(Object o) {
        System.err.println(o);
    }

    public static void eprintf(String format, Object... args) {
        System.err.printf(format, args);
    }

    // Type-safe input methods
    public static int readInt() {
        try {
            String line = stdin().readLine();
            if (line == null) throw new UncheckedIOException(new IOException("End of input"));
            return Integer.parseInt(line.trim());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (NumberFormatException e) {
            throw e;
        }
    }

    public static int readInt(String prompt) {
        System.out.print(prompt);
        return readInt();
    }

    public static long readLong() {
        try {
            String line = stdin().readLine();
            if (line == null) throw new UncheckedIOException(new IOException("End of input"));
            return Long.parseLong(line.trim());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (NumberFormatException e) {
            throw e;
        }
    }

    public static long readLong(String prompt) {
        System.out.print(prompt);
        return readLong();
    }

    public static double readDouble() {
        try {
            String line = stdin().readLine();
            if (line == null) throw new UncheckedIOException(new IOException("End of input"));
            return Double.parseDouble(line.trim());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (NumberFormatException e) {
            throw e;
        }
    }

    public static double readDouble(String prompt) {
        System.out.print(prompt);
        return readDouble();
    }

    public static boolean readBoolean() {
        try {
            String line = stdin().readLine();
            if (line == null) throw new UncheckedIOException(new IOException("End of input"));
            String trimmed = line.trim().toLowerCase();
            if (trimmed.equals("true") || trimmed.equals("yes") || trimmed.equals("1")) {
                return true;
            } else if (trimmed.equals("false") || trimmed.equals("no") || trimmed.equals("0")) {
                return false;
            } else {
                throw new IllegalArgumentException("Invalid boolean value: " + line);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static boolean readBoolean(String prompt) {
        System.out.print(prompt);
        return readBoolean();
    }

    // Safe input methods (return null on error, no exceptions)
    public static Integer tryReadInt(String prompt) {
        System.out.print(prompt);
        try {
            String line = stdin().readLine();
            if (line == null) return null;
            return Integer.parseInt(line.trim());
        } catch (IOException | NumberFormatException e) {
            return null;
        }
    }

    public static Double tryReadDouble(String prompt) {
        System.out.print(prompt);
        try {
            String line = stdin().readLine();
            if (line == null) return null;
            return Double.parseDouble(line.trim());
        } catch (IOException | NumberFormatException e) {
            return null;
        }
    }

    public static Long tryReadLong(String prompt) {
        System.out.print(prompt);
        try {
            String line = stdin().readLine();
            if (line == null) return null;
            return Long.parseLong(line.trim());
        } catch (IOException | NumberFormatException e) {
            return null;
        }
    }

    // Line-oriented input
    /** Reads all remaining lines from standard input into a list. */
    public static java.util.List<String> readLines() {
        java.util.List<String> lines = new java.util.ArrayList<>();
        try {
            String line;
            while ((line = stdin().readLine()) != null) {
                lines.add(line);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return lines;
    }

    /** Applies {@code action} to each remaining line of standard input, in order. */
    public static void eachLine(Function1<String, ?> action) {
        try {
            String line;
            while ((line = stdin().readLine()) != null) {
                action.call(line);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // Line-oriented output
    /** Prints each element of {@code items} on its own line. */
    public static void printLines(Iterable<?> items) {
        if (items == null) return;
        for (Object item : items) {
            System.out.println(item);
        }
    }

    /** Prints each argument on its own line. */
    public static void printAll(Object... items) {
        if (items == null) return;
        for (Object item : items) {
            System.out.println(item);
        }
    }

    /** Flushes standard output. */
    public static void flush() {
        System.out.flush();
    }

    // Utility methods
    public static void newline() {
        System.out.println();
    }

    public static void clear() {
        // ANSI escape code to clear screen and move cursor to top-left
        System.out.print("\033[H\033[2J");
        System.out.flush();
    }
}
