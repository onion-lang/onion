# Self-hosting — the bootstrap

Status: **built (2026-12-19): option B, stage 0.** This is step 3 of [the self-hosting plan](self-hosting.md).

## Problem

The build compiles in one order: Scala and Java first, then the Onion sources, with the
compiler it has just built. So code flows one way only.

| Caller | Callee written in Onion | Before stage 0 |
|---|---|---|
| Onion | yes | works |
| Java standard library | yes | does not compile (`Http` calls `Codec`) |
| Scala compiler | yes | by name only, never `classOf` |

Two things were blocked by it:

- **Most of the standard library.** `Codec`, `Scalars`, `Strings` and `Colls` are each
  called by a Java class, so they cannot move.
- **Every compiler part.** A lexer written in Onion would be called by the Scala parser.

## Options

### A. Layers

Split the root project into layers that sbt builds in order:

```
core (Java the compiler needs)  →  compiler (Scala)  →  stdlib-onion (.on)  →  stdlib-java (Java that calls Onion)
```

- Unblocks a Java class calling an Onion class, when the Java class is in the last layer.
- Needs no earlier compiler: every layer is built from this checkout.
- Does not help the compiler: Scala still cannot call Onion.
- Cost: each Java class must be sorted into `core` or `stdlib-java`, and the two must not
  form a cycle through Onion.

### B. Stage 0

Compile the Onion sources **first**, with a released compiler:

```
stage 0: released onion.jar  →  compiles src/main/onion  →  class files
build:   Scala + Java, with those class files on the classpath
stage 1: the compiler just built  →  compiles src/main/onion again  →  shipped in onion.jar
```

- Unblocks both directions at once: Java and Scala see the Onion classes as ordinary
  class files.
- The stage 0 compiler is pinned by version in the repository and fetched from Maven
  Central, like any dependency.
- New rule: an Onion source in the build may only use syntax and library calls the pinned
  release has. A new language feature reaches the compiler's own sources one release later.
- Check: stage 1 output must equal the output of a stage 2 (the stage 1 compiler compiling
  the same sources). CI fails when they differ.
- Cost: a build that needs the network once (then the cache), and a pin to bump after each
  release.

### C. Both, in that order

A now for the standard library, B when the first compiler part is written.

## Decision

**B, directly.** A is cheaper this week but is thrown away: step 4 needs B, and B makes A
unnecessary. The rule B adds is the ordinary rule of a self-hosted compiler.

Deliberately left out:

- No hand-maintained stub classes for Onion-written code.
- No reflection inside the standard library to dodge the build order.

## Plan

1. Add the stage 0 step to the build, pinned to the current release. Nothing else changes;
   the stage 1 step stays as it is.
2. Add the stage 1 = stage 2 check to CI.
3. Move `Codec` (already written) as the first class a Java class calls. Replace the
   by-name lookups in the compiler with direct references.
4. Document the pin bump in `docs/RELEASING.md`.

## Tried: is the current release good enough for stage 0?

Yes, with one line changed. `org.onion-lang:onion:0.170.0`, taken from Maven Central,
compiled every file under `src/main/onion` on 2026-12-19:

| Check | Result |
|---|---|
| Sources that compile unchanged | all but `Assert.on` |
| `Assert.on` | E0013: it uses `new AssertionError(message)`, fixed after 0.170.0 (#3621). With `message as Object` it compiles. |
| Class files identical to stage 1 | 21 of 22 |
| The one that differs | `Stats.class`: the helper is synthetic only in stage 1 (#3621) |

So the rule in option B is real and already bites: a source may not use a fix until a
release carries it. And the stage 1 = stage 2 check is the right one; stage 0 = stage 1
would fail today for a harmless reason.

## As built

| Piece | Where |
|---|---|
| Stage 0 | the seed, `bootstrap/seed/onion-seed.jar`: an `onion.jar` checked in (since 2026-12-21; before, the release pinned by `stage0Version`) |
| Stage 0 output | `target/.../stage0-classes`: on the compile classpath only, never in a jar or a test. One exception runs it: the stage 1 step, for a compiler part written in Onion (the scanner) |
| Stage 1 output | unchanged: compiled by the new compiler, shipped in `onion.jar` |
| Fixpoint check | `BootstrapFixpointSpec`: stage 2 must equal stage 1 byte for byte; it runs with the tests |
| First class to use it | `Codec`: `Http` (Java) and the compiler (Scala) call it directly |
| First compiler part | `OnionScanner`: the Scala lexer calls it for every token |
| Late sources | `src/main/onion-late`: compiled by the seed against this build's Scala classes, with `classpathFirst` (below) |

Rules that follow:

- **An Onion source in the build may only use what the pinned release compiles.** When
  stage 0 fails, the build says so and names the release.
- **The same holds for the Java library it calls.** Stage 0 sees the released `onion.jar`,
  so a Java method added in this checkout is not there yet.
- **Java and Scala must not depend on how stage 0 compiled a class**, only on its
  signatures: the class that runs is the stage 1 one.
- **A new public method on an Onion-written class is visible to Java and Scala at once**:
  stage 0 compiles today's sources, not the release's.
- Stage 0 reruns only when a `.on` file or the pin changes.

## Late sources

A compiler part that uses this checkout's Scala or Java classes cannot be a stage 0
source. The released compiler runs on its own classes, and they win over `-classpath`:
the parser needs `AST.nestedType`, which 0.170.0 does not have.

Such a part goes in `src/main/onion-late`:

| | `src/main/onion` | `src/main/onion-late` |
|---|---|---|
| Compiled by | stage 0, then stage 1 | stage 1 only, last |
| May use | what the pinned release compiles | the whole current language and this build's classes |
| Scala and Java reach it | directly, like any class | by name, through an interface they define |
| Checked by | stage 1 = stage 2 | the complete compiler reproduces the class files |

Rules that follow:

- **The compiler must work without it.** The stage 1 step runs a compiler that does not
  have the late classes yet. For the parser the JavaCC parser stands in: same programs,
  same AST. For the rewriting phase the Scala `Rewriting` stands in; a spec checks that
  both give the same tree, and the stand-in goes when the pin allows the next rule.
- **A part with no stand-in waits for the next pin.** `-Donion.bootstrap.classpathFirst=true`
  makes a class on `-classpath` win over the compiler's own (`onion.*`, `scala.*`). A
  release that has it can compile a late source against this checkout's classes, and it
  is a whole compiler: nothing has to stand in. 0.170.0 does not have it.
- **Scala names an interface, never the class.** `FastParser` is the interface;
  `OnionParser.create` loads `OnionFastParser` by name. Likewise `UnitRewriter` and
  `RewritingPhase` for `OnionRewriting`, `ClassOptimizer` for the two optimizations.
- **A shipped compiler always has it.** The fixpoint spec fails if the class is missing.
- **A stand-in is held to the Onion part.** `StandIns.run { ... }` makes the calling
  thread use every Scala stand-in. `-Donion.standins=check` compiles each program a
  second time that way and fails with an internal error when the class files or the
  error codes differ. Run the test suite with it after porting a part.

## Removing the stand-ins

Goal (owner, 2026-12-21): every compiler part in Onion, then no Scala stand-in left.

**Why the stand-ins exist today.** The late sources are compiled by stage 1, the
compiler this build has just made. That compiler runs before the late classes exist, so
each part needs something to stand in for it.

**What removes the need.** A stage 0 release that has `-Donion.bootstrap.classpathFirst`
(merged in #3650, after 0.170.0). Then the build can compile the late sources with
stage 0 against this checkout's Scala classes. Stage 0 is a whole compiler, so nothing
has to stand in while they are built.

Order:

1. **A seed instead of a release (done, 2026-12-21).** The owner asked not to wait for the
   weekly release. So stage 0 is now a compiler checked into the repository,
   `bootstrap/seed/onion-seed.jar`, as OCaml keeps `boot/ocamlc`. It is this build's own
   `onion.jar` from a commit that has `classpathFirst` and lets a source class shadow the
   compiler's own (no E0008). `sbt updateSeed` refreshes it; do so when a source in the
   build needs a feature the seed lacks. Each refresh adds about 10 MB to the history, so
   refresh rarely.
2. **Build the late sources with stage 0 (done).** Scala and Java compile first, then the
   seed compiles `src/main/onion-late` against those classes, `classpathFirst` on. Stage 1
   then always has the Onion parts. The fixpoint spec checks that stage 1 compiles the late
   sources to the same class files.
3. **Delete the stand-ins, one package per PR.** For each part: the Scala body kept as
   `standIn...`, its `-Donion.X=scala` switch, its parity spec's comparison, and the `null`
   branch of its `inOnion`. A part that is missing is then an internal error, not a fallback.
   `StandIns` and `-Donion.standins=check` go with the last one.
   Done for the typing leaves and expression typing (25 switches, listed in
   [self-hosting-typing.md](self-hosting-typing.md)).
4. **Keep porting the Scala that is not a stand-in** (the typing passes and the call
   typing, `Typing`, `TypedAST`, `ClassTable`, the tools). Each port lands with a stand-in,
   as now, until step 2 is in; after it, a port can replace the Scala class outright.
5. **The last step.** When `src/main/scala` holds only what stage 0 must see to compile the
   rest, those classes move to `src/main/onion` too, and the build is stage 0 compiling
   Onion only. The Scala build settings go with them.

## Answered

- **Which release is stage 0?** 0.170.0. `Assert.on` keeps `message as Object` until the
  pin moves past the fix (#3621).
- **Incremental builds.** Stage 0 is keyed on the pin and the sources' hashes.

## Open questions

- **Offline builds.** Should the stage 0 jar be vendored instead of fetched?
