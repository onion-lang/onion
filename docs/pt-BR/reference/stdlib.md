<!-- en: 1e31a587ce -->
# Biblioteca padrão

A biblioteca padrão do Onion reúne módulos e interfaces embutidos para as tarefas comuns.

<!-- en: 6d70a9d8c0 -->
## Os módulos em resumo

| Área | Módulos |
|------|---------|
| **E/S e sistema** | `IO` (console), `Files` (arquivos e caminhos), `FileResource` (o literal `file"…"`), `Resources` (os literais `file"…"`/`http"…"`/`re"…"` como funções comuns), `System`, `Proc` (subprocessos), `Args` (linha de comando), `Cli` (suporte em execução da CLI automática) |
| **Rede** | `Http` (cliente HTTP), `Url` (endereços, parte por parte), `HttpResource` (o literal `http"…"`), `Net` (sockets TCP), `Server` (servidor HTTP), `WebApi` (API JSON com tipos para um aplicativo de página única), `Sessions` (quem está conectado), `RateLimit` (com que frequência algo pode ser tentado) |
| **Armazenamento de dados** | `Db` (SQL sobre JDBC) |
| **Arquivos compactados** | `Archive` (zip, gzip) |
| **Concorrência** | `Future`, `Concurrent` (pools, trabalho repetido, contadores, travas, canais) |
| **Coleções** | [métodos das coleções](#collection-methods) (map/filter/fold, chunked/windowed, sumBy/maxBy), [métodos de `Iterable`](#iterable-methods), [métodos de `Map`](#map-methods), [métodos de `Set`](#set-methods), `Range` (o tipo dos literais `a..b`/`a..<b`), `Pair` (dois valores, cada um com seu tipo) |
| **Texto** | `Strings` (maiúsculas, divisão, preenchimento, leitura), `Text` (quebra de linha/recuo/tabelas), `Regex` |
| **Números** | [métodos dos números](#number-methods) (`n.abs()`, `d.round(2)`), `Math`, `OnionMath` (trigonometria hiperbólica, `clamp`, `hypot`), `Stats` (soma/média/mediana/desvio padrão), `Format` (separador de milhares, bytes, durações) |
| **Formatos de dados** | `Json`, `Yaml`, `Toml`, `Xml`, `Csv`, `Config` (configuração com caminhos separados por pontos) |
| **Codificação** | `Codec` (base64/hex/url), `Hash` (md5/sha256/…) |
| **Funcional** | `Option`, `Result`, `Future`, `Outcome` + `Defect` (leitura de dados externos) |
| **Posições** | `Origin` (de onde veio um valor, no texto do qual foi lido) |
| **Fronteiras** | `Shape` + `Shapes` (texto <-> valor com tipo), `Scalars`, `Lossless` + `Residue` (uma lente sobre um shape sem perdas, que preserva o texto ao regravá-lo) |
| **Datas e aleatoriedade** | `DateTime`, `Rand` (choice/shuffle/sample/uuid) |
| **Testes e medição de tempo** | `Assert`, `Timing` |
| **Logs** | `Log` (níveis, horários, linhas de texto ou JSON) |

A maioria das funções também pode ser encadeada como método, não só chamada como `Module::`: coleções (`list.filter { ... }.map { ... }`, `m.mapValues { ... }`), strings (`"s".capitalize()`), hashes e codificação (`"pw".sha256()`, `"x".base64Encode()`), layout de texto (`text.wrap(40)`), cálculos sobre listas de números (`nums.sum()`, `nums.average()`) e formatação de números (`(1536L).bytes()`, `(21L).ordinal()`).

<!-- en: 2bafa4604c -->
## Módulo IO

Entrada e saída pelo console.

A entrada padrão é decodificada como UTF-8 quando é um pipe ou um arquivo, em qualquer JDK; um console do Windows é decodificado com sua própria página de códigos (veja [Codificação do console](../getting-started/installation.md#console-encoding-windows)).

<!-- en: 39ad26599b -->
### IO::println

Escreve uma linha na saída padrão:

```onion
IO::println("Hello, World!")
IO::println("Value: " + value)
IO::println()                          // an empty line
```

<!-- en: 7369e3ff67 -->
### IO::print

Escreve sem quebra de linha:

```onion
IO::print("Enter name: ")
val name: String = IO::readln()
```

<!-- en: 25a8c9f1e5 -->
### IO::readln

Lê uma linha digitada pelo usuário:

```onion
val name: String = IO::readln("What's your name? ")
IO::println("Hello, " + name)
```

`IO::input(prompt)` é a mesma operação com outro nome; `readln(prompt)` é implementada com ela:

```onion
val name: String = IO::input("What's your name? ")
```

<!-- en: 3b065dfa09 -->
### IO::readLine

Lê uma linha da entrada padrão, ou `null` no fim da entrada. `IO::readln()` (sem mensagem) é um alias:

```onion
val line: String? = IO::readLine()
```

<!-- en: 2420f4df18 -->
### IO::readAll

Lê todo o restante da entrada padrão como uma única string:

```onion
val everything: String = IO::readAll()
```

<!-- en: 996f79017c -->
### Saída formatada

```onion
IO::printf("%s is %d\n", "age", 30)
val s: String = IO::format("%.2f", 3.14159)
```

<!-- en: 5370d55985 -->
### Saída de erros (stderr)

```onion
IO::eprint("warning: ")
IO::eprintln("disk almost full")
IO::eprintf("failed after %d retries\n", 3)
```

<!-- en: fbb924f535 -->
### Entrada com tipos

Lê uma linha e a converte para o tipo indicado; lança uma exceção se a entrada for inválida. Cada função tem uma sobrecarga que antes mostra uma mensagem:

```onion
val age: Int = IO::readInt("Age: ")
val price: Long = IO::readLong("Price: ")
val ratio: Double = IO::readDouble("Ratio: ")
val ok: Boolean = IO::readBoolean("Continue? ")  // accepts true/yes/1, false/no/0
```

<!-- en: 11de23a8dc -->
### Entrada segura

Como as funções acima, mas devolvem `null` em vez de lançar uma exceção quando a entrada é inválida ou termina:

```onion
val n: Int? = IO::tryReadInt("N: ")
val d: Double? = IO::tryReadDouble("D: ")
val l: Long? = IO::tryReadLong("L: ")
```

<!-- en: 07a1cb0ca9 -->
### E/S por linhas

```onion
val lines: List[String] = IO::readLines()  // reads until end of input
IO::eachLine { line -> IO::println(line) } // applies a callback to each remaining line
IO::printLines(["a", "b", "c"])            // one item per line
IO::printAll("a", "b", "c")                // varargs form of printLines
```

<!-- en: d34c4c4667 -->
### Utilitários

```onion
IO::flush()    // flushes standard output
IO::newline()  // prints a blank line
IO::clear()    // clears the terminal screen (ANSI escape codes)
```

<!-- en: 3ab4d7333a -->
## Módulo System

Acesso a operações do sistema pela classe `System` do Java.

<!-- en: 22479f92d5 -->
### System::out

Fluxo de saída padrão:

```onion
System::out.println("Direct system output")
System::out.print("No newline")
```

<!-- en: 0382e99349 -->
### System::in

Fluxo de entrada padrão:

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)
```

<!-- en: d7aee0d3a2 -->
### System::currentTimeMillis

Obtém a hora atual em milissegundos:

```onion
val time: Long = System::currentTimeMillis()
IO::println("Current time: " + time)
```

<!-- en: 0aec2e9e43 -->
### System::getProperty

Obtém propriedades do sistema:

```onion
val os: String = System::getProperty("os.name")
val user: String = System::getProperty("user.name")
val home: String = System::getProperty("user.home")
```

<!-- en: 9be5228b6f -->
### System::exit

Encerra o programa:

```onion
System::exit(0)  // Success
System::exit(1)  // Error
```

<!-- en: 3574ea9dc5 -->
## Módulo Math

Operações matemáticas pela classe `Math` do Java.

<!-- en: b89dd99611 -->
### Math::random

Gera um número aleatório entre 0.0 e 1.0:

```onion
val r: Double = Math::random()
val randomInt: Int = (Math::random() * 100) as Int
```

<!-- en: 9f62a0c5e7 -->
### Math::sqrt

Raiz quadrada:

```onion
val result: Double = Math::sqrt(16.0)  // 4.0
```

<!-- en: 57f8e9631d -->
### Math::pow

Potência:

```onion
val result: Double = Math::pow(2.0, 3.0)  // 8.0
```

<!-- en: 2829065d3a -->
### Math::abs

Valor absoluto:

```onion
val abs1: Int = Math::abs(-10)     // 10
val abs2: Double = Math::abs(-3.14)  // 3.14
```

<!-- en: 26e83fdde1 -->
### Math::max / Math::min

Máximo e mínimo:

```onion
val max: Int = Math::max(10, 20)    // 20
val min: Int = Math::min(10, 20)    // 10
```

<!-- en: ba671f31a5 -->
### Math::floor / Math::ceil / Math::round

Funções de arredondamento:

```onion
val floor: Double = Math::floor(3.7)  // 3.0
val ceil: Double = Math::ceil(3.2)    // 4.0
val round: Long = Math::round(3.5)    // 4
```

<!-- en: 6efee13ef6 -->
### Math::sin / Math::cos / Math::tan

Funções trigonométricas (radianos):

```onion
val sine: Double = Math::sin(Math::PI / 2)    // 1.0
val cosine: Double = Math::cos(0.0)           // 1.0
val tangent: Double = Math::tan(Math::PI / 4) // 1.0
```

<!-- en: 8c5fb05fb7 -->
### Constantes de Math

```onion
val pi: Double = Math::PI       // 3.14159...
val e: Double = Math::E         // 2.71828...
```

<!-- en: 4512678e15 -->
## Métodos dos números {: #number-methods }

`Int`, `Long` e `Double` oferecem a aritmética comum como métodos, então dá para encadear.

```onion
(-3).abs()              // 3
10.max(3)               // 10, also min
120.clamp(0, 100)       // 100, the nearest value of the range
2.pow(10)               // 1024, an Int
255.toRadix(16)         // "ff"
2.345.round(2)          // 2.35, a half away from zero
2.5.round()             // 3, a Long
2.0.sqrt()              // 1.4142135623730951, also floor, ceil, pow
2.9.toInt()             // 2, also toLong, toDouble
```

- `abs` e `pow` de um `Int` ou `Long` lançam `ArithmeticException` quando o resultado não cabe.
- `min` e `max` entre dois tipos dão o mais amplo: `5.max(2.5)` é um `Double`.
- `-3.abs()` é `-(3.abs())`. Coloque um literal negativo entre parênteses.
- `toInt` e `toLong` descartam a parte fracionária e lançam `ArithmeticException` quando o tipo não comporta o valor. `(n as Int)` nunca lança uma exceção: dá o valor mais próximo ou o resultado do estouro.
- Para dinheiro, use `BigDecimal`: `round(2)` ainda dá um `Double` binário.

<!-- en: dc00fb8fd5 -->
## Módulo OnionMath

Um módulo numérico de `onion.*`, distinto do `Math` do JDK, com trigonometria hiperbólica, arredondamento e limites seguros e um `Double` aleatório. Para um `Int` aleatório em um intervalo, use `Rand::nextInt(min, max)`. Ele é importado por padrão como o resto da biblioteca padrão, então não é preciso uma importação explícita.

<!-- en: c582da3262 -->
### OnionMath::sin / OnionMath::cos / OnionMath::tan / OnionMath::asin / OnionMath::acos / OnionMath::atan / OnionMath::atan2

Funções trigonométricas e suas inversas (radianos):

```onion
val sine: Double = OnionMath::sin(OnionMath::PI / 2)     // 1.0
val angle: Double = OnionMath::atan2(1.0, 1.0)           // pi/4
```

<!-- en: ffb5ceb401 -->
### OnionMath::sinh / OnionMath::cosh / OnionMath::tanh

Funções hiperbólicas:

```onion
val h: Double = OnionMath::sinh(1.0)
```

<!-- en: 535e2ac67c -->
### OnionMath::exp / OnionMath::log / OnionMath::log10

Exponencial e logaritmos:

```onion
val e2: Double = OnionMath::exp(1.0)     // e
val l: Double = OnionMath::log(OnionMath::E)   // 1.0
val l10: Double = OnionMath::log10(100.0)      // 2.0
```

<!-- en: 5daa5fdadd -->
### OnionMath::pow / OnionMath::sqrt / OnionMath::cbrt

Potências e raízes:

```onion
val cube: Double = OnionMath::pow(2.0, 3.0)  // 8.0
val root: Double = OnionMath::sqrt(16.0)     // 4.0
val croot: Double = OnionMath::cbrt(27.0)    // 3.0
```

<!-- en: 823bd1e65e -->
### OnionMath::abs / OnionMath::absFloat / OnionMath::absInt / OnionMath::absLong

Valor absoluto, por tipo primitivo:

```onion
val a1: Double = OnionMath::abs(-3.14)
val a2: Int = OnionMath::absInt(-10)      // 10
val a3: Long = OnionMath::absLong(-10L)   // 10
```

<!-- en: 49afda629a -->
### OnionMath::min / OnionMath::minInt / OnionMath::minLong / OnionMath::max / OnionMath::maxInt / OnionMath::maxLong

Mínimo e máximo, por tipo primitivo:

```onion
val lo: Int = OnionMath::minInt(10, 20)   // 10
val hi: Int = OnionMath::maxInt(10, 20)   // 20
```

<!-- en: b06231bf12 -->
### OnionMath::floor / OnionMath::ceil / OnionMath::round / OnionMath::roundFloat

Funções de arredondamento:

```onion
val f: Double = OnionMath::floor(3.7)     // 3.0
val c: Double = OnionMath::ceil(3.2)      // 4.0
val r: Long = OnionMath::round(3.5)       // 4
val rf: Int = OnionMath::roundFloat(3.5f) // 4
```

<!-- en: 688d0a61ab -->
### OnionMath::random

Um `Double` aleatório, que o verificador de efeitos registra como efeito `Rand`. Para um `Int` aleatório em um intervalo, use `Rand::nextInt(min, max)` (abaixo); seu `max` fica de fora.

```onion
val r: Double = OnionMath::random()          // [0.0, 1.0)
val n: Int = Rand::nextInt(1, 11)            // 1 to 10
```

<!-- en: 09882c8a58 -->
### OnionMath::signum / OnionMath::signumFloat

Sinal de um número (`-1.0`, `0.0` ou `1.0`):

```onion
val s: Double = OnionMath::signum(-5.0)   // -1.0
```

<!-- en: d6ff0e3f1b -->
### OnionMath::toRadians / OnionMath::toDegrees

Conversão de unidades de ângulo:

```onion
val rad: Double = OnionMath::toRadians(180.0)  // pi
val deg: Double = OnionMath::toDegrees(OnionMath::PI)  // 180.0
```

<!-- en: e6af130688 -->
### OnionMath::clamp / OnionMath::clampInt

Limita um valor a um intervalo:

```onion
val c1: Double = OnionMath::clamp(15.0, 0.0, 10.0)  // 10.0
val c2: Int = OnionMath::clampInt(-5, 0, 10)        // 0
```

Limites invertidos (`min > max`) lançam `IllegalArgumentException`.

<!-- en: deff618c53 -->
### OnionMath::hypot

Hipotenusa sem estouro intermediário, para cima ou para baixo:

```onion
val h: Double = OnionMath::hypot(3.0, 4.0)  // 5.0
```

<!-- en: 7281490c57 -->
### Constantes de OnionMath

```onion
val pi: Double = OnionMath::PI  // 3.14159...
val e: Double = OnionMath::E    // 2.71828...
```

<!-- en: 2902c252b1 todo -->
## Origin

Where a value came from, in the text it was read out of — the runtime counterpart to the compiler's own source locations. A parser that knows it failed on line 12 can say so, instead of returning a bare `null`.

`source` is free-form: a file path, a URL, `"<stdin>"`, `"<literal>"`. Line and column are 1-based. A column of `0` means the position is known only to the line, which is what a line-oriented parser can honestly report.

```onion
import { onion.Origin; }

val o = Origin::at("access.log", 12, 5)
println(o.describe())          // access.log:12:5

val lineOnly = Origin::atLine("data.json", 4)
println(lineOnly.describe())   // data.json:4
println(lineOnly.hasColumn())  // false
```

<!-- en: b882656f32 todo -->
### Origin::at / Origin::atLine / Origin::spanning

`at(source, line, column)` spans a single character; `atLine(source, line)` records a line with no column; `spanning(source, line, column, span)` covers `span` characters.

<!-- en: 3380ebb6b3 todo -->
### origin.onLine / origin.inSource

Parsing a document line by line means each sub-parse reports positions relative to its own line. `onLine` lifts one back into the whole document; `inSource` retargets it.

```onion
Origin::at("log.txt", 1, 3).onLine(40).describe()   // log.txt:40:3
```

<!-- en: c4a7bd078d todo -->
### origin.describe

`file:line:column`, or `file:line` when only the line is known — the form every compiler and editor already knows how to parse. `toString` returns the same.

<!-- en: 5cbb1dbc18 -->
## Pair

`onion.Pair[A, B]` é um registro de dois valores, cada um com seu tipo: `record Pair[A, B](first: A, second: B)`. `xs.zip(ys)` dá uma lista deles.

```onion
def minMax(xs: List[Int]): Pair[Int, Int] = new Pair(xs.min(), xs.max())

val (low, high) = minMax([3, 1, 2])
println(high - low)                              // 2

foreach (name, age) in ["Ann", "Bob"].zip([30, 25]) {
  println(name + " " + (age + 1))                // Ann 31, Bob 26
}
```

Quando os dois valores têm um significado próprio, declare um registro que dê nome a eles.

<!-- en: 9db94cb914 todo -->
## Outcome and Defect

The result of reading external data: either a value, or **every** reason it could not be read. `Defect` is one thing that was wrong; `Outcome[T]` is a value or a list of them. `isOk()`/`isBad()` say which case it is.

A `Defect` answers three questions a caller actually has — where in the text (`origin`, which may be absent), where in the value (`path`), and what was expected against what was found. `hasOrigin()` says whether a position is known at all, before `origin()` is read.

```onion
import { onion.Outcome; onion.Defect; onion.Origin; }

val d = Defect::at(Origin::atLine("config.json", 4), "port", "Int", "\"http\"")
println(d.describe())     // config.json:4: port: expected Int, found "http"
println(d.hasOrigin())    // true -- it knows where in config.json

val missing = Defect::of("name", "String", "absent")
println(missing.describe())     // name: expected String, found absent
println(missing.hasOrigin())    // false -- a missing key has no position to point at
```

<!-- en: a36b02bfc6 todo -->
### Why not Result?

Because of `zip`. `Result` is monadic: `bind` short-circuits, so the first bad field hides the rest. A record with three malformed fields should report three defects in one pass.

```
Ok(f)   zip Ok(x)   = Ok(f(x))
Bad(d1) zip Ok(_)   = Bad(d1)
Ok(_)   zip Bad(d2) = Bad(d2)
Bad(d1) zip Bad(d2) = Bad(d1 ++ d2)     <- the reason this type exists
```

```onion
val a: Outcome[JInteger] = Outcome::bad(Defect::of("x", "Int", "p"))
val b: Outcome[JInteger] = Outcome::bad(Defect::of("y", "Int", "q"))
println(a.zip(b) { p, q -> p + q }.defects().size)   // 2, not 1
```

`bind` still short-circuits, because it must — the second computation may depend on the first's value. Both are available, and `do[Outcome]` uses `bind`.

<!-- en: 08e88dbb0d todo -->
### Reading many values

`all` is all-or-nothing and accumulates every defect. When a partial result is still worth having — a log file where the good lines matter — `values` and `defects` keep both.

```onion
val os: List[Outcome[JInteger]] =
  [Outcome::ok(1), Outcome::bad(Defect::of("a", "Int", "x")), Outcome::ok(3)]

println(Outcome::values(os).size)    // 2
println(Outcome::defects(os).size)   // 1
println(Outcome::all(os).isOk())     // false
```

<!-- en: aeb6d47b07 todo -->
### Positioning a nested or per-line read

`under` prefixes every defect's path; `onLine` lifts positions reported relative to one line back into the whole document.

```onion
o.under("address")     // "city" becomes "address.city"
o.onLine(40)           // a defect at line 1 of a fragment becomes line 40 of the file
```

<!-- en: 1799bb1174 todo -->
## Shape

A partial, potentially bidirectional correspondence between external text and a typed value. `Shape[T]` reads text into a `T` and — when the correspondence is invertible — renders one back.

```onion
import { onion.Shape; onion.Shapes; onion.Outcome; }

val r = pointShape.parse("3,4")
if r.isOk() { println(r.get()) }
println(pointShape.print(pt))
```

<!-- en: 13bc7d3630 todo -->
### Two laws, deliberately kept apart

```
L1  round-trip      parse(print(v)) == Ok(v)     guaranteed wherever print exists
L2  normalization   print(parse(t)) == t         false in general
```

L2 fails for ordinary reasons — `"007"` is a perfectly good `Int` that prints back as `"7"`. A shape satisfying L2 as well is *lossless*, which is rare and is what a lens needs. Most shapes are L1-only, and saying which is the difference between a reversible language and one that claims to be.

<!-- en: 9ff4141b6b todo -->
### canPrint

Not every shape can render. A regex with a `\s+` separator has no unique rendering, so the shape is read-only and `canPrint()` says so before `print` is called — rather than the method silently not existing.

<!-- en: 11eab25cc6 todo -->
### printable

`printable(v)` says whether a value is one the shape can print and read back. The round-trip L1 holds on this domain, not on every value of `T`: a fixed-width shape cannot print a name longer than its column. The default admits every value; override it to state a narrower domain. The build samples values and checks `parse(print(v)) == Ok(v)` for each one `printable` admits; a value that does not come back is **E0114**.

<!-- en: 8acdae80fc todo -->
### describe

`describe()` names what a shape reads, for use in diagnostics — `re"\d+-\d+"` for a regex shape, for instance. It is what an `UnsupportedOperationException` from `print` or `printLossless` quotes to say *which* shape refused, since "this shape is not invertible" is useless on its own.

<!-- en: fd5971dd59 todo -->
### Component failures accumulate

Reading two `Int` components out of `"abc,def"` reports **two** defects, not the first one. That is what `Outcome`'s accumulating `zip` is for.

<!-- en: f11ebf51f7 todo -->
### Lossless shapes and lenses

A shape that also satisfies L2 is *lossless* — `isLossless()` says so, and `parseLossless(text[, origin])` reads a `Lossless[T]` instead of a plain `T`: the value plus the `Residue` of everything around it (comments, spacing, key order, original value spellings). `printLossless(value, residue)` renders back through that residue — unchanged parts reproduce byte for byte, and only deliberately changed values re-render. `Residue` is opaque; hand it back only to the shape that produced it.

`file(p).readLossless(shape)` gives the shape the text without a leading byte order mark (BOM), as `read(shape)` does. `render()` puts the mark back, so the round trip stays byte for byte for every lossless shape, yours included.

`Lossless[T]` is the lens itself: `value()`/`residue()` read the pair, `withValue(v)` swaps the value while keeping the residue, and `edit { v -> ... }` focuses an update. `render()` reassembles the text:

```onion
val r   = file"app.conf".readLossless(configShape).get()
val out = r.edit { v -> v.copy(port = 9090) }.render()
// diff app.conf out  ->  one changed line
```

`Shapes::regex` and `Shapes::json` build the shapes behind `shape name = re"..."` / `shape name = json`, and `Shapes::config` and `Shapes::yaml` build the lossless shapes behind `shape name = config` / `shape name = yaml` -- all four for when you want the `Shape[T]` value directly instead of the sugar.

A `config` text has one `key = value` a line:

- The first `=` splits the line. Spacing around it is free, and a blank line is ignored.
- A line that starts with `#` is a comment. There is no comment after a value: `host = a.com  # main` reads `host` as `"a.com  # main"`.
- A value is trimmed. Double quotes keep the spaces: `name = "  padded  "`. Inside them only `\"` and `\\` are escapes, so `\n` stays two characters.
- `print` puts quotes around a text only when it is padded or starts with `"`.
- A quoted value with no closing `"`, or with a bare `"` inside, is a `Defect`.

<!-- en: c3d6aab479 todo -->
### Structured JSON and JSON Schema

A json shape's components may also be an enum, a `java.time` value, `BigDecimal`, `BigInteger`, `UUID`, `URI`, a nested record that declares a json shape, `List[T]` and `Map[String, T]` of these, and `T?` of any of these (the key may be absent or `null`); a defect inside a structure carries its path (`actions[2].owner`). `Shapes::json(names, tags, nested, build, explode)` is the overload behind that: the tags take `List[K]`, `Map[K]`, `Nested`, a trailing `?` and, for a component with a default, a trailing `=` (see `Shapes::isMissing(part)`), and `nested` holds a `Function0` returning the nested shape for each `Nested` component (`null` for the others). `Shapes::ofClass(type)` is that shape for a class: the one it declares, or a built-in one for an enum, a date and the like.

`hasJsonSchema()` answers whether a shape can describe what it reads as a JSON Schema — true only for a json shape. `jsonSchema()` returns that schema as JSON text: an `object` with one property per component, `required` listing every non-nullable one without a default, and `additionalProperties: false`, recursing into arrays and nested objects — the form an LLM's structured-output mode takes:

```onion
val schema = Json::parse(summaryShape.jsonSchema())   // embed in a request body
```

Any other shape's `jsonSchema()` throws `UnsupportedOperationException`, as does a recursive record's, which has no finite inline schema.

`describe(component, text)` returns a shape whose JSON Schema carries `text` as `component`'s `"description"`; parsing, printing and every other component are unchanged, and calls chain (`s.describe("owner", "...").describe("task", "...")`). It throws the same `UnsupportedOperationException` as `jsonSchema()` when `hasJsonSchema()` is false, and `IllegalArgumentException` for a component the shape does not have (RFC #1960, option 3).

<!-- en: c960135633 todo -->
### Combinators

- `eachLine(text[, origin])` — one `Outcome[T]` per line, keeping both the lines that read and the defects of the ones that didn't (`Outcome::values`/`Outcome::defects` split them apart). Use this over `lines()` when a partial result is meaningful, as in a log file where most lines parse.
- `lines()` — a `Shape[List[T]]` reading one value per line, all or nothing.
- `sepBy(separator)` — a `Shape[List[T]]` split on a literal separator, all or nothing.
- `list()` — a `Shape[List[T]]` over a JSON array, for a JSON shape only.
- `xmap(forward, backward)` — transports a shape along an isomorphism; both directions are required so `print` isn't silently destroyed.
- `orElse(other)` — this shape, or `other` when it doesn't read; reports both shapes' defects when neither does. Prints with this shape.

<!-- en: 97d4cc3915 todo -->
## Scalars Module

Strict scalar parsing for boundary derivations, used by `record ... from re"..."`/`shape` generated code (and callable directly) wherever the JDK's own parser is too lenient to serve as one.

<!-- en: 61ef91f83b todo -->
### Why not `Boolean::parseBoolean`?

Every `java.lang.X.parseX` rejects malformed input by throwing — except `Boolean::parseBoolean`, which maps everything that isn't `"true"` to `false`. That is the one failure mode a parser must never have: `"maybe"`, `"yes"` and `"1"` would all silently become `false` with nothing to indicate the data was wrong.

```onion
Scalars::toBoolean("TRUE")     // true
Scalars::toBoolean("false")    // false
Scalars::toBoolean("yes")      // throws IllegalArgumentException
Scalars::isBoolean("yes")      // false -- check before you call toBoolean
```

`toBoolean` throws `IllegalArgumentException`, the supertype of the `NumberFormatException` the numeric parsers throw, so a derivation catches both the same way.

<!-- en: 09dd7f2719 todo -->
### Scalars::read

Reads `text` as the scalar kind named by `tag` (one of `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`), reporting a positioned `Defect` rather than throwing.

```onion
import { onion.Scalars; onion.Outcome; }

val port: Outcome[Object] = Scalars::read("Int", "8080", null, "port")
println(port.get())                                    // 8080

val bad: Outcome[Object] = Scalars::read("Int", "http", null, "port")
println(bad.defects().get(0).describe())                // port: expected Int, found http
```

`origin` (an `Origin` or `null`) positions the defect in the source text; `path` names where in the value being built this field belongs.

<!-- en: d617987b85 todo -->
### Scalars::coerce

Coerces an already-parsed document value (from `Json`/`Yaml`/...) to the scalar kind named by `tag`. Unlike `read`, the value arrives typed — a JSON number is already a `Number`, so this narrows rather than parses; a value of the wrong shape entirely (a string where an `Int` was required) is a defect, not a silent `null`.

```onion
Scalars::coerce("Int", 8080, null, "port")        // Outcome::ok(8080)
Scalars::coerce("Int", "8080", null, "port")      // Outcome::ok(8080) -- numeric string still parses
Scalars::coerce("Int", [1, 2], null, "port")      // a defect: expected Int, found an array
```

Both `read` and `coerce` speak the same tag vocabulary as the compiler's own scalar conversion table, so a `shape`/`from re"..."` derivation and hand-written code using `Scalars` directly report defects the same way.

<!-- en: fb4e7c0cc6 todo -->
### Scalars::isStrictDecimal and Scalars::integral

The two checks `read` and `coerce` are built on.

```onion
Scalars::isStrictDecimal("1.5e3")   // true: sign, digits, fraction, exponent
Scalars::isStrictDecimal("NaN")     // false, like "Infinity", "1.5f" and "0x1p3"
Scalars::integral(42, 0L, 255L)     // 42
Scalars::integral(42.5, 0L, 255L)   // null: not a whole number
Scalars::integral(300, 0L, 255L)    // null: outside the range
```

- `isStrictDecimal(text)`: true for a plain decimal or scientific-notation number. `null` is false.
- `integral(n, min, max)`: `n` as a `Long` when it is a whole number within `[min, max]`, else `null`. A number never wraps or truncates into a different one.

<!-- en: 799dd66e80 todo -->
## Function Interfaces

Built-in function types for lambdas and closures. Write them as arrows: `Int -> Int`, `(Int, Int) -> Int`, `() -> Int`, and `(Int -> Int)?` for a nullable one. They are the interfaces `onion.Function0` to `Function10` that Java sees. You can call a value with `f(args)` as a shorthand for `f.call(args)`.

<!-- en: 4f105d636d todo -->
### Function0

Function with no parameters:

```onion
val func: () -> Int = () -> { return 42; }
val result: Int = func()
```

<!-- en: c262a3065c todo -->
### Function1

Function with one parameter:

```onion
val double: Int -> Int = (x: Int) -> { return x * 2; }
val result: Int = double(5)
```

<!-- en: cfe8a39d0b todo -->
### Function2

Function with two parameters:

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val result: Int = add(3, 7)
```

<!-- en: ca6227d2c9 todo -->
### Function3 through Function10

Functions with 3 to 10 parameters follow the same pattern.

<!-- en: 2ca7db7426 todo -->
## Wrapper Classes

Java wrapper classes for primitives (accessed with `J` prefix in some contexts).

<!-- en: 59ee7071bd todo -->
### JInteger

Integer operations:

```onion
val i: Int = JInteger::parseInt("42")
val s: String = JInteger::toString(42)
val max: Int = JInteger::MAX_VALUE
val min: Int = JInteger::MIN_VALUE
```

<!-- en: 2b119dbffa todo -->
### JLong

Long operations:

```onion
val l: Long = JLong::parseLong("1234567890")
val s: String = JLong::toString(1234567890L)
```

<!-- en: 0ac454b1e9 todo -->
### JDouble

Double operations:

```onion
val d: Double = JDouble::parseDouble("3.14")
val s: String = JDouble::toString(3.14)
```

<!-- en: 99c111638e todo -->
### JBoolean

Boolean operations:

```onion
val b: Boolean = JBoolean::parseBoolean("true")
val s: String = JBoolean::toString(true)
```

<!-- en: 019b45d330 todo -->
## Common Java Classes

Frequently used Java standard library classes.

<!-- en: cd55abbab6 todo -->
### String

String operations (automatically available):

```onion
val text: String = "Hello, World!"
val upper: String = text.toUpperCase()
val lower: String = text.toLowerCase()
val length: Int = text.length()
val sub: String = text.substring(0, 5)
val contains: Boolean = text.contains("World")
val starts: Boolean = text.startsWith("Hello")
val ends: Boolean = text.endsWith("!")
val first: Char = text[0]            // the character at an index
foreach c in text { print(c) }       // walks the characters
```

<!-- en: d88112b478 todo -->
### StringBuilder

Efficient string building:

```onion
import { java.lang.StringBuilder; }

val builder: StringBuilder = new StringBuilder()
builder.append("Hello")
builder.append(" ")
builder.append("World")
val result: String = builder.toString()
```

<!-- en: 58f7c59c99 todo -->
### ArrayList

Dynamic arrays:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]
list.add("First")
list << "Second"  // Using << operator
val size: Int = list.size()
val item: Object = list.get(0)
list.remove(0)
val empty: Boolean = list.isEmpty()
```

<!-- en: 7a23a7504c todo -->
### HashMap

Key-value maps:

```onion
import { java.util.HashMap; }

val map: HashMap[String, String] = new HashMap[String, String]
map.put("key1", "value1")
map.put("key2", "value2")
val value: Object = map.get("key1")
val has: Boolean = map.containsKey("key1")
val size: Int = map.size()
```

<!-- en: f4f635fdd3 todo -->
### File

File operations:

```onion
import { java.io.File; }

val file: File = new File("data.txt")
val exists: Boolean = file.exists()
val isFile: Boolean = file.isFile()
val isDir: Boolean = file.isDirectory()
val name: String = file.getName()
val path: String = file.getPath()
val length: Long = file.length()
```

<!-- en: 327916afe8 todo -->
### BufferedReader

Reading text:

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

val reader: BufferedReader = new BufferedReader(
  new FileReader("file.txt")
)

var line: String? = null
while (line = reader.readLine()) != null {
  IO::println(line)
}

reader.close()
```

<!-- en: 4ececc4c8f todo -->
### BufferedWriter

Writing text:

```onion
import {
  java.io.BufferedWriter;
  java.io.FileWriter;
}

val writer: BufferedWriter = new BufferedWriter(
  new FileWriter("output.txt")
)

writer.write("Hello, World!")
writer.newLine()
writer.close()
```

<!-- en: 9a75f1a219 -->
## Range

O tipo por trás dos literais de intervalo `a..b` (inclui o fim) e `a..<b` (exclui o fim), `onion.Range`. É um `Iterable[Int]`, então funciona diretamente em `foreach` e com os [métodos de `Iterable`](#iterable-methods), e tem ainda alguns membros próprios:

```onion
val r = 2..5                 // Range(2..<6), inclusive endpoint folded in
r.start()                    // 2, the first value
r.endExclusive()             // 6, one past the last value (works the same for a..<b)
r.isEmpty()                  // false
r.size()                     // 4
r.contains(3)                // true
r.contains(9)                // false
r.toString()                 // "Range(2..<6)"; empty ranges print "Range(empty)"

foreach i: Int in r { IO::println(i) }   // 2 3 4 5

val evens = (1..10).filter { x -> x % 2 == 0 }   // a List[Int]: [2, 4, 6, 8, 10]
evens.size                   // 5
```

<!-- en: cd2c65da63 -->
## Métodos de Iterable

Os métodos que todo `Iterable` tem: um intervalo, um `Deque`, `m.values()`, uma `List`, um `Set`. São escritos em Onion, no prelúdio, e não precisam de importação. O receptor não pode ser `null`. Eles substituíram a classe `onion.Iterables`: veja [Migrar para a 1.0](../migration/pre-1.0.md).

```onion
val r = 1..5
r.toList()                                  // [1, 2, 3, 4, 5]; a new mutable List
r.map((x: Int) -> x * 2)                    // [2, 4, 6, 8, 10]; a new mutable List
r.filter((x: Int) -> x % 2 == 0)            // [2, 4]; a new mutable List
r.foldl(0, (acc: Int, x: Int) -> acc + x)   // 15; the start value when there are no elements
r.exists((x: Int) -> x > 4)                 // true if at least one element is accepted
r.forAll((x: Int) -> x > 0)                 // true if every element is accepted (true when empty)
```

- `foldl` vai da esquerda para a direita: `f(f(f(init, x1), x2), x3)`.
- `exists` e `forAll` param no primeiro elemento que decide a resposta.
- Um predicado que devolve `null` conta como `false` em `filter`, `exists` e `forAll`.
- Uma lambda final também funciona: `r.map { x -> x * 2 }`, `r.foldl(0) { acc, x -> acc + x }`.

<!-- en: 10fbc0d545 -->
### Agrupar, ordenar e o restante

Fazem o mesmo que o método de `List` com o mesmo nome. O receptor não muda.

```onion
val r = 1..5
r.groupBy(x -> x % 2)                               // {1=[1, 3, 5], 0=[2, 4]}
r.countBy(x -> x % 2)                               // {1=3, 0=2}
r.partition(x -> x > 3)                             // [[4, 5], [1, 2, 3]]
r.sortedBy(x -> -x)                                 // [5, 4, 3, 2, 1]
r.sortedByDescending(x -> x)                        // [5, 4, 3, 2, 1]
r.sortedWith((a, b) -> b - a)                       // [5, 4, 3, 2, 1]
r.maxBy(x -> x % 4)                                 // 3
r.minBy(x -> x % 4)                                 // 4
r.sumBy(x -> x * 2)                                 // 30
r.count(x -> x > 3)                                 // 2
r.find(x -> x > 3)                                  // 4
r.flatMap(x -> [x, x])                              // [1, 1, 2, 2, ...]
r.mapNotNull(x -> if x > 3 { x } else { null })     // [4, 5]
r.associateBy(x -> "k" + x)                         // {k1=1, k2=2, ...}
r.associateWith(x -> x * x)                         // {1=1, 2=4, ...}
r.join(", ")                                        // "1, 2, 3, 4, 5"
r.reduce((a, b) -> a * b)                           // 120
r.fold(100, (a, x) -> a + x)                        // 115; the same as foldl
r.first()                                           // 1
r.last()                                            // 5
r.take(2)                                           // [1, 2]
r.drop(2)                                           // [3, 4, 5]
r.takeLast(2)                                       // [4, 5]
r.dropLast(2)                                       // [1, 2, 3]
r.scan(0, (a, x) -> a + x)                          // [0, 1, 3, 6, 10, 15]
r.takeWhile(x -> x < 3)                             // [1, 2]
r.dropWhile(x -> x < 3)                             // [3, 4, 5]
r.chunked(2)                                        // [[1, 2], [3, 4], [5]]
r.windowed(4)                                       // [[1, 2, 3, 4], [2, 3, 4, 5]]
r.zip(["a", "b"]).size                              // 2 pairs: Pair(1, a), Pair(2, b)
r.zip(["a", "b"], (n, s) -> s + n)                  // [a1, b2]
r.withIndex()                                       // {0=1, 1=2, ...}
r.mapIndexed((i, x) -> i * x)                       // [0, 2, 6, 12, 20]
r.forEachIndexed((i, x) -> println(i + ": " + x))
r.indexOfFirst(x -> x > 3)                          // 3
r.reverse()                                         // [5, 4, 3, 2, 1]
r.reversed()                                        // the same; works on Java 17 too
r.filterIsInstance(Circle::class)                   // the elements that are a Circle, as a List[Circle]
r.distinct()                                        // [1, 2, 3, 4, 5]
r.toSet()                                           // the elements as a Set
r.any(x -> x > 4)                                   // true; the same as exists
r.all(x -> x > 4)                                   // false; the same as forAll
r.none(x -> x > 9)                                  // true
r.averageBy(x -> x * 2)                             // 6.0
r.mkString("-")                                     // "1-2-3-4-5"
r.contains(3)                                       // true
r.isEmpty()                                         // false
r.isNotEmpty()                                      // true
```

`maxBy`, `minBy`, `find`, `first`, `last` e `reduce` devolvem `T?` aqui: null quando não existe tal elemento. `take`, `takeWhile` e `first` não leem além do necessário.

Elementos com uma ordem natural podem ser ordenados, e números têm média. Sem elementos, `min` e `max` lançam `NoSuchElementException` e `average` é `0.0`:

```onion
val r = 1..5
r.sorted()              // [1, 2, 3, 4, 5]
r.sortedDescending()    // [5, 4, 3, 2, 1]
r.min()                 // 1
r.max()                 // 5
r.minOrNull()           // 1
r.maxOrNull()           // 5
r.average()             // 3.0
```

<!-- en: 649832d2be -->
### `map`, `filter` e `toList` em uma List ou um Set

`List` e `Set` têm seu próprio `map`, `filter` ou `toList`. Qual deles uma chamada alcança depende do tipo declarado do receptor:

| Tipo declarado | `map`, `filter` | `toList` |
|---------------|-----------------|----------|
| `Set`, `HashSet`, `TreeSet` ou outra classe Set | um novo `Set` | uma nova `List` |
| Todo o resto: `List`, `ArrayList`, `Range`, `ArrayDeque`, `Iterable`, ... | uma nova `List` | uma nova `List` |

<!-- en: e20263a5ab -->
### Um método de coleção devolve uma nova coleção que você pode modificar

Isso vale para todo método de coleção chamado sobre um valor: `xs.take(2)`, `m.keys()`, `s.union(t)`. O receptor nunca muda. Resultados aninhados (`groupBy`, `partition`, `zip`, `chunked`) também são novos e modificáveis.

```onion
val xs: List[Int] = [1, 2, 3]
val ys = xs.map { x -> x * 2 }
ys.add(8)                           // ys is [2, 4, 6, 8]; xs is unchanged
```

- **As fábricas imutáveis do próprio Java são a exceção.** O que elas devolvem não pode ser modificado.
- **Para um resultado somente leitura,** envolva-o: `java.util.Collections::unmodifiableList(xs.take(2))`.

`exists`, `forAll` e `foldl` são iguais para qualquer receptor.

<!-- en: d371f72d27 -->
### `fold`, `reduce` e `foldl` partem do seu valor

O resultado de `xs.fold(init, f)`, `xs.reduce(init, f)` e `foldl` é o valor inicial ou um valor que `f` devolveu. Quando o valor inicial é um primitivo não nulo e a lambda só devolve primitivos, o resultado não é null, e atribuí-lo a um `Int` não gera `[W0015]`:

```onion
val total: Int = xs.fold(0) { a, b -> a + b }        // no warning
val t: Int = keys.fold(0) { a, k -> m.get(k) }      // [W0015]: Map.get can return null
```

Uma lambda que devolve `null` ainda recebe `[W0012]`, e um valor inicial que aceita null (`Int?`) continua sendo `E0070`. `[W0015]` permanece para uma lambda que devolve um valor do Java como `m.get(k)`, para um valor de função que não é uma lambda e para outros métodos estáticos genéricos como `Objects::requireNonNullElse`.

<!-- en: d9ec230867 -->
### Ordenar uma List

```onion
val xs: List[Int] = [3, 1, 2]
xs.sort()                             // [1, 2, 3]; a new mutable List, xs is unchanged
xs.sort((a, b) -> b - a)              // xs is now [3, 2, 1]: java.util.List's own method, in place
val ys = xs.sort((a, b) -> a - b)     // [E0000]: that method returns void
```

- `xs.sort()` usa a ordem natural dos elementos. Eles precisam ser `Comparable`: `[new Object()].sort()` é um erro de compilação.
- Para uma cópia ordenada por uma chave, use `xs.sortedBy { x -> key }`.

<!-- en: 6106aa0628 -->
## Módulo Option

Fornecido por `onion.Option`.

- `Option::some(value)` / `Option::none()` / `Option::of(value)`
- `opt.isDefined()` / `opt.isEmpty()` / `opt.get()`: `get()` lança `NoSuchElementException` em `None`
- `opt.getOrElse(defaultValue)` / `opt.orElseGet(() -> default)` / `opt.orNull()`
- `opt.orElseThrow()` / `opt.orElseThrow(() -> customException)`
- `opt.orElse(otherOption)`
- `opt.map(f)` / `opt.flatMap(f)` / `opt.filter(predicate)` / `opt.forEach(action)`
- `opt.contains(value)` / `opt.exists(predicate)`
- `opt.fold(() -> ifEmpty, v -> ifPresent)`: reduz a um único valor
- `opt.toList()`: lista com zero ou um elemento

<!-- en: b644eb2294 -->
## Módulo Result

Fornecido por `onion.Result`.

- `Result::ok(value)` / `Result::err(error)`
- `Result::ofNullable(value, errorIfNull)` / `Result::trying(operation)`
- `res.isOk()` / `res.isErr()` / `res.get()` / `res.getError()`: `get()` lança uma exceção em `Err`, `getError()` lança em `Ok`
- `res.map(f)` / `res.mapError(f)` / `res.flatMap(f)` / `res.toOption()`
- `res.getOrElse(default)` / `res.orElseGet(() -> default)` / `res.orNull()`
- `res.getOrThrow()` / `res.getOrThrow(e -> customException)`: lança o erro (envolvido, se não for um `Throwable`) ou a exceção dada pela função
- `res.forEach(action)` / `res.forEachError(action)`
- `res.fold(e -> ifErr, v -> ifOk)`: reduz a um único valor
- `res.recover(e -> value)` / `res.recoverWith(e -> otherResult)`: recupera-se de um `Err`
- `res.exists(predicate)` / `res.toList()`
- Casamento por caso: `case o: Result.Ok` / `case e: Result.Err`, e depois `o.value()` / `e.error()`, com os argumentos de tipo do valor examinado; um `match` com os dois casos é exaustivo (veja [tipos aninhados do Java](../guide/control-flow.md#matching-nested-java-types)). `Option.Some`/`Option.None` e `Outcome.Ok`/`Outcome.Bad` funcionam da mesma forma.

<!-- en: fd906bcfc4 -->
## Módulo Future

Fornecido por `onion.Future`. Representa computações assíncronas.

<!-- en: 53885aa99e -->
### Criar Futures

```onion
// Already completed with a value
val done: Future[Int] = Future::successful(42)

// Already failed
val fail: Future[Int] = Future::failed(new RuntimeException("error"))

// Run async on background thread
val async: Future[String] = Future::async { compute() }

// Async with exception handling
val safe: Future[Int] = Future::asyncThrowing {
  riskyOperation()
}

// Delay
val delayed: Future[Void] = Future::delay(1000L)  // 1 second
```

Uma espera zero ou negativa termina na hora, então `Future::delay(deadline - Timing::millis())` é seguro mesmo depois do prazo.

**No Java 21 ou posterior, cada tarefa de `Future::async` tem uma thread virtual.** Dezenas de milhares de tarefas podem esperar ao mesmo tempo, e uma tarefa pode fazer `await` de outras que ela iniciou.

- Antes do Java 21, as tarefas compartilham uma thread por núcleo. Nesse caso, mantenha poucas as tarefas que esperam umas pelas outras, ou use um `Concurrent::pool`.
- `ONION_JAVA_OPTS=-Donion.future.virtualThreads=false` volta às threads compartilhadas.
- `Future::delay` não ocupa nenhuma thread enquanto espera, em qualquer versão.

<!-- en: b949229f49 -->
### Métodos de transformação

```onion
val f: Future[Int] = Future::successful(10)

// Transform the value
f.map((x: Int) -> { return x * 2; })  // Future[Int] = 20

// Chain async operations
f.flatMap((x: Int) -> { return Future::successful(x + 1); })

// Filter (fails if predicate false)
f.filter((x: Int) -> { return x > 0; })

// Alias for flatMap (used by do notation)
f.bind((x: Int) -> { return Future::successful(x); })
```

<!-- en: 248f8a1954 -->
### Tratamento de erros

```onion
val f: Future[Int] = Future::failed(new RuntimeException("oops"))

// Recover with value
f.recover((e: Throwable) -> { return 0; })

// Recover with another Future
f.recoverWith((e: Throwable) -> { return Future::successful(42); })

// Transform error
f.mapError((e: Throwable) -> { return new CustomException(e); })
```

<!-- en: 0ccd2f943c -->
### Callbacks

```onion
val f: Future[String] = Future::async { "result" }

f.onSuccess((value: String) -> { IO::println(value); })
f.onFailure((error: Throwable) -> { IO::println(error); })
f.onComplete(
  (value: String) -> { IO::println("ok: " + value); },
  (error: Throwable) -> { IO::println("err: " + error); }
)
```

<!-- en: bd61b33385 -->
### Operações bloqueantes

```onion
val f: Future[Int] = Future::successful(42)

f.await()              // Block and get result (throws on failure)
f.awaitTimeout(5000L)  // Block with timeout in ms
f.getOrElse(0)         // Get result or default on failure
```

<!-- en: aa8c88ab94 -->
### Consultas de estado

```onion
f.isCompleted()  // true if done (success or failure)
f.isSuccess()    // true if completed successfully
f.isFailure()    // true if completed with error
```

São **não bloqueantes**: informam o estado *atual* do future, então um que ainda está em execução dá `false` tanto em `isSuccess()` quanto em `isFailure()`. Para esperar o resultado, use `await()`/`getOrElse()` (ou `onSuccess`/`onFailure`/`recover`) em vez de consultar `isFailure()` repetidamente.

<!-- en: 26d48025a3 -->
### Combinar Futures

```onion
val f1: Future[Int] = Future::successful(1)
val f2: Future[Int] = Future::successful(2)

// Zip into tuple-like array
f1.zip(f2)  // Future[List[Object]] = [1, 2]

// Race: first to complete wins
f1.race(f2)

// Wait for all
Future::all(f1, f2, f3)  // Future[List[Int]] = [1, 2, 3]
Future::all([f1, f2, f3])  // same, but takes a List[Future[T]] built at runtime

// First to complete
Future::first(f1, f2, f3)
```

<!-- en: 1458b55daf -->
### Conversões

```onion
val f: Future[Int] = Future::successful(42)

f.toOption()  // Option[Int] - Some(42) or None (blocks)
f.toResult()  // Result[Int, Throwable] (blocks)
f.underlying() // Java CompletableFuture for interop

// The reverse direction: wrap a Java CompletableFuture as a Future
val cf: java.util.concurrent.CompletableFuture[Int] = someJavaApi()
val wrapped: Future[Int] = Future::fromCompletableFuture(cf)
```

<!-- en: f3f2542bf9 -->
### Suporte à notação do

Future funciona com a notação do para compor operações assíncronas em sequência:

```onion
val result: Future[Int] = do[Future] {
  x <- Future::async { fetchA() }
  y <- Future::async { fetchB(x) }
  yield x + y
}
```

<!-- en: 9a0e5bb037 -->
## Módulo Rand

Utilitários para gerar números aleatórios, em `onion.Rand`.

<!-- en: fd0b8e8a06 -->
### Rand::nextInt / nextLong / nextDouble / nextBoolean

Gera números aleatórios:

```onion
val randomInt: Int = Rand::nextInt()            // Random Int
val randomLong: Long = Rand::nextLong()         // Random Long
val randomDouble: Double = Rand::nextDouble()   // 0.0 to 1.0
val randomBool: Boolean = Rand::nextBoolean()   // Random Boolean
```

<!-- en: 260ca54a1c -->
### Rand::nextInt (com limites)

Gera um inteiro aleatório em um intervalo:

```onion
val dice: Int = Rand::nextInt(6) + 1      // 1 to 6
val percent: Int = Rand::nextInt(100)     // 0 to 99
val d20: Int = Rand::nextInt(1, 21)       // 1 to 20 (min, exclusive max)
```

`max` fica de fora, como em `a..<b`, no `ThreadLocalRandom` do Java e no `Random.nextInt(from, until)` do Kotlin. Assim, `Rand::nextInt(0, xs.size)` é um índice válido de `xs`. O `randomInt` de `OnionMath`, cujo `max` era incluído, foi removido (veja `docs/migration/pre-1.0.md`).

<!-- en: 5ccd910845 -->
### Rand::nextLong (com limites)

Gera um Long aleatório em um intervalo:

```onion
val bigId: Long = Rand::nextLong(1000000L)   // 0 to 999999
```

<!-- en: 5ef452e222 -->
### Rand::nextDouble (com limites)

```onion
val small: Double = Rand::nextDouble(10.0)         // 0.0 to 10.0
val ranged: Double = Rand::nextDouble(1.0, 2.0)    // 1.0 to 2.0
```

<!-- en: d933328eb5 -->
### Rand::choice

Escolhe um elemento aleatório de uma lista:

```onion
val colors: List[String] = ["red", "green", "blue"]
val picked: String = Rand::choice(colors)
```

<!-- en: ad08dd44ae -->
### Rand::shuffle

Dá uma cópia embaralhada de uma lista:

```onion
val cards: List[String] = ["A", "B", "C", "D"]
val shuffled: List[String] = Rand::shuffle(cards)
```

<!-- en: f6c4bafab7 -->
### Rand::sample

Escolhe `n` elementos distintos ao acaso em uma lista, sem reposição:

```onion
val deck: List[String] = ["A", "B", "C", "D", "E"]
val hand: List[String] = Rand::sample(deck, 3)   // 3 distinct cards
```

<!-- en: 125e1f55e5 -->
### Rand::uuid

Gera uma string UUID aleatória:

```onion
val id: String = Rand::uuid()   // e.g. "3fa85f64-5717-4562-b3fc-2c963f66afa6"
```

<!-- en: 439935e02b -->
### Rand::token

Cria um segredo que ninguém consegue adivinhar, para um link de redefinição ou uma chave de API:

```onion
val token: String = Rand::token()      // 43 characters, safe in a URL; 256 random bits
val short: String = Rand::token(16)    // from 16 random bytes, the least it accepts
```

<!-- en: a84aa96b84 -->
## Módulo Assert

Asserções para testes, em `onion.Assert`. Lança `AssertionError` em caso de falha.

<!-- en: 281ddcbb66 -->
### Asserções básicas

```onion
Assert::isTrue(x > 0)
Assert::isFalse(list.isEmpty())
Assert::equals(expected, actual)
Assert::notEquals(a, b)
```

Cada uma tem também uma sobrecarga que recebe uma mensagem de falha própria como último argumento:

```onion
Assert::isTrue(x > 0, "x must be positive")
Assert::isFalse(hasErrors, "must not have errors")
Assert::equals(expected, actual, "expected and actual should match")
Assert::notEquals(a, b, "a and b should differ")
```

`Assert::equals` em textos de várias linhas mostra quais linhas diferem:

```text
The texts differ from line 4 on (- expected, + actual):
    ...
    b
    c
  - d
  + D
    e
```

<!-- en: 20506b35a2 -->
### Asserções sobre null

```onion
Assert::notNull(result)
Assert::isNull(errorMessage)
```

Também aceitam uma mensagem de falha própria:

```onion
Assert::notNull(result, "result must not be null")
Assert::isNull(errorMessage, "errorMessage should be null")
```

<!-- en: 444763b0ee -->
### Falha explícita

```onion
if invalidState {
  Assert::fail("Should not reach here")
}
```

<!-- en: 88e3f657bb -->
## Módulo Timing

Utilitários para medir tempo, em `onion.Timing`.

<!-- en: a906f44dcf -->
### Obter a hora atual

```onion
val startNanos: Long = Timing::nanos()     // High-precision (System.nanoTime)
val startMillis: Long = Timing::millis()   // Wall clock (System.currentTimeMillis)
```

<!-- en: 1c33f4b282 -->
### Medir o tempo decorrido

```onion
val start: Long = Timing::nanos()
// ... some operation ...
val elapsedNs: Long = Timing::elapsedNanos(start)      // Elapsed in nanoseconds
val elapsedMs: Double = Timing::elapsedMs(start)       // Elapsed in milliseconds (double, sub-ms precision)
val elapsedMillis: Long = Timing::elapsedMillis(start) // Elapsed in milliseconds since a Timing::millis() start
```

<!-- en: 8e9a6bc8b7 -->
### Formatar o tempo

```onion
val nanos: Long = 1234567890L
val formatted: String = Timing::formatNanos(nanos)   // "1.23s"
// Output formats: "123ns", "45.67us", "12.34ms", "1.23s"

val millis: Long = 125000L
val formattedMs: String = Timing::formatMillis(millis)  // "2m5s"
// Output formats: "500ms", "1.23s", "2m30s"
```

<!-- en: 209b21562f -->
### Pausa

```onion
Timing::sleep(1000L)        // Sleep for 1000 milliseconds
Timing::sleepNanos(500000L) // Sleep for 500,000 nanoseconds
```

Uma duração zero ou negativa retorna na hora, então `Timing::sleep(deadline - Timing::millis())` é seguro mesmo depois do prazo.

<!-- en: 21faf9bec4 -->
### Medir a execução de uma função

```onion
// Measure and print execution time, return result
val result: Int = Timing::measure { expensiveOperation() }
// Prints: "Elapsed: 123.45ms"
val result2: Int = Timing::measure("task") { expensiveOperation() }
// Prints: "task: 123.45ms"

// Same, but for a function that returns nothing
Timing::measureVoid { expensiveOperation() }
// Prints: "Elapsed: 123.45ms"
Timing::measureVoid("task") { expensiveOperation() }
// Prints: "task: 123.45ms"

// Get execution time in nanoseconds without printing
val timeNanos: Long = Timing::time { expensiveOperation() }
```

<!-- en: ce3d5cd8bf -->
## Módulo Log

Linhas de log na saída de erros, cada uma com seu horário e nível (`onion.Log`).

```onion
Log::info("listening", ["port": 8080])
Log::warn("slow answer", ["ms": 1240, "path": path])
Log::error("could not save " + id, e)      // the stack trace follows
Log::debug("cache: " + cache)              // hidden unless asked for
```

```text
2026-12-22T09:25:23.120+09:00 INFO  listening port=8080
```

Cada nível recebe uma mensagem, ou uma mensagem e um `Map` de campos. `warn` e `error` também recebem uma exceção; `error` aceita campos e exceção juntos.

O ambiente define o que é mostrado, então o programa não muda:

| Variável | Valores | Padrão |
|---|---|---|
| `ONION_LOG` | `debug`, `info`, `warn`, `error`, `off` | `info` |
| `ONION_LOG_FORMAT` | `text`, `json` (um objeto por linha) | `text` |

- `Log::setLevel("debug")` e `Log::setFormat("json")` fazem o mesmo a partir do programa e têm prioridade.
- `Log::isEnabled("debug")` diz se uma linha seria mostrada. Use-o para evitar trabalho custoso.
- Uma quebra de linha em uma mensagem ou campo é escrita como `\n`, então um texto externo não consegue forjar uma linha.
- Em JSON, as chaves da própria linha são `time`, `level`, `message` e `error`. Um campo com um desses nomes é escrito `field.<name>`.

<!-- en: 603c8474b5 -->
## Módulo Strings

Utilitários para strings (`onion.Strings`, importado automaticamente):

```onion
Strings::split("a,b,c", ",")          // List[String] ["a","b","c"]
"a, b;c".split(re"[,;]\s*")         // List[String] ["a","b","c"]: the parts between the matches
Strings::splitRegex("a1b2c", "[0-9]") // List[String] ["a","b","c"]
Strings::split("a,b,,", ",")          // ["a","b","",""]: trailing empty fields are kept
Strings::join(parts, "-")             // arrays or Lists
Strings::upper(s)
Strings::lower(s)
Strings::trim(s)
Strings::replace(s, "a", "b")
Strings::replaceRegex(s, "[0-9]+", "#")
Strings::startsWith(s, p)
Strings::endsWith(s, p)
Strings::contains(s, sub)
Strings::padLeft(s, 8, '0')
Strings::padRight(s, 8, ' ')
Strings::repeat(s, 3)
```

Maiúsculas, minúsculas e verificações:

```onion
Strings::capitalize("hello")             // "Hello"
Strings::decapitalize("Hello")           // "hello"
Strings::capitalizeWords("a b c")        // "A B C"
Strings::equalsIgnoreCase(a, b)
Strings::containsIgnoreCase(s, sub)
Strings::count("banana", "a")            // 3
Strings::count("a1b2", (c) -> c.isDigit()) // 2, also `"a1b2".count { c -> c.isDigit() }`
Strings::filter("a1b2", (c) -> c.isDigit()) // "12"
Strings::all("42", (c) -> c.isDigit())    // true: every character passes; also `any`
Strings::any("a1", (c) -> c.isDigit())    // true
Strings::isEmpty("")  // true
Strings::isBlank("   ")  // true
Strings::reverse("abc")                  // "cba"
Strings::lines("a\nb\r\nc")              // List[String] ["a","b","c"]
```

Os caracteres têm suas próprias verificações: `c.isDigit()`, `c.isLetter()`, `c.isLetterOrDigit()`, `c.isWhitespace()`, `c.isUpperCase()`, `c.isLowerCase()`, `c.toUpperCase()`, `c.toLowerCase()` e `c.digit()`, que dá o valor de `'7'` como `Int` (-1 quando não é um dígito).

Dar forma e decompor:

```onion
Strings::removePrefix("unhappy", "un")   // "happy"
Strings::take("2026-12-24", 4)           // "2026", also "2026-12-24".take(4); n is clamped
Strings::drop("2026-12-24", 5)           // "12-24"
Strings::takeLast("2026-12-24", 2)       // "24"
Strings::dropLast("2026-12-24", 3)       // "2026-12"
Strings::takeWhile("12px", (c) -> c.isDigit()) // "12", also "12px".takeWhile { c -> c.isDigit() }
Strings::dropWhile("12px", (c) -> c.isDigit()) // "px"
Strings::toList("abc")                   // ['a', 'b', 'c'], a List[Char]
Strings::removeSuffix("running", "ing")  // "runn"
Strings::truncate("hello world", 8, "...")   // "hello..."
Strings::center("hi", 6, '*')            // "**hi**"
Strings::ifBlank("   ", "default")       // "default"
Strings::words("  a  b  c ")             // List[String] ["a","b","c"]
Strings::chars("abc")                    // List ["a","b","c"]
Strings::substring("hello", 1)  // "ello"
Strings::substring("hello", 1, 3)  // "el"
Strings::slice("hello", 1..3)            // "ell", what "hello"[1..3] calls; throws outside the string
Strings::indexOf("hello", "l")  // 2
Strings::lastIndexOf("hello", "l")  // 3
```

Conversão que lança `NumberFormatException` (`"not an integer: \"abc\""`) para entrada inválida, com as mesmas regras das formas seguras para null abaixo; também se pode escrever `"42".toInt()`:

```onion
Strings::toInt("42")
Strings::toLong("100")
Strings::toDouble("3.14")
```

Conversão segura para null (devolve `null` ou um valor alternativo em vez de lançar uma exceção):

```onion
Strings::toIntOrNull("42")               // 42, or null if not an int
Strings::toLongOrNull("100")
Strings::toDoubleOrNull("3.14")
Strings::toIntOr("nope", 0)              // 0
```

`toDoubleOrNull` aceita apenas um número decimal comum ou em notação científica (`3.14`, `-2.5e10`); formas literais do Java como `1d`, `0x1p3`, `NaN` e `Infinity` dão `null`.

A maioria também é método de uma string: `s.capitalize()`, `s.padLeft(8, '0')`. O `String` do Java tem alguns métodos com o mesmo nome. Uma chamada sobre o valor executa o do Java:

| Chamada sobre um valor | O que faz | A forma `Strings::` |
|---|---|---|
| `s.split(",")` | recebe uma expressão regular, dá um `String[]`, descarta os campos vazios do fim | recebe texto comum, dá uma `List`, mantém esses campos |
| `s.substring(10)` além do fim | lança uma exceção | dá `""` |
| `s.lines()`, `s.chars()` | dão um stream do Java | dão uma `List` |
| `s.repeat(-1)` | lança uma exceção | dá `""` |
| `s.isBlank()` | conta como branco qualquer espaço Unicode, como U+2003 | conta só o que `trim()` remove |
| `s.isEmpty()`, `s.trim()`, `s.contains(x)`, `s.startsWith(x)`, `s.endsWith(x)`, `s.indexOf(x)`, `s.lastIndexOf(x)`, `s.replace(a, b)`, `s.equalsIgnoreCase(x)` | lançam `NullPointerException` quando `s` veio do Java e é `null` | tratam `null` como um texto vazio ou ausente |

`parts.join("-")` escreve um elemento `null` como `null`. `Strings::join(parts, "-")` lança `NullPointerException` nesse caso.

<!-- en: ca51fe9223 -->
## Módulo Files

Leitura e escrita de arquivos (`onion.Files`). O texto é lido e gravado em UTF-8 em todo JDK e plataforma; para outra codificação, `Files::readText(path, charset)` e `Files::writeText(path, content, charset)` recebem um `java.nio.charset.Charset`:

```onion
Files::readText("path.txt")            // whole file as String
Files::readLines("path.txt")           // List[String]
Files::eachLine("big.log") { line -> count(line) }   // for a large file: one line in memory at a time
Files::writeText("out.txt", content)
Files::writeLines("out.txt", lines)    // List[String] -> one line per entry
Files::appendText("out.txt", content)  // appends, creating the file if needed
Files::readBytes(path) / Files::writeBytes(path, bytes)
Files::list("dir")                     // List of entry names
Files::listFiles("dir")                // List of java.io.File entries
Files::glob("dir", "*.on")             // glob-matched names
Files::walk("dir")                     // every file under dir, recursively: relative paths, sorted
Files::delete(path) / Files::exists(path)
Files::isFile(path) / Files::isDirectory(path)
Files::mkdirs(path)                    // creates dir + missing parents
Files::withTempDir { dir -> build(dir) } // a temporary directory for the block, deleted afterwards
Files::replaceText(path, text)         // replaces the file in one step: no reader sees half of it
Files::createTempDir("report")         // a new, empty temporary directory; returns its path
Files::deleteDir(path)                 // deletes the directory and everything in it
Files::size(path)                      // Long, size in bytes (0 if missing)
Files::lastModified(path)              // Long, epoch milliseconds for DateTime (0 if missing)
Files::copy(src, dst)                  // replaces dst if it exists
Files::move(src, dst)                  // rename; replaces dst if it exists
Files::copyDir(src, dst)               // recursive directory copy; rejects dst inside/equal to src
```

Funções para caminhos: nomes de arquivo, diretório pai, junção e extensões:

```onion
Files::getFileName("a/b/c.txt")        // "c.txt"
Files::getParent("a/b/c.txt")          // "a/b"
Files::getAbsolutePath("a/b/c.txt")    // absolute path resolved against the cwd
Files::joinPath("a/b", "c.txt")        // "a/b/c.txt"
Files::ext("report.txt")               // "txt"   (extension, keyword-safe name)
Files::stem("report.txt")              // "report"
Files::withExtension("report.txt", "md")   // "report.md"
```

<!-- en: 9ea39eaaa2 -->
## Módulo Resources

As funções por trás dos literais de string com prefixo do Onion (`onion.Resources`). Elas estão na lista de importações estáticas padrão, então as três são chamadas sem qualificação, exatamente como o literal correspondente:

```onion
Resources::file(path)                  // same as file"path" / file(path), a FileResource
Resources::http(url)                   // same as http"url" / http(url), an HttpResource
Resources::re(pattern)                 // same as re"pattern" / re(pattern), a compiled Pattern
```

`file"x"` vira a chamada sem qualificação `file("x")`; para um caminho dinâmico, use a função diretamente (`file(pathVariable)`). O literal e a função são totalmente equivalentes. O mesmo vale para `http"…"` / `http(url)` e `re"…"` / `re(pattern)`.

<!-- en: f6463ae8a4 -->
## FileResource

O objeto por trás do literal `file"…"` (forma dinâmica: `file(path)`), devolvido por `onion.Resources::file`. Ele reúne um caminho e as operações de leitura e escrita desse arquivo; o método chamado decide como o conteúdo é interpretado:

```onion
val f = file"data.csv"
f.path()                               // the underlying path string, "data.csv"
f.exists()                             // Boolean

f.text()                               // whole file as String (UTF-8)
f.lines()                              // List[String]
f.eachLine { line -> println(line) }   // each line, without loading the whole file
f.json()                               // parsed JSON value (see Json::parse)
f.csv()                                // List of List of String (see Csv::parse)
f.xml()                                // Xml::parseBytes of the file
f.toml()                               // Toml::parse of the text
f.yaml()                               // Yaml::parse of the text
f.csvRows()                            // List of Map, header -> value (see Csv::parseWithHeader)

f.write("new content")                 // replaces the file's contents
f.append("more\n")                     // appends, creating the file if needed
```

Os métodos acima leem um arquivo apenas de algumas formas fixas. `read(shape)` abre essa lista: a interpretação vem do `Shape[T]` que você passa, e uma falha de leitura leva o caminho deste arquivo no `Defect` resultante (assim ele diz *qual arquivo*):

```onion
val o: Outcome[Config] = file"app.json".read(shape)     // Outcome[T], not an exception
```

`readLossless(shape)` é a versão sem perdas, a metade de leitura de uma lente de configuração. Com `Lossless::edit`/`render`, ela regrava um valor no lugar e preserva os comentários, os espaços e a ordem das chaves:

```onion
val lossless: Outcome[Lossless[Config]] = file"app.conf".readLossless(shape)
```

`eachLine(shape)` lê um valor por linha e guarda tanto as linhas lidas com sucesso quanto os `Defect` das que falharam, cada um com sua linha no arquivo:

```onion
val results: List[Outcome[Row]] = file"data.log".eachLine(shape)
```

<!-- en: 3c6d2b71f4 -->
## Módulo Json

Leitura e escrita de JSON (`onion.Json`). A representação intermediária são `Map`/`List`/escalares comuns do Java (`String`/`Long`/`Double`/`Boolean`/`null`):

```onion
val obj = Json::parse("{\"name\": \"kota\"}")
Json::getString(obj, "name")           // a String?: null if absent; also getInt/getDouble/getBoolean
Json::stringify(obj)
Json::stringifyPretty(obj)

// Building a value to stringify
val m = Json::object()                 // empty Map
m.put("x", 1)
Json::stringify(m)                     // {"x":1}
val a = Json::array()                  // empty List, for JSON array values

// A non-finite Double/Float (NaN, +/-Infinity) stringifies as the JSON literal `null` --
// JSON has no token for one, and Json::parse can never produce one either
Json::stringify(0.0d / 0.0d)           // "null"

// A record serializes as a JSON object of its components, in declaration order,
// recursing into nested records/Lists/Maps the same way a Map's values already do.
record Point(x: Int, y: Int)
Json::stringify(new Point(1, 2))       // {"x":1,"y":2}

// A Set or a Java array is a JSON array too, in iteration order
Json::stringify(args.toList)           // ["a","b"]; Json::stringify(args) gives the same

// Navigable wrapper: index with [] and convert with as-methods
val v = Json::value(jsonText)
v["users"][0]["name"].asString()
```

`getString`/`getInt`/`getLong`/`getDouble`/`getFloat`/`getBoolean`/`getShort`/`getByte` devolvem um valor encaixotado (boxed) que é `null` quando a chave falta ou o tipo não confere; atribuí-lo diretamente a um primitivo não nulo lança `NullPointerException`. `getStringOr`/`getIntOr`/`getLongOr`/`getDoubleOr`/`getFloatOr`/`getBooleanOr(obj, key, default)` devolvem um primitivo com um valor alternativo explícito:

```onion
val obj = Json::parse("{}")
Json::getIntOr(obj, "missing", 42)     // 42, no NPE
Json::getStringOr(obj, "name", "anon") // "anon"
```

No invólucro de `Json::value`, uma chave ausente ou um índice fora do intervalo dá um `Value` que contém null, e não uma exceção. Assim, uma cadeia como `v["users"][99]["name"]` é segura até você convertê-la: no fim, `asString()`/`asInt()`/etc. devolvem `null`/`0`/`false`. `asInt()`/`asLong()` também dão `0` para um número com fração (`3.7`) ou fora do intervalo do tipo, nunca um valor truncado ou estourado. `Value` tem ainda `isNull()` (o valor interno era `null`?), `size()` (número de elementos de um array ou objeto, `0` nos outros casos) e `raw()` (o `Map`/`List`/escalar/`null` interno).

`Json::parseOrNull(json)` faz o mesmo que `Json::parse(json)`, mas devolve `null` para uma entrada malformada em vez de lançar `Json.JsonParseException`. É útil quando uma falha de leitura é só mais um caso de "não há valor":

```onion
val obj = Json::parseOrNull("not json")   // null, no exception
```

O aninhamento é limitado a 512 níveis. Uma entrada mais profunda é uma `Json.JsonParseException` ("Nesting too deep"), então `parseOrNull` devolve `null`.

Quando você quiser tratar uma entrada malformada, `Json.JsonParseException` oferece `getPosition()`, a posição do caractere em que a leitura parou, além do `message()` habitual:

```onion
try {
  Json::parse("{bad json")
} catch e: Json.JsonParseException {
  IO::println(e.message() + " at offset " + e.getPosition())
}
```

`Json::asObject(obj)` e `Json::asArray(obj)` são conversões seguras sobre a representação comum de `Map`/`List`: devolvem o argumento como `Map`/`List` quando o tipo em execução confere, ou `null` caso contrário. São práticas quando `Json::get`, `Json::parse` ou `Json::parseOrNull` devolvem `Object` e você quer percorrê-lo como Map ou List:

```onion
val obj = Json::parse("{\"tags\": [\"a\", \"b\"]}")
val tags = Json::asArray(Json::get(obj, "tags"))   // List, or null if "tags" wasn't an array
```

<!-- en: 136aa54834 todo -->
## Yaml Module

Reads and writes YAML 1.2 as configuration files use it (`onion.Yaml`). The values are those of `Json`: a mapping is a `LinkedHashMap`, a sequence an `ArrayList`, and scalars map to the same Java types.

| It reads | Example |
|---|---|
| Nested mappings and sequences | `services:` with `web:` below it, `- name: a` |
| Collections in brackets, over several lines too | `[a, b]`, `{x: 1}`, and so JSON |
| Block texts | `run: \|` keeps line breaks, `>` joins lines; `-` and `+` after them work |
| Anchors, aliases and merges | `&base`, `*base`, `<<: *base` |
| Several documents in one stream | `Yaml::parseAll` |

What it does not read is an error with its line, never lost data: a tag (`!!str 5`, `!Ref x`), an anchor on a key, a mapping or a sequence as a key, a key written twice, and a document that is one scalar.

<!-- en: 3da172a88b todo -->
### Yaml::parse

```onion
val data = Yaml::parse("name: Alice\nage: 30\ntags: [admin, dev]\n") as Map[String, Object]
println(data["age"])                     // 30, a Long
println(data["tags"])                    // [admin, dev], an ArrayList
val text = Yaml::parse(Files::readText("compose.yaml"))
val same = file"compose.yaml".yaml()     // the same, shorter
```

`Yaml::parse` reads one document; a second one is an error. An empty text gives an empty map. `Yaml::parseAll(text)` reads them all into a `List`, and leaves out a document with nothing in it:

```onion
val manifests = Yaml::parseAll("kind: Service\n---\nkind: Deployment\n")   // two maps
```

Scalar type inference rules (identical to `Json`, plus two YAML-only cases):
- `""`, `null`, or `~` → `null`
- `true` / `false` → `Boolean`
- Bare integer (matches `-?\d+`) → `Long`
- Floating-point pattern or number containing `.`/`e`/`E` → `Double`
- Double-quoted `"..."` → `String` (YAML 1.2 escapes such as `\n`, `\xe9` and `\u00e9` are read, no further coercion)
- Single-quoted `'...'` → `String` (`''` is a literal `'`, no backslash escapes, no further coercion)
- Anything else → `String`

A trailing ` #...` comment (a `#` at the start of the value, or preceded by whitespace) is stripped before this inference runs, unless it is inside a `"..."` or `'...'` quoted value: `a: 1 # note` parses `a` as the `Long` `1`, and `b: 'q # no'` keeps the `#` as part of the string `q # no`.

A key may be quoted the same two ways, and is unquoted by the same rules: `'k': 1` and `"k": 1` both give the key `k`, and `'a: b': 1` gives the key `a: b`.

Throws `Yaml.YamlParseException` on malformed input; `derive!(Yaml)`'s `fromYaml` catches this and returns `null` instead.

`Yaml::parseOrNull(text)` behaves like `Yaml::parse(text)` but returns `null` on malformed input instead of throwing `Yaml.YamlParseException` — the same "absent" convenience `Json::parseOrNull` gives JSON, and what `fromYamlList` (below) uses internally.

When you do want to handle a malformed-input failure, `Yaml.YamlParseException` carries `getLine()` — the 1-based line number where parsing gave up — in addition to the usual `message()`:

```onion
try {
  Yaml::parse("no colon here")
} catch e: Yaml.YamlParseException {
  IO::println(e.message() + " at line " + e.getLine())
}
```

<!-- en: 395609b69d todo -->
### Yaml::stringify

Write a `Map` or a `List`. A nested one goes two columns deeper, and an empty one is `{}` or `[]`:

```onion
val service: Map[String, Object] = ["image": "nginx", "ports": ["80:80"], "env": ["DEBUG": true]]
println(Yaml::stringify(service))
// image: nginx
// ports:
//   - "80:80"
// env:
//   DEBUG: true
```

A key or a text that would read back as something else is quoted: one with a `:` or a `#`, one that looks like a number or a boolean, one that starts with an indicator such as `[` or `*`. A top-level scalar, `null`, a NaN or an infinity throws `IllegalArgumentException`.

<!-- en: 26f6938d29 todo -->
### Round-trip guarantee

For any `Map` or `List` produced by `Yaml::parse`, `Yaml::parse(Yaml::stringify(m))` returns an equal value. Equivalently, for any record annotated with `derive!(Yaml)`, `fromYaml(toYaml(v)) == v` holds for all scalar-component values.

<!-- en: dcf94ce29f todo -->
### Usage with `derive!(Yaml)`

`derive!(Yaml)` synthesizes `fromYaml` and `toYaml` on any scalar-component record, plus `fromYamlList(s: String): List[R]` reading a top-level YAML sequence the same way `derive!(Json)`'s `fromJsonList` reads a JSON array — skipping (not failing on) any element that isn't a mapping or doesn't convert, with malformed input or a non-sequence top level yielding an empty list; see [Records — derive!](specification.md#derive-record-serde-derivation) for the full contract.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val cfg = new ServerConfig("localhost", 8080, false)
val yaml = cfg.toYaml()
// "host: localhost\nport: 8080\ndebug: false\n"

val cfg2 = ServerConfig::fromYaml(yaml)   // ServerConfig? — null on parse/convert failure
```

`derive!(Json, Yaml)` is also valid; both formats share the internal `toMap` / `fromMap` core, so there is no duplication:

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

val u = new User("ko", 3)
val viaJson = User::fromJson(u.toJson())   // == u
val viaYaml = User::fromYaml(u.toYaml())  // == u
```

<!-- en: b30db183f3 todo -->
## Toml Module

Reads and writes TOML 1.0, the format of `onion.toml`, `Cargo.toml` and `pyproject.toml` (`onion.Toml`). What TOML 1.1 adds is read too, such as an inline table over several lines.

| TOML | Onion |
|---|---|
| table, inline table | `LinkedHashMap[String, Object]` |
| list, `[[tables]]` | `ArrayList[Object]` |
| text, integer, float, boolean | `String`, `Long`, `Double`, `Boolean` |
| date, time, both, both with an offset | `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime` |

```onion
val data = Toml::parse("title = \"x\"\n[server]\nport = 8080\n")
val server = data["server"] as Map[String, Object]
println(server["port"])                     // 8080, a Long
val project = file"onion.toml".toml()       // reads a file
```

- A text that is not TOML throws `Toml.TomlParseException`; `getLine()` is the line. `Toml::parseOrNull(text)` gives `null` instead.
- To read a file into records, with every mistake reported, use [`shape doc = toml`](../guide/shapes.md).

`Toml::stringify(table)` writes a `Map`. Nested maps become `[tables]`, and lists of maps `[[tables]]`:

```onion
val table: Map[String, Object] = ["name": "x", "server": ["port": 8080], "jobs": [["id": 1], ["id": 2]]]
println(Toml::stringify(table))
// name = "x"
//
// [server]
// port = 8080
//
// [[jobs]]
// id = 1
//
// [[jobs]]
// id = 2
```

TOML has no null. An entry whose value is `null` is left out, and a `null` in a list throws `IllegalArgumentException`.

<!-- en: dc1c197032 todo -->
## Xml Module

Reads and writes XML (`onion.Xml`), such as a feed, an invoice or a `pom.xml`.

```onion
val feed = Xml::parse("<feed><item id=\"1\"><title>First</title></item></feed>")
foreach item in feed.all("item") {
  println("" + item.attribute("id") + ": " + item.textOf("title"))     // 1: First
}
val pom = file"pom.xml".xml()                   // reads a file, in the encoding it names
```

`Xml::parse` gives the root, an `Xml.Element`:

| Method | What it gives |
|---|---|
| `e.name()` | The name, with its prefix, as in `svg:rect` |
| `e.attribute(name)`, `e.attributes()` | One attribute (or `null`), or a `Map` of all |
| `e.child(name)` | The first element directly inside with this name, or `null` |
| `e.children()`, `e.children(name)` | The elements directly inside, all or with this name |
| `e.all(name)` | Every element with this name inside, however deep |
| `e.text()` | All the text inside |
| `e.textOf(name)` | The text of `child(name)`, or `null` |
| `e.nodes()` | Elements and texts directly inside, in order |

To write XML, build elements. An attribute or a node may be any value; `&` and `<` are escaped:

```onion
val order = new Xml.Element("order", ["id": 7], [new Xml.Element("note", ["fast & safe"])])
println(Xml::stringify(order))      // <order id="7"><note>fast &amp; safe</note></order>
println(Xml::pretty(order))         // the same over several lines
```

- XML from a stranger is safe to read. `Xml::parse` never opens a file or an address that the text names, and refuses entities that the text defines.
- A text that is not XML throws `Xml.XmlParseException`; `getLine()` is the line. `Xml::parseOrNull(text)` gives `null` instead.
- `Xml::parseBytes(bytes)` reads bytes in the encoding that the document names, such as Shift_JIS.
- `Xml::escape(text)` escapes a text for XML that a program puts together itself.
- Comments and processing instructions are left out.

<!-- en: 3820af7481 -->
## Módulo Config

Lê configurações em JSON por caminhos com pontos, que variáveis de ambiente podem substituir (`onion.Config`). Para YAML ou TOML, use [`Yaml`](#yaml-module) ou [`Toml`](#toml-module):

```onion
val config = Config::loadJson("config.json")          // reads + parses a JSON file
val config2 = Config::parseJson("{\"port\": 8080}")   // parses a JSON string directly

Config::get(config, "database.host")                   // raw value, or null if not found
Config::getString(config, "database.host", "localhost")
Config::getInt(config, "database.port", 5432)         // the default if the number is a fraction or out of Int range
Config::getLong(config, "database.maxConnections", 10L)
Config::getDouble(config, "database.timeout", 30.0)
Config::getBoolean(config, "database.ssl", false)
```

Um caminho atravessa objetos e listas. Um número nele é um índice de lista:

```onion
val config = Config::parseJson("{\"users\": [{\"name\": \"Alice\"}, {\"name\": \"Bob\"}]}")
Config::getString(config, "users.0.name", "unknown")   // "Alice"
```

A configuração pode ser qualquer `Map` e `List`, não só JSON lido. Um mapa criado com um literal ou um `HashMap` do Java funciona da mesma forma.

Uma chave ausente, um índice fora do intervalo e um valor de outro tipo dão o valor padrão. Os métodos numéricos também leem um número escrito como texto. `hasPath` diz se um caminho existe:

```onion
Config::hasPath(config, "database.host")   // true / false
```

`getEnv` lê uma variável de ambiente. `getWithEnvOverride` lê um caminho, mas a variável vence quando está definida:

```onion
Config::getEnv("PORT", "3000")
Config::getWithEnvOverride(config, "database.host", "DB_HOST", "localhost")
```

`Config::env` lê várias variáveis em um registro, segundo seu shape JSON:

```onion
record Settings(databaseUrl: String, workers: Int = 4) { shape doc = json }

val settings = Config::env(Settings::doc())   // DATABASE_URL and WORKERS
```

- Os campos do registro são escalares. Só pode faltar um campo `T?` ou com valor padrão, e uma variável vazia conta como não definida.
- Uma `IllegalStateException` cita todas as variáveis que faltam ou não servem.
- `Config::env(shape, variables)` lê um mapa em vez disso, para testes.

<!-- en: 3779ad846f -->
## Módulo Csv

Leitura e escrita de CSV conforme o RFC 4180, sem dependências (`onion.Csv`, importado automaticamente). Aceita campos entre aspas, vírgulas e quebras de linha dentro de um campo e aspas duplicadas. Um campo entre aspas não fechado lança `IllegalArgumentException` com a linha em que as aspas foram abertas, em vez de engolir o restante da entrada.

```onion
val rows = Csv::parse(text)                  // List of List of String
val recs = Csv::parseWithHeader(text)        // List of Map (header -> value)
                                             // a repeated header keeps its last column;
                                             // a different value in an earlier one throws

Csv::column(rows, 0)                          // one positional column
Csv::columnByName(recs, "age")                // one header-named column

val out  = Csv::stringify(rows)               // rows -> CSV text
val out2 = Csv::stringifyWithHeader(recs)     // records -> CSV (inverse of parseWithHeader)
```

<!-- en: 0b59d9f643 -->
## Módulo Hash

Resumos criptográficos e somas de verificação (`onion.Hash`). Cada função processa os bytes UTF-8 de uma string e devolve um resumo hexadecimal em minúsculas.

```onion
Hash::sha256("password")   // 64-char hex
Hash::sha512(text)         // 128-char hex
Hash::md5(text) / Hash::sha1(text)   // checksums / interop (not collision-safe)
```

Para processar bytes como estão, como os de um arquivo, use as variantes `...Bytes`. O resumo coincide com o de `sha256sum`, mesmo para um arquivo que não é texto UTF-8:

```onion
Hash::sha256Bytes(Files::readBytes("photo.jpg"))   // 64-char hex
Hash::md5Bytes(bytes) / Hash::sha1Bytes(bytes) / Hash::sha512Bytes(bytes)
```

Para uma senha, use estas duas. Elas são lentas de propósito e acrescentam um sal a cada senha:

```onion
val stored = Hash::password("open sesame")       // the text to keep
Hash::checkPassword("open sesame", stored)       // true; false when stored is null
```

Para assinar uma mensagem com uma chave compartilhada, como fazem os webhooks, use `Hash::hmacSha256(key, text)`. Compare assinaturas com `Hash::same`, que leva o mesmo tempo onde quer que os textos difiram:

```onion
def isFromPartner(body: String, signature: String, key: String): Boolean =
  Hash::same(Hash::hmacSha256(key, body), signature)
```

`Hash::hmacSha256Bytes(key, bytes)` assina bytes com uma chave em bytes.

Cada resumo também é um método de extensão embutido de `String`, então pode ser encadeado em vez de chamado de forma estática:

```onion
"password".sha256()        // same as Hash::sha256("password")
"x".base64Encode().sha256().substring(0, 8)   // chains with Codec below
```

`Hash::sha256(text)` e os demais resumos tratam um texto `null` como vazio.

<!-- en: 9a4294e10d -->
## Módulo Codec

Codificação e decodificação de texto (`onion.Codec`): Base64, hexadecimal e a forma de URL (com porcentagem).

```onion
val enc = Codec::base64Encode("Hello")    // "SGVsbG8="
Codec::base64Decode(enc)                  // "Hello"
Codec::hexEncode("Hi")
Codec::hexDecode("4869")
Codec::urlEncode("a b&c")
Codec::urlDecode(s)
Codec::base64UrlEncode("a?b>")            // "YT9iPg", as in a JWT; Codec::base64UrlDecode reads it
```

Para bytes, como os de uma imagem, cada forma tem um par que termina em `Bytes`:

| De bytes para texto | De texto para bytes |
|---|---|
| `Codec::base64EncodeBytes(bytes)` | `Codec::base64DecodeBytes(text)` |
| `Codec::base64UrlEncodeBytes(bytes)` | `Codec::base64UrlDecodeBytes(text)` |
| `Codec::hexEncodeBytes(bytes)` | `Codec::hexDecodeBytes(text)` |

- `base64Decode` ignora espaços em branco, então a quebra de linha final de um arquivo ou as linhas de 76 colunas de `base64` são decodificadas como estão. Uma marca de ordem de bytes no início (um arquivo salvo como "UTF-8 com BOM") também é ignorada.
- Uma entrada inválida lança `IllegalArgumentException` e diz qual é o problema, por exemplo `invalid Base64 character '!' at index 10` (um caractere invisível ou não ASCII aparece como `U+00A0`) ou `invalid % escape at index 3 in "100%zz"`.

Também são métodos de extensão embutidos de `String`:

```onion
"Hello".base64Encode().base64Decode()   // "Hello"
"Hi".hexEncode()
"4869".hexDecode()
"a b&c".urlEncode()
s.urlDecode()
```

<!-- en: 532ef96087 -->
## Módulo Url

Um endereço web separado em partes, e montado sem colar textos (`onion.Url`).

```onion
val api = Url::of("https://api.example.com/v1")
val page = api.child("users").child("Ann Lee").withQuery("page", 2)
println(page)                    // https://api.example.com/v1/users/Ann%20Lee?page=2

page.host()                      // "api.example.com"
page.port()                      // 443, the scheme's own when none is written
page.segments()                  // ["v1", "users", "Ann Lee"]
page.query("page")               // "2", or null when it is absent
page.resolve("../groups")        // https://api.example.com/v1/groups
```

| Chamada | Resultado |
|---|---|
| `Url::parse(text)` | O endereço, ou `null` quando o texto não é um com esquema e host |
| `Url::of(text)` | O mesmo, mas lança `IllegalArgumentException` |
| `u.scheme()`, `u.path()`, `u.fragment()` | As outras partes. `path` continua com os escapes |
| `u.query()`, `u.queryAll(name)` | A consulta como `Map`; todos os valores de um nome repetido |
| `u.child(name)` | Um nível abaixo, sem a consulta. Uma `/` no nome é escapada; `..` é recusado |
| `u.withPath(path)`, `u.withFragment(text)` | Outro caminho ou fragmento |
| `u.withQuery(name, value)`, `u.addQuery(name, value)`, `u.withoutQuery(name)` | Substitui, acrescenta ou remove um valor da consulta |
| `u.resolve(link)` | Aonde leva um link dessa página |

Uma `Url` nunca muda: cada um destes métodos dá outra. Passe-a a `Http` como texto: `Http::get(u.toString())`.

<!-- en: b5a6d5288a -->
## Módulo Crypt

Criptografa um texto ou bytes com uma chave que os dois lados possuem (`onion.Crypt`, AES-256-GCM).

```onion
val key = Crypt::newKey()                       // make it once, keep it in the environment
val hidden = Crypt::encrypt(key, "4111-1111")   // "v1.l40MPCTK..."
Crypt::decrypt(key, hidden)                     // "4111-1111"
```

- `Crypt::decrypt` dá `null` quando a chave é outra ou quando um único caractere do texto foi alterado.
- Cada chamada de `Crypt::encrypt` dá um texto diferente, então dois segredos iguais não parecem iguais.
- O resultado tem apenas letras, dígitos, `.`, `-` e `_`. Ele cabe em um cookie, uma URL ou uma coluna.
- Para bytes, use `Crypt::encryptBytes(key, bytes)` e `Crypt::decryptBytes(key, hidden)`.
- Um texto que não é uma chave lança `IllegalArgumentException`.
- Para a senha com que alguém entra no sistema, use `Hash::password`. Ela não pode ser revertida.

<!-- en: 6dd386f006 -->
## Módulo Stats

Cálculos sobre uma lista de números (`onion.Stats`). `sum` é exata para o tipo dos elementos; os outros cálculos aceitam `List[Int]`, `List[Long]` ou `List[Double]` e trabalham em precisão dupla.

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.sum()             // 100   (an Int; Stats::sum(xs) is the same call)
Stats::average(xs)   // 25.0       Stats::median(xs)   // 25.0
Stats::min(xs) / Stats::max(xs)    // 10.0 / 40.0
Stats::variance(xs) / Stats::stddev(xs)
```

`sum` funciona com listas de `Int`, `Long`, `Double`, `Float`, `BigInteger` e `BigDecimal` (por meio de `onion.typeclass.Numeric`). `Int` e `Long` lançam `ArithmeticException` em caso de estouro, `BigDecimal` é exato e um elemento `null` é pulado. Uma lista com outro tipo de elemento (`Short`, `Number`) é E0119; escreva `xs.sumBy { x -> x.doubleValue() }`. Para o total de uma lista de `Int` como `Double`, escreva `(xs.sum() as Double)`.

`xs.min()` e `xs.max()` são outros métodos, os da própria lista. Eles dão o tipo dos elementos e lançam `NoSuchElementException` para uma lista vazia. `Stats::min` e `Stats::max` dão um `Double`, e `0.0` para uma lista vazia:

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.min()             // 10   (Int — the list's own min, not onion.Stats::min)
Stats::min(xs)       // 10.0 (Double, and 0.0 rather than a throw for [])
```

<!-- en: 486932eeff -->
## Módulo Format

Formatação legível e independente da localidade (`onion.Format`): separador de milhares, casas decimais, tamanhos e durações. Para separar os milhares de um número inteiro, use `Format::integer`; `Format::number` separa os de um `Double` e o arredonda para um número fixo de casas decimais.

```onion
Format::integer(1234567)          // "1,234,567"  (thousands separator / digit grouping)
Format::number(1234.5678, 2)      // "1,234.57"
Format::fixed(3.14159, 2)         // "3.14"
Format::percent(0.756, 1)         // "75.6%"
Format::bytes(1536)               // "1.5 KB"  (1024-based)
Format::duration(3661)            // "1h 1m 1s"
Format::duration(java.time.Duration::ofMillis(2500))   // "2s 500ms"
Format::parseDuration("1h30m")    // a java.time.Duration; also "2d 4h", "1.5s", "250ms", "PT1H30M"; null for "90"
Format::ordinal(21)               // "21st"
Format::format(java.time.LocalDate::of(2026, 12, 24), "d MMM yyyy")   // "24 Dec 2026"; any java.time value; also date.format("...")
```

Cada função também é um método de extensão embutido do seu tipo numérico (`Long` para `integer`/`bytes`/`duration`/`ordinal`, `Double` para `number`/`fixed`/`percent`):

```onion
(1536L).bytes()                   // "1.5 KB"
(3661L).duration()                // "1h 1m 1s"
(21L).ordinal()                   // "21st"
(0.756).percent(1)                // "75.6%"
(3.14159).fixed(2)                // "3.14"
```

<!-- en: 9afda27306 -->
## Módulo Text

Layout de texto para o console (`onion.Text`): quebra de linha, recuo e tabelas alinhadas.

```onion
Text::wrap("a long sentence ...", 40)   // List of wrapped lines
Text::indent("a\nb", "> ")              // "> a\n> b"
Text::dedent("    a\n    b")            // "a\nb"

Text::table([["Name", "Dept"], ["Alice", "Eng"], ["Bob", "Sales"]])
// Name   Dept
// Alice  Eng
// Bob    Sales

// With a header, cells may be of any type, and numbers line up on the right.
Text::table(["Item", "Qty"], [["Apple", 5], ["Melon", 12]])
// Item   Qty
// -----  ---
// Apple    5
// Melon   12
```

`wrap` e `table` medem a largura em colunas do terminal: um caractere de largura total (japonês, chinês, coreano) conta como dois. `wrap` quebra nos espaços e também entre caracteres de largura total, então um texto sem espaços também é quebrado:

```onion
Text::wrap("吾輩は猫である。名前はまだ無い。", 10)
// ["吾輩は猫で", "ある。名前", "はまだ無", "い。"]
```

Uma pontuação de fechamento (`。`, `」`) nunca começa uma linha, e um colchete de abertura (`「`) nunca a termina. O coreano separa as palavras com espaços, então uma palavra coreana nunca é partida: `Text::wrap("나는 학교에 갑니다", 10)` é `["나는", "학교에", "갑니다"]`.

Cada função também é um método de extensão embutido do seu receptor (`String` para `wrap`/`indent`/`dedent`, `List` para `table`):

```onion
"a long sentence ...".wrap(40)    // List of wrapped lines
"a\nb".indent("> ")                // "> a\n> b"
[["Name", "Dept"], ["Alice", "Eng"]].table()
```

<!-- en: f1900b0b6f -->
## Módulo Proc

Execução de processos em scripts (`onion.Proc`):

```onion
val r = Proc::capture("git", "status")  // r.status() / r.stdout() / r.stderr() / r.succeeded() / r.failed()
Proc::run("ls", "-la")                  // stdout as String (throws on failure)
Proc::exec("make", "build")             // exit code, output passes through
Proc::run(["git", "log"] + options)     // each of them also takes the command as a List
Proc::captureIn("/tmp", "ls")           // ...In variants set the working directory
Proc::runIn("/tmp", "ls")               // like run, but in the given working directory
Proc::execIn("/tmp", "make", "build")   // like exec, but in the given working directory
```

Cada comando é executado diretamente, sem shell: uma string com pipes, redirecionamento ou `&&` chega ao sistema operacional como está, sem interpretação. Para a sintaxe do shell, execute um explicitamente: `Proc::capture("sh", "-c", "ls | wc -l")`.

`Proc::command` monta um comando que precisa de mais do que seus argumentos:

```onion
val sorted = Proc::command("sort", "-r")
  .input("b\na\n")              // its standard input; without it, the input is empty
  .env("LC_ALL", "C")           // on top of the inherited variables; null removes one
  .dir("/tmp")                  // working directory
  .timeoutSeconds(5)            // or timeoutMillis(n)
  .run()                        // or capture() or exec(), as above
```

- Cada passo devolve um novo comando, então é possível guardar um e executá-lo de novo.
- Um comando que passa do seu limite de tempo é interrompido, junto com os processos que iniciou. `run()` e `exec()` então lançam uma exceção, e `capture()` devolve um resultado cujo `timedOut()` é true.

<!-- en: a8fa4fa521 -->
## Módulo Args

Leitura de argumentos da linha de comando (`onion.Args`):

```onion
val parsed = Args::parse(args)
parsed.flag("verbose")                  // --verbose
parsed.option("out", "a.out")           // --out path (with default)
parsed.option("out")                    // --out path, or null if absent
parsed.intOption("level", 3)              // default only when absent; "--level x" throws
parsed.positional()                     // List of non-option arguments
```

Chame `flag`/`option` antes de `positional()`: `--name value` pode ser uma opção, ou um sinalizador mais um argumento posicional, e isso é decidido na consulta. Um `positional()` lido antes não tem esse valor.

<!-- en: f40ef2d932 -->
## Módulo Cli

O que um `def main(...)` de nível superior e uma `tool` usam para ler seus argumentos (`onion.Cli`; veja [Tools e capacidades](../guide/tools.md)). Para ler argumentos à mão, use `Args`, acima. `Cli` é para um script que quer as mesmas regras do código gerado:

```onion
import { onion.Cli; }

// spec entries: "name" (positional), "name=" (--name VALUE), "name?" (--name switch)
val args: String[] = Cli::parse(rawArgs, "path,top=,verbose?")

Cli::parseInt("count", "5")             // typed conversion; exits with a usage
Cli::parseLong("size", "100")           // message (not an exception) on a bad value
Cli::parseDouble("ratio", "3.14")
Cli::parseBoolean("loud", "true")       // accepts true/false only, unlike Boolean::parseBoolean

Cli::rest(rawArgs, 2)                   // trailing positionals from index 2 on, for a String[] rest param
Cli::requireArgs(rawArgs, 1, "<name> [more...]")  // usage-and-exit if fewer than 1 argument given

Cli::kebab("makeSample")                // "make-sample": the flag spelling usage shows
```

Uma entrada de sinalizador corresponde ao próprio nome e à forma kebab-case, então `"makeSample?"` aceita `--make-sample` e `--makeSample`.

`Cli::tryParse(args, specString)` devolve um `Outcome[String[]]`. Não escreve nada nem encerra o programa.

<!-- en: 1c2b7da04e -->
## Métodos das coleções

Uma lista, um conjunto, um mapa e um array têm estes métodos sem importação:

```onion
xs.map { x -> x * 2 }.filter { x -> x > 0 }
people.sortedBy { p -> p.age() }        // a new List, youngest first
```

<!-- en: c6b033e6dc -->
### Criar uma coleção

| Para criar | Escreva |
|---|---|
| uma lista | `[1, 2, 3]`, ou `[]` com um tipo declarado |
| um mapa | `["a": 1]`, ou `[:]` com um tipo declarado |
| um conjunto | `[1, 2].toSet`, ou `new HashSet[Int]()` |
| inteiros consecutivos | `0..<5` (`(0..<5).toList` para uma lista) |
| inteiros com um passo | `(0..<10).step(2)`, que é `[0, 2, 4, 6, 8]` |
| uma entrada de mapa | `new AbstractMap.SimpleEntry[String, String]("name", "Alice")` |
| uma lista a partir de um array | `args.toList` |
| uma lista que não pode ser modificada | `Collections::unmodifiableList(xs)` |

Não há uma classe `Colls::` para chamar. `Colls::map(xs, f)` é E0003: escreva `xs.map(f)`.

<!-- en: 1667c5b038 -->
### Utilitários para listas, conjuntos e mapas

Todos podem ser encadeados:

```onion
xs.concat(ys)                     // elements of xs followed by elements of ys
xs + ys                           // same as concat (also xs.plus(ys), xs += ys); a new List
xs.associateBy { x -> key(x) }    // Map key -> element; a later element wins a shared key
xs.associateWith { x -> f(x) }    // Map element -> f(element), in order
xs.indexOfFirst { x -> x > 6 }    // index of the first match, or -1
xs.maxOrNull()  // like max()/min(), but null for an empty list
xs.minOrNull()
foreach (i, x) in xs.withIndex() { ... }   // withIndex(): ordered Map index -> element
xs.mapNotNull { x -> f(x) }       // map, without the nulls f gives
xs.filterIsInstance(Circle::class) // the elements that are a Circle, as a List[Circle]
xs.reversed()                     // from the last to the first; also (1..3).reversed()
xs.mapIndexed { i, x -> x + i }   // map with each element's index
xs.forEachIndexed { i, x -> ... } // forEach with each element's index
[[1, 2], [3, 4]].flatten()        // [1, 2, 3, 4] - one level of nesting removed
xs.flatMap { x -> [x, x] }        // maps each element to a list, then flattens one level
                                   // (bind is an alias, used by do[List] { x <- xs; ... })
xs.partition { x -> x > 1 }       // [matching, nonMatching] - two Lists
xs.zip(ys)                        // a List[Pair[A, B]]: `foreach (x, y) in xs.zip(ys)`
xs.zip(ys) { x, y -> x * y }      // the function of each pair
xs.toSet()                        // Set built from xs's elements
xs.distinct()                     // duplicates removed, first-seen order preserved
xs.slice(0, 2)                    // sublist [0, 2), clamped into range
xs.sorted()                       // new List, ascending (elements must be Comparable)
xs.sortedDescending()             // new List, descending
xs.sortedByDescending { x -> x }  // like sortedBy, but descending
xs.head()                         // first element, or null if empty (alias for first)
xs.first()                        // first element, or null if empty
xs.last()                         // last element, or null if empty
xs.tail()                         // all but the first element (throws on an empty list)
xs.take(2) / xs.drop(1)           // first n elements / all but the first n; n is clamped
xs.takeLast(2) / xs.dropLast(1)   // last n elements / all but the last n; n is clamped
xs.takeWhile { x -> x < 3 }       // longest leading run matching the predicate
xs.dropWhile { x -> x < 3 }       // xs with that leading run removed
xs.zip(ys)                        // Pair(x0, y0), Pair(x1, y1), ... - as many as the shorter list has
xs.zip(ys).toMap()                // Map x0 -> y0, ...: from a list of Pair or of Map.Entry; the later one wins
xs.groupBy { x -> x % 2 }         // Map from key to the List of elements with that key
xs.join(", ", "[", "]")           // "[1, 2, 3]" - with a prefix and a suffix
xs.mkString(", ")                 // "1, 2, 3" - joins elements into a String (join is an alias)
xs.isNotEmpty()                   // true - the negation of isEmpty
m.filterMap { k, v -> k == "name" }   // Map with only the matching entries
xs.any { x -> x > 1 }             // true if some element matches
xs.all { x -> x > 0 }             // true if every element matches
xs.none { x -> x > 5 }            // true if no element matches
xs.find { x -> x > 1 }            // first matching element, or null
xs.forEach { x -> println(x) }    // runs an action per element, returns nothing
xs.count { x -> x > 1 }           // how many elements match
xs.scan(0) { acc, x -> acc + x }  // [0, x0, x0 + x1, ...] - fold that keeps every step
xs.reverse()                      // new List, elements in reverse order
xs.contains(2)                    // true if some element equals 2
xs.isEmpty()                      // true if xs has no elements
xs.size()                         // element count
m.get("key")                      // value for "key", or null if absent
m.containsKey("key")              // true if the map has a "key" entry
args.toList                       // a Java array (e.g. main's String[]) as a List
```

`contains`, `isEmpty`, `size`, `get`, `containsKey` e `forEach` são métodos Java da própria coleção. Se uma lista veio do Java e pode ser `null`, escreva `xs?.forEach(action)`.

<!-- en: d7d4f5d98b -->
### Lotes, janelas e cálculos com um seletor

Estes também podem ser encadeados:

```onion
xs.chunked(3)                     // [[1,2,3],[4,5,6],[7]] - batches of at most 3, last may be smaller
xs.windowed(3)                    // [[1,2,3],[2,3,4],[3,4,5]] - sliding windows, one step at a time
ps.sumBy((p) -> p.age())          // Int - sum of the selector, typed by it as sum is (Long, Double, ...)
ps.averageBy((p) -> p.age())      // Double - average of the selector, 0.0 if empty
ps.maxBy((p) -> p.age())          // the element with the greatest key, null if empty
ps.minBy((p) -> p.born())         // the element with the smallest key: a number, a date, an amount, a string

xs.chunked(2).map { b -> (b as List).size() }   // chains like any other pipeline stage
```

<!-- en: 1895f1992e -->
## Http

Utilitários de cliente HTTP (usa o HttpClient do Java 11+).

<!-- en: badaf40bdc -->
### Requisições GET

```
Http::get(url): String
Http::get(url, headers): String    // headers: ["Name1", "Value1", ...]
```

<!-- en: 65b7cc1e2b -->
### Requisições POST

```
Http::post(url, body): String
Http::postJson(url, jsonBody): String    // Sets Content-Type: application/json
Http::post(url, body, headers): String   // headers: as for get
```

<!-- en: 3cc72fd353 -->
### O objeto Response

```
Http::getResponse(url): Response                  // status/body/headers, instead of just the body
Http::getResponse(url, headers): Response         // headers: as for get
Http::postResponse(url, body): Response
Http::postResponse(url, body, headers): Response
```

`Response` tem os acessores `status(): Int`, `body(): String` e `headers(): List` (`r.status` sem parênteses chama o mesmo método), além de `isOk(): Boolean` (2xx), `isError(): Boolean` (4xx/5xx) e `header(name): String?` (o primeiro valor desse cabeçalho, sem distinguir maiúsculas). Use-os quando o código de status ou os cabeçalhos importam, não só o corpo.

<!-- en: 77893e94cb -->
### Montar uma requisição

Para qualquer método, cabeçalhos próprios, um corpo e um tempo limite, monte a requisição e envie-a com `send()`. `send()` devolve um `Result[Http.Response, Http.HttpFailure]` (veja o módulo Result, acima), que separa dois desfechos:

- **`Ok(response)`**: o servidor respondeu, *seja qual for o status*. Um 404 ou um 500 também é um `Ok`; verifique `status`, `isOk()` ou `isError()` no `Response`.
- **`Err(failure)`**: nenhuma resposta chegou. O `Http.HttpFailure` diz por quê.

```
val r = Http::request("POST", "https://api.example.com/v1/messages")
  .header("content-type", "application/json")
  .header("x-api-key", key)
  .body(json)
  .timeoutSeconds(120)
  .send()                                  // Result[Http.Response, Http.HttpFailure]

if r.isOk() {
  val res = r.get()
  if res.isError() {
    IO::println("the API said no: #{res.status} #{res.body}")
  } else {
    IO::println(res.body)
  }
} else {
  val f = r.getError()
  f.kind() match {
    case "timeout" => IO::println("gave up after 120 s")
    case "connect" => IO::println("could not reach #{f.url()}: #{f.message()}")
    case _ => IO::println("connection broke: #{f.message()}")
  }
}
```

Os dois desfechos também podem ser casados por caso. Os tipos vêm dos argumentos de tipo do `Result`, então `ok.value()` é um `Http.Response` e `no.error()` um `Http.HttpFailure`, e o `match` não precisa de `case _`:

```
Http::request("GET", url).send() match {
  case ok: Result.Ok => IO::println("HTTP #{ok.value().status}")
  case no: Result.Err => IO::println("no response (#{no.error().kind()})")
}
```

Valem os combinadores habituais de `Result`. `fold` reduz os dois desfechos a um valor, `map` age sobre a resposta, e `do[Result]` encadeia requisições e para na primeira que não teve resposta:

```
val line = r.fold((f) -> "no response: #{f.kind()}", (res) -> "HTTP #{res.status}")
val body = r.map { res -> res.body }.getOrElse("")
val both = do[Result] {
  a <- Http::request("GET", urlA).send()
  b <- Http::request("GET", urlB).send()
  yield a.status + b.status
}
```

Para um script que deve simplesmente parar quando não há resposta, use `sendOrThrow()`. Ele devolve o `Response` e relança a exceção original: `java.net.http.HttpTimeoutException` ou outra `java.io.IOException`. Já `send().getOrThrow()` envolveria o texto da falha em uma `RuntimeException`.

```
Http::request(method, url): Http.Request   // method sent as written: "GET", "PUT", "PATCH", ...
  .header(name, value)                     // adds a header (a repeated name is sent twice)
  .headers(pairs)                          // adds ["Name1", "Value1", ...]
  .body(text)                              // UTF-8 body; without one, no body is sent
  .bodyBytes(bytes)                        // a body that is not text
  .timeoutSeconds(n) / .timeoutMillis(n)   // per-request timeout (default: none)
  .send(): Result[Http.Response, Http.HttpFailure]
  .sendOrThrow(): Http.Response            // throws on no response
  .download(path): Long                    // writes the body to a file; its size

Http.HttpFailure                           // a value, never thrown
  .kind(): String                          // "timeout" | "connect" | "io"
  .isTimeout() / .isConnect(): Boolean
  .method() / .url() / .message(): String
  .cause(): Throwable                      // the underlying exception
```

- `kind` é um destes valores:
  - `"timeout"`: o tempo limite da requisição se esgotou.
  - `"connect"`: nenhuma conexão foi feita. Isso inclui recusa, host desconhecido, host inalcançável, o limite de 30 segundos para conectar e uma falha na negociação TLS.
  - `"io"`: a conexão caiu durante o envio ou o recebimento.
- Conectar tem limite de 30 segundos, com ou sem um tempo limite para a requisição.
- Uma `Request` é imutável: cada passo devolve uma nova, então uma requisição base com cabeçalhos de autenticação pode ser compartilhada e ampliada.
- Erros de programação não são desfechos, então lançam `IllegalArgumentException` no passo em que aparecem, não em `send()`. São eles:
  - uma URL ou um método malformados
  - um nome ou valor de cabeçalho null
  - um cabeçalho que o próprio cliente do JDK controla (`Host`, `Content-Length`, ...)
  - um tempo limite que não é positivo
- Uma URL que vem de fora do programa, como a digitada por um usuário, não é um erro de programação. Verifique-a antes: `if !Http::isUrl(text) { ... }`. Isso olha só o texto, então o host ainda pode estar dentro da sua própria rede.
- Efeitos: montar é puro. `send()`/`sendOrThrow()` são `net`, e `download` é `net` e `write`. `--plan` segue os passos até uma URL literal e mostra seu host (`net api.example.com`).

<!-- en: 8762da3d53 -->
### Corpos binários e downloads

```
Http::getBytes(url): byte[]
Http::download(url, path): Long          // streams to disk; returns the size in bytes
response.bytes(): byte[]                 // on any Http.Response
```

- `getBytes` e `download` lançam `IOException` para um status diferente de 2xx. Uma página de erro nunca é salva como se fosse o arquivo.
- `download` nunca mantém o corpo inteiro na memória. O arquivo só aparece quando chegou por completo, então uma conexão perdida deixa o arquivo antigo como estava.
- Para um download que precisa de um cabeçalho, monte a requisição: `Http::request("GET", url).header("Authorization", "Bearer t").download("report.pdf")`.
- `response.body()` decodifica com o conjunto de caracteres que o servidor informa, e com UTF-8 quando ele não informa nenhum.

<!-- en: 304bc77c80 -->
### Outros métodos

```
Http::put(url, body): String
Http::delete(url): String
```

<!-- en: c27a663dfd -->
### Utilitários para URL

```
Http::isUrl(str): Boolean                // an absolute http or https URL
Http::encodeUrl(str): String
Http::decodeUrl(str): String            // same as Codec::urlDecode
Http::buildQuery(params): String        // params: alternating keys and values
Http::buildUrl(baseUrl, params): String // appends "?"/"&" + buildQuery(params)
```

<!-- en: 696d5ce6dd -->
### Exemplo

```
val response: String = Http::get("https://api.example.com/data");
val data: Object = Json::parse(response);

val postResponse: String = Http::postJson(
  "https://api.example.com/users",
  "{\"name\": \"Bob\"}"
);
```

<!-- en: 3cc1c0c1a1 -->
## HttpResource

O objeto por trás do literal `http"…"` (forma dinâmica: `http(url)`), devolvido por `onion.Resources::http`. Ele reúne uma URL e os métodos de requisição para esse endpoint, então buscar e interpretar cabe em uma expressão:

```onion
val h = http"https://api.example.com/users"
h.url()                                // the underlying URL string

h.get()                                // GET, response body as String
h.get(["Authorization", "Bearer t"])   // GET with headers (alternating names/values)
h.getJson()                            // GET, body parsed as JSON (see Json::parse)
h.bytes()                              // GET, response body as byte[]; throws unless 2xx
h.download("users.zip")                // GET to a file, streamed; throws unless 2xx

h.post("body text")                    // POST, response body as String
h.postJson("{\"name\": \"Bob\"}")      // POST with Content-Type: application/json
h.put("body text")                     // PUT, response body as String
h.delete()                             // DELETE, response body as String
```

`read(shape)` faz um GET e lê o corpo com o `Shape[T]` que você passa. Uma falha, de transporte ou de leitura, leva esta URL no `Defect` resultante (assim ele diz *qual endpoint*):

```onion
val o: Outcome[Config] = http"https://api.example.com/config".read(shape)   // Outcome[T], not an exception
```

`eachLine(shape)` faz um GET e lê um valor por linha do corpo. Guarda tanto as linhas lidas com sucesso quanto os `Defect` das que falharam, cada um com sua linha na resposta. Uma falha de transporte é um único defeito, não uma exceção:

```onion
val results: List[Outcome[Row]] = http"https://api.example.com/feed".eachLine(shape)
```

`request(method)` dá a montagem completa de `Http::request`, já com a URL deste recurso, para o que os métodos acima não cobrem: um cabeçalho, um tempo limite, um corpo em qualquer método ou o status da resposta:

```onion
val res = http"https://api.example.com/x".request("GET")
  .header("Authorization", "Bearer t")
  .timeoutSeconds(5)
  .send()                                // Result[Http.Response, Http.HttpFailure]
```

---

<!-- en: 6d1a0c8fca -->
## DateTime

Utilitários de data e hora com milissegundos desde a época Unix.

<!-- en: 0a1db92965 -->
### Hora atual

```
DateTime::now(): Long              // Current epoch milliseconds
DateTime::nowString(): String      // ISO format (local timezone)
DateTime::nowString(pattern): String
```

<!-- en: b7a8ecfb8a -->
### Leitura

```
DateTime::parse(isoString): Long
DateTime::parse(dateTime, pattern): Long
```

`parse(isoString)` aceita `2026-11-11`, `2026-11-11T10:00[:00]` (fuso local) e um valor com `Z` ou deslocamento (`2026-11-11T10:00:00+09:00`), que é um instante exato.

<!-- en: 86885d20b2 -->
### Formatação

```
DateTime::format(epochMillis): String
DateTime::format(epochMillis, pattern): String
```

<!-- en: 2e46e64276 -->
### Componentes

```
DateTime::year(epochMillis): Int
DateTime::month(epochMillis): Int       // 1-12
DateTime::day(epochMillis): Int         // 1-31
DateTime::hour(epochMillis): Int        // 0-23
DateTime::minute(epochMillis): Int      // 0-59
DateTime::second(epochMillis): Int      // 0-59
DateTime::dayOfWeek(epochMillis): Int   // 1=Monday, 7=Sunday
DateTime::dayOfYear(epochMillis): Int   // 1-366
```

<!-- en: 7bb9322309 -->
### Aritmética

```
DateTime::addDays(epochMillis, days): Long
DateTime::addHours(epochMillis, hours): Long
DateTime::addMinutes(epochMillis, minutes): Long
DateTime::addSeconds(epochMillis, seconds): Long
DateTime::addMonths(epochMillis, months): Long
DateTime::addYears(epochMillis, years): Long
```

`addDays`, `addMonths` e `addYears` movem a data do calendário e mantêm a hora local, mesmo ao cruzar uma mudança de horário de verão. `addHours`, `addMinutes` e `addSeconds` somam tempo decorrido.

<!-- en: 453bd32ab3 -->
### Comparação

```
DateTime::diff(time1, time2): Long        // Difference in milliseconds
DateTime::diffDays(time1, time2): Int
DateTime::diffHours(time1, time2): Long   // whole hours / minutes / seconds
DateTime::diffMinutes(time1, time2): Long
DateTime::diffSeconds(time1, time2): Long
DateTime::isBefore(time1, time2): Boolean
DateTime::isAfter(time1, time2): Boolean
DateTime::dayName(epochMillis): String    // "Friday"  (English, locale-independent)
DateTime::monthName(epochMillis): String  // "March"
```

<!-- en: 8e0293152e -->
### Criação

```
DateTime::of(year, month, day): Long
DateTime::of(year, month, day, hour, minute, second): Long
DateTime::today(): Long                 // = startOfDay(now())
DateTime::startOfDay(epochMillis): Long
DateTime::endOfDay(epochMillis): Long
```

<!-- en: d7fed8272b -->
### Exemplo

```
val now: Long = DateTime::now();
IO::println("Today: " + DateTime::format(now, "yyyy-MM-dd"));

val tomorrow: Long = DateTime::addDays(now, 1);
IO::println("Tomorrow: " + DateTime::format(tomorrow));

val birthday: Long = DateTime::of(1990, 5, 15);
val age: Int = DateTime::diffDays(now, birthday) / 365;
```

---

<!-- en: 37ba999a73 -->
## Net

Sockets TCP. `Http` faz requisições; este módulo fala qualquer protocolo e aceita conexões.

<!-- en: 76959cd1ea -->
### Net::connect

```onion
val conn = Net::connect("example.com", 80)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

`Net::connect(host, port, timeoutMillis)` desiste depois desse tempo, em vez de esperar o limite do sistema operacional, que pode passar de um minuto quando um pacote se perde.

Uma conexão lê com `readLine()` (null no fim do fluxo), `readAll()` (UTF-8, até o outro lado fechar) e `readBytes()`; escreve com `write(text)`, `writeLine(text)` (acrescenta CRLF, que é o que protocolos por linhas esperam) e `writeBytes(bytes)`. Cada escrita é enviada na hora, então nada fica parado em um buffer. `timeout(millis)` limita a espera de uma leitura, `closeWrite()` fecha só a escrita para indicar o fim enquanto ainda se lê, `close()` pode ser chamado várias vezes e `conn.isClosed()` diz se ela já foi fechada.

<!-- en: 9b6c3e30e0 -->
### Net::listen

```onion
val listener = Net::listen("localhost", 0, 4)   // 0 asks the OS for a free port
IO::println("listening on " + listener.port())

val peer = listener.accept()
peer.writeLine("hello " + peer.remoteAddress())
peer.close()
listener.close()
```

A porta 0 pede uma porta livre ao sistema operacional, e `port()` diz qual ele escolheu; assim dá para testar um servidor sem adivinhar um número. Com `"localhost"` ele fica fora da rede; com `null` como host ele escuta em todos os endereços locais. Para liberar uma thread parada em `accept()`, feche o listener; `listener.isClosed()` diz se isso já aconteceu.

`Net::listen(port)` é a forma curta desse último caso: escuta em todos os endereços locais com uma fila de 50 conexões, igual a `Net::listen(null, port, 50)`.

As falhas levam o endereço que falhou, então um `catch` em Onion cita o host em vez de dizer apenas "connection refused".

---

<!-- en: 1568392534 todo -->
## Server

An HTTP/1.1 and WebSocket server, written in Onion — no dependency.

<!-- en: 1151ded1ef todo -->
### Server::start

```onion
val server = Server::start("localhost", 8080)
server.get("/hello/:name") { req -> Server::text("hi " + req.param("name")) }
server.await()
```

`Server::start(port)` binds every local address; `Server::start(host, port)` binds one. Port 0 asks the OS for a free port, which `port()` then reports. `await()` blocks until the process ends. `stop()` stops the server; see [Stopping](#stopping).

<!-- en: 728911f4e7 todo -->
### Routing

A route is a method and a path. A segment written `:name` matches any one segment, and `req.param("name")` returns it, decoded:

```onion
server
  .get("/todos/:id") { req -> Server::text("todo " + req.param("id")) }
  .post("/todos") { req -> Server::text(req.body()).withStatus(201) }
  .delete("/todos/:id") { req -> Server::status(204, "") }
```

| Method | Routes |
|---|---|
| `get`, `post`, `put`, `delete`, `patch` | that HTTP method; `get` also answers HEAD |
| `route(method, path, handler)` | any other method, such as `"OPTIONS"` |
| `handle(path, handler)` | every method |
| `files(prefix, directory)` | the files under a directory (see below) |
| `spa(directory)` | a single-page app: its files, and `index.html` for the addresses it routes itself |
| `handleAll(handler)` | whatever nothing else matched |

- **The more literal route wins.** `/todos/new` is chosen over `/todos/:id`, in whatever order they were added.
- **Without `handleAll`**, a known path with another method is a 405 with an `Allow` header, and an unknown path is a 404.
- **A handler that throws** is a 500. The server keeps running.

`handleAll` is also the place to route with `match`, when paths need a pattern:

```onion
server.handleAll((req) -> req.path() match {
  case re"/users/(\d+)" (id) => Server::json("{\"id\":" + id + "}")
  case "/health" => Server::text("ok")
  case _ => Server::notFound()
})
```

<!-- en: 30ab5ba745 todo -->
### Static files

```onion
server.files("/assets", "public")      // GET /assets/app.css is public/app.css
```

- The content type comes from the extension.
- A directory answers with its `index.html`.
- Files are sent from disk, so a large one does not fill the memory.
- Nothing outside the directory is served: not through `..`, and not through a symbolic link.
- A name that starts with a dot, such as `.env`, is a 404. `.well-known` is the exception.

`files`, `spa` and `Server::file` send no more than the client needs:

| The client | Gets |
|---|---|
| has the file already (`If-None-Match`, `If-Modified-Since`) | a 304 without the content |
| asks for a part (`Range`), as a video player or `curl -C -` does | a 206 with that part, or a 416 if there is none |
| asks for several parts at once | the whole file |

- A file carries an `ETag` and `Last-Modified`, made from its time and size.
- It is sent with `Cache-Control: no-cache`: a browser keeps it, but asks each time whether it changed.
- A file dated before 1981 gets none of these. Repeatable builds give every file such a date, so it says nothing about the version.

For files whose name changes with their content, as in a Vite build, save even the question:

```onion
server.use { req, next ->
  val answer = next.handle(req)
  if req.path().startsWith("/assets/") && answer.status() == 200 {
    answer.withHeader("Cache-Control", "public, max-age=31536000, immutable")
  } else { answer }
}
```

<!-- en: 12063746ae todo -->
### Compression

Text, JSON, scripts, SVG and WebAssembly go out as gzip to clients that take it. That holds for files, handlers and a `WebApi` alike. Answers under 1 KiB are sent as they are.

- `server.compress(false)` turns it off.
- `withHeader("Cache-Control", "no-transform")` leaves one answer as it is. Do that where one answer holds both a secret and text that a stranger can choose: its compressed length tells something about the secret.
- A handler that sets `ETag` or `Last-Modified` on a 200 gets the 304 as well.

<!-- en: 08b380d1cc todo -->
### Request

| Method | Returns |
|---|---|
| `method()`, `path()` | the path is without the query string |
| `param(name)` | what `:name` matched; an error if the route has no such name |
| `longParam(name)` | the same as a `Long`; anything but a whole number is a 404 |
| `params(shape)` | the query parameters as a record, by its `json` shape; what does not fit is a 422 |
| `params()`, `query()` | the query parameters as a `Map`; the raw query string, `""` when absent |
| `body()`, `bytes()` | the body as UTF-8 text, or as it was sent |
| `header(name)`, `headers()` | one header or null; all of them as a `Map` |
| `cookie(name)`, `cookies()` | one cookie or null; all of them as a `Map` |

The body is read in full before the handler runs. A body over 10 MiB is a 413 and reaches no handler. `server.maxBodySize(bytes)` changes the limit, and `server.maxBodySize("/videos", bytes)` that of one path.

<!-- en: 9b7ca06022 todo -->
### Forms and uploads

```onion
server.maxBodySize("/photos", 100L * 1024L * 1024L)
server.post("/photos") { req ->
  val form = req.form()
  val photo = form.file("photo")
  if photo == null { throw Server::failure(422, "no photo") }
  photo.saveTo("photos/" + newId() + ".jpg")
  Server::text("saved " + (form.value("title") ?: "it")).withStatus(201)
}
```

| Method | Returns |
|---|---|
| `form.value(name)`, `form.values(name)`, `form.names()` | the first text of a field or null; all of them; the fields' names |
| `form.file(name)`, `form.files(name)` | the first file of a field or null; all of them |
| `upload.saveTo(path)` | nothing; writes a new file |
| `upload.open()`, `upload.bytes()`, `upload.size()` | the content as a stream or in memory; its length |
| `upload.fileName()`, `upload.contentType()` | what the client says. Do not trust either |

- `req.form()` reads `multipart/form-data` and `application/x-www-form-urlencoded`. Anything else is a 415.
- **A long body does not fill the memory.** Over 1 MiB it waits in a temporary file, which is deleted once the request is answered. The files of all requests take at most half of the free disk space.
- `req.open()` reads any body as a stream, and `req.size()` is its length.
- Save an upload under a name you chose. The client's name may be anything.

<!-- en: 311acb82b8 todo -->
### Long answers

`Server::stream` writes a body bit by bit, so it never has to fit in memory:

```onion
server.get("/numbers.csv") { req ->
  Server::stream("text/csv") { out ->
    foreach i in 1..1000000 { out.write((i + "\n").getBytes("UTF-8")) }
  }
}
```

- It is written after the handler returned, so a slow client takes no handler's turn.
- If it throws, the connection is cut. The client can then tell that the body is not whole.
- `out.flush()` sends what there is so far.

<!-- en: e9a6bab46e todo -->
### Stopping

`stop()` accepts no more connections, waits for the requests in flight, and then closes the rest. Feeds and WebSockets are closed first.

- It waits at most 5 seconds. `server.graceSeconds(n)` changes that. What is not done by then is cut off.
- A server in `await()` stops the same way when the process gets SIGTERM or Ctrl-C.
- `server.onStop { db.close() }` runs once that is done. Several actions run in the order they were added, and one that throws is logged and does not hold up the others.
- Keep the time below what the system allows before it kills the process: 10 seconds under Docker, 30 under Kubernetes.

<!-- en: 4ce277ea2e todo -->
### HTTPS

```onion
val server = Server::startHttps(443, Server::certificate("fullchain.pem", "privkey.pem"))
server.redirectHttp(80)          // sends plain HTTP to HTTPS
server.strictTransport(300L)     // tells browsers to use HTTPS only
```

- The files are PEM, as certbot, acme.sh and mkcert write them. A key with a passphrase is refused.
- **A renewed certificate needs no restart.** The files are looked at every minute. While the new ones cannot be read, the old certificate stays, and the log says why.
- It speaks TLS 1.3, and TLS 1.2 with ciphers that have forward secrecy.
- **Browsers use HTTP/2 by themselves**, and nothing changes for your handlers. One connection carries up to 100 requests at once. `server.http2(false)` turns it off. WebSockets, and plain HTTP, stay on HTTP/1.1.
- `redirectHttp` returns the listener on the other port, which stops with the server.
- `strictTransport(seconds)` cannot be taken back until the time is over. Start with a short one.
- `req.isSecure()` tells whether the client used HTTPS, and `Sessions` then marks its cookie `Secure`.
- `metrics()` has `tls_certificate_expires_timestamp_seconds`, to be warned before it ends.
- Several names: `Server::certificate(...) + Server::certificate(...)`. Each client gets the certificate for the name it asks for, and the first one if there is none.

<!-- en: b4bbf416fb todo -->
### Certificates from Let's Encrypt

```onion
val server = Server::startHttps(443, Server::letsEncrypt("you@example.com", ["example.com"], "certificates"))
server.redirectHttp(80)          // needed: Let's Encrypt looks here for the proof
```

The server gets the certificate by itself, and renews it when a third of its time is left.

- The names must already lead to this machine, and port 80 must be open to the internet.
- Until the first certificate is there, some seconds as a rule, HTTPS connections are refused.
- **Keep the directory**, here `certificates`, from one deployment to the next. It holds the account's key and the certificate, and Let's Encrypt limits how many it gives for the same names in a week.
- When it fails, the log says why. It tries again after 15 minutes, then less and less often.
- A name with a star (`*.example.com`) is refused: port 80 cannot prove it.
- Calling this accepts the terms of Let's Encrypt.
- `Server::acme(directoryUrl, email, names, directory)` uses another authority. Try yours first with Let's Encrypt's staging one, `https://acme-staging-v02.api.letsencrypt.org/directory`.
- With several servers behind one name, get the certificate elsewhere, and use `Server::certificate`.

<!-- en: 025b4bf048 todo -->
### Access log

`server.accessLog()` writes a line through [`Log`](#log-module) for every request, once it is answered:

```text
2026-12-22T09:25:23.120+09:00 INFO  request id=5f0c2a91b3d4e687 method=GET path=/todos/7 status=200 ms=3 bytes=41 client=127.0.0.1
```

- `ONION_LOG_FORMAT=json` makes each line a JSON object, for a log collector.
- A status of 500 or more is a warning, so `ONION_LOG=warn` shows only those.
- An exception from a handler is an error line with its stack trace and the same `id`.
- `req.id()` gives the `id`, to put on your own lines: `Log::info("paid", ["id": req.id()])`. After `server.behindProxy(true)` it is the proxy's `X-Request-Id`, if there is one.
- `cut=true` means that the client was gone before the answer was out. A `refused` line is a connection that sent no valid request.
- The query, the headers and the cookies are left out, since they may hold secrets.

<!-- en: ef024d7ddd todo -->
### Metrics

`server.metrics()` returns counts and timings as the text Prometheus reads. Serve it where only your monitoring can reach it, such as a second server on `localhost`:

```onion
Server::start("localhost", 9100).get("/metrics") { req -> Server::text(server.metrics()) }
```

| Metric | Says |
|---|---|
| `http_requests_total` | answers, by `method`, `route` and `status` |
| `http_request_duration_seconds` | a histogram of how long they took, by `method` and `route` |
| `http_requests_refused_total`, `http_requests_cut_total` | malformed or slow requests; clients gone too early |
| `http_requests_in_flight`, `http_requests_waiting` | requests now; those waiting for `maxConcurrent` |
| `http_connections_open`, `http_websockets_open` | connections now |
| `jvm_heap_used_bytes`, `jvm_heap_max_bytes` | memory |

`route` is the route's pattern, such as `/todos/:id`, so there are never more series than routes. Files are `(file)`, the pages of `spa` `(app)`, `handleAll` `(other)`, and everything else `(none)`.

<!-- en: 3f8d9e45c5 todo -->
### Limits

| Limit | What happens past it |
|---|---|
| 64 handlers at once; `server.maxConcurrent(n)` changes it | further requests wait their turn |
| 10,000 open connections | a new one is closed |
| 2500 of them for one client; `server.maxConnectionsPerClient(n)` changes it | a new one is closed |
| no limit on requests; `server.limitRequests(600, 60L)` allows a client 600 a minute | 429 with `Retry-After` |
| 64 KiB of request line and headers | 431 |
| 10 s for the TLS handshake | the connection is closed |
| 30 s for the headers, and between requests on one connection | 408, or the connection is closed |
| a body that arrives slower than 1000 bytes a second, after a minute's grace | 408 |
| request bodies being received that fill a quarter of the heap | 503 |
| a client that takes less than 64 KiB of a longer answer in a minute | the connection is closed |

- Raise `maxConcurrent` when handlers mostly wait for a database or another service.
- A slow client holds a connection, but never a handler's turn.
- **On Java 24 or later, thousands of connections at once cost little:** they get virtual threads.
  - Short handlers run on them too. At least one processor is always kept free of handlers, so a long calculation holds up nobody.
  - When calculations elsewhere, such as in `Future::async`, take all processors, the server adds threads within about half a second.
  - `ONION_JAVA_OPTS=-Donion.server.virtualThreads=false` turns them off. On Java 21 to 23, `=true` turns them on, which helps with hundreds of busy connections; calculations in `Future::async` can then hold up the server.
- A client is an IPv4 address, or an IPv6 /64 network. An office or a phone network may share one address, so leave some room.
- After `server.behindProxy(true)`, connections are not counted by client, and `limitRequests` goes by `X-Forwarded-For`.
- The limit on connections spares this machine itself, unless you set it.

<!-- en: 5a48f7bf29 todo -->
### Response

| Function | Response |
|---|---|
| `Server::text`, `Server::json`, `Server::html` | 200 with text of that type |
| `Server::bytes(content, contentType)` | 200 with bytes |
| `Server::file(path)` | 200 with one file, sent from disk |
| `Server::notFound()` | 404 |
| `Server::status(code, body)` | anything else |
| `throw Server::failure(code, message)` | an error, from however deep in a handler, as problem JSON |

`Server::file` serves exactly the path it is given. To let a client choose the file, use `files`.

Responses are immutable, so `withStatus`, `withHeader` and `withCookie` hand back a new one:

```onion
val r = Server::json("{\"a\":1}").withStatus(201).withHeader("X-Test", "yes")
```

Building a response touches no socket, so a handler can be tested on its own: read the answer back with `status()`, `body()`, `bytes()` and `header(name)`.

<!-- en: fbaa30d251 todo -->
### Cookies

```onion
val signedIn = Server::text("hi").withCookie("sid", token)
val forAnHour = Server::text("hi").withCookie(Server::cookie("sid", token).maxAgeSeconds(3600).secure(true))
val signedOut = Server::text("bye").withoutCookie("sid")
```

- By default a cookie lasts until the browser closes, covers every path, and is `HttpOnly` and `SameSite=Lax`.
- `Server::cookie` returns a `Server.Cookie`. Its steps are `maxAgeSeconds`, `path`, `domain`, `secure`, `httpOnly` and `sameSite`.
- `req.setCookie(cookie)` sets one from a handler that returns no `Response`.
- The value may be any text. What a cookie cannot hold is percent-encoded, and `req.cookie` decodes it.

<!-- en: f1042f4b6c todo -->
### WebSocket

`server.webSocket(path) { socket -> ... }` routes a connection on which both sides send whenever they like:

```onion
server.webSocket("/rooms/:id") { socket ->
  if !rooms.contains(socket.param("id")) { throw Server::failure(404, "no such room") }
  socket.send("welcome")
  socket.onText { text -> socket.send("you said " + text) }
  socket.onClose { println("gone") }
}
```

| Method | Does |
|---|---|
| `send(text)`, `send(bytes)` | sends a message and returns at once; a client too slow to keep up is disconnected |
| `onText { text -> }`, `onBytes { bytes -> }` | runs for each message, one after another |
| `onClose { }` | runs once, however the connection ended |
| `close()`, `isOpen()` | ends it; whether it still takes messages |
| `request()`, `param(name)` | the request that opened it |

- The handler runs before the connection opens, and may refuse it by throwing `Server::failure`.
- A page of another origin is refused with 403, since its browser would send the user's cookies along.
- A message is at most as long as `maxBodySize` allows.
- To push typed values to a page, use `events` of `WebApi`, which does all this for you.

<!-- en: ce1baec548 todo -->
### Filters

`server.use { req, next -> ... next.handle(req) ... }` runs around every request. The first one added is the outermost. A filter may answer by itself, or change what `next` answered.

<!-- en: f798451c45 todo -->
### WebApi

`server.api("/api")` returns a `WebApi`, a JSON API whose handlers deal in records:

```onion
val api = server.api("/api")
api.get("/todos").returns(Todo::doc().list()) { req -> store.all() }
api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> store.add(draft) }
api.delete("/todos/:id").runs { req -> store.remove(req.longParam("id")) }
```

| Method | Does |
|---|---|
| `get`, `post`, `put`, `patch`, `delete` | starts a route; `takes`, `returns` and `runs` finish it |
| `query(shape)` | after `get(path)` and the like: hands the query parameters to the handler as a record |
| `events(path, shape)` | a feed; `send(value)` pushes to every page listening, `listeners()` counts them. A trailing `{ req -> ... }` may refuse a listener by throwing |
| `events(path, shape, query)` | the same, for pages that send typed query parameters; the check is `{ req, query -> ... }` |
| `feed.send(value) { page -> ... }` | pushes only to the pages the condition picks, by `page.param("id")` for one |
| `feed.onOpen { page -> ... }`, `feed.onClose { page -> ... }` | runs when a page starts to listen, and once it is gone; `page.send(value)` sends to that page only, `page.request()` is its request |
| `typescript()`, `javascript()` | the browser's client, with and without types |
| `allowOrigin(origin)` | lets an app served from another origin call the API |

The client is also served as `client.js` under the prefix. The guide is [Web Apps](../guide/web-apps.md).

<!-- en: 9937bd624b todo -->
### Sessions

`Sessions[T]` remembers who is signed in, by a cookie. `T` is what a session holds, such as a user's id:

```onion
val logins = new Sessions[String]()
logins.start(req, "ali")                 // signs in, and sets the cookie
val name: String? = logins.find(req)     // null when nobody is signed in
val sure: String = logins.require(req)   // or answers 401
logins.end(req)                          // signs out
```

| Method | Sets |
|---|---|
| `lifetimeSeconds(n)` | how long an unused session lasts; two weeks unless set |
| `cookieName(name)` | the cookie's name; `sid` unless set |
| `secure(true)` | `Secure` on the cookie always, not only behind HTTPS |

Sessions are kept in memory unless a store is given:

- `new Sessions[String](Sessions::database(db))` keeps them in a database, so they outlive a restart.
- `Sessions::database(db, shape)` keeps a record; a third argument names the table.
- A `Sessions.Store` of your own keeps them anywhere else.

<!-- en: 45b6797439 todo -->
### RateLimit

`new RateLimit(times, seconds)` limits how often something may be tried, counted for each key:

| Method | Does |
|---|---|
| `take(key)` | counts a try; one too many is a 429 with `Retry-After` |
| `tryTake(key)` | the same, returning `false` instead |
| `clear(key)` | starts the key over |

`req.clientAddress()` makes a good key. After `server.behindProxy(true)` it is the address the proxy reports, not the proxy's own.

---

<!-- en: b4431a7a99 -->
## Archive

Zip e gzip (`onion.Archive`). Não há tar.

```onion
Archive::zip("out.zip", ["a.txt", "b.txt"])
Archive::zipDir("site.zip", "site")          // keeps paths relative to "site"
val names = Archive::entries("out.zip")      // without extracting
val written = Archive::unzip("out.zip", "extracted")

Archive::gzipFile("big.log", "big.log.gz")   // streams, rather than reading it all in
Archive::gunzipFile("big.log.gz", "big.log") // and the reverse
val bytes = Archive::gunzip(Archive::gzip(text.getBytes()))
```

- **`unzip` não escreve nada fora do diretório de destino.** Uma entrada chamada `../../.ssh/authorized_keys` (o ataque "zip slip") lança uma exceção cuja mensagem cita a entrada.
- `unzip` devolve caminhos absolutos, também para um `targetDir` relativo.
- O horário das entradas é fixo, então os mesmos arquivos sempre dão os mesmos bytes. Dá para calcular a soma de verificação do arquivo e guardá-lo em cache.

---

<!-- en: c0aaf2d667 -->
## Concurrent

Threads, e o que elas precisam para dividir trabalho com segurança (`onion.Concurrent`).

Um pool tem um número fixo de threads comuns: use-o para limitar quanto é executado ao mesmo tempo. Para muitas tarefas que passam a maior parte do tempo esperando, use [`Future::async`](#future-module).

<!-- en: defc5db665 -->
### Pool

```onion
val pool = Concurrent::pool(4)                     // or Concurrent::pool() for one per CPU
val bodies = pool.mapAll(urls, (u) -> Http::get(u))
pool.close()
```

- `mapAll` dá os resultados **na ordem da entrada**, não importa quem termine primeiro. Quando um elemento falha, ele espera os outros e então lança a exceção.
- Feche o pool quando terminar. Um pool esquecido não mantém o programa vivo.

API completa:

- `Concurrent::cpus()`: processadores disponíveis nesta máquina (o tamanho que `Concurrent::pool()` usa sem argumento)
- `pool.size()`: quantas threads este pool tem
- `pool.submit(f)`: executa `f` em uma thread do pool e devolve um `Future`
- `pool.mapAll(items, f)`: veja acima
- `pool.close()`: para de aceitar trabalho e interrompe o que está em execução
- `pool.awaitClose(timeoutMillis)`: para de aceitar trabalho e espera o que está em execução; devolve se tudo terminou dentro do tempo limite

<!-- en: 93c890d766 -->
### Trabalho repetido

```onion
val cleanup = Concurrent::every(60000L) { store.purge() }   // now, then a minute after each run ends
cleanup.close()                                             // waits for the run in progress
```

- As execuções acontecem em uma única thread, então duas nunca se sobrepõem.
- Uma execução que lança uma exceção é registrada como erro, e a seguinte acontece mesmo assim.
- `close()` nunca interrompe uma execução. `awaitClose(timeoutMillis)` não espera mais do que esse tempo e devolve se o trabalho terminou.
- O próprio bloco pode chamar `close()`: essa execução é então a última.
- `isClosed()` diz se foi fechado. A thread é um daemon e não mantém o programa vivo.

<!-- en: c7f51a8fe6 -->
### Counter, Lock, Channel

```onion
val hits = Concurrent::counter()
hits.increment()

val lock = Concurrent::lock()
lock.withLock { /* … */ }         // releases even if the body throws

val chan: Concurrent.Channel[String] = Concurrent::channel(16)   // bounded on purpose
chan.send("work")                   // chan.send(42) is a compile error
val item = chan.receiveTimeout(1000) // a String?, null rather than blocking forever
```

- Prefira `withLock` a `acquire` e `release`. Se o código entre os dois lança uma exceção, a trava continua presa e as outras threads esperam para sempre.
- Um canal sempre tem um limite, então um emissor rápido não consegue encher a memória. Ele recusa `null`, que significa "nada chegou".

API completa:

- `Concurrent::counter()` / `Concurrent::counter(initial)`
- `counter.get()` / `counter.increment()` / `counter.decrement()` / `counter.add(delta)` / `counter.set(next)`
- `counter.compareAndSet(expected, next)`: define o valor só se ele ainda for igual a `expected`
- `Concurrent::lock()`
- `lock.withLock(body)`: veja acima
- `lock.acquire()` / `lock.release()`: pega e devolve a trava manualmente
- `lock.tryAcquire()`: pega a trava só se estiver livre; devolve se conseguiu
- `lock.isHeld()`: se a trava está presa no momento
- `Concurrent::channel(capacity)`: um `Channel[T]`; informe `T` com o tipo declarado (`val c: Concurrent.Channel[String] = ...`) ou com `Concurrent::channel[String](capacity)`. Sem isso, o canal aceita qualquer valor e `receive()` dá um `Object`
- `chan.send(item)` / `chan.trySend(item)`: com o canal cheio, o primeiro espera e o segundo devolve false
- `chan.receive()` / `chan.receiveTimeout(timeoutMillis)`: o primeiro espera até algo chegar (null quando o canal está fechado e vazio); o segundo devolve null após o tempo limite
- `chan.size()` / `chan.isEmpty()`
- `chan.close()` / `chan.isClosed()`: recusa novos envios, também um que espera por espaço; o que já está na fila ainda pode ser recebido, e depois `receive()` devolve null
- `chan.drain()`: tudo o que está na fila agora; deixa o canal vazio

---

<!-- en: 6094fc3998 -->
## Retry

Tenta de novo o que falha de vez em quando, como uma chamada pela rede (`onion.Retry`).

```onion
val page = new Retry(3).run { download(url) }        // three tries at most
```

- Quando a última tentativa falha, sua exceção é lançada.
- Espera 200 ms antes da segunda tentativa, depois o dobro a cada vez, mas nunca mais de 30 segundos.
- Cada espera é encurtada ao acaso em até metade, então muitos programas não voltam no mesmo momento.
- `new Retry(5, 100L)` começa com 100 ms. `new Retry(5, 100L, 2000L)` espera no máximo dois segundos.

`onlyIf` diz quais exceções merecem outra tentativa. Qualquer outra é lançada na hora:

```onion
val text = new Retry(3).onlyIf((e) -> e is java.io.IOException).run { download(url) }
```

`runUntil` é para uma chamada que devolve sua falha. Depois da última tentativa, ele dá o que voltou:

```onion
val reply = new Retry(3).runUntil(() -> Http::request("GET", url).send()) { r -> r.isOk() }
```

Repita apenas o que pode ser executado duas vezes com segurança. Um pedido pode ter chegado mesmo que sua resposta não tenha.

<!-- en: 83ca616e75 -->
## Cache

Guarda resultados demorados de obter (`onion.Cache`), até um número de entradas e por tempo limitado.

```onion
val users = new Cache[Long, String](1000, 60000L)    // 1000 entries, each for a minute
val name = users.get(42L) { loadName(42L) }          // loads it only when it is not there
```

- Threads podem compartilhar um cache. Quando várias pedem ao mesmo tempo uma chave ausente, uma carrega e as outras esperam o resultado.
- Quando ele está cheio, sai a entrada que está há mais tempo sem uso.
- `new Cache[K, V](1000)`, sem tempo, mantém uma entrada até que outra a expulse.
- Um carregamento que lança uma exceção não é guardado, então o próximo `get` tenta de novo.

| Método | O que faz |
|---|---|
| `cache.get(key) { ... }` | O valor, carregado quando está ausente ou velho demais |
| `cache.find(key)` | O valor, ou `null` quando está ausente |
| `cache.put(key, value)` | Guarda um valor |
| `cache.remove(key)`, `cache.clear()` | Esquece uma chave, ou todas |
| `cache.size` | Quantas entradas ele contém |

<!-- en: 76ba666012 todo -->
## Db

SQL over JDBC. The driver is not bundled — it is whatever the project declares:

```toml
[dependencies]
"org.postgresql:postgresql" = "42.7.3"
```

```onion
val db = Db::connect("jdbc:postgresql://localhost/app", "user", "secret")

val rows = db.query("SELECT id, name FROM users WHERE age > ?", 18)
val one  = db.queryOne("SELECT * FROM users WHERE id = ?", 7)   // Map[String, Object]?: null when nothing matches
val n    = db.queryValue("SELECT COUNT(*) FROM users")          // Object?: first column of first row, null when none or SQL NULL
db.update("INSERT INTO users VALUES (?, ?)", 8, "ada")
val id   = db.insert("INSERT INTO notes(title) VALUES (?)", "x") // the generated key, a Long

db.transaction((conn) -> {
  conn.update("UPDATE accounts SET balance = balance - ? WHERE id = ?", 100, 1)
  conn.update("UPDATE accounts SET balance = balance + ? WHERE id = ?", 100, 2)
})

db.isClosed()   // false until db.close() is called
db.close()
```

`Db::connect(url)` also has a credential-less, one-argument form for databases that need none (SQLite, H2): `Db::connect("jdbc:sqlite:local.db")` is `Db::connect(url, null, null)`.

Values are always **bound**, never pasted into the SQL, so `WHERE name = ?` is safe with any name and there is no way to build the string by accident.

A transaction commits when the body returns and rolls back when it throws, then rethrows. It returns what the body returns: `val id = db.transaction { t -> t.insert("...") }`. There is no `begin`/`commit` pair to forget: a body that throws between a manual pair leaves the connection holding an open transaction, and the next unrelated statement joins it.

A row is a `Map` from column label to value, in the order selected — the label, so `SELECT x AS y` gives `y`. Two columns sharing a label is refused rather than silently losing one; alias one with `AS`. A column is found by name in any case: H2 reports `ID` for `select id`, and `row["id"]` still reads it.

<!-- en: 103a72ecc8 todo -->
### Rows as records

`queryAs` reads each row into a record, and `queryOneAs` reads the first one or returns null:

```onion
record User(id: Long, name: String, age: Int?, createdAt: java.time.LocalDate)

val users: List[User] = db.queryAs(User::class, "SELECT * FROM users")
val one: User?        = db.queryOneAs(User::class, "SELECT * FROM users WHERE id = ?", 7)
```

- A component reads the column of the same name, ignoring case and `_`: `createdAt` reads `created_at`. Other columns are ignored.
- These are errors that name the column and the component: no such column, a NULL for a component that is not `T?`, and a value that does not fit the type (3000000000 for an `Int`).
- A component may be a number, `String`, `Boolean` (0 and 1 count, for SQLite), an enum read by name, `LocalDate`, `LocalDateTime`, `Instant`, or the driver's own type.

<!-- en: 406eb23575 todo -->
### Connection pools

A `Conn` belongs to one thread. For a server, or any code on several threads, use a pool:

```onion
val db = Db::pool("jdbc:postgresql://localhost/app", "user", "secret", 20)   // at most 20 connections

db.query("SELECT * FROM users")                    // borrows a connection for this call
db.transaction { conn -> conn.update("...") }      // one connection for the whole body
val n = db.withConnection { conn -> conn.queryValue("SELECT 1") }
db.close()
```

- Inside a `transaction` or `withConnection` body, use the connection it is given. A call on the pool there takes a second connection, outside the transaction.
- When every connection stays in use for 30 seconds, the call fails.
- Without a size, `Db::pool(url)` and `Db::pool(url, user, password)` hold at most 10.

<!-- en: 87d5b6dded todo -->
### Schema migrations

A migration is a class that extends `Migration`. A project keeps one in each file of `db/migrate`, and [`onion db:migrate`](../tools/project-cli.md#onion-generate-migration-onion-db) runs them. The [database guide](../guide/database.md#change-the-schema) starts from the beginning.

```onion
class CreateOrders extends Migration {
public:
  override def change(): void {
    createTable("orders") { t ->
      t.string("code", limit = 20, nullable = false, unique = true)
      t.decimal("total", precision = 12, scale = 2, default = 0)
      t.references("user", foreignKey = true)
      t.timestamps()
    }
    addIndex("orders", ["user_id", "created_at"])
  }
}
```

`createTable` adds the key column `id` itself. `createTableWithoutId` does not.

| In the block of `createTable` | Column |
|---|---|
| `string` (`limit`, 255 by default), `text` | text |
| `integer`, `bigint`, `float`, `decimal` (`precision`, `scale`) | numbers |
| `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` | the database's own type for it |
| `column(name, "tsvector")` | a type written as the database spells it |
| `references("user")` | `user_id` and an index on it; `foreignKey = true` checks that the user exists |
| `timestamps()` | `created_at` and `updated_at`, set when the row is inserted |
| `index(["a", "b"])` | an index, not a column |
| `foreignKey("boss_id", "users")` | a foreign key of a column above |
| `primaryKey(["a", "b"])` | the key of a table made with `createTableWithoutId` |

- Every column takes `nullable = false`. Most take `default = ...`; `sql("...")` as a default is SQL.
- `string`, `integer`, `bigint`, `uuid` and `column` take `unique = true`.

| In `change` | A rollback |
|---|---|
| `createTable`, `createTableWithoutId` | drops the table |
| `renameTable`, `renameColumn` | gives the old name back |
| `addColumn(table, name, type, ...)`, `addTimestamps(table)` | removes the column |
| `addIndex(table, columns)`, `addReference(table, name)`, `addForeignKey(table, toTable)` | removes it |
| `removeIndex`, `removeReference`, `removeForeignKey` | adds it again, with the options given |
| `removeColumn(table, name, type, ...)`, `dropTable(table) { t -> ... }` | makes it again, without its data |
| `changeColumnNull(table, name, nullable)`, `changeColumnDefault(table, name, from, to)` | sets the old one |
| `reversible { dir -> dir.up { ... }; dir.down { ... } }` | runs `down` |
| `removeColumn(table, name)`, `dropTable(table)`, `changeColumn`, `execute(sql)`, `db()` | is an error, before anything changes |

For the last row, write `up` and `down` in place of `change`, or use `reversible`. `db()` is the connection, to read or change rows.

- **Each migration is one transaction.** When it fails, PostgreSQL and SQLite undo all of it. MySQL, MariaDB and H2 cannot undo a schema change: keep one change in a migration there.
- **A statement that refuses a transaction**, such as PostgreSQL's `CREATE INDEX CONCURRENTLY`, goes into a migration of its own with `override def transactional(): Boolean = false`.
- **The table `schema_migrations`** has the versions that ran. A migration older than the last one, which arrives with a merged branch, still runs.
- **SQLite cannot change a column** or add a foreign key to a table that exists. `changeColumn`, `changeColumnNull`, `changeColumnDefault` and `addForeignKey` are errors there. MySQL has no `changeColumnNull`: use `changeColumn`.

A program runs the migrations it was built with, or ones it holds itself:

```onion
db.migrate()                                                    // the project's, on a Conn or a Pool
db.migrate(["20261223093000_create_orders": new CreateOrders()])

val migrations = new Migrations(conn)                           // or new Migrations(conn, [...])
migrations.onProgress { line -> Log::info(line) }
migrations.migrate()                                            // the names of what ran
migrations.rollback(2)
migrations.redo()
migrations.migrateTo("20261223093000")
migrations.status()                                             // up(), version() and name() of each
```

<!-- en: 5283c1715b todo -->
### Schema and seeds

`db/schema.on` holds the class `DbSchema`, which extends `Schema`. `onion db:migrate`, `db:rollback` and `db:migrate:redo` write it from the tables of the database. `db/seeds.on` holds your class `DbSeeds`, which extends `Seeds`.

```onion
db.loadSchema()                            // the tables of db/schema.on, on a Conn or a Pool
db.migrate()                               // only what is newer than the schema
db.seed()                                  // db/seeds.on

new Migrations(conn).schema()              // the source of db/schema.on, from the tables now
```

- **`loadSchema` wants an empty database.** It never drops a table.
- **The seeds are one transaction.** In `run`, `db()` is the connection and `insertOnce(table, key, others)` adds a row unless one with the columns of `key` is there.
- **What the schema has:** tables, columns, keys, foreign keys and indexes, also those with a condition or an expression. It leaves out views, triggers, checks, computed columns, and the enums and extensions of PostgreSQL. A project that needs them runs its migrations instead: `onion db:migrate --no-dump`.
- **Load it into the kind of database it came from.** A type that Onion has no name for is written as that database spells it.

<!-- en: d4f8d0d53b todo -->
### One type for both

`Db.Session` is the interface of both `Conn` and `Pool`: take a `Db.Session` in a class that only runs statements, and a test can pass a single connection.

---

<!-- en: 089c53ed06 -->
## Regex

Utilitários para expressões regulares.

<!-- en: 7d6132c571 -->
### Correspondência

```
Regex::matches(input, pattern): Boolean   // Entire string matches
Regex::find(input, pattern): Boolean      // Pattern found anywhere
```

<!-- en: f854518a7e -->
### Extração

```
Regex::findAll(input, pattern): List[String]
Regex::findFirst(input, pattern): String
Regex::groups(input, pattern): List[String]   // First match groups
Regex::groupsAll(input, pattern): List[List[String]]  // All matches groups
```

<!-- en: c784f67561 -->
### Substituição

```
Regex::replace(input, pattern, replacement): String
Regex::replaceFirst(input, pattern, replacement): String
```

`replacement` segue a sintaxe de substituição de `java.util.regex.Matcher`, não é texto comum: `$1`, `$2`, ... inserem os grupos capturados, e um `$` literal precisa chegar ao Java como `\$`. Em um literal de string do Onion essa barra invertida também precisa de escape, então escreva `\\$`. (Um simples `"\$"` é um erro de compilação: o escape `\$` não existe.)

```
Regex::replace("2024-05", "(\\d+)-(\\d+)", "$2/$1")   // "05/2024"
Regex::replace("a.b", ".", "\\$")                      // "$$$"  -- literal dollar signs
```

Uma função calcula cada substituição. Ela recebe os grupos da correspondência, com a correspondência inteira no índice 0, e seu resultado é inserido como está:

```
Regex::replace("a1b22", re"\d+") { g -> "<" + g[0].length() + ">" }        // "a<1>b<2>"
Regex::replace("x **b** y", re"\*\*(.+?)\*\*") { g -> "<b>" + g[1] + "</b>" }   // "x <b>b</b> y"
```

<!-- en: 202d2c88b3 -->
### Divisão

```
Regex::split(input, pattern): List[String]   // trailing empty fields are kept: ("x;y;;", ";") is 4 fields
Regex::split(input, pattern, limit): List[String]
```

<!-- en: d4c4cdd840 -->
### Utilitários

```
Regex::quote(literal): String    // Escape special characters
Regex::isValid(pattern): Boolean
```

<!-- en: 6ace1c672b -->
### Chamadas sobre uma string

`Regex` não acrescenta métodos às strings: escreva `Regex::findAll(s, p)`, não `s.findAll(p)`. O `String` do Java tem quatro métodos com o mesmo nome de funções daqui, e eles se comportam de outra forma:

| Chamada sobre um valor | O que faz | A forma `Regex::` |
|---|---|---|
| `s.replace(a, b)` | trata `a` como texto comum | trata `a` como expressão regular |
| `s.split(p)` | dá um `String[]`, descarta os campos vazios do fim | dá uma `List`, mantém esses campos |
| `s.matches(p)`, `s.replaceFirst(p, r)` | lançam `NullPointerException` quando `s` veio do Java e é `null` | dão `false` e `""` |

```
"a1b22c333".replace("\\d+", "-")          // "a1b22c333": there is no text \d+ in it
Regex::replace("a1b22c333", "\\d+", "-")  // "a-b-c-"
```

<!-- en: 46cc5f0e26 -->
### Correspondência completa

```
Regex::matchGroups(input, pattern): List[String]
```

Os grupos quando **todo** o `input` corresponde; senão, `null`. O índice 0 é o grupo 1, e um grupo que não participou da correspondência é `""`. O padrão `case re"..." (a, b) =>` usa esta função.

```
Regex::captureGroup(input, pattern, group): String?
```

O texto de um único grupo, ou `null`. O primeiro tem o número 1. É `null` quando a entrada não corresponde e também quando essa parte do padrão está ausente, então ausente se distingue de vazio. Um componente `T?` de `record ... from re"..."` usa esta função.

<!-- en: d0e52ee92d -->
### Sobrecargas para literais Pattern

Um literal `re"..."` é um `java.util.regex.Pattern`. Todos os métodos acima o aceitam no lugar do texto:

```
Regex::matches(input, pattern: Pattern): Boolean
Regex::find(input, pattern: Pattern): Boolean
Regex::findAll(input, pattern: Pattern): List[String]
Regex::findFirst(input, pattern: Pattern): String
Regex::groups(input, pattern: Pattern): List[String]
Regex::groupsAll(input, pattern: Pattern): List[List[String]]
Regex::replace(input, pattern: Pattern, replacement): String
Regex::replaceFirst(input, pattern: Pattern, replacement): String
Regex::split(input, pattern: Pattern): List[String]
Regex::split(input, pattern: Pattern, limit): List[String]
```

```
val p = re"[\w.]+@[\w.]+";
val emails: List[String] = Regex::findAll("alice@example.com", p);
```

<!-- en: a7547721c6 -->
### Exemplo

```
val text: String = "Email: alice@example.com, bob@test.org";
val emails: List[String] = Regex::findAll(text, "[\\w.]+@[\\w.]+");
// ["alice@example.com", "bob@test.org"]

val masked: String = Regex::replace(text, "@[\\w.]+", "@***");
// "Email: alice@***, bob@***"

if (Regex::matches("hello123", "[a-z]+\\d+")) {
  IO::println("Pattern matched!");
}
```

---

<!-- en: 909e920b00 -->
## Métodos de Map

Os métodos que um `Map` tem além dos de `java.util.Map`, e os dois métodos de `List` que constroem um mapa. São escritos em Onion, no prelúdio, e não precisam de importação. O receptor não pode ser `null`. Eles substituíram a classe `onion.Maps`: veja [Migrar para a 1.0](../migration/pre-1.0.md).

<!-- en: 325e0125f8 -->
### Construção

```onion
val m: Map[String, Int] = ["a": 1, "b": 2]   // a LinkedHashMap: insertion order, mutable
val empty: Map[String, Int] = [:]            // empty, mutable
```

<!-- en: 0877de1944 -->
### Acesso

| Chamada | Resultado |
|------|--------|
| `m.getOrElse("x") { compute() }` | o valor da chave; o bloco só é executado quando a chave não existe |
| `m.getOrPut("x") { make() }` | o valor da chave; quando não há, o bloco é executado e seu resultado é guardado. O bloco pode usar o próprio mapa, como faz uma memoização recursiva |
| `m.keys()` | as chaves como `List`, em ordem; uma cópia separada do mapa |
| `m.toList()` | as entradas como `List[Map.Entry[K, V]]`, em ordem |
| `m.getOrDefault("x", 0)` | método do próprio `java.util.Map` |
| `m.values()` | método do próprio `java.util.Map`: uma visão viva do mapa, não uma cópia |

<!-- en: 32a5d5582d -->
### Transformação

O mapa resultante mantém a ordem de iteração do receptor.

```onion
m.mapValues((v: Int) -> v * 2)                 // same keys, new values; mutable
m.mapKeys((k: String) -> k.toUpperCase())      // new keys; mutable. Equal new keys: the later entry wins
m.filter((k: String, v: Int) -> v > 0)         // the accepted entries; mutable
m.filterKeys((k: String) -> k.startsWith("a")) // by key; mutable
m.filterValues((v: Int) -> v > 0)              // by value; mutable
m.invert()                                     // keys and values swapped; mutable
m.mapMap((e) -> new AbstractMap.SimpleEntry[Int, String](e.getValue(), e.getKey()))   // a new Map of what f makes of each entry; mutable
m.map((k: String, v: Int) -> k + "=" + v)      // one value per entry, as a mutable List
m.toList((k: String, v: Int) -> k + "=" + v)   // the same as map
m.forEach((k: String, v: Int) -> println(k))   // java.util.Map's own method
```

Uma lambda final não precisa de tipos nos parâmetros: `m.map { k, v -> k + "=" + v }`.

<!-- en: 4aa4b8ba7c -->
### Consulta

```onion
m.count((k: String, v: Int) -> v > 0)          // how many entries are accepted
m.anyEntry((k: String, v: Int) -> v < 0)       // true if at least one is accepted
m.allEntries((k: String, v: Int) -> v >= 0)    // true if every one is accepted (true when empty)
```

<!-- en: d8d1db003a -->
### Construir a partir de listas

```onion
xs.groupBy((x: Item) -> x.category())   // Map[K, List[Item]]; the map and its lists are mutable
xs.countBy((x: Item) -> x.category())   // Map[K, Int] of frequencies; mutable
xs.addFirst(item)                       // these four change xs itself
xs.addLast(item)
xs.removeFirst()                        // gives the element; NoSuchElementException when xs is empty
xs.removeLast()
```

As chaves aparecem na ordem em que são vistas pela primeira vez. Os dois métodos também funcionam em um array.

<!-- en: 52e528e4fd -->
### Combinação

Cada um devolve um mapa novo e modificável e deixa o receptor como estava.

```onion
m.merge(other)                                 // other's value wins for a key in both
m + other                                      // the same; also m.plus(other), and m += other for a var
m.mergeWith(other, (x: Int, y: Int) -> x + y)  // a key in both gets combine(m's, other's)
m.maxBy((k: String, v: Int) -> v)              // the entry with the greatest value; null for an empty map
m.minBy((k: String, v: Int) -> v)              // the entry with the smallest
m.sumBy((k: String, v: Int) -> v)              // the sum over the entries
m.sortedBy((k: String, v: Int) -> -v)          // a copy in that order; mutable
m.update("a", (v: Int) -> v + 1)               // one value replaced; a plain copy when the key is absent
```

`m.merge(key, value, f)` com três argumentos é o método do próprio `java.util.Map`, que modifica `m`.

---

<!-- en: a59d3c15c1 -->
## Métodos de Set

Os métodos que um `Set` tem além dos de `java.util.Set`. São escritos em Onion, no prelúdio, e não precisam de importação. O receptor não pode ser `null`. Eles substituíram a classe `onion.Sets`: veja [Migrar para a 1.0](../migration/pre-1.0.md).

<!-- en: 6b62b8521f -->
### Construção

```onion
val a = Set::of(1, 2, 3)               // unmodifiable (java.util.Set)
val b = new HashSet[Int]()             // empty, mutable
val c = [1, 1, 2, 3].toSet()           // distinct, first-seen order, mutable
a.toList()                             // back to a List: mutable, iteration order
```

<!-- en: e01a39acf5 -->
### Álgebra de conjuntos

O conjunto resultante mantém a ordem de iteração do receptor.

| Chamada | Resultado |
|------|--------|
| `a.union(b)`, `a + b`, `a.plus(b)` | todos os elementos de qualquer um dos dois; modificável |
| `a.intersection(b)` | os elementos presentes em ambos; modificável |
| `a.difference(b)`, `a - b`, `a.minus(b)` | os elementos de `a` que não estão em `b`; modificável |
| `a.symmetricDifference(b)` | os elementos presentes em apenas um dos dois; modificável |
| `a.isSubsetOf(b)` | `true` se todos os elementos de `a` estão em `b` |
| `a.isSupersetOf(b)` | `true` se todos os elementos de `b` estão em `a` |
| `a.isDisjoint(b)` | `true` se os dois não têm nenhum elemento em comum |
| `a.containsAll(b)` | método do próprio `java.util.Set`; lança `NullPointerException` para um argumento `null` |

<!-- en: ba79cbbc59 -->
### Operações funcionais

```onion
a.map((x: Int) -> x * 2)               // Set of the distinct results; mutable
a.filter((x: Int) -> x > 1)            // Set of the accepted elements; mutable
a.count((x: Int) -> x > 1)             // how many elements are accepted
a.any((x: Int) -> x > 2)               // true if at least one is accepted
a.all((x: Int) -> x > 0)               // true if every one is accepted (true when empty)
a.find((x: Int) -> x > 2)              // the first accepted element, or null
a.forEach((x: Int) -> println(x))      // java.lang.Iterable's own method
```

`map` e `filter` reúnem o resultado em um `LinkedHashSet`, então ele mantém a ordem em que cada elemento foi produzido pela primeira vez.

---

<!-- en: 24a9b9c84c -->
## Próximos passos

- [Especificação da linguagem](specification.md): a especificação formal
- [Arquitetura do compilador](compiler-architecture.md): o interior do compilador
- [Interoperabilidade com Java](../guide/java-interop.md): uso de bibliotecas Java
