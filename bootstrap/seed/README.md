# The seed

`onion-seed.jar` is stage 0: an `onion.jar` built from this repository and checked in, as
OCaml keeps `boot/ocamlc`. The build runs it to compile the Onion sources of the compiler
and its library (`src/main/onion`, `src/main/onion-late`); nothing ships it.

- Refresh it with `python3 build.py update-seed` when a source in the build needs a feature it lacks.
- When the class files themselves change shape, the check fails on the first run. Copy the
  built `onion.jar` over the seed, then run `update-seed` again: the new compiler must now
  reproduce itself.
- The current seed was built on 2026-12-21 from the change that added `static def` in
  interfaces and `annotation` declarations. Its SHA-256 is
  `95e0d750fb7f429da1feeb20855b630f6f9aaf526457655367cc2b8cb570a35d`.
- Refresh rarely. Each copy adds a binary to the history. Verify a fresh build
  and both source roots in `BootstrapFixpointSpec` after updating it.

See [docs/design/self-hosting-bootstrap.md](../../docs/design/self-hosting-bootstrap.md).
