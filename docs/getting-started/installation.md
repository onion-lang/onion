# Installation

This guide will help you install and set up the Onion programming language on your system.

## Install

One command. It needs neither Java nor an administrator, and works from an empty machine.

**Linux and macOS**

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh
```

**Windows** (PowerShell)

```powershell
irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex
```

Open a new terminal and try it:

```bash
onion repl          # type Onion, see the result
onion new hello     # start a project
```

What the installer does:

- **Onion:** it downloads the latest release and checks it against the release's checksums. You get
  `onion`, `onionc`, `onion-repl`, and `onion-lsp` for editors.
- **Java:** it uses your JDK 17 or later. Without one, it downloads a JDK
  ([Eclipse Temurin](https://adoptium.net/)) that only Onion uses. Your own Java stays as it is.
- **PATH:** it adds the commands to the `PATH`, in your shell's startup file or your Windows user
  settings.

| | Linux and macOS | Windows |
|---|---|---|
| Where it installs | `~/.local` | `%LOCALAPPDATA%\Onion` |
| Update | Run the command again | Run the command again |
| Another place | `ONION_INSTALL_DIR` | `ONION_INSTALL_DIR` |
| A certain release | `--version=0.170.0` | `-Version 0.170.0` |
| No JDK download | `--no-jdk` | `-NoJdk` |
| Add the VS Code extension | `--vscode` | `-VSCode` |
| Leave the `PATH` alone | `--no-modify-path` | `-NoModifyPath` |
| Remove Onion | `--uninstall` | `-Uninstall` |

Options go at the end:

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --uninstall
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -Uninstall
```

## Other Ways to Install

### Download the ZIP

This needs a JDK 17 or later.

1. Download `onion-dist-<version>.zip` from the [releases page](https://github.com/onion-lang/onion/releases).
2. Extract the archive:
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   chmod +x onion-dist/bin/*    # Linux and macOS
   ```
3. Add its `bin` directory to your `PATH`.

### Build from Source

This needs a JDK 17 or later, and nothing else.

1. Clone the repository:
   ```bash
   git clone https://github.com/onion-lang/onion.git
   cd onion
   ```

2. Build the distribution. The first run downloads the pinned dependencies.
   ```bash
   ./build.on dist
   ```

   On Windows, run `java -jar bootstrap/seed/onion-seed.jar build.on dist` instead.

   The archive is `target/standalone/onion-dist.zip`. You can also add
   `target/standalone/dist/bin` directly to PATH.

3. To package the compiler and dependencies in a single JAR, run
   ```bash
   ./build.on assembly
   java -jar target/standalone/onion-assembly.jar --help
   ```

4. Run the local installer if you want shell commands in `~/.local/bin`:
   ```bash
   ./install.sh --from-source
   ```

## Verify Installation

Check that Onion is installed correctly:

```bash
# If using the distribution
onionc --help
onion repl
onion-repl

# If using the JAR directly
java -jar onion.jar --help
```

## Startup Time and JVM Flags

Onion starts a JVM per invocation, and loading the compiler takes much of that time. Onion
keeps those classes in a startup archive
([class-data sharing](https://docs.oracle.com/en/java/javase/21/vm/class-data-sharing.html)),
which cuts the time to run `run/Hello.on` from about 0.32s to 0.15s (JDK 21).

You do not have to do anything for it:

- The first run makes the archive in the background. It takes about two seconds.
- After an upgrade of Onion or the JDK, the next run makes a new one.
- It is `lib/onion.jsa` (about 20 MB) next to `onion.jar`. When you cannot write there, it goes
  to Onion's cache directory (`$ONION_CACHE_DIR`, or `~/.cache/onion` on Linux).

`ONION_CDS_ARCHIVE=<path>` puts the archive elsewhere, and `ONION_CDS_ARCHIVE=off` turns it off.

Extra JVM flags go in `ONION_JAVA_OPTS`:

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

`ONION_DEBUG_STARTUP=1` stops the launcher silencing the JVM's class-sharing messages,
which is how to find out why an archive is being ignored.

### Console encoding (Windows)

On Windows, `onion`, `onionc`, `onion repl` and the project commands write their output and
diagnostics in UTF-8 when the output is not a Windows console: a pipe, a file, or a terminal
such as Git Bash (mintty). A real console (cmd.exe, PowerShell, Windows Terminal, the VS Code
terminal) keeps its own code page, which it already displays correctly. Each of stdout and
stderr is judged separately, so `onion script.on > out.txt` writes UTF-8 to the file while
diagnostics on the console stay readable. On other platforms, only a missing locale matters: in a
container or under cron, Java would turn every `é` into `?`, in output, arguments and file names.
Onion uses UTF-8 there. Source files are
read as UTF-8 unless `-encoding` says otherwise.

Standard input follows the same rule: `IO::readLine` and the other `IO` readers decode a pipe
or a file as UTF-8 (`echo 日本語 | onion script.on`), and a Windows console in its own code
page, on JDK 17 as on JDK 18+. Other platforms read stdin as UTF-8, as JDK 18+ already did.
`onion.Files` and `file"…"` always read and write text as UTF-8, whatever the platform charset;
`Files::readText`/`writeText` take a `java.nio.charset.Charset` for anything else.

`ONION_CONSOLE_ENCODING` overrides the choice:

```bash
ONION_CONSOLE_ENCODING=utf-8 onion script.on   # always UTF-8, consoles included (any OS)
ONION_CONSOLE_ENCODING=native onion script.on  # leave it to the JVM, as before
```

Unset, or `auto`, is the behaviour described above. To pin some other encoding, combine
`native` with the JVM's own flag in `ONION_JAVA_OPTS`: `-Dstdout.encoding=...` and
`-Dstderr.encoding=...` on JDK 19+, `-Dsun.stdout.encoding=...` and
`-Dsun.stderr.encoding=...` on JDK 17 and 18. Standard input is pinned with
`-Donion.stdin.encoding=...`, which the launchers leave as given; with `native`, stdin is
decoded in the JVM's default charset, as before.

### The compile daemon

Every `onionc` run starts a JVM, loads the compiler and compiles it just-in-time before it
gets to your file. With `ONION_DAEMON=1`, `onionc` instead hands the command line to a
resident compiler process — started on first use, one per user, JDK and Onion
installation — and relays its output and exit code. The daemon keeps the warmed-up
compiler between runs, so a typical single-file compile takes a fraction of the time:

```bash
export ONION_DAEMON=1
onionc Hello.on            # starts the daemon the first time, then reuses it
```

The daemon stops itself after 30 minutes without work; `java -cp onion.jar
onion.tools.daemon.DaemonClient stop` (or `status`) controls it by hand. It listens on a
Unix domain socket in a directory only you can read (`$XDG_RUNTIME_DIR` or the temp
directory; override with `ONION_DAEMON_SOCKET`), needs Java 16 or later for that, and
whenever it cannot be reached or started `onionc` simply compiles in-process as before.
`ONION_DAEMON_JAVA_OPTS` adds JVM flags to the daemon itself. `onion script.on` uses it
too: the daemon compiles and hands the classes back, and the program itself runs in your
own process, as always.

## IDE Setup

### Visual Studio Code

Search for "Onion Language" in the Extensions view, or open
[its Marketplace page](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang).
VSCodium, Cursor and Windsurf find it on [Open VSX](https://open-vsx.org/extension/onion-lang/onion-lang).
Open an `.on` file, and the extension offers to install Onion as well.

From a terminal, `--vscode` makes the installer add the extension too, in any of these editors.

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --vscode
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -VSCode
```

Open an `.on` file, click left of a line number to set a breakpoint, and press F5. You get errors,
completion, references and a debugger ([language server](../tools/language-server.md)).

- **If Onion is somewhere else,** set `ONION_HOME` to the directory that holds `bin`, or set
  `onion.serverPath` in VS Code to the path of `onion-lsp`.
- **To add the extension by hand,** take `editors/onion-lang.vsix` out of the distribution, and run
  `code --install-extension onion-lang.vsix`. Releases have it from 0.171.0 on.

### Other editors

Any editor that speaks the Language Server Protocol can start `onion-lsp`. It talks over standard
input and output. See [Language Server](../tools/language-server.md).

### IntelliJ IDEA

For developing the Onion compiler itself:

Open the repository root and configure a JDK. Run `./build.on test`
in the terminal to fetch dependencies, build and run the Onion suites.

## Next Steps

- [Hello World Tutorial](hello-world.md) - Write your first Onion program
- [Quick Start Guide](quick-start.md) - Learn the essential features
- Coming from [Java](../guide/from-java.md), [Kotlin](../guide/from-kotlin.md) or [Python](../guide/from-python.md)
