# stage 0

This directory is the base of the `stage0` sbt project. It has no sources.

The project only resolves the released Onion compiler that `build.sbt` pins
(`stage0Version`). The build uses that compiler to compile `src/main/onion` before Scala
and Java are compiled. See [docs/design/self-hosting-bootstrap.md](../../docs/design/self-hosting-bootstrap.md).
