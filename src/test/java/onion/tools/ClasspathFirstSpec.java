package onion.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.*;

public class ClasspathFirstSpec {
    private static final String KEY = "onion.bootstrap.classpathFirst";
    private final String previous = System.getProperty(KEY);
    @Rule public TemporaryFolder scratch = new TemporaryFolder();

    @After public void restoreMode() {
        if (previous == null) System.clearProperty(KEY);
        else System.setProperty(KEY, previous);
    }

    private static int compile(String... args) {
        return new CompilerFrontend().run(args);
    }

    @Test public void checkoutCanReplaceCompilerClass() throws IOException {
        Path dir = scratch.getRoot().toPath();
        String lib = dir.resolve("lib").toString();
        String out = dir.resolve("out").toString();
        String stats = Files.writeString(dir.resolve("Stats.on"), """
            module onion
            class Stats {
            public:
              static def onlyInTheCheckout(): Int = 42
            }
            """).toString();
        String use = Files.writeString(dir.resolve("Use.on"), """
            class Use {
            public:
              static def answer(): Int = onion.Stats::onlyInTheCheckout()
            }
            """).toString();
        System.clearProperty(KEY);
        assertEquals(0, compile("-d", lib, stats));
        assertTrue(compile("-classpath", lib, "-d", out, use) != 0);
        System.setProperty(KEY, "true");
        assertEquals(0, compile("-classpath", lib, "-d", out, use));
        assertTrue(Files.exists(dir.resolve("out/Use.class")));
    }

    private byte[] compileRows(Path source, String mode) throws IOException {
        System.setProperty(KEY, mode);
        Path out = source.getParent().resolve(mode);
        assertEquals(0, compile("-d", out.toString(), source.toString()));
        return Files.readAllBytes(out.resolve("Rows.class"));
    }

    @Test public void arraySubstitutionEmitsIdenticalCasts() throws IOException {
        Path source = Files.writeString(scratch.getRoot().toPath().resolve("Rows.on"), """
            record Row(id: Int)
            class Rows {
            public:
              static def copy(rows: java.util.List[Row]): Row[] = rows.toArray(new Row[0])
            }
            """);
        assertArrayEquals(compileRows(source, "true"), compileRows(source, "false"));
    }
}
