# Building Onion with Onion

The build uses two source trees so that Java and Onion code can call each other.

1. The [seed compiler](../../../bootstrap/seed/README.md) compiles `src/main/onion`
   into the stage 0 classes. Code in this tree can use the Java APIs available to
   the seed.
2. Java compiles against stage 0. This includes the runtime library and the parser
   generated from `grammar/JJOnionParser.jj`.
3. The seed compiles `src/main/onion-late` against this checkout’s Java and early
   Onion classes. The pipeline, type checker, ASM backend and CLI entry points live
   in this tree.
4. The new compiler recompiles `src/main/onion`. The package contains these stage 1
   classes, the late classes and the Java classes.

Both Onion trees must compile with the seed. When you need a new language feature,
first build a compiler that supports it, then refresh the seed with `sbt updateSeed`.
See [the bootstrap](../../../docs/design/self-hosting-bootstrap.md).
Run `sbt 'testOnly *BootstrapFixpointSpec'` to recompile both trees with the resulting
compiler and compare the class files byte for byte.

## Examples from the early source tree

| File | What it is |
|---|---|
| `onion/prelude/Prelude.on` | The prelude: extension methods every program sees |
| `onion/Format.on`, `onion/Stats.on`, `onion/Hash.on`, `onion/Text.on`, `onion/Assert.on`, `onion/OnionMath.on`, `onion/Codec.on`, `onion/Scalars.on`, `onion/Strings.on`, `onion/Rand.on`, `onion/Timing.on`, `onion/Resources.on`, `onion/Csv.on`, `onion/Regex.on`, `onion/Archive.on`, `onion/HttpResource.on`, `onion/ContractViolation.on`, `onion/Residue.on` | Standard-library classes (`module onion`), ported from Java |
| `onion/compiler/parser/OnionScanner.on` | Scanner shared by the handwritten and JavaCC parsers |
| `onion/compiler/parser/SyntaxHintRules.on`, `ControlFlowHintRules.on` | The rules that turn a syntax error into a hint |
| `onion/compiler/contracts/smt/SatSolver.on` | The SAT solver and proof checker behind contract checking |
| `onion/compiler/AST.on`, `onion/compiler/TypedAST.on` | Syntax trees used before and after typing |
| `onion/compiler/ClassTable.on`, `onion/compiler/LocalContext.on` | Class lookup and local environments |
| `onion/Fraction.on`, `onion/Vec2.on` | Example modules |

## Generating the API documentation

The API documentation on the site is generated from these sources with
`oniondoc`:

```sh
sbt assembly
jar=$(ls -t target/out/jvm/scala-*/onion/onion-[0-9]*.jar | head -n 1)
java -cp "$jar" onion.tools.doc.OnionDoc \
  -d docs/api src/main/onion/onion/*.on
```

The rendered pages live under `docs/api/` and are published at
`https://onion-lang.github.io/onion/api/`.
