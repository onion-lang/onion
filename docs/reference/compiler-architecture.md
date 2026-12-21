# Compiler Architecture

The Onion compiler is a multi-phase pipeline compiler that transforms source code into JVM bytecode.

## Overview

```
Source Code (.on files)
    ↓
[1] Parsing (handwritten parser or JavaCC) → Untyped AST
    ↓
[2] Rewriting → Normalized Untyped AST
    ↓
[3] Typing → Typed AST
    ↓
[4] TailCallOptimization → Typed AST
    ↓
[5] MutualRecursionOptimization → Typed AST
    ↓
[6] BytecodeGenerationPhase (ASM) → JVM bytecode
    ↓
[7] Contract checks
```

## Implementation

- **Implementation**: Onion, with Java for parts of the runtime and the JavaCC-generated parser
- **Parser Generator**: JavaCC 5.0
- **Bytecode Library**: ASM 9.8
- **Build Tool**: SBT
- **JVM Target**: Java 17+

## Phase 1: Parsing

**File**: `src/main/onion-late/onion/compiler/Parsing.on`

### Grammar

The handwritten recursive-descent parser in `parser/OnionFastParser.on` runs by default.
If parsing fails, `OnionSourceParsing.on` runs it again in recovery mode to collect multiple syntax errors.

Set `-Donion.parser.javacc=true` to use `JJOnionParser`, generated from `grammar/JJOnionParser.jj`.
Both parsers use `OnionScanner.on` and must produce the same AST for accepted programs.

### Output

Untyped AST defined in `src/main/onion/onion/compiler/AST.on`:

- `ClassDeclaration` - Class definitions
- `MethodDeclaration` - Method definitions
- `LocalVariableDeclaration` - Variable declarations
- Expressions: `MethodCall`, `IntegerLiteral`, etc.

## Phase 2: Rewriting

**File**: `src/main/onion-late/onion/compiler/rewrite/OnionRewriting.on`

### Purpose

Transform and normalize the untyped AST:

- Desugar complex constructs
- Normalize expressions
- Prepare for type checking

### Examples

- Convert high-level constructs to simpler forms
- Expand syntactic sugar
- Normalize operator precedence

## Phase 3: Typing

**Facade**: `src/main/onion-late/onion/compiler/Typing.on`

### Responsibilities

1. **Type Inference**: Determine types of expressions
2. **Type Validation**: Ensure type compatibility
3. **Name Resolution**: Resolve variable and method names
4. **Symbol Tables**: Build and maintain symbol information

### Internal Structure

`typing/TypingRun.on` is the orchestration layer for four passes:

1. `OnionHeaderPass` - register classes, imports, and top-level containers
2. `OnionOutlinePass` - resolve members, super types, and alias outlines
3. `TypingBodyPass` - type-check executable bodies and expressions
4. `OnionDuplicationPass` - validate duplicate members and erased signatures

Both Onion trees contain helpers under `onion/compiler/typing/`.

- `OnionNameResolution.on` - type parameters, type aliases, and imported name resolution
- `MethodResolution.on` - overload and generic method selection
- `TypeSubstitution.on` and `GenericMethodTypeArguments.on` - generic specialization
- `OnionControlExpressions.on` and `OnionMethodCalls.on` handle control expressions and method calls.

### Supporting Components

**Symbol Tables** (`src/main/onion/onion/compiler/`):
- `ClassTable.on` - Class symbol table
- `LocalContext.on` - Local variable environments
- `Symbol.on` - Symbol definitions

**Error Reporting**:
- `SemanticError.on` - Type error definitions
- `OnionSemanticLog.on` - Error collection

**Type System**:
- `BasicType` - Primitive types (Int, Long, Double, etc.)
- `ClassType` - Reference types
- `ArrayType` - Array types
- `NullType` - Null literal type

### Process

1. Build class table from class definitions
2. Process imports and resolve external types
3. Type check method bodies
4. Validate assignments and method calls
5. Infer types where possible
6. Report type errors

### Output

Typed AST defined in `src/main/onion/onion/compiler/TypedAST.on`:

- Each node has type information
- Names are resolved to symbols
- Ready for code generation

## Phase 4: Tail Call Optimization

**File**: `src/main/onion-late/onion/compiler/optimization/OnionTailCallOptimization.on`

This phase rewrites self-tail-recursive private methods into explicit loops in the typed AST.

## Phase 5: Mutual Recursion Optimization

**File**: `src/main/onion-late/onion/compiler/optimization/OnionMutualRecursionOptimization.on`

This phase lowers `@TailRecursive` mutually recursive groups into state-machine style methods.

## Phase 6: Code Generation

`src/main/onion-late/onion/compiler/backend/BytecodeGenerationPhase.on` delegates to `asm/OnionCodeGeneration.on`.

### ASM Library

Uses the ASM library for bytecode generation:
- Type-safe bytecode emission
- Stack frame management
- Local variable tracking

### Supporting Components

Both source trees contain utilities under `onion/compiler/backend/asm/`.

- `OnionCodeVisitor.on` walks the typed AST and dispatches each node to an emitter.
- `MethodEmitter.on` generates JVM methods and `OnionLocalSlots.on` manages local variable slots.
- `AsmUtil.on` maps types to ASM representations.

### Output

`CompiledClass` objects containing:
- Class name
- JVM bytecode (byte array)
- Can be written to `.class` files or loaded in-memory

## Phase 7: Contract checks

`verification/OnionContractChecks.on` uses the generated classes to replay history counterexamples and run predicates on sample inputs.

## Compiler Orchestration

- `src/main/onion-late/onion/compiler/OnionCompiler.on`
- `src/main/onion-late/onion/compiler/pipeline/PipelineRunner.on`

`OnionCompiler` is intentionally thin: it delegates phase execution to `PipelineRunner`, handles exception mapping, and exposes `compileDetailed` for tools that need timings, diagnostics, and debug artifacts.

### Profiling

Compile profiling is controlled by:

- `--verbose` for human-readable phase timing
- `--profile-compile` to emit a structured profile
- `--profile-format text|json`
- `--profile-output stderr|stdout|<path>`

The profile includes:

- total wall-clock time
- per-phase wall-clock time
- source count
- classpath entry count
- generated class count

### Compilation Result

Returns `CompilationOutcome`:
- `Success(classes: java.util.List[CompiledClass])` - Compilation succeeded
- `Failure(errors: java.util.List[CompileError])` - Compilation failed

## Entry Points

### CompilerFrontend

**File**: `src/main/onion-late/onion/tools/OnionCompilerFrontend.on`

Command-line interface for `onionc`:
- Parses command-line arguments
- Invokes compiler
- Writes `.class` files to disk

### OnionCli / ScriptRunner

**File**: `src/main/onion-late/onion/tools/OnionScriptRunner.on`

`OnionCli` in `OnionShell.on` dispatches script execution to `ScriptRunner`.
- Compiles source files to memory
- Loads classes with custom classloader
- Executes main method or top-level code

### REPL

**File**: `src/main/onion-late/onion/tools/Repl.on`

The promoted REPL entry points are `sbt repl`, `onion repl`, and `onion-repl`.

## Class Loading

**File**: `src/main/onion/onion/compiler/OnionClassLoader.on`

Custom classloader for in-memory compilation:
- Accepts bytecode directly
- Defines classes at runtime
- Supports script execution

## Error Handling

### Compilation Errors

**Types**:
- `OnionSourceParsing.on` converts syntax errors to `CompileError` values.
- `SemanticError` - Type errors
- `CompileError` - General compilation errors

**Reporting**:
- `CompilationReporter` - Formats and displays errors
- Includes source location (file, line, column)
- Shows context around error

### Example Error

```
Error: Type mismatch
  Expected: Int
  Found: String
  at MyProgram.on:15
    val x: Int = "hello"
                 ^^^^^^^
```

## Utilities

### Toolbox

**Location**: `src/main/onion/onion/compiler/toolbox/`

Helper utilities:
- `Classes.on` - Class manipulation
- `Paths.on` - Path handling
- `SymbolGenerator.on` - Unique symbol generation
- `MethodInvoker.on` - Reflection-based invocation
- `OnionBoxingRules.on` - Primitive/object boxing

### Environment

`src/main/onion/onion/compiler/environment/`, `src/main/onion-late/onion/compiler/environment/`

Type resolution:
- `ClassFileTable.on` - Caches loaded classes
- `AsmRefs.on` - ASM type references
- `ReflectionRefs.on` - Reflection-based types

## Build Process

### SBT Configuration

**File**: `build.sbt`

- Version: derived from the latest git tag via sbt-dynver
- Scala version for the test suite: 3.3.7
- Main class: `onion.tools.CompilerFrontend`
- REPL task: `sbt repl`
- Benchmark task: `sbt bench`

### Self-hosting

The seed in `bootstrap/seed/onion-seed.jar` compiles `src/main/onion` first.
After Java builds the runtime and the JavaCC-generated parser, the seed compiles
`src/main/onion-late` against the resulting classes. The new compiler recompiles
`src/main/onion`. Run `sbt 'testOnly *BootstrapFixpointSpec'` to check that the
compiler reproduces both trees' class files byte for byte.

### Assembly

Creates standalone JAR:

```bash
sbt assembly
# target/out/jvm/scala-3.3.7/onion/onion-<version>.jar
```

### Distribution

Creates distribution ZIP:

```bash
sbt dist
# target/out/jvm/scala-3.3.7/onion/onion-dist-<version>.zip
#   - onion.jar
#   - lib/ (dependencies)
#   - bin/ (scripts)
#   - run/ (examples)
```

## Testing

**Framework**: ScalaTest 3.2.19

**Location**: `src/test/scala/onion/compiler/tools/`

**Base Class**: `AbstractShellSpec`
- Runs Onion code
- Captures output
- Verifies results

**Example Tests**:
- `HelloWorldSpec` - Basic output
- `FactorialSpec` - Recursion
- `StringInterpolationSpec` - String features

## Development Workflow

1. **Modify grammar**: Update `grammar/JJOnionParser.jj` and `OnionFastParser.on` together.
2. **Compile**: Run `sbt compile` (regenerates parser)
3. **Test**: Run `sbt testFull`.
4. **Iterate**: Repeat

## Performance Characteristics

- **Parsing**: O(n) where n = source size
- **Type Checking**: O(n × m) where n = nodes, m = symbols
- **Code Generation**: O(n) where n = typed AST nodes

## Future Enhancements

Potential improvements:
- Incremental compilation
- Better error messages
- Type inference improvements
- Optimization passes
- Debugging support

## Next Steps

- [Language Specification](specification.md) - Language details
- [Building from Source](../contributing/building.md) - Developer guide
- [Contributing](../contributing/development.md) - How to contribute
