# Self-hosting handoff: the command-line tools

Date: 2026-12-21. Goal: no Scala left under `src/main/scala/onion/tools/`.

## Current status

The entry point patch has been applied and the last Scala sources under
`src/main/scala/onion/tools/` have been removed. The following handoff describes
the earlier checkout. See [CLI](self-hosting-cli.md), [project commands](self-hosting-project.md)
and [other tools](self-hosting-tools.md) for the current implementation.

## Merged
- 3777: `//> using` value checks + script dependency resolution in Onion (`OnionScriptDirectives.on`).
- 3783: Shell / REPL compile helpers / `onion` dispatch in Onion (`OnionShell.on`, `ReplCompiling.on`); `ReplSupport.scala` deleted.

## Open
- PR 3793 (MERGED): `onion migrate` entry + benchmark compile
  scenarios in Onion, `package.scala` removed, `CompilerConfig.basic/forTools/withWarningLevel/withJars`
  (Onion-callable factories). testFull en/ja passed (16,748), CI green.

## Parked (not pushed as a PR)
- Patch [`handoff/cli-entry-points.patch`](handoff/cli-entry-points.patch) (`git am` it), made on top of main after 3793.
  - Deletes `FrontEnds.scala`, `CompilerFrontend.scala`, `ScriptRunner.scala`, `OnionCli.scala`, `Shell.scala`,
    `daemon/CompilerWork.scala`.
  - Onion replacements keep the same class names: `onion.tools.CompilerFrontend`, `ScriptRunner`
    (with nested record `Prepared`; `prepare` returns `ScriptPreparation(exitCode, prepared?)`), `OnionCli`,
    `LegacyCommands`, `onion.tools.daemon.CompilerWork` (in `OnionScriptRunner.on`, `OnionShell.on`,
    `onion-late/onion/tools/daemon/CompilerWork.on`).
  - Specs: `Shell` moved to `src/test/scala/onion/tools/Shell.scala` as a test helper over `OnionShell`,
    so the ~4,400 `Shell.Success/Failure` matches stay as they are. `FrontEndsParitySpec` updated.
  - State: `Test/compile` passes. Not yet run: targeted specs (OnionCliSpec, DaemonSpec, FrontEndsParitySpec,
    Project*IntegrationSpec, HelloWorldSpec) and testFull en/ja. Specs that may need edits: `OnionCliSpec`,
    `ProjectTestIntegrationSpec` (they call `OnionCli.run(..., legacy, projects)`; now a public static).
  - Watch: `CompilerWork` redirects Scala `Console` with Onion lambdas passed as `scala.Function0`; check
    `DaemonSpec`. The build runs `onion.tools.CompilerFrontend` from the late classes (build.sbt), so run
    `sbt Compile/managedResources` and a full build after applying.

## Still Scala under tools/ after that
- `ScriptDirectives.scala`, `ScriptDependencies.scala`, `CompiledClassWriter.scala`, and all of
  `tools/project/*.scala` (incl. `ProjectInOnion.scala`; the other project files call it). Also `doc/` and
  `format/` (other threads). Approach: make the Onion late source carry the same class names, point specs
  at it (late classes ARE on the test compile classpath), delete the Scala.
- Then: `ClassTable.scala`, `AbstractTable.scala`, `OrderedTable.scala`, `MultiTable.scala` (assigned, not started).

## Tips
- Late sources: block bodies need explicit `return`; `module`, `select`, `self`, `internal`, `record`,
  `instance` are reserved; Scala default args are not visible (use the `CompilerConfig` factories);
  a Scala `copy` works when every argument is passed; constructor delegation is `def this(a) : this(a, b) { }`.
- sbt: Google Maven mirror (Maven Central rate-limits shared IPs); testFull with -Xmx10G, ~25 min/locale.
