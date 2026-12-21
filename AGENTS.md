# Repository Guidelines

## Project Structure & Module Organization
- `src/main/onion/onion/` contains early Onion sources (trees, class tables, scanner, standard library and tools).
- `src/main/onion-late/onion/` contains the compiler pipeline (parsing, rewriting, typing, ASM code generation, contract checks) and CLI entry points.
- `src/main/java/onion/` provides runtime support (`IO`, `FunctionN`, collections helpers).
- `src/main/onion-late/onion/compiler/parser/OnionFastParser.on` is the parser; `docs/grammar.txt` sketches the grammar.
- `src/main/resources/` contains compiler resources (default static imports, messages).
- `src/test/onion/tests/` contains the test suites and `src/test/onion/src/` their helpers; `src/test/run/` has sample programs used by tests.
- `build.on` is the build, an Onion script run by `bootstrap/seed/onion-seed.jar`.
- `run/` hosts manual examples, `docs/` holds language/reference docs, `bin/` ships CLI scripts.

## Build, Test, and Development Commands
The build needs only a JDK (17 or later). On Windows, write `java -jar bootstrap/seed/onion-seed.jar build.on <task>`.
- `./build.on build` builds the compiler into `target/standalone/dist`.
- `./build.on test --language en` runs every suite; repeat with `ja`.
- `./build.on test-bootstrap` checks byte-for-byte recompilation of both Onion trees.
- `./build.on dist` produces `target/standalone/onion-dist.zip`; `./build.on assembly` a single executable jar.
- To run one suite in about two seconds, see CLAUDE.md, "Running one suite".
- In `target/standalone/dist/bin`: `onionc` compiles to class files, `onion app.on` compiles and runs in memory, `onion repl` starts the REPL.

## Coding Style & Naming Conventions
- Keep the compiler and tools in Onion, with two-space indentation. Both source trees must compile with the seed.
- Java files use 4-space indentation and standard brace placement.
- Types/classes use UpperCamelCase; methods/values use lowerCamelCase.
- Suite classes end with `Spec` and their files with `_test.on` (e.g., `HelloWorldSpec` in `HelloWorld_test.on`).

## Testing Guidelines
- Write new tests in Onion with `onion.test.FunSuite` under `src/test/onion/tests`. `ShellSuite` runs programs; `CompilerSuite` checks diagnostics.
- All suites share one JVM. Restore any system property, stream or default locale a test changes.
- Add regression tests for compiler behavior and update `run/` samples when syntax changes.
- Prefer targeted suites for quick checks, then run `./build.on test` before submitting.

## Commit & Pull Request Guidelines
- Commit messages are short, imperative summaries (e.g., “Add …”, “Fix …”, “Refactor …”); phase tags appear occasionally.
- PRs should include a clear purpose, tests run, and doc/sample updates for user-facing changes.

## Notes for Contributors
- See `CLAUDE.md` and `docs/` for architecture details and deeper design notes.
