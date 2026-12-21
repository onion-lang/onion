# The seed

`onion-seed.jar` is stage 0: an `onion.jar` built from this repository and checked in, as
OCaml keeps `boot/ocamlc`. The build runs it to compile the Onion sources of the compiler
and its library (`src/main/onion`, `src/main/onion-late`); nothing ships it.

- Refresh it with `python3 build.py update-seed` when a source in the build needs a feature it lacks.
- The first Scala-free seed was built from `af1e48d56` with `sbt updateSeed` on JDK 25.
  Its 1,509 class files target Java 17. Its SHA-256 is
  `03824554d3966c3ba7502fde3d6f3394642bbd29d3390b40dea0e8d6f6983538`.
- Refresh rarely. Each copy adds a binary to the history. Verify a fresh build
  and both source roots in `BootstrapFixpointSpec` after updating it.

See [docs/design/self-hosting-bootstrap.md](../../docs/design/self-hosting-bootstrap.md).
