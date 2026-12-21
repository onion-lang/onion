# The seed

`onion-seed.jar` is stage 0: a compiler built from this repository and checked in, as
OCaml keeps `boot/ocamlc`. It lets a fresh checkout build with nothing but a JDK. Releases do not
contain it.

It is `onion.jar` with ASM inside, so it runs alone:

```sh
java -jar bootstrap/seed/onion-seed.jar script.on
```

## What it runs

- The first compile of `src/main/onion` and the compile of `src/main/onion-late`
- The build, `build.on`, and the release script, `project/release.on`
- The evolution gate (`.github/scripts/evolution`), the changelog script (`scripts/changelog`),
  the maintainability audit (`scripts/maintainability`) and the docs site generator (`tools/site`)

All of these can use only the syntax and library the seed has.

## Refresh it

Do this when one of those sources needs a feature the seed lacks. Refresh rarely: each copy
adds about 3.5 MB to the history.

1. Add the feature to the compiler, written in syntax the current seed accepts.
2. Run `./build.on update-seed`. It replaces the jar only if the new compiler reproduces
   both Onion source trees byte for byte.
3. Update the checksum below (`sha256sum bootstrap/seed/onion-seed.jar`).
4. Run `./build.on test`, which builds with the new seed.

SHA-256: `4629ede18e5ecf93ef5c3649e9ba976de02098250599d07b2b471dcfb1bcd20a`

See [the bootstrap](../../docs/design/self-hosting-bootstrap.md) for the design.
