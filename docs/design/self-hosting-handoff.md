# Self-hosting: handoff

## Goal

The owner (Kota, GitHub `kmizu`) wants all of Onion written in Onion.

- **Done:** the compiler, the command-line tools, the build and the tests. Scala, sbt and
  Python are gone from the repository.
- **In progress, on another branch:** the Java runtime library (`src/main/java`).

## Where things are

| What | Where |
|---|---|
| Sources compiled before Java | `src/main/onion` |
| Sources compiled against this checkout's Java and early Onion classes | `src/main/onion-late` |
| Tests and their helpers | `src/test/onion/tests`, `src/test/onion/src` |
| Build | `build.on`; the release script is `project/release.on` |
| Seed compiler (stage 0) | `bootstrap/seed/onion-seed.jar` |

- [self-hosting-bootstrap.md](self-hosting-bootstrap.md) explains the build order and the seed.
- [self-hosting-endgame.md](self-hosting-endgame.md) holds the status and the verification checklist.
- [self-hosting.md](self-hosting.md) and the `self-hosting-*.md` files beside it record each step.

PRs on `evo/*` branches come from the evolution loop, not from this work.

## How to verify a change

- Build with `./build.on build`. It needs only a JDK and takes about 15 seconds.
- Run the suites for the area while you work (`CLAUDE.md`, "Running one suite").
- Before a merge, run `./build.on test-bootstrap`. CI then runs `test` (en), `test-ja`,
  `gate-tests`, `risk-gate`, `dogfood` and `deploy`.
- Once `target/standalone/dependencies` is filled, `--offline` builds without Maven Central.

## Gotchas met while porting

- In Onion, `select`, `self`, `record`, `internal`, `protected`, `instance`, `and`, `or` and
  `const` are reserved. Do not use them as method or variable names.
- A new type in `onion.compiler.typing` must not share its name with an import alias in
  another late source. That breaks the bootstrap check ("preferring the classpath").
- `ClassType`/`ObjectType` are not a `Type` to Onion. Pass them through a cast helper.
- Keep the walk order of a map or set when you replace it, or capped error lists differ.

## Rules from the owner (still in force)

- **Merge without asking.** Merge every self-hosting PR yourself once CI is green, and do not
  ask the owner for decisions:
  - 2026-12-19: 「以後、全部マージとかまかせたい」
  - 2026-12-20: 「任せる。走りきって。俺に許可を求めにこないで」
  - 2026-12-21: 「がんがんマージして削除して」, 「CI待ちのやつも片っ端からマージできるときはマージして」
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
