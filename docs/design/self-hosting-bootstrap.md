# Self-hosting — the bootstrap (RFC)

Status: **proposal, undecided.** This is step 3 of [the self-hosting plan](self-hosting.md).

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

## Recommendation

**B, directly.** A is cheaper this week but is thrown away: step 4 needs B, and B makes A
unnecessary. The rule B adds is the ordinary rule of a self-hosted compiler.

Deliberately left out:

- No hand-maintained stub classes for Onion-written code.
- No reflection inside the standard library to dodge the build order.

## Plan if B is accepted

1. Add the stage 0 step to the build, pinned to the current release. Nothing else changes;
   the stage 1 step stays as it is.
2. Add the stage 1 = stage 2 check to CI.
3. Move `Codec` (already written) as the first class a Java class calls. Replace the
   by-name lookups in the compiler with direct references.
4. Document the pin bump in `docs/RELEASING.md`.

## Open questions

- **Which release is stage 0?** The ported classes need `static val` in a class and
  `[T: Trait]` on a static method. The pin must be a release that has both, and that
  includes the two fixes of #3621 if the sources rely on them.
- **Offline builds.** Should the stage 0 jar be vendored instead of fetched?
- **Incremental builds.** Stage 0 runs before `compile`; it must not rerun when no `.on`
  file changed.
