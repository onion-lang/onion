# Onion Programming Language

![Build Status](https://github.com/onion-lang/onion/actions/workflows/build.yml/badge.svg?branch=main)

**Scripts that grow into programs.** Onion is a statically typed language that runs on the JVM and calls Java directly.

- **Start with one file.** `onion hello.on` type-checks and runs it. A typed `main` is already a command line with `--help`.
- **Grow it into a project.** `onion init` adds a manifest and tests, and `onion add` brings in Maven libraries. The language stays the same.
- **Hand it over.** [`onion package`](tools/project-cli.md#onion-package) writes one jar that runs with Java alone.

## Key Features

- **Statically Typed** - Catch errors at compile time with local type inference
- **Null Safety** - Nullable types (`T?`), safe calls (`?.`) and indexing (`?[]`), Elvis (`?:`), non-null assertion (`!!`), smart casts, and nullable-aware generics
- **Data Types** - Records (generic, destructurable), data-carrying enums, and exhaustiveness-checked pattern matching over sealed hierarchies
- **Bidirectional Records** - One `record ... from re"..." derive!(Json, Yaml)` declaration derives parse/format and JSON/YAML serde in *both* directions
- **Compile-Time Specs** - The compiler runs an `ensures result` predicate at build time, so invariants like `parse∘format == id` are machine-checked
- **Concise Classes** - Primary constructors: `class Point(val x: Int, val y: Int)`
- **Type Classes** - `trait` / `instance` with dictionary passing for constrained generics (`sum[T: Numeric]`)
- **Object-Oriented** - Classes, inheritance, interfaces, and method overloading
- **Functional Elements** - Lambda expressions, closures, and first-class functions
- **Monadic Composition** - Do notation for Option, Result, and Future types
- **Asynchronous Programming** - Built-in Future type with functional combinators
- **Java Interoperability** - Direct access to Java libraries and frameworks
- **JVM Target** - Compiles to efficient JVM bytecode
- **Concise Syntax** - Clean, readable code with trailing lambda support

## Quick Example

```onion
// Hello World
println("Hello, World!")

// Class definition with inheritance
class Calculator extends JFrame conforms ActionListener {
  var result: Long

  public:
    def this {
      // Constructor logic
      this.result = 0L;
    }

    def calculate(x: Long, y: Long): Long {
      return x + y;
    }
}

// Lambda expressions
val filter: String -> Boolean = (line: String) -> {
  return line.startsWith("ERROR");
}

// Pattern matching with match
val value = 3
value match {
  case 0 | 1 | 2 =>
    println("Low")
  case 3 | 4 | 5 =>
    println("Medium")
  case _ =>
    println("High")
}

// Do notation for monadic composition
val result: Option[Int] = do[Option] {
  x <- parseNumber("42")
  y <- parseNumber("10")
  yield x + y
}

// Async programming with Future
val future: Future[String] = Future::async { fetchData() }
future.map { data -> processData(data) }
      .onSuccess { result -> println(result) }

// Null safety with safe call operator
val name: String? = getUserName()  // Nullable type
val upper: Object? = name?.toUpperCase()  // Safe call - returns null if name is null
val display: String = name ?: "unknown"  // Elvis operator for default value
```

## Getting Started

- [Installation Guide](getting-started/installation.md) - Set up Onion on your system
- [Hello World Tutorial](getting-started/hello-world.md) - Your first Onion program
- [Quick Start](getting-started/quick-start.md) - Essential language features
- Coming from [Java](guide/from-java.md), [Kotlin](guide/from-kotlin.md) or [Python](guide/from-python.md) - What is spelled differently

## Language Guide

- [Overview](guide/overview.md) - Language philosophy and design
- [Basic Syntax](guide/basic-syntax.md) - Variables, operators, and expressions
- [Variables and Types](guide/variables-and-types.md) - Type system and type annotations
- [Null Safety](guide/null-safety.md) - Nullable types (`T?`) and safe call operator (`?.`)
- [Control Flow](guide/control-flow.md) - if, while, for, foreach, match, and do notation
- [Functions](guide/functions.md) - Function definitions and lambda expressions
- [Lambda Expressions](guide/lambda-expressions.md) - Closures and trailing lambda syntax
- [Classes and Objects](guide/classes-and-objects.md) - Object-oriented programming
- [Inheritance](guide/inheritance.md) - Subclassing and interface implementation
- [Collections](guide/collections.md) - Lists, maps, and built-in pipelines
- [Type Classes](guide/type-classes.md) - `trait`, `instance`, and constrained generics
- [Java Interoperability](guide/java-interop.md) - Using Java libraries
- [Shapes](guide/shapes.md) - Named boundaries: parse, print, and every reason a read failed
- [Scripting](guide/scripting.md) - re""/file"" literals, derive!, build-time checks, pipelines, auto-CLI

## Working in Onion

- [Testing](guide/testing.md) - Tests, fakes, servers and rules checked at build time
- [Debugging](guide/debugging.md) - Error reports, breakpoints, and a program that hangs
- [Databases](guide/database.md) - Records from SQL, transactions, pools and tests
- [Running in Production](guide/production.md) - Docker, settings, logs, metrics, health checks and a clean stop
- [Style Guide](guide/style.md) - Names, layout, and which form to choose

## Examples

- [Overview](examples/overview.md) - Collection of example programs
- [Basic Programs](examples/basic.md) - Hello World, arrays, loops, I/O
- [Object-Oriented Examples](examples/oop.md) - Classes, inheritance, interfaces, delegation
- [Functional Programming](examples/functional.md) - Lambdas, closures, recursion, do notation, Future
- [Scripting & CLI](examples/scripting.md) - Command-line arguments, process execution, file I/O
- [JSON & HTTP](examples/json-http.md) - JSON/YAML parsing, HTTP client basics
- [Async & Concurrency](examples/async.md) - Futures, async composition, do-notation
- [Error Handling](examples/error-handling.md) - Option, Result, validation patterns

## Tools

- [Compiler (onionc)](tools/compiler.md) - Compile Onion source files to .class files
- [Script Runner (onion)](tools/script-runner.md) - Run Onion scripts directly (compile and execute)
- [Project CLI (onion new/build/run/test/clean)](tools/project-cli.md) - Convention-over-configuration multi-file projects
- [REPL](tools/repl.md) - Interactive REPL for experimentation
- [Continuous Integration](tools/github-actions.md) - Install Onion in GitHub Actions and check every push

## Reference

- [Language Specification](reference/specification.md) - Complete Onion language specification
- [Standard Library](reference/stdlib.md) - IO, Option, Result, Future, and more
- [Compiler Architecture](reference/compiler-architecture.md) - How the compiler works
- [Error Codes](reference/error-codes.md) - Common compilation errors and fixes
- [Effects](reference/effects.md) - The effect vocabulary, the effect table, and `--effects`
- [Compiler Internals](compiler/tail-call-optimization.md) - Tail call optimization

## Contributing

- [Development Guide](contributing/development.md) - How to contribute to Onion
- [Building from Source](contributing/building.md) - Build the compiler from source
- [Releasing](RELEASING.md) - Release process

## Design Notes

- [Type Classes](design/type-classes.md) - `trait`/`instance`, coherence, and dictionary passing
- [Generics Design](GENERICS_DESIGN.md) - Erasure-based generics design
- [Quality Bar](quality-bar.md) - Measurable practical-quality indicators

## Project History

Onion began in Java in 2005. Today the compiler, the tools, the tests and the build are
written in Onion, and the compiler compiles its own sources. The runtime library is Onion too.

1. **Parsing** - The handwritten Onion parser produces an untyped AST.
2. **Rewriting** - AST normalization and transformation
3. **Type Checking** - Type inference, name resolution, overload resolution, and typed AST construction
4. **Tail-Call Optimization** - Self-recursive loop lowering
5. **Mutual Recursion Optimization** - State-machine lowering for `@TailRecursive` groups
6. **Code Generation** - Direct typed-AST bytecode generation via ASM
7. **Contract checks** - Run checks such as sampled predicates against generated classes

## Community

- [GitHub Repository](https://github.com/onion-lang/onion)
- [Issue Tracker](https://github.com/onion-lang/onion/issues)
- [Contributing Guide](contributing/development.md)

## License

Onion is open source software. See [LICENSE](https://github.com/onion-lang/onion/blob/main/LICENSE) for details.

This software includes software developed by [Apache Software Foundation](http://www.apache.org/).
