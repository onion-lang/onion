# Self-hosting: the build tool

`onion new`, `build`, `run` and `test` (the Scala package `onion.tools.project`) move to Onion
piece by piece. Each piece is a late source under `src/main/onion-late/onion/tools/project/`,
loaded by name ([self-hosting-bootstrap.md](self-hosting-bootstrap.md), "Late sources").

## How a piece is wired

- Scala names an interface (`ProjectFiles`, `CompilerIdentityParts`, `EntryPoints`,
  `BuildRecords`, `ManifestReader`, `ProjectRunning`, `ProjectBuilding`, `ProjectTesting`,
  `ProjectCommandLine`) and
  `ProjectInOnion` loads the Onion class that implements it.
- The Scala object stays as a thin entry point for its callers, with no Scala stand-in.
  Nothing here runs while the build compiles the late sources, so none is needed: the Scala
  body is deleted as soon as the Onion class lands.
- An answer that can be absent is `null`. A failure that becomes a `ProjectError` is thrown
  as a `ProjectFailure` and turned back into a `Left` on the Scala side.
- `ProjectGlue` gives the Onion code what it cannot write: views of Scala collections and
  options, case-class copies, the failure it throws, and one call into the compiler
  (`compileSources`). `BuilderHost` carries a builder's injected resolver and mover.
- What stays in Scala is data and seams: the case classes (`ProjectBuild`, `BuildState`,
  `TestCaseResult`, ...), the backend trait tests replace, and the classes the CLI holds.

## Ported

| Onion class | Answers for | Checked by |
|---|---|---|
| `OnionProjectFiles` | `DependencyVersion`, `BuildFingerprint`, `ProjectLocator`, `ProjectLayout`, `FileTree`, `ProjectTemporaryDirectory`, `ProjectScaffolder`, `JUnitXmlReport` | the package's specs |
| `OnionCompilerIdentity` | `CompilerIdentity` (where the compiler was loaded from, jar and class-directory digests, the digest cache) | the same |
| `OnionEntryPoints` | `EntryPointDiscovery` | the same |
| `OnionBuildRecords` | `BuildState`, `BuildOutputTransaction`, `DependencyLock`, `DependencyClasspathRecord` | the same |
| `OnionManifest` | `ProjectManifest` (`onion.toml`, read with tomlj) | the same |
| `OnionProjectRunning` | `ProjectClassRunner`, `DependencyResolver` (coursier, called straight from Onion) | the same |
| `OnionProjectBuilder` | `ProjectBuilder` (`onion build`) | the same |
| `OnionProjectTests`, `OnionTestBackend` | `ProjectTestRunner` (`onion test`) | the same |
| `OnionProjectCommands` | `ProjectCommands` (`onion new/build/run/test/clean/doc`) | the same, `OnionCliSpec` |

Before the Scala bodies of the files, records and manifest were deleted, a parity spec ran
both versions on the same inputs and found no difference. The builder, test runner and
commands are held by the package's specs, which drive them end to end.

## Left

- Nothing but the data and seams above. The last piece, where the compiler was loaded from
  (`CompilerIdentity.locations`), moved once Onion had class literals (`Type::class`).
