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
        var process = new ProcessBuilder(command).directory(cwd.toFile())
            .redirectOutput(stdout.toFile()).redirectError(stderr.toFile()).start();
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
        compare(dir, false, "@options");
        Files.writeString(dir.resolve("other"), "new");
        assertEquals(0, run(dir, false, true, "uf", "app.jar", "other").status());
        Files.delete(dir.resolve("other"));
        assertEquals(0, run(dir, false, true, "xf", "app.jar", "a/", "other").status());
        assertEquals("new", Files.readString(dir.resolve("other")));
        assertEquals("Hello!\n", Files.readString(dir.resolve("a/hello.txt")));
        compare(dir, false, "--describe-module", "--file", "app.jar");
    }

    @Test public void optionsAndErrorsMatchJdk() throws Exception {
        Path dir = fixture();
        compare(dir, false, "--version");
        compare(dir, false, "-J-Duser.language=en", "--help");
        compare(dir, false, "--invalid-option");
        compare(dir, false, "--validate", "--file", "absent.jar");
        compare(dir, false, "cf", "out.jar", "absent.txt");
    }
}
