# Self-hosting: status and verification

## Status

| Part | Written in |
|---|---|
| Compiler and command-line tools | Onion (`src/main/onion`, `src/main/onion-late`) |
| Build, release, changelog, evolution gate and docs site | Onion scripts, run by the [seed](self-hosting-bootstrap.md) |
| Tests | Onion (`src/test/onion`) |
| Runtime library and `onion-llm` | Onion (`src/main/onion/onion`, `batteries/llm`) |

Scala, Java, sbt and Python sources are gone from the repository. A JDK is the only thing a build needs.

## Verification checklist

Run these in a fresh checkout, with the JDK used in CI.

```sh
./build.on test --language en
./build.on test --language ja
./build.on dist
```

- `test` includes the bootstrap check: the new compiler recompiles both source trees, and the
  class files must match byte for byte. It checks the late tree again with classpath priority on.
- Every build rejects a jar that contains Scala classes.

To check the archive itself, unpack `target/standalone/onion-dist.zip`, then run the distribution
suite against it with a compiler you have built:

```sh
export PATH="$PWD/target/standalone/dist/bin:$PATH"
cd src/test/onion
onionc --warn off -d /tmp/suites src/*.on
CLASSPATH=/tmp/suites ONION_JAVA_OPTS="-Donion.dist.path=/absolute/path/to/unpacked" \
  onion tests/ProjectDistribution_test.on
```

See [the bootstrap guide](self-hosting-bootstrap.md) before refreshing the seed.
