# Self-hosting: onionc, onion and their helpers

The parts of `onionc`, `onion` and the REPL written in Onion. See also [self-hosting-tools.md](self-hosting-tools.md) and
[self-hosting.md](self-hosting.md).

## Two kinds of port

| | Stage 0 source (`src/main/onion`) | Late source (`src/main/onion-late`) |
|---|---|---|
| When | the part uses only the JDK | the part uses this build's Scala classes |
| Scala version | deleted | kept as the stand-in until the stage 0 pin moves |
| Scala calls it | directly, like a Java class | by name, through a Scala trait |

A stage 0 source may only use what the pinned release (0.170.0) compiles.

## Ported without a stand-in

These are stage 0 sources. The Scala versions are gone.

| Part | Onion source | What Scala sees |
|---|---|---|
| Console encoding (`ONION_CONSOLE_ENCODING`) | `onion/tools/ConsoleEncoding.on` | `ConsoleEncoding.install()`, `decide`, `decideStdin`, `parseMode`; `ConsoleDecision`, `ConsoleEncodingMode` |
| Command-line option parser | `onion/tools/option/CommandLineParser.on` | `CommandLineParser`, `OptionConfig`, `ParseSuccess`/`ParseFailure` (Java collections), `ValuedParam`/`NoValuedParam` |
| Version string | `onion/tools/OnionVersion.on` | `OnionVersion.value` |
| Runtime error report (`onion script.on`, `onion test`) | `onion/tools/RuntimeErrorReporter.on` | `render`; `firstUserFrame` and `sourceLine` return null for "none" |
| Compile daemon (`ONION_DAEMON=1`) | `onion/tools/daemon/*.on` | `DaemonClient`, `OnionDaemon`, `DaemonProtocol`; the daemon runs requests through `CompilerWork` (Scala, loaded by name) |
| Markdown example extractor (readiness checks) | `onion/tools/readiness/docs/MarkdownExampleExtractor.on` | `MarkdownExampleExtractor.extract`, `DocumentationDirectives.parse`; Java lists |

Notes:

- The option records are Java records: Scala matches them by type
  (`case Some(p: ValuedParam) => p.value()`), not by destructuring.
- Example kinds are records (`CompileExample`, `RunExample`, `RejectExample(code)`,
  `FragmentExample(reason)`): the pinned release has no nested types in an interface.
- The daemon cannot name the compiler (stage 0 sees only the release), so `OnionDaemon` loads
  `onion.tools.daemon.CompilerWork` by name. That small Scala class runs `onionc` or the compile
  half of `onion`, and converts classes to and from the wire records.
- The runtime error report reads the `errorMessage` bundle itself, as the compiler's messages do.
- `parseMode` returns null for a value it does not know; `unknownModeWarning` gives the warning.
- Gotcha met: a function-typed parameter named like a static method of the same class
  (`consoleIsTerminal`) resolves the call `consoleIsTerminal()` to the method. Name them apart.

## Ported as a late source, without a stand-in

The REPL uses this build's compiler classes, so it is a late source. It is not run while the
compiler builds, so it needs no Scala stand-in: the Scala version is deleted.

| Part | Onion source | How Scala reaches it |
|---|---|---|
| REPL (`onion repl`, `onion-repl`) | `onion-late/onion/tools/Repl.on` | by name: the launchers name `onion.tools.Repl`, `onion repl` calls its `main` reflectively |

`ReplSupport` (Scala) hands the REPL the compiler's results as Java collections and nulls, and
makes the one case-class copy Onion cannot (dropping the placeholder class of a lone `import`).

## Checks

| Check | Result |
|---|---|
| The CLI specs (options, console encoding, daemon, script runner, fixpoint) | pass |
| `testFull` in `en` and `ja` | pass |
