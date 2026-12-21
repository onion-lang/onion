# Onion-implemented library modules

These modules are written in **Onion itself** (`.on`). The build compiles them twice:

1. **Stage 0**, before Scala and Java: with the seed, the compiler checked in at
   `bootstrap/seed/onion-seed.jar`. Java and Scala compile against these class files.
2. **Stage 1**, after: with the compiler just built. These class files ship in `onion.jar`.

So a source here may only use what the seed can compile, and may only call the Java
library methods the seed has (stage 0 sees the seed's `onion.jar`, not this checkout's Java).
If stage 0 fails on a new feature or fix, write the older form or refresh the seed
(`sbt updateSeed`)
([the bootstrap](../../../docs/design/self-hosting-bootstrap.md)).

| File | What it is |
|---|---|
| `onion/prelude/Prelude.on` | The prelude: extension methods every program sees |
| `onion/Format.on`, `onion/Stats.on`, `onion/Hash.on`, `onion/Text.on`, `onion/Assert.on`, `onion/OnionMath.on`, `onion/Codec.on`, `onion/Scalars.on`, `onion/Strings.on`, `onion/Rand.on`, `onion/Timing.on`, `onion/Resources.on`, `onion/Csv.on`, `onion/Regex.on`, `onion/Archive.on`, `onion/HttpResource.on`, `onion/ContractViolation.on`, `onion/Residue.on` | Standard-library classes (`module onion`), ported from Java |
| `onion/compiler/parser/OnionScanner.on` | The compiler's scanner: source text to tokens. Stage 0 builds it, and the stage 1 step runs that build once |
| `onion/compiler/parser/SyntaxHintRules.on`, `ControlFlowHintRules.on` | The rules that turn a syntax error into a hint |
| `onion/compiler/contracts/smt/SatSolver.on` | The SAT solver and proof checker behind contract checking |
| `onion/compiler/Modifier.on`, `StaticImportItem.on`, `StaticImportList.on`, `onion/compiler/toolbox/*.on` | Small compiler parts with no Scala types in their signatures; Scala calls them like Java classes |
| `onion/Fraction.on`, `onion/Vec2.on` | Example modules |

A compiler part that needs this build's own Scala or Java classes lives next door, in
`src/main/onion-late/`: stage 1 compiles it last, so it may use the whole current
language. The handwritten parser (`onion/compiler/parser/OnionFastParser.on`) is the
first one.

Porting more of the standard library is tracked in
[docs/design/self-hosting.md](../../../docs/design/self-hosting.md).

The API documentation on the site is generated from these sources with
`oniondoc`:

```sh
java -cp target/scala-3.3.7/onion-*.jar onion.tools.doc.OnionDoc \
  -d docs/api src/main/onion/onion/*.on
```

The rendered pages live under `docs/api/` and are published at
`https://onion-lang.github.io/onion/api/`.
