# Building Onion with Onion

The build uses two source trees. The seed must know the types in the first before it can
compile the second.

1. The [seed compiler](../../../bootstrap/seed/README.md) compiles `src/main/onion`
   into the stage 0 classes. The runtime and standard library live in this tree.
2. The seed compiles `src/main/onion-late` against this checkout’s early classes. The
   pipeline, type checker, ASM backend and CLI entry points live in this tree.
3. The compiler that results recompiles both trees. The package contains only these
   classes, so a change to the generated code needs no new seed.

Both Onion trees must compile with the seed. When you need a new language feature,
first build a compiler that supports it, then refresh the seed with `./build.on update-seed`.
See [the bootstrap](../../../docs/design/self-hosting-bootstrap.md).
Run `./build.on test-bootstrap` to recompile both trees with the resulting
compiler and compare the class files byte for byte.

## Examples from the early source tree

| File | What it is |
|---|---|
| `onion/prelude/Prelude.on` | The prelude: extension methods every program sees |
| `onion/*.on` | The runtime and standard library (`module onion`): `IO`, `Option`, `Json`, `Http`, ... |
| `onion/Function0.on` to `Function10.on`, `onion/runtime/` | What compiled programs call: function types, boxes for captured variables |
| `onion/compiler/parser/OnionScanner.on` | The scanner behind the parser and the tools |
| `onion/compiler/parser/SyntaxHintRules.on`, `ControlFlowHintRules.on` | The rules that turn a syntax error into a hint |
| `onion/compiler/contracts/smt/SatSolver.on` | The SAT solver and proof checker behind contract checking |
| `onion/compiler/AST.on`, `onion/compiler/TypedAST.on` | Syntax trees used before and after typing |
| `onion/compiler/ClassTable.on`, `onion/compiler/LocalContext.on` | Class lookup and local environments |
| `onion/Fraction.on`, `onion/Vec2.on` | Example modules |

## Generating the API documentation

The API documentation on the site is generated from these sources with
`oniondoc`:

```sh
./build.on build
java -cp target/standalone/dist/onion.jar onion.tools.doc.OnionDoc \
  -d docs/api src/main/onion/onion/*.on
```

The rendered pages live under `docs/api/` and are published at
`https://onion-lang.github.io/onion/api/`.
