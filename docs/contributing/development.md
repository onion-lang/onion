# Development Guide

Guide for contributing to the Onion programming language.

## Getting Started

### Prerequisites

- JDK 17 or later
- Git
- A text editor. The VS Code extension in `vscode-onion/` highlights `.on` files

### Clone the Repository

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

### Build the Project

```bash
./build.on build
```

This downloads the dependencies and builds the compiler into `target/standalone/dist`.
On Windows, run `java -jar bootstrap/seed/onion-seed.jar build.on build`.
[Building from Source](building.md) lists every task.

## Project Structure

```
onion/
├── build.on                 # The build, an Onion script
├── bootstrap/seed/          # The compiler that starts the build
├── src/
│   ├── main/
│   │   ├── onion/           # Trees, scanner, standard library and other early sources
│   │   ├── onion-late/      # Compiler phases, CLI entry points and other late sources
│   │   └── java/            # Java runtime library
│   │       └── onion/
│   │           ├── Function0.java - Function10.java
│   │           ├── IO.java
│   │           └── ...
│   └── test/
│       ├── onion/
│       │   ├── src/         # Shared test helpers
│       │   └── tests/       # Test suites, *_test.on
│       └── run/             # Programs the tests use
├── batteries/               # Optional libraries
├── tools/site/              # The documentation site generator
├── run/                     # Example Onion programs
└── docs/                    # Documentation
```

## Development Workflow

### 1. Create a Feature Branch

```bash
git checkout -b feature/my-new-feature
```

### 2. Make Changes

Edit source files using your preferred editor.

### 3. Build

```bash
./build.on build
```

### 4. Run Tests

While you work, [run the suites you touched](building.md#one-suite). Before you open a PR,
run everything:

```bash
./build.on test
```

### 5. Test Manually

```bash
# Run a script
target/standalone/dist/bin/onion run/Hello.on

# Or compile it to class files
target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

### 6. Format Code

Follow the style of the surrounding Onion code.
- 2 spaces for indentation
- Line length limit: 120 characters
- Use meaningful variable names

### 7. Commit Changes

```bash
git add .
git commit -m "Add feature: description of change"
```

### 8. Push and Create PR

```bash
git push origin feature/my-new-feature
```

Then create a Pull Request on GitHub.

## Common Development Tasks

### Modifying the Parser

Update `src/main/onion-late/onion/compiler/parser/OnionFastParser.on`.
Then build and run `FastPathParserParity_test.on` and `ErrorRecoveryParity_test.on`.

### Adding a Language Feature

1. Update `OnionFastParser.on`.
2. Update `AST.on` and, if necessary, `TypedAST.on`.
3. Update type checking under `Typing.on` and `typing/`.
4. Update bytecode generation in `backend/BytecodeGenerationPhase.on` and `backend/asm/`.
5. Add tests and run `./build.on test-bootstrap`.

Before using new syntax in the compiler itself, build a compiler that supports it
and refresh the seed with `./build.on update-seed`.

### Adding a Test

Create `src/test/onion/tests/MyFeature_test.on`. The build runs every `*_test.on` file there.

<!-- onion-example: fragment reason="Uses the repository's test helpers" -->
```onion
import { regression.ShellSuite }

class MyFeatureSpec extends ShellSuite {
public:
  def this {
    test("returns the result of main") {
      val source = """
class Answer {
public:
  static def main(args: String[]): Int = 42
}
"""
      assertSuccess(42, runScript(source, "Answer.on"))
    }

    test("rejects a String where an Int is expected") {
      val codes = errorCodes("val x: Int = \"hello\"", "Wrong.on", 10)
      assert(codes.contains("E0000"), codes.toString())
    }
  }
}

new MyFeatureSpec().run()
```

Build the compiler, then run the test:

```bash
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/MyFeature_test.on
```

### Debugging the Compiler

Add print statements or use a debugger:

<!-- onion-example: fragment reason="AST variable in the compiler" -->
```onion
println("AST = " + ast)
```

Or attach a JVM debugger. This waits for one on port 5005:

```bash
ONION_JAVA_OPTS=-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005 \
  target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

## Code Organization

### Compiler Phases

**Parsing** (`Parsing.on`):
- Entry point for compilation
- Runs the recursive-descent parser, `OnionFastParser.on`
- Produces untyped AST

**Rewriting** (`rewrite/OnionRewriting.on`):
- Normalizes AST
- Desugars complex constructs

**Type Checking** (`Typing.on`):
- Type inference and validation
- Name resolution
- Symbol table management
- Session state is held in `typing/session/TypingSession.on`

**Code Generation** (`backend/BytecodeGenerationPhase.on`, `backend/asm/OnionCodeGeneration.on`):
- Typed-AST to bytecode boundary
- ASM-based bytecode generation
- JVM instruction emission

### Support Modules

**AST** (`AST.on`, `TypedAST.on`):
- Abstract syntax tree definitions

**Symbol Tables** (`ClassTable.on`, `LocalContext.on`):
- Symbol management
- Scope handling

**Error Handling** (`SemanticError.on`, `CompilationReporter.on`):
- Error collection
- Error formatting

## Testing Strategy

Tests are Onion classes built on `onion.test.FunSuite`. The helpers in `src/test/onion/src`
extend it:

| Extend | To test |
|---|---|
| `ShellSuite` | What a program returns (`runScript`) or prints (`captureScript`) |
| `CompilerSuite` | Diagnostics: `errorCodes`, `errorMessages`, `errors` |
| `HintSuite` | A hint in the English and Japanese message bundles |
| `CliSuite` | A command-line tool |
| `CorpusSuite` | Files in this repository, such as `run/` and `docs/` |

Error messages follow the locale, and CI runs the suite in English and Japanese. Check
error codes such as `E0000`, not message text.

The full run also compiles the sample programs and the examples in the docs.

## Documentation

### Code Documentation

Use documentation comments for public Onion APIs.

<!-- onion-example: fragment reason="Method inside OnionCompiler" -->
```onion
/** Return generated classes or diagnostics for the given files. */
def compile(fileNames: String[]): CompilationOutcome = compileDetailed(fileNames).toOutcome()
```

### User Documentation

Update docs in `docs/` directory:
- Use Markdown format
- Include code examples
- Keep examples up-to-date

## Contributing Guidelines

### Code Style

- Write compiler changes and tests in Onion.
- Use meaningful names
- Keep functions focused
- Add comments for complex logic

### Commit Messages

Use clear, descriptive commit messages:

```
Add feature: Lambda expression support

- Implement lambda syntax in parser
- Add lambda type checking
- Generate Function interface calls
- Add lambda tests
```

### Pull Request Process

1. Fork the repository
2. Create a feature branch
3. Make changes with tests
4. Ensure all tests pass
5. Update documentation
6. Create pull request
7. Respond to review feedback

### Issues

When creating issues:
- Use descriptive titles
- Provide example code
- Include error messages
- Specify Onion version

## Debugging Tips

### Compiler Crashes

1. Identify the failing phase
2. Add debug output
3. Check AST structure
4. Verify type information

### Type Errors

1. Check symbol table
2. Verify type resolution
3. Review type conversion rules

### Bytecode Issues

1. Use `javap` to inspect generated bytecode
2. Verify stack frame correctness
3. Check local variable indices

## Release Process

1. Run the tests in both locales: `./build.on test --language en`, then `--language ja`.
2. Build and inspect the JAR and the distribution ZIP with `./build.on assembly` and `./build.on dist`.

See [RELEASING.md](../RELEASING.md) for the full release process.

## Next Steps

- [Building from Source](building.md) - Detailed build instructions
- [Compiler Architecture](../reference/compiler-architecture.md) - Compiler internals
- [Language Specification](../reference/specification.md) - Language details
