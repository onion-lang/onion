# Building from Source

Complete guide to building the Onion compiler from source.

## Prerequisites

### Required Software

1. **Java Development Kit (JDK) 17 or later**

   Check version:
   ```bash
   java -version
   javac -version
   ```

   Install:
   - **macOS**: `brew install openjdk@17`
   - **Ubuntu/Debian**: `sudo apt install openjdk-17-jdk`
   - **Windows**: Download from [Adoptium](https://adoptium.net/)

2. **SBT (Scala Build Tool)**

   Check version:
   ```bash
   sbt version
   ```

   Install:
   - **macOS**: `brew install sbt`
   - **Ubuntu/Debian**: Follow [official guide](https://www.scala-sbt.org/download.html)
   - **Windows**: Download MSI installer

3. **Git**

   ```bash
   git --version
   ```

## Cloning the Repository

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

## Building

### Basic Compilation

Compile the entire project:

```bash
sbt package
```

1. The seed compiler in `bootstrap/seed/onion-seed.jar` compiles `src/main/onion`.
2. Java builds the runtime.
3. The seed compiles `src/main/onion-late` against those classes.
4. The new compiler recompiles `src/main/onion`.

`sbt compile` covers the early Onion and Java sources. Use `sbt package` to include
the late sources. Run `python build.py test-bootstrap` to recompile both
trees and compare their class files byte for byte.

### Clean Build

Remove all generated files and rebuild:

```bash
sbt clean package
```

### Incremental Compilation

sbt reuses stage 0 when the seed and the early Onion sources are unchanged.

```bash
# Edit a file
vim src/main/onion-late/onion/compiler/Typing.on

# Fast recompilation
sbt package
```

## Testing

### Run All Tests

```bash
sbt testFull
```

### Run Specific Test Suite

```bash
sbt 'testOnly *HelloWorldSpec'
sbt 'testOnly *FactorialSpec'
```

### Run Tests Matching Pattern

```bash
sbt 'testOnly *String*'
```

## Creating Distributions

### Standalone JAR

Create a fat JAR with all dependencies:

```bash
sbt assembly
```

Output: `target/out/jvm/scala-3.3.7/onion/onion-<version>.jar`

`java -jar` invokes the compiler (`onionc`). To run a script, use the `onion.tools.OnionCli` entry point.

```bash
jar=$(ls -t target/out/jvm/scala-*/onion/onion-[0-9]*.jar | head -n 1)
java -jar "$jar" run/Hello.on
java -cp "$jar" onion.tools.OnionCli run/Hello.on
```

### Distribution Package

Create a complete distribution ZIP:

```bash
sbt dist
```

Output: `target/out/jvm/scala-3.3.7/onion/onion-dist-<version>.zip`

Contents:
```
onion-dist/
├── onion.jar          # Main compiler JAR
├── lib/               # Dependencies
│   ├── asm-9.8.jar
│   ├── jline-3.25.1.jar
│   └── ...
├── bin/               # Executables
│   ├── onionc
│   ├── onion
│   └── onion-repl
├── run/               # Example programs
│   ├── Hello.on
│   ├── Array.on
│   └── ...
└── README.md
```

Extract and use:
```bash
archive=$(ls -t target/out/jvm/scala-*/onion/onion-dist-*.zip | head -n 1)
unzip "$archive" -d onion-dist
cd onion-dist
export PATH=$PATH:$PWD/bin
onionc run/Hello.on
```

## Development Build

### Continuous Compilation

Watch for changes and recompile automatically:

```bash
sbt ~package
```

### Run from SBT

Execute without creating a JAR:

```bash
sbt 'run Hello.on'
```

Run script runner:

```bash
sbt 'runScript run/Hello.on'
```

Run the promoted REPL:

```bash
sbt repl
```

Run the readiness benchmark suite:

```bash
sbt benchmark
```

The default suite reports six explicit protocols:

- steady-state fresh compiler measurements for `run/Hello.on`,
  `run/TodoManager.on`, and `run/StatsApp.on`;
- a process-cold `onion run/Hello.on` measurement that includes child-JVM
  startup and shutdown;
- submissions to one persistent, growing Onion REPL session; and
- one compilation of the deterministic 20-file automation fixture under
  `benchmarks/fixtures/automation-project/`.

Process-cold uses 3 warmups by default; the other protocols use 8. Every
protocol uses 25 measured iterations and a 30-second iteration timeout.
`--warmups N` overrides the scenario defaults. The schema-v3 JSON report stores
the effective configuration beside every scenario so unlike lifecycles are
never presented as identical measurements. It also retains raw nanosecond
observations, median and p95 latency, phase timings where available, source
metrics, JVM/OS metadata, assigned memory, and typed absolute-policy checks.

The first practical milestone uses these inclusive latency ceilings:

| Protocol | Median | p95 |
|---|---:|---:|
| Fresh `onion Hello.on` process | 1.5 s | 2.5 s |
| Steady-state compile of `Hello.on` | 150 ms | 300 ms |
| Steady-state compile of `StatsApp.on` | 750 ms | 1.2 s |
| Subsequent REPL snippet | 100 ms | 250 ms |
| 20-file/~2,000-line project | 2.0 s | 3.0 s |

The absolute policy is enforced only when the captured environment exactly
matches the reference lane: Ubuntu 24.04 x86-64, Eclipse Adoptium Temurin
JDK 21, two assigned processors, 4 GiB assigned memory, a 2 GiB maximum heap,
and G1. A breach on that lane fails the benchmark task. On every other
machine, the checks are `not-applicable` and the overall policy status is
`informational`; those measurements are useful for profiling but do not count
as release evidence.

The machine-readable report is written to
`target/readiness/benchmark-v3.json`. For a quick protocol smoke test:

```bash
sbt 'benchmark --warmups 0 --iterations 1'
```

`sbt bench` remains a compatibility alias and accepts the same options.

Emit compile profiles:

```bash
sbt 'runMain onion.tools.CompilerFrontend --profile-compile run/Hello.on'
```

### Interactive SBT

Start SBT shell:

```bash
sbt
```

Then run commands:
```
> package
> test
> run Hello.on
> ~package
> exit
```

## Parser Development

### Changing the Syntax

1. Edit the parser. A new token also needs a kind in `src/main/onion/onion/compiler/parser/TokenKinds.on`.
   ```bash
   vim src/main/onion-late/onion/compiler/parser/OnionFastParser.on
   ```

2. Rebuild:
   ```bash
   sbt package
   ```

## IDE Setup

### IntelliJ IDEA

1. Install Scala plugin
2. Open project: `File > Open > select build.sbt`
3. Wait for indexing to complete
4. Build: `Build > Build Project`

Run configuration:
- Main class: `onion.tools.CompilerFrontend`
- Program arguments: `path/to/source.on`
- Working directory: `$PROJECT_DIR$`

### Visual Studio Code

1. Install Metals extension
2. Open project folder
3. Wait for import to complete
4. Build via command palette: `Metals: Compile workspace`

## Troubleshooting

### Parser Generation Fails

```bash
# Clean and rebuild
sbt clean
rm -rf target
sbt package
```

### Out of Memory

`.jvmopts` already sets the project default to `-Xmx10g`. If you still hit an
`OutOfMemoryError` (most likely running the full test suite, not `compile`),
raise it further — do not set `SBT_OPTS` to something *below* 10g, since that
overrides `.jvmopts` and makes things worse, not better:

```bash
export SBT_OPTS="-Xmx12G"
sbt test
```

### Dependency Issues

Clear Ivy cache:
```bash
rm -rf ~/.ivy2/cache
sbt update
sbt compile
```

### Compilation Errors

Check Scala and Java versions:
```bash
sbt scalaVersion
java -version
```

Ensure they match requirements:
- Scala 3.3.7 for tests
- Java 17+

## Build Configuration

### build.sbt

Key settings:

```scala
// Version is derived from git tags via sbt-dynver
scalaVersion := "3.3.7"
autoScalaLibrary := false
name := "onion"
organization := "org.onion-lang"   // the Maven groupId; packages stay onion.*

// Dependencies
libraryDependencies ++= Seq(
  "org.ow2.asm" % "asm" % "9.8",
  "org.scala-lang" % "scala3-library_3" % scalaVersion.value % Test,
  "org.scalatest" %% "scalatest" % "3.2.19" % Test
)

// Main class
mainClass := Some("onion.tools.CompilerFrontend")
```

### Compiler Options

Scala compiler options for tests:
```scala
scalacOptions ++= Seq(
  "-encoding", "utf8",
  "-unchecked",
  "-deprecation",
  "-feature"
)
```

Java compiler options:
```scala
javacOptions ++= Seq(
  "-source", "17",
  "-Xlint:unchecked"
)
```

## Performance Tips

### Faster Builds

1. Use incremental compilation (default)
2. Don't clean unless necessary
3. Increase JVM memory
4. Use SBT shell for multiple commands

### Parallel Compilation

SBT compiles in parallel by default. Adjust thread count:

```scala
Global / concurrentRestrictions := Seq(
  Tags.limitAll(4)
)
```

## Platform-Specific Notes

### macOS

May need to set JAVA_HOME:
```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
```

### Linux

Ensure sufficient memory:
```bash
free -h
# Increase swap if needed
```

### Windows

Use PowerShell or Git Bash. Paths use backslashes:
```powershell
sbt assembly
$jar = Get-ChildItem target/out/jvm/scala-*/onion/onion-[0-9]*.jar |
    Sort-Object LastWriteTime -Descending | Select-Object -First 1
java -jar $jar.FullName run/Hello.on
java -cp $jar.FullName onion.tools.OnionCli run/Hello.on
```

## Next Steps

- [Development Guide](development.md) - Contributing to Onion
- [Compiler Architecture](../reference/compiler-architecture.md) - Internals
- [Running Tests](development.md#testing-strategy) - Testing guide
