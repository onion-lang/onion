# Building from Source

You need Git and a JDK, version 17 or later. Nothing else has to be installed.

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
./build.on build
target/standalone/dist/bin/onion run/Hello.on
```

The build is `build.on`, an Onion script. The seed compiler checked in at
`bootstrap/seed/onion-seed.jar` runs it.

On Windows, start it through Java:

```powershell
java -jar bootstrap/seed/onion-seed.jar build.on build
target\standalone\dist\bin\onion.bat run\Hello.on
```

## Tasks

Run `./build.on <task>` from the root of the checkout.

| Task | What it does | Result in `target/standalone/` |
|---|---|---|
| `build` | Builds the compiler, the library and the tools | `dist/onion.jar`, `dist/lib/`, `dist/bin/` |
| `test` | Runs `test-onion`, `test-llm` and `test-scripts` | `onion-tests.xml`, `llm-tests.xml` |
| `test-onion` | Tests the compiler, the library and the tools | `onion-tests.xml` |
| `test-bootstrap` | Runs only the check that the compiler reproduces itself byte for byte. `test-onion` includes it | |
| `test-llm` | Builds and tests the [LLM battery](../batteries/llm.md) | `onion-llm.jar`, `llm-tests.xml` |
| `test-scripts` | Tests the repository's own scripts and builds this site | |
| `assembly` | Packs the compiler and its dependencies into one JAR | `onion-assembly.jar` |
| `dist` | Packs the distribution | `onion-dist.zip` |
| `maven` | Lays out what a release publishes to Maven Central | `maven/` |
| `release` | Runs `test`, `assembly` and `dist` together | all of the above except `maven/` |
| `update-seed` | Replaces the seed with the compiler just built | `bootstrap/seed/onion-seed.jar` |

A build takes about 15 seconds. The full test suite takes about 8 minutes on 4 cores.

| Option | Meaning |
|---|---|
| `--language en` or `--language ja` | The locale the tests run in. The default is the machine's |
| `--offline` | Fail instead of downloading a missing dependency |
| `--with-maven` | With `test`, also do what `maven` does |
| `--version X.Y.Z` | The version `maven` writes, `0.0.0-local` by default |

The first build downloads the dependencies from Maven Central. `project/dependencies.lock`
pins each one by checksum.

Every build starts from the sources, so there is nothing to clean. Delete `target` to
remove all output, including the downloaded dependencies.

## How the Build Works

1. The seed compiles `src/main/onion`.
2. The seed compiles `src/main/onion-late` against those classes.
3. The new compiler compiles both trees again. The result contains only these classes.

Both Onion trees must use only syntax the seed understands.
[`src/main/onion/README.md`](https://github.com/onion-lang/onion/blob/main/src/main/onion/README.md)
explains the order.

## Using the Result

`target/standalone/dist` is a complete installation:

```bash
export PATH="$PWD/target/standalone/dist/bin:$PATH"
onion run/Hello.on           # run a script
onionc -d /tmp run/Hello.on  # compile to class files
onion repl                   # start the REPL
```

`onion-assembly.jar` runs alone. `java -jar` starts the compiler, `onionc`. Name the
entry point to run a script:

```bash
./build.on assembly
java -jar target/standalone/onion-assembly.jar -d /tmp run/Hello.on
java -cp target/standalone/onion-assembly.jar onion.tools.OnionCli run/Hello.on
```

## Running One Test Suite {#one-suite}

Build first. Then compile the shared test helpers once, and run any test file as a script:

```bash
./build.on build
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/HelloWorld_test.on
```

- Run it from `src/test/onion`; the tests find the repository from there.
- After a change to the compiler, run `./build.on build` again from the root.
- For the Japanese locale, set `ONION_JAVA_OPTS=-Duser.language=ja`.
- `Db_test.on` also needs the H2 database driver. Set `CLASSPATH` to the `h2-*.jar` in
  `target/standalone/dependencies`, which `./build.on test-onion` downloads.

## Benchmarks

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner
```

The report goes to `target/readiness/benchmark-v3.json`. For a quick check that the
benchmark runs, use the smallest settings:

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner --warmups 0 --iterations 1
```

The suite measures:

- compiling `run/Hello.on`, `run/TodoManager.on` and `run/StatsApp.on` in a warm JVM;
- a fresh `onion run/Hello.on` process, including JVM startup and shutdown;
- inputs to one REPL session that keeps growing;
- compiling the 20 files under `benchmarks/fixtures/automation-project/` together.

Each is measured 25 times with a 30-second timeout. The fresh process gets 3 warmups and
the others 8; `--warmups N` changes all of them. The report keeps the raw times, the
median and p95, and the settings and machine they were measured with.

These limits are the first practical milestone:

| Measurement | Median | p95 |
|---|---:|---:|
| Fresh `onion Hello.on` process | 1.5 s | 2.5 s |
| Compile `Hello.on`, warm | 150 ms | 300 ms |
| Compile `StatsApp.on`, warm | 750 ms | 1.2 s |
| Next REPL input | 100 ms | 250 ms |
| 20-file, ~2,000-line project | 2.0 s | 3.0 s |

They are enforced only on the reference machine: Ubuntu 24.04 x86-64, Eclipse Adoptium
Temurin JDK 21, two processors, 4 GiB of memory, a 2 GiB maximum heap and G1. There, a
result over a limit fails the benchmark. Elsewhere the report says `informational`.

To see where one compilation spends its time, use `--profile-compile`:

```bash
target/standalone/dist/bin/onionc -d /tmp --profile-compile run/Hello.on
```

`benchmarks/runtime/Idioms.on` measures the generated code instead. It compares the natural way to
write something with a hand-written loop; a ratio near 1 means the natural way costs nothing:

```bash
target/standalone/dist/bin/onion benchmarks/runtime/Idioms.on
```

The web server has scripts of its own, for its speed next to nginx and for hours under load:
see [benchmarks/server](https://github.com/onion-lang/onion/blob/main/benchmarks/server/README.md).

[benchmarks/languages](https://github.com/onion-lang/onion/blob/main/benchmarks/languages/README.md) compares small programs with the same ones in Go and Rust.

## Troubleshooting

| Message | What to do |
|---|---|
| `run this from the root of the checkout` | `cd` to the directory that holds `build.on` |
| `Missing offline dependency` | Run once without `--offline` |
| `HTTP 429 fetching ...` | Maven Central is limiting your address; try again later |
| `Unexpected contents: ...` | Delete the file it names and build again |
| `UnsupportedClassVersionError` | `java -version` shows a JDK older than 17; on macOS, `export JAVA_HOME=$(/usr/libexec/java_home -v 17)` |

## Next Steps

- [Development Guide](development.md) - Contributing to Onion
- [Compiler Architecture](../reference/compiler-architecture.md) - Internals
- [Testing](development.md#testing-strategy) - Writing tests
