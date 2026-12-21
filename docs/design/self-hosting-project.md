# Self-hosting the build tool

The project commands live under `src/main/onion-late/onion/tools/project/`. The
[seed compiler](self-hosting-bootstrap.md) compiles them together with the other late
sources. `OnionCli` creates `ProjectCommands` directly. The command methods return
process exit codes and render a `ProjectFailure` at the command boundary.

## Project data and control flow

- `ProjectModel.on` defines the project paths, source layout, manifest, dependencies,
  build state and build result. `ProjectBuilder` takes a `DependencyResolver` and a
  `PathMover` so tests can control resolution and inject failures during promotion.
- `ProjectGlue.on` passes the source bytes used for the fingerprint to the compiler,
  reports diagnostics and writes classes. It converts collections at the compiler API.
- `ProjectTesting.on` defines the test backend interface, program and test results, and
  the JUnit report writer. `ProjectTestBackend.compile` returns an Onion `Result`.
- Optional values use nullable types. The ScalaTest helpers in `ProjectFixtures.scala`
  convert project failures to `Either` for assertions.

## Implementation

| Source | Responsibility |
|---|---|
| `OnionProjectCommands.on` | `ProjectCommands` dispatch for `new`, `build`, `run`, `test`, `clean` and `doc` |
| `OnionProjectFiles.on` | Scaffolding, file discovery, version checks, fingerprints, safe directory operations and JUnit rendering |
| `OnionCompilerIdentity.on` | Compiler locations, digests and the digest cache |
| `OnionEntryPoints.on` | Discovery of executable project sources and tests |
| `OnionBuildRecords.on` | State encoding and validation, staged output promotion and rollback, lock and classpath records |
| `OnionManifest.on` | `onion.toml` parsing and validation |
| `OnionProjectRunning.on` | Program class loaders and dependency resolution through coursier |
| `OnionProjectBuilder.on` | Dependency pinning, cache decisions and compilation into staging |
| `OnionProjectTests.on` | Isolated test compilation, invocation, output capture and cleanup |

Run `sbt 'testOnly onion.tools.project.* *OnionCliSpec'` for the project and dispatch
specs. Symlink tests need a filesystem and user account that permit creating symbolic
links. The unpacked distribution smoke test takes `-Donion.dist.path=<directory>`.
