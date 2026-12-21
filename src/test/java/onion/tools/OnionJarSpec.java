package onion.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarFile;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.*;

/** Compare command results against the jar executable shipped with the running JDK. */
public class OnionJarSpec {
    @Rule public TemporaryFolder scratch = new TemporaryFolder();

    private record Result(int status, String out, String err) {}

    private Result run(Path cwd, boolean reference, boolean baseOnly, String... args) throws Exception {
        return pipe(cwd, reference, baseOnly, null, args);
    }

    private Result pipe(Path cwd, boolean reference, boolean baseOnly, Path input, String... args) throws Exception {
        String tool = reference ? "jar" : "java";
        if (System.getProperty("os.name").startsWith("Windows")) tool += ".exe";
        var command = new ArrayList<String>();
        command.add(Path.of(System.getProperty("java.home"), "bin", tool).toString());
        if (!reference) {
            if (baseOnly) command.addAll(List.of("--limit-modules", "java.base"));
            var location = OnionJar.class.getProtectionDomain().getCodeSource().getLocation();
            command.addAll(List.of("-cp", Path.of(location.toURI()).toString(), "onion.tools.OnionJar"));
        }
        command.addAll(List.of(args));
        Path stdout = scratch.getRoot().toPath().resolve("stdout");
        Path stderr = scratch.getRoot().toPath().resolve("stderr");
        var builder = new ProcessBuilder(command).directory(cwd.toFile())
            .redirectOutput(stdout.toFile()).redirectError(stderr.toFile());
        if (input != null) builder.redirectInput(input.toFile());
        var process = builder.start();
        process.getOutputStream().close();
        int code = process.waitFor();
        return new Result(code, java.util.Base64.getEncoder().encodeToString(Files.readAllBytes(stdout)),
            java.util.Base64.getEncoder().encodeToString(Files.readAllBytes(stderr)));
    }

    private void compare(Path cwd, boolean baseOnly, String... args) throws Exception {
        var expected = run(cwd, true, baseOnly, args);
        assertEquals(String.join(" ", args), expected, run(cwd, false, baseOnly, args));
    }

    private Path fixture() throws IOException {
        Path dir = scratch.newFolder("working directory").toPath();
        Path src = Files.createDirectories(dir.resolve("source/a"));
        Files.writeString(src.resolve("hello.txt"), "Hello!\n");
        Files.createFile(src.resolve("empty"));
        Files.writeString(dir.resolve("app.mf"), "Class-Path: lib/one.jar lib/two.jar\n\n");
        return dir;
    }

    @Test public void createAndListWithoutJarProvider() throws Exception {
        Path dir = fixture();
        String[] args = {"--create", "--file", "app.jar", "--date=2024-02-03T05:05:06+01:00",
            "--main-class", "app.Main", "--manifest", "app.mf", "-C", "source", "."};
        assertEquals(0, run(dir, true, false, args).status());
        byte[] expected = Files.readAllBytes(dir.resolve("app.jar"));
        Files.delete(dir.resolve("app.jar"));
        assertEquals(0, run(dir, false, true, args).status());
        assertArrayEquals(expected, Files.readAllBytes(dir.resolve("app.jar")));
        compare(dir, true, "tf", "app.jar");
        compare(dir, true, "--list", "--file", "app.jar", "a/");
        compare(dir, true, "c0Mf", "data.zip", "-C", "source", "a");
        try (var zip = new JarFile(dir.resolve("data.zip").toFile())) {
            assertNull(zip.getManifest());
            assertEquals(0, zip.getEntry("a/hello.txt").getMethod());
        }
    }

    @Test public void updateExtractAndArgumentFiles() throws Exception {
        Path dir = fixture();
        Files.writeString(dir.resolve("options"), "cf app.jar -C source .\n");
        compare(dir, true, "@options");
        Files.writeString(dir.resolve("other"), "new");
        assertEquals(0, run(dir, false, true, "uf", "app.jar", "other").status());
        Files.delete(dir.resolve("other"));
        assertEquals(0, run(dir, false, true, "xf", "app.jar", "a/", "other").status());
        assertEquals("new", Files.readString(dir.resolve("other")));
        assertEquals("Hello!\n", Files.readString(dir.resolve("a/hello.txt")));
        compare(dir, false, "--describe-module", "--file", "app.jar");
    }

    private static final String DATE = "--date=2024-02-03T04:05:06Z";

    private void compareArchive(Path dir, Path jar, boolean baseOnly, String... args) throws Exception {
        byte[] before = Files.exists(jar) ? Files.readAllBytes(jar) : null;
        var expected = run(dir, true, false, args);
        assertEquals(String.join(" ", args) + " " + expected, 0, expected.status());
        byte[] after = Files.readAllBytes(jar);
        if (before == null) Files.delete(jar);
        else Files.write(jar, before);
        assertEquals(String.join(" ", args), expected, run(dir, false, baseOnly, args));
        assertArrayEquals(String.join(" ", args), after, Files.readAllBytes(jar));
    }

    @Test public void deterministicManifestAndUpdates() throws Exception {
        Path dir = fixture();
        Path jar = dir.resolve("app.jar");
        Files.writeString(dir.resolve("source/a/Z"), "last created, first sorted");
        compareArchive(dir, jar, true, "--create", "--file=app.jar", "--manifest=app.mf",
            "--main-class=app.Main", DATE, "-C", "source", ".");
        Files.writeString(dir.resolve("source/a/hello.txt"), "changed");
        Files.writeString(dir.resolve("new.mf"), "Implementation-Version: 2\n\n");
        compareArchive(dir, jar, true, "--update", "-f", "app.jar", "--no-compress",
            "--date=2025-04-12T02:24:16Z", "-C", "source", "a/hello.txt", "new.mf");
        compareArchive(dir, jar, true, "-u", "-f", "app.jar", DATE, "-e", "other.Main", "-m", "new.mf");
        compareArchive(dir, jar, true, "-u", "-M", "-f", "app.jar", DATE, "app.mf");
        compareArchive(dir, jar, true, "-u", "-f", "app.jar", DATE, "-e", "new.Main");
        compare(dir, true, "-c", "--no-compress", DATE, "-C", "source", ".");
    }

    @Test public void changeDirectoryAppliesAcrossOperands() throws Exception {
        Path dir = fixture();
        Path jar = dir.resolve("app.jar");
        compareArchive(dir, jar, true, "-c", "-f", "app.jar", DATE, "source/a/hello.txt",
            "-C", "source", "a/empty", "-C", "source/a", "hello.txt");
        compare(dir, false, "cf", "duplicate.jar", "app.mf", "-C", ".", "app.mf");
    }

    @Test public void standardInputAndExistingFiles() throws Exception {
        Path dir = fixture();
        Path jar = dir.resolve("app.jar");
        compareArchive(dir, jar, true, "-c", "-f", "app.jar", DATE, "-C", "source", ".");
        String[] update = {"--update", DATE, "app.mf"};
        var updated = pipe(dir, true, false, jar, update);
        assertEquals(0, updated.status());
        assertEquals(updated, pipe(dir, false, true, jar, update));
        var listing = pipe(dir, true, false, jar, "t", "a/");
        assertEquals(0, listing.status());
        assertEquals(listing, pipe(dir, false, true, jar, "t", "a/"));
        var extracted = pipe(dir, true, false, jar, "-x", "a/hello.txt");
        assertEquals(0, extracted.status());
        Path file = dir.resolve("a/hello.txt");
        byte[] bytes = Files.readAllBytes(file);
        Files.delete(file);
        assertEquals(extracted, pipe(dir, false, true, jar, "-x", "a/hello.txt"));
        assertArrayEquals(bytes, Files.readAllBytes(file));
        Files.writeString(file, "keep this");
        compare(dir, Runtime.version().feature() >= 21, "xkf", "app.jar");
        assertEquals("keep this", Files.readString(file));
        String[] args = {"xf", "app.jar", "-C", "elsewhere"};
        var expected = run(dir, true, false, args);
        if (expected.status() == 0) Files.delete(dir.resolve("elsewhere/a/hello.txt"));
        assertEquals(expected, run(dir, false, Runtime.version().feature() >= 24, args));
        if (expected.status() == 0) assertArrayEquals(bytes, Files.readAllBytes(dir.resolve("elsewhere/a/hello.txt")));
    }

    @Test public void modulesReleasesAndValidation() throws Exception {
        Path dir = fixture();
        var compiler = javax.tools.ToolProvider.getSystemJavaCompiler();
        Path descriptor = Files.writeString(dir.resolve("module-info.java"), "module sample { exports app; }");
        Path main = Files.writeString(dir.resolve("Main.java"),
            "package app; public class Main { public static void main(String[] args) {} }");
        assertEquals(0, compiler.run(null, null, null, "--release", "17", "-d", dir.resolve("classes").toString(),
            descriptor.toString(), main.toString()));
        Path jar = dir.resolve("mod.jar");
        compareArchive(dir, jar, false, "--create", "--file=mod.jar", DATE, "--module-version=1.2",
            "--main-class=app.Main", "-C", "classes", ".");
        String[] update = {"--update", DATE, "app.mf"};
        assertEquals(pipe(dir, true, false, jar, update), pipe(dir, false, false, jar, update));
        compare(dir, false, "-d", "-f", "mod.jar");
        compare(dir, false, "--validate", "--file=mod.jar");
        compareArchive(dir, jar, false, "--update", "--file=mod.jar", DATE,
            "--release", "17", "-C", "classes", "app/Main.class");
        compare(dir, false, "--describe-module", "--file=mod.jar", "--release", "17");
        compare(dir, false, "tvf", "mod.jar");
    }

    @Test public void argumentFileQuotingAndLiteralAtSigns() throws Exception {
        Path dir = fixture();
        Files.writeString(dir.resolve("two words"), "one file");
        Files.writeString(dir.resolve("@nested"), "not an option file");
        Files.writeString(dir.resolve("@literal"), "escaped");
        Files.writeString(dir.resolve("args"), "# comment\r\n--create -f 'out file.jar'\r\n"
            + "--date 2024-02-03T04:05:06Z \"two \\\r\n    words\" @nested # tail\n");
        compareArchive(dir, dir.resolve("out file.jar"), true, "@args", "@@literal");
        compare(dir, true, "tf", "out file.jar");
        compareArchive(dir, dir.resolve("upper.jar"), true, "-c", "-f", "upper.jar",
            "--date=2099-12-31T23:59:59Z", "app.mf");
    }

    @Test public void restoreTimestampsOnExistingDirectories() throws Exception {
        Path dir = fixture();
        Path root = dir.resolve("source");
        Path folder = root.resolve("a");
        Path file = folder.resolve("hello.txt");
        compareArchive(dir, dir.resolve("dates.jar"), true, "--create", "-f", "dates.jar",
            DATE, "source");
        assertEquals(0, run(dir, true, false, "xf", "dates.jar").status());
        var paths = List.of(root, folder, file);
        var expected = new ArrayList<java.nio.file.attribute.FileTime>();
        for (Path path : paths) {
            expected.add(Files.getLastModifiedTime(path));
            Files.setLastModifiedTime(path, java.nio.file.attribute.FileTime.fromMillis(946684800000L));
        }
        assertEquals(0, run(dir, false, true, "xf", "dates.jar").status());
        for (int i = 0; i < paths.size(); i++) {
            assertEquals(paths.get(i).toString(), expected.get(i), Files.getLastModifiedTime(paths.get(i)));
        }
    }

    @Test public void invalidExtractionDirectories() throws Exception {
        Path dir = fixture();
        assertEquals(0, run(dir, false, true, "cf", "app.jar", "-C", "source", ".").status());
        for (String dest : List.of("app.mf", "app.mf/child")) {
            compare(dir, false, "-x", "-f", "app.jar", "-C", dest);
            assertFalse(Files.exists(dir.resolve("a/hello.txt")));
        }
    }

    @Test public void optionsAndErrorsMatchJdk() throws Exception {
        Path dir = fixture();
        compare(dir, false, "--version");
        compare(dir, false, "-J-Duser.language=en", "--help");
        compare(dir, false, "--invalid-option");
        compare(dir, false, "--help-extra");
        compare(dir, false, "tf", "absent.jar");
        compare(dir, false, "tf", "app.mf");
        compare(dir, false, "--create", "--date=1980-01-01T00:00:00Z", "app.mf");
        compare(dir, false, "-c", "-x", "-f", "app.jar", "app.mf");
        compare(dir, false, "@missing");
        compare(dir, false, "--create", "--file", "--no-compress", "app.mf");
        compare(dir, false, "-c", "-f", "out.jar", "--date=2099-12-31T23:59:59.000000001Z", "app.mf");
        compare(dir, false, "-c", "-f", "out.jar", "--date=2100-01-01T00:00:00Z", "app.mf");
        compare(dir, false, "--validate", "--file", "absent.jar");
        compare(dir, false, "cf", "out.jar", "absent.txt");
    }
}
