# The seed

`onion-seed.jar` is stage 0: an `onion.jar` built from this repository and checked in, as
OCaml keeps `boot/ocamlc`. The build runs it to compile the Onion sources of the compiler
and its library (`src/main/onion`, `src/main/onion-late`); nothing ships it.

- Refresh it with `sbt updateSeed` when a source in the build needs a feature it lacks.
- Each refresh adds about 10 MB to the history: refresh rarely.

See [docs/design/self-hosting-bootstrap.md](../../docs/design/self-hosting-bootstrap.md).
