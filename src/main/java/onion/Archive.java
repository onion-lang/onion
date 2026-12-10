package onion;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Zip and gzip.
 *
 * Onion could read and write files but not archives, which is most of what a
 * release, a backup or a log rotation actually touches.
 *
 * Usage:
 *   Archive::zip("out.zip", ["a.txt", "b.txt"])
 *   Archive::zipDir("site.zip", "site")
 *   val names = Archive::entries("out.zip")
 *   val written = Archive::unzip("out.zip", "extracted")
 *
 *   Archive::gzipFile("big.log", "big.log.gz")
 *   val text = new String(Archive::gunzip(Files::readBytes("big.log.gz")))
 *
 * Tar is not here: it needs a dependency, and zip plus gzip covers what the JDK can do
 * on its own.
 */
public final class Archive {
    private Archive() {} // Prevent instantiation

    private static final int BUFFER = 8192;

    // ========== Zip ==========

    /**
     * Writes each path into a new zip, named by its file name alone.
     *
     * @param files a List of path strings — Onion's stdlib takes Lists, not arrays.
     */
    public static void zip(String zipPath, List files) {
        if (files == null) throw new IllegalArgumentException("Archive: files must not be null");
        // Check everything before the zip is opened: opening it truncates the file, so a
        // check after that point has already destroyed a source that is the zip itself.
        Path zipFile = Paths.get(zipPath);
        List<Path> sources = new ArrayList<>();
        java.util.Map<String, Path> byName = new java.util.HashMap<>();
        for (Object entry : files) {
            Path source = Paths.get(String.valueOf(entry));
            if (!Files.isRegularFile(source)) {
                throw new IllegalArgumentException(
                    "Archive: not a file: " + source);
            }
            if (isSameFileQuietly(source, zipFile)) {
                throw new IllegalArgumentException("Archive: could not zip " + source + " to " + zipPath
                    + " (source and target are the same file)");
            }
            // Entries are named by file name alone, so two sources with the same name
            // would collide only after the zip had been truncated.
            Path earlier = byName.putIfAbsent(source.getFileName().toString(), source);
            if (earlier != null) {
                throw new IllegalArgumentException("Archive: could not zip " + earlier + " and "
                    + source + " to " + zipPath + " (both would be entry "
                    + source.getFileName() + ")");
            }
            sources.add(source);
        }
        checkZipTarget(zipPath);
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zipFile))) {
            for (Path source : sources) {
                writeEntry(out, source.getFileName().toString(), source);
            }
        } catch (IOException e) {
            throw new RuntimeException("Archive: could not write " + zipPath
                + " (" + e.getMessage() + ")", e);
        }
    }

    /** Writes a directory tree into a new zip, keeping paths relative to that directory. */
    public static void zipDir(String zipPath, String directory) {
        Path root = Paths.get(directory);
        if (!Files.isDirectory(root)) {
            throw new IllegalArgumentException("Archive: not a directory: " + directory);
        }
        checkZipTarget(zipPath);
        Path zipFile = Paths.get(zipPath);
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zipFile))) {
            List<Path> sources = new ArrayList<>();
            try (java.util.stream.Stream<Path> walk = Files.walk(root)) {
                walk.filter(Files::isRegularFile)
                    .filter(p -> !isSameFileQuietly(p, zipFile))
                    .sorted().forEach(sources::add);
            }
            for (Path source : sources) {
                // Always '/' — a zip written on Windows with backslashes is unreadable
                // as a directory tree everywhere else.
                String name = root.relativize(source).toString().replace('\\', '/');
                writeEntry(out, name, source);
            }
        } catch (IOException e) {
            throw new RuntimeException("Archive: could not write " + zipPath
                + " (" + e.getMessage() + ")", e);
        }
    }

    /** The archive being written is never one of its own entries. */
    private static boolean isSameFileQuietly(Path a, Path b) {
        try {
            return Files.isSameFile(a, b);
        } catch (IOException e) {
            return false;
        }
    }

    /** The entry names in a zip, sorted, without extracting anything. */
    public static List<String> entries(String zipPath) {
        List<String> names = new ArrayList<>();
        try (ZipFile zip = new ZipFile(Paths.get(zipPath).toFile())) {
            zip.stream().filter(entry -> !entry.isDirectory())
                .map(ZipEntry::getName).sorted().forEach(names::add);
        } catch (IOException e) {
            if (isMissingFile(e)) {
                throw new RuntimeException("Archive: no such file: " + zipPath, e);
            }
            throw new RuntimeException("Archive: could not read " + zipPath
                + " (" + e.getMessage() + ")", e);
        }
        return names;
    }

    /**
     * Extracts a zip into a directory and returns the paths written, sorted.
     *
     * <p>Returned paths are always absolute, regardless of whether {@code targetDir} was
     * given as a relative or absolute path: {@code targetDir} is resolved against the
     * current directory and normalized before any entry is written.
     *
     * <p>An entry whose name would land outside {@code targetDir} is refused. That is not
     * hypothetical caution: a zip entry named {@code ../../.ssh/authorized_keys} is the
     * standard "zip slip" attack, and an extractor that resolves entry names naively
     * writes exactly where it is told to.
     *
     * <p>An entry whose target is the archive itself is refused too, before any entry is
     * written: extracting it would replace the file being read.
     */
    public static List<String> unzip(String zipPath, String targetDir) {
        Path target = Paths.get(targetDir).toAbsolutePath().normalize();
        List<String> written = new ArrayList<>();
        // The JDK's own exception names only the path, which does not say what is wrong.
        for (Path p = target; p != null; p = p.getParent()) {
            if (Files.exists(p)) {
                if (!Files.isDirectory(p)) {
                    throw new RuntimeException("Archive: could not extract " + zipPath
                        + " (not a directory: " + p + ")");
                }
                break;
            }
        }
        try {
            Files.createDirectories(target);
            try (ZipFile zip = new ZipFile(Paths.get(zipPath).toFile())) {
                List<? extends ZipEntry> ordered = zip.stream().sorted(
                    java.util.Comparator.comparing(ZipEntry::getName)).toList();
                // Before anything is written: an entry that lands on the archive itself would
                // replace the file being read, so refuse the whole extraction up front.
                Path source = Paths.get(zipPath);
                for (ZipEntry entry : ordered) {
                    Path destination = target.resolve(entry.getName()).normalize();
                    if (!entry.isDirectory() && destination.startsWith(target)
                            && isSameFileQuietly(destination, source)) {
                        throw new IllegalArgumentException("Archive: could not extract entry "
                            + entry.getName() + " of " + zipPath + " to " + destination
                            + " (source and target are the same file)");
                    }
                }
                for (ZipEntry entry : ordered) {
                    Path destination = target.resolve(entry.getName()).normalize();
                    if (!destination.startsWith(target)) {
                        throw new SecurityException(
                            "Archive: refusing to extract outside " + target
                                + ": entry " + entry.getName());
                    }
                    if (entry.isDirectory()) {
                        Files.createDirectories(destination);
                        continue;
                    }
                    Files.createDirectories(destination.getParent());
                    try (InputStream in = zip.getInputStream(entry)) {
                        Files.copy(in, destination, StandardCopyOption.REPLACE_EXISTING);
                    }
                    written.add(destination.toString());
                }
            }
        } catch (IOException e) {
            if (isMissingFile(e)) {
                throw new RuntimeException("Archive: no such file: " + zipPath, e);
            }
            throw new RuntimeException("Archive: could not extract " + zipPath
                + " (" + e.getMessage() + ")", e);
        }
        java.util.Collections.sort(written);
        return written;
    }

    // ========== Gzip ==========

    /** Compresses bytes. A byte array on both sides: this is the Java boundary. */
    public static byte[] gzip(byte[] data) {
        if (data == null) throw new IllegalArgumentException("Archive: data must not be null");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream out = new GZIPOutputStream(bytes)) {
            out.write(data);
        } catch (IOException e) {
            throw new RuntimeException("Archive: could not gzip (" + e.getMessage() + ")", e);
        }
        return bytes.toByteArray();
    }

    /** Decompresses bytes produced by {@link #gzip}. */
    public static byte[] gunzip(byte[] data) {
        if (data == null) throw new IllegalArgumentException("Archive: data must not be null");
        try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(data))) {
            return in.readAllBytes();
        } catch (IOException e) {
            throw new RuntimeException("Archive: could not gunzip (" + gunzipReason(e) + ")", e);
        }
    }

    /** Compresses a file, streaming rather than reading it all into memory. */
    public static void gzipFile(String source, String target) {
        checkFileTransfer("gzip", source, target);
        try (InputStream in = Files.newInputStream(Paths.get(source));
             GZIPOutputStream out = new GZIPOutputStream(Files.newOutputStream(Paths.get(target)))) {
            transfer(in, out);
        } catch (IOException e) {
            throw new RuntimeException("Archive: could not gzip " + source
                + " (" + e.getMessage() + ")", e);
        }
    }

    /** Decompresses a file, streaming. */
    public static void gunzipFile(String source, String target) {
        checkFileTransfer("gunzip", source, target);
        try (GZIPInputStream in = new GZIPInputStream(Files.newInputStream(Paths.get(source)));
             OutputStream out = Files.newOutputStream(Paths.get(target))) {
            transfer(in, out);
        } catch (IOException e) {
            throw new RuntimeException("Archive: could not gunzip " + source
                + " (" + gunzipReason(e) + ")", e);
        }
    }

    // ========== Internals ==========

    /** Says which path is missing; the JDK's message is just the path, with no reason. */
    private static void checkFileTransfer(String verb, String source, String target) {
        Path src = Paths.get(source);
        // Only a missing path or a directory is refused: /dev/stdin, /dev/null, FIFOs and
        // <(...) are not regular files, but the JDK stream reads them fine.
        if (!Files.exists(src) || Files.isDirectory(src)) {
            String why = Files.isDirectory(src) ? "not a file: " : "no such file: ";
            throw new RuntimeException("Archive: could not " + verb + " " + source + " to " + target
                + " (" + why + source + ")");
        }
        try {
            if (Files.exists(Paths.get(target)) && Files.isSameFile(src, Paths.get(target))) {
                throw new RuntimeException("Archive: could not " + verb + " " + source + " to " + target
                    + " (source and target are the same file)");
            }
        } catch (IOException e) {
            // cannot compare; the transfer itself reports any real problem
        }
        String why = missingParent(target);
        if (why != null) {
            throw new RuntimeException("Archive: could not " + verb + " " + source + " to " + target
                + " (" + why + ")");
        }
    }

    /**
     * Why a file cannot be created at {@code target} because of its parent directory, or null.
     * The JDK's own exception names only the target, which reads as if the target were wrong.
     */
    private static String missingParent(String target) {
        Path parent = Paths.get(target).toAbsolutePath().getParent();
        if (parent == null || Files.isDirectory(parent)) return null;
        return (Files.exists(parent) ? "not a directory: " : "no such directory: ") + parent;
    }

    private static void checkZipTarget(String zipPath) {
        String why = missingParent(zipPath);
        if (why != null) {
            throw new RuntimeException("Archive: could not write " + zipPath + " (" + why + ")");
        }
    }

    /** An empty or header-short input makes the JDK throw an EOFException with no message. */
    private static String gunzipReason(IOException e) {
        if (e.getMessage() == null && e instanceof java.io.EOFException) {
            return "truncated or empty gzip data";
        }
        return e.getMessage();
    }

    /**
     * A missing zip surfaces as {@link java.nio.file.NoSuchFileException} on the JDK's
     * NIO-backed {@link ZipFile}, or {@link java.io.FileNotFoundException} on JDKs that still
     * route through the old File API.
     */
    private static boolean isMissingFile(IOException e) {
        return e instanceof java.nio.file.NoSuchFileException
            || e instanceof java.io.FileNotFoundException;
    }

    private static void writeEntry(ZipOutputStream out, String name, Path source)
            throws IOException {
        ZipEntry entry = new ZipEntry(name);
        // A fixed timestamp, so zipping the same inputs twice produces the same bytes.
        // A build artefact that differs run to run cannot be checksummed or cached.
        entry.setTime(0L);
        out.putNextEntry(entry);
        try (InputStream in = Files.newInputStream(source)) {
            transfer(in, out);
        }
        out.closeEntry();
    }

    private static void transfer(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[BUFFER];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
    }
}
