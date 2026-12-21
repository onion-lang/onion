package onion.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.jar.JarFile;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.*;

public class BootstrapFixpointSpec {
    @Rule public TemporaryFolder scratch = new TemporaryFolder();

    @Test public void seedHasOneLauncherManifestAndNoScalaRuntime() throws IOException {
        try (var jar = new JarFile("bootstrap/seed/onion-seed.jar")) {
            var names = jar.stream().map(entry -> entry.getName()).toList();
            assertEquals(List.of("META-INF/MANIFEST.MF"),
                names.stream().filter("META-INF/MANIFEST.MF"::equalsIgnoreCase).toList());
            var attributes = jar.getManifest().getMainAttributes();
            assertEquals("onion.tools.CompilerFrontend", attributes.getValue("Main-Class"));
            for (var lib : attributes.getValue("Class-Path").split(" ")) {
                assertFalse(lib, lib.startsWith("lib/scala"));
            }
            for (var entry : names) {
                assertFalse(entry, entry.startsWith("scala/") || entry.endsWith(".tasty"));
            }
        }
    }

    private static List<Path> walk(Path root, String suffix) throws IOException {
        try (var paths = Files.walk(root)) {
            var files = paths.filter(Files::isRegularFile)
                .filter(p -> p.toString().endsWith(suffix)).sorted().toList();
            assertFalse(root.toString(), files.isEmpty());
            return files;
        }
    }

    private void reproduces(String tree) throws IOException {
        var output = scratch.getRoot().toPath();
        var args = new ArrayList<>(List.of("-d", output.toString()));
        for (var source : walk(Path.of("src/main", tree), ".on")) {
            args.add(source.toString());
        }
        assertEquals(0, new CompilerFrontend().run(args.toArray(String[]::new)));
        var loader = CompilerFrontend.class.getClassLoader();
        var differing = new ArrayList<String>();
        for (var file : walk(output, ".class")) {
            var name = output.relativize(file).toString().replace('\\', '/');
            try (var input = loader.getResourceAsStream(name)) {
                if (input == null || !Arrays.equals(input.readAllBytes(), Files.readAllBytes(file))) {
                    differing.add(name);
                }
            }
        }
        assertEquals("Stage 2 must reproduce stage 1", List.of(), differing);
    }

    @Test public void stageTwoReproducesEarlyClasses() throws IOException {
        reproduces("onion");
    }

    @Test public void completeCompilerReproducesLateClasses() throws IOException {
        assertTrue(onion.compiler.parser.OnionParser.isAvailable());
        reproduces("onion-late");
    }

    @Test public void preferringClasspathDoesNotChangeOutput() throws IOException {
        String key = "onion.bootstrap.classpathFirst";
        String previous = System.setProperty(key, "true");
        try {
            reproduces("onion-late");
        } finally {
            if (previous == null) System.clearProperty(key);
            else System.setProperty(key, previous);
        }
    }
}
