# Compiler (onionc)

The `onionc` command compiles Onion source files into JVM class files.

## Usage

```bash
onionc [options] source files...
```

## Options

### `-classpath <classpath>`

Set the classpath for compilation. Used when your code references external Java libraries or other compiled Onion classes.

```bash
onionc -classpath lib/mylib.jar:lib/other.jar MyProgram.on
```

### `-encoding <encoding>`

Specify the character encoding of source files. Default is UTF-8 on every platform and JDK
(also on JDK 17, whose platform default is MS932 under a Japanese Windows locale).

```bash
onionc -encoding UTF-8 MyProgram.on
```

### `-d <output directory>`

Set the output directory for generated class files. If not specified, classes are written to the current directory.

```bash
onionc -d build/classes MyProgram.on
```

Class files are organized by module name:
- Unix-like: `org/onion_lang/MyClass.class`
- Windows: `org\onion_lang\MyClass.class`

### `-maxErrorReport <count>`

Limit the number of compilation errors reported. Useful for large projects with many errors.

```bash
onionc -maxErrorReport 10 MyProgram.on
```

### `-super <super class>`

Specify the class a top-level script's synthesized class extends. Only meaningful when
the source has no explicit class declaration.

```bash
onionc -super java.lang.Object MyScript.on
```

### `--verbose`

Show timing for each compilation phase (parsing, rewriting, type checking, code
generation) as it runs.

```bash
onionc --verbose MyProgram.on
```

### `--dump-ast`

Print the parsed AST to stderr. Useful when debugging syntax and parsing.

```bash
onionc --dump-ast MyProgram.on
```

### `--dump-typed-ast`

Print a typed AST summary (classes, fields, methods) to stderr.

```bash
onionc --dump-typed-ast MyProgram.on
```

### `--profile-compile`

Emit a compile profile with per-phase timing, source count, classpath size, and generated class count.

```bash
onionc --profile-compile MyProgram.on
```

### `--profile-format <text|json>`

Choose how the compile profile is rendered.

```bash
onionc --profile-compile --profile-format json MyProgram.on
```

### `--profile-output <target>`

Write the compile profile to `stderr`, `stdout`, or a file path.

```bash
onionc --profile-compile --profile-format json \
       --profile-output target/profile.json \
       MyProgram.on
```

### `--warn <off|on|error>`

Control warning reporting. `error` treats warnings as compilation errors.

```bash
onionc --warn error MyProgram.on
```

### `--Wno <codes>`

Suppress specific warning categories by code or name.

```bash
onionc --Wno W0001,unused-parameter MyProgram.on
```

Every code accepts either its `W####` form or the `--Wno` name shown below. A
description marked **(reserved)** names a code the compiler accepts here but never
actually reports -- there is no pass yet that detects it, so suppressing it is a no-op.

| Code | Name | Description |
|------|------|--------------|
| `W0001` | `unused-variable` | Unused variable |
| `W0002` | `unused-import` | Unused import (reserved) |
| `W0003` | `unreachable-code` | Unreachable code |
| `W0004` | `deprecated`, `deprecated-feature` | Deprecated feature (reserved) |
| `W0005` | `shadowed-variable` | Shadowed variable |
| `W0006` | `unused-parameter` | Unused parameter (not in an empty method that a subclass can override) |
| `W0007` | `empty-block` | Empty block (reserved) |
| `W0008` | `redundant-cast` | Redundant cast (reserved) |
| `W0009` | `possible-null-deref`, `null-deref` | Possible null dereference (reserved) |
| `W0010` | `unnecessary-conversion` | Unnecessary type conversion (reserved) |
| `W0011` | `unchecked-cast` | Unchecked cast: a cast whose type arguments the run-time check cannot test |
| `W0012` | `null-to-non-nullable` | Null assigned to non-nullable type |
| `W0013` | `suspicious-interpolation` | Suspicious string interpolation syntax |
| `W0014` | `discarded-toplevel` | Top-level statements ignored because a main is defined |
| `W0015` | `platform-unboxing` | Boxed platform value implicitly unboxed to a non-null primitive |
| `W0016` | `ineffective-tail-recursive` | `@TailRecursive` annotation present but the method or its mutual-recursion group could not be optimized |
| `W0017` | `malformed-effect-table` | A library jar's effect table is malformed and was ignored |
| `W0018` | `foreign-effect-entry` | A library jar's effect table names classes outside the jar; those entries were ignored |
| `W0019` | `discarded-builder-result` | The result of an immutable builder method, or a changed copy such as `xs.sort()` or `s.trim()`, is discarded, so the call has no effect |
| `W0020` | `extension-method-shadowed` | An extension method's name and arity exactly match an existing member, so the extension is never called |
| `W0021` | `history-not-proved` | A method can break a history; the solver found a counterexample |
| `W0022` | `shape-not-sampled` | The contract of a Shape was not checked: its value type cannot be sampled |
| `W0023` | `predicate-not-run` | The build did not run a contract predicate or a Shape's round-trip check: it reaches the outside world, or it did not finish in time |
| `W0024` | `history-not-checked` | A method writes a field that a history names, and no check settled whether the history still holds |
| `W0025` | `override-breaks-contract` | An override can break the contract it inherits; the solver found a counterexample |
| `W0026` | `contract-not-enforced` | A contract clause is not enforced at run time by `--contracts runtime` |
| `W0028` | `ensures-not-proved` | A contract can be broken: an `ensures`, a `requires` at a call, or an `invariant`; the solver found a counterexample |
| `W0048` | `contract-not-proved` | A contract clause could not be proved; the message says what is missing |
| `W0049` | `pattern-hides-local` | A small name in a list or record pattern binds a new value and hides a local of that name; write `` `a` `` to compare |
| `W0030` | `unmarked-nullable-overload` | A method without `override` differs from an inherited one only by `?` or boxing, so it is an overload, not an override |
| `W0031` | `unknown-import-package` | A wildcard import names a package that holds no class |
| `W0032` | `top-level-val-other-entry` | No longer reported: a class that reads a top-level `val` finds it set |
| `W0033` | `function-type-spelling` | A function type is written `Function1[A, B]`; write `A -> B` (`onion migrate` rewrites it) |
| `W0034` | `split-by-pattern` | `split(".")` reads `.` as a regular expression; write `split(re"\.")` |
| `W0035` | `mismatched-lookup` | `longs.contains(1)` never finds an `Int` in a `List[Long]`; write `contains(1L)` |
| `W0036` | `empty-map-read` | `counts[w] += 1` on a map that is still empty throws; write `counts[w] = (counts[w] ?: 0) + 1` |
| `W0037` | `written-twice` | The same map key, `case`, `else if` condition or parameter name is written twice; only one of the two counts |
| `W0038` | `idle-statement` | The statement does nothing: `x == 5` where `x = 5` was meant, or a line that starts with `-` |
| `W0039` | `leading-zero` | `0755` is the decimal number 755; write `"755".toInt(8)` for an octal one |
| `W0040` | `throws-when-empty` | `xs.max ?: 0`: `max` throws for an empty list; write `xs.maxOrNull() ?: 0` |
| `W0041` | `negative-index` | `xs[-1]` throws; write `xs[xs.size - 1]` or `xs.last` |
| `W0042` | `shared-element` | `[[0] * 3] * 2` holds one row twice; write `(0..<2).map { _ -> [0] * 3 }` |
| `W0043` | `idle-annotation` | A bare `@Name` on a method has no effect; import the annotation or remove it |
| `W0044` | `hidden-override` | A method marked `override` is private, so it overrides nothing; move it under `public:` |
| `W0045` | `unreached-tool` | A script declares a `tool`, but a statement at its top level runs instead; move the statement into a tool, or write a `main` |
| `W0046` | `unwaited-server` | A program starts a server and ends at once, because nothing waits; call `await()` on the server last |
| `W0047` | `list-becomes-text` | `names + name` with a text gives a text, not a longer list; write `names + [name]` |
| `W0027` | `contract-trusted` | A contract is relied on without being verified (`@Trusted`) |

### `--contract-seed <n>` / `--contract-samples <n>`

Control how a predicate with parameters (a `static def` that states `ensures result`) is sampled. A failing sample reports the settings that produced it, so the run can be repeated exactly; raising the sample count widens the search.

```bash
onionc --contract-samples 500 MyProgram.on
onionc --contract-seed 7 MyProgram.on
```

### `--contracts <off|check|runtime|verify>`

What to do with [contracts](../guide/contracts.md): `requires` and `ensures` on a method,
`invariant` and `history` in a class. This is a preview feature (RFC #2557).

| Mode | A clause that is broken or not proved |
|---|---|
| `check` (default) | is a warning; nothing is checked while the program runs |
| `verify` | is an error |
| `runtime` | is a warning, and the clause is also checked while the program runs: a false one throws `onion.ContractViolation` (an `AssertionError`). A loop's `invariant` is only proved |
| `off` | is not accepted: every clause is an error that names this flag, so none is silently ignored |

```bash
onionc --contracts verify MyProgram.on
```

### `--effects`

Print each compiled method's inferred effect set (`read write net exec env clock rand
console unknown`; empty means pure) to stderr.

```bash
onionc --effects MyProgram.on
```

### `-g:none`

Leave the names of the local variables out of the class files, to make them smaller. A debugger can
then still step through the source, but it shows no variables.

```bash
onionc -g:none MyProgram.on
```

### `--print-classpath`

Print the classpath to run the compiled classes with, and exit without compiling anything.
The line goes to stdout, separated with the platform's path separator (`:`, or `;` on
Windows), and holds, in this order and each entry once:

1. the output directory: the `-d` value, or `.` when there is none, since that is where
   `onionc` writes the classes;
2. the `-classpath` entries, when `-classpath` is given;
3. the jars the given files' `//> using dep` directives resolve to, transitives included
   (see Dependencies below).

The directives are resolved exactly as a compile resolves them, through the same cache, so
asking costs nothing extra afterwards. Download progress and errors go to stderr; a
malformed directive or a file that cannot be read exits non-zero with no classpath printed.

```bash
onionc -d out Main.on
java -cp "$(onionc --print-classpath -d out Main.on)" Main
```

## Dependencies (`//> using dep`)

`onionc` reads the `//> using dep` and `//> using repository` directives of the files it
compiles, exactly as the [script runner](script-runner.md) does: the same parser, the
same exact-version rule, the same resolver and the same classpath cache. The resolved
jars, transitives included, join the compile classpath after any `-classpath` entries.

```onion
//> using dep "com.google.code.gson:gson:2.11.0"

import { com.google.gson.Gson }

class ToJson {
public:
  static def of(value: Object): String { return new Gson().toJson(value) }
}
```

```bash
onionc -d out ToJson.on
```

When several files are compiled together, their directives are **unioned**: a library
any one of them declares is on the classpath for all of them, and repositories are
searched in the order the files and their lines name them. The same module at two
versions is an error whether the two declarations are in one file or in two, and the
error names both files. A directive error stops `onionc` before anything is compiled.

`onionc` only compiles: to run the classes, the same jars must be on the `java`
classpath. [`--print-classpath`](#--print-classpath) prints that classpath; a
[project](project-cli.md) (`onion run`) or the script runner puts it there for you.

## Examples

### Basic Compilation

Compile a single file:

```bash
onionc Hello.on
```

This writes the class file to the current directory. A file that declares `class Hello` gives
`Hello.class`. A file with statements of its own gives `HelloMain.class`.

### Multiple Files

Compile multiple source files:

```bash
onionc Person.on Employee.on Manager.on
```

### With Output Directory

Organize output:

```bash
onionc -d out/classes src/Main.on src/Utils.on
```

Class files appear in `out/classes/`.

### With Classpath

Reference external libraries:

```bash
onionc -classpath lib/gson-2.8.jar:lib/commons-lang.jar \
       src/JsonParser.on
```

### Complete Example

```bash
onionc \
  -d build/classes \
  -classpath lib/external.jar \
  -encoding UTF-8 \
  -maxErrorReport 20 \
  src/*.on
```

## Running Compiled Programs

After compilation, run with Java. The program needs `onion.jar`, which is in the directory where
Onion is installed. On Windows, write `;` instead of `:`.

```bash
# Compile
onionc -d build Main.on

# Run with Java
java -cp "/path/to/onion.jar:build" Main
```

To hand out one JAR that runs with `java -jar`, make a [project](project-cli.md) and use
`onion package`. It puts the libraries and the Onion runtime into the JAR.

## Module Organization

Onion uses module names (packages) similar to Java:

**MyClass.on:**
```onion
module com.example.myapp

class MyClass {
  public:
    static def main(args: String[]): void {
      println("Hello")
    }
}
```

Compile:
```bash
onionc -d build MyClass.on
```

Output:
```
build/com/example/myapp/MyClass.class
```

Run:
```bash
java -cp "/path/to/onion.jar:build" com.example.myapp.MyClass
```

## Compilation Errors

Each error names the file, line and column, its code, and the source line. Often there is a hint:

```text
$ onionc BadProgram.on
BadProgram.on:5:18: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  5 |     val n: Int = "a"
    |                  ~~~
BadProgram.on:6:13: [E0002] local variable count is not found.
  hint: `count` is a function. Call it with its arguments, or use it where a function type is written: `val f: A -> B = count`, `xs.map(count)`.
  6 |     println(count)
    |             ~~~~~
BadProgram.on:7:13: [E0005] a method applicable for P.getValue() is not found. Check spelling and argument types.
  7 |     new P().getValue()
    |             ~~~~~~~~~~
3 errors. Start with the first one.
```

`onion explain E0000` explains a code with an example. See also the
[error codes](../reference/error-codes.md).

## Incremental Compilation

`onionc` compiles all specified files each time. For large projects, consider:

1. Make it a [project](project-cli.md): `onion build` finds the sources and libraries itself
2. Compile the parts separately, as [described below](#separate-compilation-and-linking)

## Build Integration

### Makefile Example

```makefile
SRC_DIR = src
OUT_DIR = build/classes
SOURCES = $(wildcard $(SRC_DIR)/*.on)

all: compile

compile:
	mkdir -p $(OUT_DIR)
	onionc -d $(OUT_DIR) $(SOURCES)

clean:
	rm -rf $(OUT_DIR)

run: compile
	java -cp "/path/to/onion.jar:$(OUT_DIR)" Main
```

### Shell Script Example

```bash
#!/bin/bash

SRC_DIR="src"
OUT_DIR="build/classes"
LIBRARY="lib/gson-2.11.0.jar"
ONION_JAR="/path/to/onion.jar"

mkdir -p "$OUT_DIR"

echo "Compiling Onion sources..."
onionc -d "$OUT_DIR" -classpath "$LIBRARY" "$SRC_DIR"/*.on

if [ $? -eq 0 ]; then
    echo "Compilation successful"
    echo "Running program..."
    java -cp "$ONION_JAR:$OUT_DIR:$LIBRARY" Main
else
    echo "Compilation failed"
    exit 1
fi
```

## Compiler Output

### Successful Compilation

No output typically means success:

```bash
$ onionc Hello.on
$ ls
HelloMain.class  Hello.on
```

### Compilation Errors

Errors and warnings are written to standard error, and the exit code is not 0. With an error, no
class file is written.

## Separate Compilation and Linking

Onion units can be compiled independently and linked at load time through the
classpath — you do not need all sources in one `onionc` invocation. Compile a
library, then compile clients against the emitted `.class` files.

Compile the library first:

```onion
// greeter/Greeter.on
class Greeter {
public:
  def this {}
  def greet(name: String): String = "Hello, " + name
}
```

```bash
onionc -d out/lib greeter/Greeter.on
```

Then compile a client against it by putting the library output on the classpath:

```onion
// app/Main.on
class Main {
public:
  static def main(args: String[]): void {
    IO::println((new Greeter()).greet("Onion"))
  }
}
```

```bash
onionc -d out/app -classpath out/lib app/Main.on
```

Linking is the JVM's job — run with every output directory (and `onion.jar` for
the runtime) on the classpath:

```bash
java -cp onion.jar:out/lib:out/app Main   # prints: Hello, Onion
```

Classes, interfaces, records, enums, inheritance, static members **and generic
types** all cross unit boundaries. A generic type keeps its type parameters,
because `onionc` writes JVM generic signatures into the `.class` file:

```bash
onionc -d out/lib Container.on            # class Container[T]
onionc -d out/app -classpath out/lib App.on   # new Container[String](x) resolves
```

Compile units in dependency order (a unit must be compiled after the units it
references). There is no incremental build cache — recompile a unit's dependents
when its public API changes.

## Next Steps

- [Script Runner](script-runner.md) - Run Onion scripts directly
- [REPL Shell](repl.md) - Interactive programming
- [Building from Source](../contributing/building.md) - Build the compiler
