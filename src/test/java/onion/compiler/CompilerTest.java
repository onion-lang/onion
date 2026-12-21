package onion.compiler;

import java.io.StringReader;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** Compile an in-memory source using the same settings as the compiler regression suites. */
public abstract class CompilerTest {
    protected static List<CompileError> errors(String source, String file, int limit) {
        var config = new CompilerConfig(List.of("."), null, "UTF-8", "", limit);
        var input = new StreamInputSource(() -> new StringReader(source), file);
        var result = new OnionCompiler(config).compile(List.of(input));
        return result instanceof CompilationOutcome.Failure failure ? failure.errors() : List.of();
    }

    protected static String messages(String source, String file, int limit, String separator) {
        return errors(source, file, limit).stream()
            .map(CompileError::message).collect(Collectors.joining(separator));
    }

    protected static List<String> errorCodes(String source, String file, int limit) {
        return errors(source, file, limit).stream()
            .map(CompileError::errorCodeOrNull).filter(Objects::nonNull).toList();
    }
}
