# Self-hosting: handoff (2026-12-21)

**Historical handoff.** The production Scala files and temporary stand-ins
listed here have been removed. The seed now runs without Scala. Use
[the bootstrap guide](self-hosting-bootstrap.md) for the current build and
[the endgame checklist](self-hosting-endgame.md) for verification.
The remaining sections preserve the starting point for this migration.

## Goal

The owner (Kota, GitHub `kmizu`) wants the whole compiler written in Onion. After that,
every Scala file goes and Scala leaves the build. The Java runtime library
(`src/main/java`) stays.

## Where things are

- `main` holds every merged step. Most compiler parts already have an Onion version in
  `src/main/onion-late/` (the "late sources").
- A late source is compiled by the seed compiler (`bootstrap/seed/onion-seed.jar`, stage 0)
  after Scala, against the checkout's classes (`-Donion.bootstrap.classpathFirst=true`).
- Scala reaches a late class by name: a Scala trait plus `Class.forName("onion.compiler....")`.
- The plan and status per area:
  - [self-hosting.md](self-hosting.md)
  - [self-hosting-bootstrap.md](self-hosting-bootstrap.md)
  - [self-hosting-endgame.md](self-hosting-endgame.md)
  - `self-hosting-*.md` beside them

## Scala left on `main` (2026-12-21 10:40 UTC)

318 files, about 31,000 lines. At the start there were about 72,000.

| Area (`src/main/scala/onion/compiler/`) | Lines | Note |
|---|---|---|
| `typing/` | 14,000 | Mostly hosts and thin wrappers in front of Onion parts. Real logic left: `MethodCallTyping`, `MethodBodySupport`, `MethodResolutionSupport`, `MethodCallParts`, `ArgumentHelpers` |
| top level (`AST`, `TypedAST`, `LocalContext`, `ClassTable`, reporters, `OnionCompiler`, ...) | 8,200 | Data model and shared state: last |
| `tools/` (`src/main/scala/onion/tools`) | 2,400 | Entry classes that specs name |
| `backend/` | 1,500 | Thread and class-book bookkeeping |
| `effects/`, `verification/`, `contracts/`, `environment/` | 2,600 | Partly in open PRs |
| `pipeline/`, `parser/`, `codegen/` | 700 | Phase entry points |

To count again:

```bash
git ls-tree -r --name-only origin/main src/main/scala | grep '\.scala$' | xargs -I{} git show origin/main:{} | wc -l
```

## Open PRs at handoff

| PR | Branch | What | Next |
|---|---|---|---|
| 3790 | `claude/project-thread-755i80` | Body pass behind a `TypingBody` interface; 5 forwarding wrappers deleted | Merge when CI is green |
| 3789 | `claude/project-thread-xmyn6p` | Header and duplication pass hosts folded into Onion | Merge when CI is green |
| 3788 | `claude/project-thread-nwe47a` | Four call wrappers dropped | Merge when CI is green |
| 3787 | `claude/project-thread-eww96z` | Error and profile reporters in Onion | Merge when CI is green |
| 3791 | `claude/project-thread-9t93vn` | Effects: `verification/` phases, `BuildRun`, codegen entry in Onion | Draft. 19 specs fail in `OnionContractChecks` (history replays): fix, then merge |
| 3792 | `claude/project-thread-ktn3s8` | Helpers: warnings and related parts in Onion | Draft. 2 `ReservedWarningCodeSpec` failures: point the spec at `OnionWarningLog.on`, then merge |
| 3793 | `claude/project-thread-5glv8c` | CLI: migrate entry, benchmark compile scenarios | Merged. The follow-up (onionc/onion/Shell/daemon entry classes) is an unapplied patch: [self-hosting-cli-handoff.md](self-hosting-cli-handoff.md), [handoff/cli-entry-points.patch](handoff/cli-entry-points.patch) |

Other threads may open more PRs before they stop. Check
`gh api "repos/onion-lang/onion/pulls?state=open"` for `claude/project-thread-*` branches.
PRs on `evo/*` branches come from the evolution loop, not from this work.

## Next steps, in order

1. **Merge the open PRs above.** Fix a red check first, then merge. Never merge a red PR.
2. **Delete the last stand-ins.** `StandIns.forced` is still read in these files:
   - `OnionCompiler.scala` (`-Donion.standins=check`)
   - `optimization/TailCallOptimization.scala` (`withStandIn`)
   - `backend/asm/ClassBook.scala`
   - `typing/PatternMatchSupport.scala`, `typing/MethodLookupSupport.scala`, `typing/CallableValueCallSupport.scala`

   For each one:
   - Delete the `standInX` bodies.
   - Call the Onion part with no null check: `chosen = Class.forName(...)`.
   - Then delete `StandIns.scala`.
3. **The final cleanup PR.** Delete the specs that only compare Onion with a Scala stand-in,
   and the standIn methods they keep alive:
   - `EffectWalkParitySpec`
   - `ContractPassesParitySpec` (with `HistoryPreorder.standInClassify`/`standInSimpleRelations` and `DefaultScheduling.standInRun`)
   - `FrontEndsParitySpec`, `RewritingParitySpec`, `TailCallParitySpec`
   - `DiagnosticTextParitySpec` (with `DiagnosticRenderer.standInFormat*`)
   - `ClassReadingParitySpec`, `ProfileTextParitySpec`
   - the `OnionSignature` part of `BackendBookkeepingParitySpec`

   Keep `OnionSignature.parse`: `SeparateCompilationNullabilitySpec` uses it. Deleting a spec
   file makes the PR `risk:ultrahigh`. The owner waived the 48-hour veto window for this PR
   (see below).
4. **Fold the hosts and port the passes** (endgame steps 2 and 3).
   - Body pass: `typing/TypingBodyPass.scala`. It now forwards only. Fold
     `PatternMatchSupport` and `MethodLookupSupport` into it as PR 3790 did for the others.
     Then write it in Onion, implementing `TypingBody`, and create it by name from `Typing.scala`.
   - Then `Typing.scala`, `TypingOutlinePass`, `PipelineRunner`, `OnionCompiler` and the backend books.
   - A Scala file may become Onion only when no Scala file needs it at compile time, or when
     its users go through a thin Scala trait. Leaving such a trait is fine; delete it once its
     last Scala user is gone.
5. **Shared state** (`LocalContext` and friends, `ClassTable`, `typing/session/`, reporters,
   `environment/`), then the **data model** (`AST`, `TypedAST`, `SemanticError`, `Warning`,
   `Location`, `CompileError`). Last, take Scala out of `build.sbt` and refresh the seed with
   `sbt updateSeed`.

Work was assigned to parallel threads like this. Nobody is working on it now, so any of it
is free to take:

| Area | Was with |
|---|---|
| Pipeline, phase entry points, `OnionCompiler`, `Parsing`, `ASTBuilder` | LSP/parsing thread |
| Spec-named tool entry classes, then `ClassTable` and the tables | CLI thread |
| `verification/`, `BuildRun`, codegen entry (PR 3791), then `LocalContext` and the binding classes | effects thread |
| `typing/session/`, warnings, input sources | helper thread |
| Body pass, `Typing.scala` | main thread |

## How to verify a change

- **sbt is not preinstalled** in a cloud container. Download `sbt-2.0.6.tgz` from the sbt
  GitHub releases.
- If Maven Central answers 429, point sbt and Coursier at Google's mirror:
  - In `~/.sbt/repositories`: `[repositories]`, `local`, then
    `gcs-central: https://maven-central.storage-download.googleapis.com/maven2/`.
  - Set `SBT_OPTS` with `-Dsbt.override.build.repos=true -Dsbt.repository.config=$HOME/.sbt/repositories`.
  - Set `COURSIER_REPOSITORIES` to the same URL.
- Heap: `SBT_OPTS="-Xmx10G -XX:+UseG1GC -Xss16m"`. Less than that OOMs in `MutationFuzzSpec`.
- `test` is incremental in sbt 2. Use `testFull`. Run `sbt shutdown` before changing
  `-Duser.language`, or the old locale stays.
- Late sources are built by a resource generator, not by `compile`. Run a test task (or
  `Compile/managedResources`) to rebuild them.
- Warnings from late sources are printed as `[error] [W....]` lines. They are not failures:
  look for `Tests: succeeded`, `*** FAILED` and `[error] --` (a Scala compile error).
- Before a merge, run targeted specs for the area plus `BootstrapFixpointSpec`. CI then runs
  `test` (en), `test-ja`, `gate-tests`, `risk-gate`, `dogfood` and `deploy`.

## Gotchas met while porting

- In Onion, `select`, `self`, `record`, `internal`, `protected`, `instance`, `and`, `or` and
  `const` are reserved. Do not use them as method or variable names.
- A new trait in `onion.compiler.typing` must not share its name with an import alias in
  another late source. That breaks `BootstrapFixpointSpec` ("preferring the classpath").
- `ClassType`/`ObjectType` are not a `Type` to Onion. Pass them through a cast helper.
- A Scala case class with a default parameter has no shorter constructor. Pass every argument.
- Scala enums cross as `Object`. The Scala host compares and builds them.
- A Scala `HashMap` `m - k` can reorder the rest. Keep the same walk order, or capped error
  lists differ.
- On a Scala override of a trait method: drop default values (they live on the trait) and
  do not narrow access (`private[typing]`).

## Rules from the owner (still in force)

- **Merge without asking.** Merge every self-hosting PR yourself once CI is green, and do not
  ask the owner for decisions:
  - 2026-12-19: 「以後、全部マージとかまかせたい」
  - 2026-12-20: 「任せる。走りきって。俺に許可を求めにこないで」
  - 2026-12-21: 「がんがんマージして削除して」, 「CI待ちのやつも片っ端からマージできるときはマージして」
- **Delete the Scala stand-ins now**, without waiting for a release (2026-12-21:
  「いや、それはもっと早くに消そう。stage 0とかまたんでいい」).
- **No veto window for the final cleanup PR.** Ignore the 48-hour window on it
  (2026-12-21: 「拒否期間無視して」).
- **How to merge** (`docs/evolution/GUARDRAILS.md`, "The owner's merge"):
  1. Mark the PR ready.
  2. Merge with method `merge`, pinned to the head `sha`.
  3. Comment on the PR: quote the standing order and its date, list the green checks, and
     say that the review panel has not reviewed it.
  - A standing order never covers a red check, a PR that edits `GUARDRAILS.md`, or a push
    to `main`.
- Never push to `main`. Never skip, loosen or exclude a test to get green. Never cut a
  release by hand.
- Reply to the owner in short Japanese.
- Commits and PRs: English, in the format in `CLAUDE.md`.
