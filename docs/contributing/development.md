# Development Guide

Guide for contributing to the Onion programming language.

## Getting Started

### Prerequisites

- JDK 17 or later
- SBT (Scala Build Tool)
- Git
- Text editor or IDE (IntelliJ IDEA recommended)

### Clone the Repository

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

### Build the Project

```bash
sbt package
```

This will:
- Download dependencies
- Generate the parser from JavaCC grammar
- Build both Onion source trees and the Java runtime, then recompile `src/main/onion` with the new compiler

## Project Structure

```
onion/
├── build.sbt                 # SBT build configuration
├── grammar/
│   └── JJOnionParser.jj     # JavaCC parser grammar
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
│       ├── scala/           # Test suites
│       └── run/             # Example programs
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

### 3. Compile

```bash
sbt package
```

### 4. Run Tests

```bash
sbt testFull
```

### 5. Test Manually

```bash
# Run examples
sbt 'runScript run/Hello.on'

# Or use the compiler
sbt 'runMain onion.tools.CompilerFrontend run/Hello.on'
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

Update both `grammar/JJOnionParser.jj` and `src/main/onion-late/onion/compiler/parser/OnionFastParser.on`.

```bash
sbt clean package
sbt 'testOnly *FastPathParserParitySpec *ErrorRecoveryParitySpec'
```

The parser will be regenerated automatically.

### Adding a Language Feature

1. Update `JJOnionParser.jj` and `OnionFastParser.on`.
2. Update `AST.on` and, if necessary, `TypedAST.on`.
3. Update type checking under `Typing.on` and `typing/`.
4. Update bytecode generation in `backend/BytecodeGenerationPhase.on` and `backend/asm/`.
5. Add tests and run `sbt 'testOnly *BootstrapFixpointSpec'`.

Before using new syntax in the compiler itself, build a compiler that supports it
and refresh the seed with `sbt updateSeed`.

### Adding a Test

Create a new test in `src/test/scala/onion/compiler/tools/`:

`onion.tools.Shell` is a ScalaTest helper. Production code uses `onion.tools.OnionShell`.

```scala
package onion.compiler.tools

import onion.tools.Shell

class MyFeatureSpec extends AbstractShellSpec {
  it("returns the result of main") {
    val source = "class Answer { public: static def main(args: String[]): Int = 42 }"
    val result = shell.run(source, "Answer.on", Array())
    assert(result == Shell.Success(42))
  }
}
```

Run the test:

```bash
sbt 'testOnly *MyFeatureSpec'
```

### Debugging the Compiler

Add print statements or use a debugger:

<!-- onion-example: fragment reason="AST variable in the compiler" -->
```onion
println("AST = " + ast)
```

Or use IntelliJ IDEA's debugger:
1. Set breakpoints
2. Run tests in debug mode

## Code Organization

### Compiler Phases

**Parsing** (`Parsing.on`):
- Entry point for compilation
- Uses the handwritten parser by default. Select JavaCC with `-Donion.parser.javacc=true`.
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

### Unit Tests

Test individual components:

```scala
class TypingSpec extends AnyFlatSpec with Matchers {
  "Type checker" should "infer Int type" in {
    // Test type inference
  }
}
```

### Integration Tests

Test complete compilation:

```scala
import onion.tools.Shell

class IntegrationSpec extends AbstractShellSpec {
  it("compiles and runs a program") {
    val source = """class Greeter { public: static def main(args: String[]): String = "Hello" }"""
    assert(shell.run(source, "Greeter.on", Array()) == Shell.Success("Hello"))
  }
}
```

### Example-Based Tests

Verify example programs compile and run:

```bash
sbt testFull
# Runs all tests including example verification
```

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

- Write compiler changes in Onion and tests in ScalaTest.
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

## Performance Considerations

- Parser generation is slow; avoid unnecessary recompilation
- Type checking can be expensive for large files
- Use incremental compilation when possible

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

1. Run every suite with `sbt testFull`.
2. Build and inspect the JAR and distribution ZIP with `sbt "assembly; dist"`.

See [RELEASING.md](../RELEASING.md) for the full release process.

## Next Steps

- [Building from Source](building.md) - Detailed build instructions
- [Compiler Architecture](../reference/compiler-architecture.md) - Compiler internals
- [Language Specification](../reference/specification.md) - Language details
