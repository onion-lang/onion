# Onion-implemented library modules

These modules are written in **Onion itself** (`.on`). The build compiles them with the
compiler it has just built and ships the class files in `onion.jar`.

| File | What it is |
|---|---|
| `onion/prelude/Prelude.on` | The prelude: extension methods every program sees |
| `onion/Format.on`, `onion/Stats.on`, `onion/Hash.on`, `onion/Text.on`, `onion/Assert.on`, `onion/OnionMath.on` | Standard-library classes (`module onion`), ported from Java |
| `onion/Fraction.on`, `onion/Vec2.on` | Example modules |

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
