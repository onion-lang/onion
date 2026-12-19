# Self-hosting — the bootstrap

Status: **accepted (2026-12-19): option B, stage 0.** Not built yet. This is step 3 of [the self-hosting plan](self-hosting.md).

## Problem

The build compiles in one order: Scala and Java first, then the Onion sources, with the
compiler it has just built. So code flows one way only.

| Caller | Callee written in Onion | Today |
|---|---|---|
| Onion | yes | works |
| Java standard library | yes | does not compile (`Http` calls `Codec`) |
| Scala compiler | yes | by name only, never `classOf` |

Two things are blocked by it:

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

## Open questions

- **Which release is stage 0?** 0.170.0 works if `Assert.on` keeps its cast until the next
  release. The alternative is to cut a release first and pin that.
- **Offline builds.** Should the stage 0 jar be vendored instead of fetched?
- **Incremental builds.** Stage 0 runs before `compile`; it must not rerun when no `.on`
  file changed.
