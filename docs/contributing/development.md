# Development Guide

How to change the compiler, the library or the docs, and how to check the change.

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
│   │   └── onion-late/      # Compiler phases, CLI entry points and other late sources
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

Write compiler changes and tests in Onion. Add a test that fails without your change.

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

### 6. Match the Style

Follow the surrounding code: 2 spaces for indentation, lines of 120 characters or fewer.

### 7. Commit Changes

```bash
git add .
git commit -m "fix(server): answer HEAD for a file"
```

### 8. Push and Create PR

```bash
git push origin feature/my-new-feature
```

Then create a Pull Request on GitHub.

## Common Development Tasks

### Modifying the Parser

Update the file that has the rule, in `src/main/onion-late/onion/compiler/parser/`.
Then build and run `FastPathParserParity_test.on` and `ErrorRecoveryParity_test.on`.

### Adding a Language Feature

1. Update the file in `parser/` that has the rule.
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

Look at what a phase produced:

| Command | What it shows |
|---|---|
| `onionc --dump-ast file.on` | The tree after parsing |
| `onionc --dump-typed-ast file.on` | A summary of the tree after type checking |
| `onionc --profile-compile file.on` | The time each phase took |
| `javap -c -p Name.class` | The bytecode |

An error with the code `I0000` is a bug in the compiler. Its message names the phase that failed.

You can also attach a JVM debugger. This waits for one on port 5005:

```bash
ONION_JAVA_OPTS=-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005 \
  target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

## Code Organization

[Compiler Architecture](../reference/compiler-architecture.md) goes through the phases one by
one and names the files of each.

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

Change the page in `docs/` and the Japanese page in `docs/ja/` in the same PR. Give a code example
where one helps; the tests compile it.

### Translations

Edit the English and the Japanese page, and leave the other languages alone.
They follow the English section by section:

- Each translated section names the English text it was made from: `<!-- en: 0123456789 -->`.
- When the English section changes, the site shows the new English there.
- So a translation is never out of date, and never stops your PR.

Compile the site tool once, then use its `translate` command:

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
alias site='java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main'
site translate                                # what is left to translate, by language
site translate es                             # put the new English text into the Spanish pages
site translate es guide/shapes.md             # start a new page
site build                                    # check and write the site
```

1. `translate` marks each section to translate with `todo`: `<!-- en: 0123456789 todo -->`.
2. Translate the text below the mark, then delete the word `todo`. Keep the rest of the mark.
3. Keep code, links and heading levels as they are. Comments in code may be translated.
   `site build` reports any other difference.

**A new language** needs three things: its code under `translations` in `docs/site.json`, a
`docs/<code>/language.json` with its name, menu words and page titles, and a `docs/<code>/index.md`.

## Commits and Pull Requests

[CONTRIBUTING.md](https://github.com/onion-lang/onion/blob/main/CONTRIBUTING.md) says how to name a
commit, what a pull request needs and what happens to it. Report a security problem as
[SECURITY.md](https://github.com/onion-lang/onion/blob/main/SECURITY.md) says, never in an issue.

## Release Process

[RELEASING.md](../RELEASING.md) lists the steps.

## Next Steps

- [Building from Source](building.md) - Detailed build instructions
- [Compiler Architecture](../reference/compiler-architecture.md) - Compiler internals
- [Language Specification](../reference/specification.md) - Language details
