# stage 0

This directory is the base of the `stage0` sbt project. It has no sources.

The project only resolves the dependencies of the seed, the compiler checked in at
[`../seed/onion-seed.jar`](../seed). The build uses the seed to compile `src/main/onion`
before Java and `src/main/onion-late` against the resulting Onion and Java classes. See
[docs/design/self-hosting-bootstrap.md](../../docs/design/self-hosting-bootstrap.md).
