# Repository Guidelines

## Project Structure & Module Organization
- `src/main/onion/onion/` contains early Onion sources (trees, class tables, scanner, standard library and tools).
- `src/main/onion-late/onion/` contains the compiler pipeline (parsing, rewriting, typing, ASM code generation, contract checks) and CLI entry points.
- `src/main/java/onion/` provides runtime support (`IO`, `FunctionN`, collections helpers).
- `grammar/JJOnionParser.jj` is the JavaCC grammar; generated sources land under `target/`.
- `src/main/resources/` contains compiler resources (default static imports, messages).
- `src/test/scala/` contains remaining ScalaTest suites; `src/test/run/` has sample programs used by tests.
- `run/` hosts manual examples, `docs/` holds language/reference docs, `bin/` ships CLI scripts.

## Build, Test, and Development Commands
- `sbt compile` builds the early Onion and Java sources and regenerates the parser when the grammar changes.
- `sbt package` builds both Onion source trees using `bootstrap/seed/onion-seed.jar` and the new compiler.
- `python build.py test-bootstrap` checks byte-for-byte recompilation of both Onion trees.
- `sbt test` is incremental under sbt 2 (it runs `testQuick`); `sbt testFull` runs every suite (see CLAUDE.md, "Running the suite").
- `sbt 'testOnly <SuiteName>'` runs a single spec (e.g., `GenericsInterfaceBridgeSpec`).
- `sbt repl` starts the Onion REPL; `sbt 'runScript path/to/app.on [args]'` runs a script.
- `bin/onionc` compiles to class files; `bin/onion` compiles and runs in-memory.
- `sbt dist` produces a distribution ZIP under `target/`.

## Coding Style & Naming Conventions
- Keep the compiler and tools in Onion, with two-space indentation. Both source trees must compile with the seed.
- Scala tests use Scala 3 indentation style (2 spaces, no tabs, minimal braces); match surrounding style.
- Java files use 4-space indentation and standard brace placement.
- Types/classes use UpperCamelCase; methods/values use lowerCamelCase.
- Test suites end with `Spec` (e.g., `HelloWorldSpec.scala`).

## Testing Guidelines
- Write new tests in Onion with `onion.test.FunSuite` under `src/test/onion/tests`. Run `python build.py test` for the core and LLM suites.
- Add regression tests for compiler behavior and update `run/` samples when syntax changes.
- Prefer targeted suites for quick checks, then run `sbt testFull` before submitting.

## Commit & Pull Request Guidelines
- Commit messages are short, imperative summaries (e.g., “Add …”, “Fix …”, “Refactor …”); phase tags appear occasionally.
- PRs should include a clear purpose, tests run, and doc/sample updates for user-facing changes.

## Notes for Contributors
- Do not edit generated parser sources under `target/`; keep `grammar/JJOnionParser.jj` and `src/main/onion-late/onion/compiler/parser/OnionFastParser.on` in sync.
- See `CLAUDE.md` and `docs/` for architecture details and deeper design notes.
