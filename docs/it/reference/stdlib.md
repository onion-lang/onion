<!-- en: 1e31a587ce -->
# Libreria standard

La libreria standard di Onion è composta da moduli e interfacce integrati per le funzioni più comuni.

<!-- en: 614d36526c -->
## I moduli in breve

| Area | Moduli |
|------|---------|
| **I/O e sistema** | `IO` (console), `Terminal` (domande, colori, avanzamento), `Files` (file e percorsi), `FileResource` (il letterale `file"…"`), `Resources` (i letterali `file"…"`/`http"…"`/`re"…"` anche come semplici funzioni), `System`, `Proc` (sottoprocessi), `Args` (riga di comando), `Cli` (il runtime della CLI automatica) |
| **Rete** | `Http` (client HTTP), `Url` (indirizzi, parte per parte), `HttpResource` (il letterale `http"…"`), `Net` (socket TCP), `Server` (server HTTP), `WebApi` (API JSON tipizzata per un'app a pagina singola), `Sessions` (chi ha effettuato l'accesso), `RateLimit` (quante volte si può tentare qualcosa) |
| **Archivi di dati** | `Db` (SQL tramite JDBC) |
| **Archivi compressi** | `Archive` (zip, gzip) |
| **Concorrenza** | `Future`, `Concurrent` (pool, lavoro ripetuto, contatori, lock, canali) |
| **Collezioni** | [metodi delle collezioni](#collection-methods) (map/filter/fold, chunked/windowed, sumBy/maxBy), [metodi di `Iterable`](#iterable-methods), [metodi di `Map`](#map-methods), [metodi di `Set`](#set-methods), `Range` (il tipo dei letterali `a..b`/`a..<b`), [`Lazy`](#lazy) (un valore alla volta), `Pair` (due valori con il proprio tipo) |
| **Testo** | `Strings` (maiuscole, divisione, riempimento, parsing), `Text` (a capo/rientri/tabelle), `Regex` |
| **Numeri** | [metodi dei numeri](#number-methods) (`n.abs()`, `d.round(2)`), `Math`, `OnionMath` (trigonometria iperbolica, `clamp`, `hypot`), `Stats` (somma/media/mediana/deviazione standard), `Format` (migliaia, byte, durate) |
| **Formati di dati** | `Json`, `Yaml`, `Toml`, `Xml`, `Csv`, `Config` (configurazione letta con percorsi a punti) |
| **Codifica** | `Codec` (base64/hex/url), `Hash` (md5/sha256/…) |
| **Funzionale** | `Option`, `Result`, `Future`, `Outcome` + `Defect` (lettura di dati esterni) |
| **Posizioni** | `Origin` (da dove viene un valore, nel testo da cui è stato letto) |
| **Confini** | `Shape` + `Shapes` (testo <-> valore tipizzato), `Scalars`, `Lossless` + `Residue` (una lente su una shape senza perdite, che riscrive tutto com'era) |
| **Date e casualità** | `DateTime`, `Rand` (choice/shuffle/sample/uuid) |
| **Test e tempi** | `Assert`, `Timing` |
| **Log** | `Log` (livelli, orari, righe di testo o JSON) |

Quasi tutte le funzioni di supporto si possono usare anche come metodi concatenati, non solo come chiamate statiche `Module::`: collezioni (`list.filter { ... }.map { ... }`, `m.mapValues { ... }`), stringhe (`"s".capitalize()`), hash e codifica (`"pw".sha256()`, `"x".base64Encode()`), impaginazione del testo (`text.wrap(40)`), aggregazione numerica (`nums.sum()`, `nums.average()`) e formattazione dei numeri (`(1536L).bytes()`, `(21L).ordinal()`).

<!-- en: 2bafa4604c -->
## Modulo IO

Input e output della console.

Lo standard input è decodificato in UTF-8 quando è una pipe o un file, su ogni JDK; una console Windows è decodificata nella propria code page (vedi [Codifica della console](../getting-started/installation.md#console-encoding-windows)).

<!-- en: 39ad26599b -->
### IO::println

Stampa una riga sullo standard output:

```onion
IO::println("Hello, World!")
IO::println("Value: " + value)
IO::println()                          // an empty line
```

<!-- en: 7369e3ff67 -->
### IO::print

Stampa senza andare a capo:

```onion
IO::print("Enter name: ")
val name: String = IO::readln()
```

<!-- en: 25a8c9f1e5 -->
### IO::readln

Legge una riga inserita dall'utente:

```onion
val name: String = IO::readln("What's your name? ")
IO::println("Hello, " + name)
```

`IO::input(prompt)` è la stessa operazione, richiamabile con quel nome: `readln(prompt)` è implementata tramite essa:

```onion
val name: String = IO::input("What's your name? ")
```

<!-- en: 3b065dfa09 -->
### IO::readLine

Legge una riga dallo standard input, oppure dà `null` alla fine dell'input. `IO::readln()` (senza prompt) ne è un alias:

```onion
val line: String? = IO::readLine()
```

<!-- en: 2420f4df18 -->
### IO::readAll

Legge tutto il resto dello standard input come un'unica stringa:

```onion
val everything: String = IO::readAll()
```

<!-- en: 996f79017c -->
### Output formattato

```onion
IO::printf("%s is %d\n", "age", 30)
val s: String = IO::format("%.2f", 3.14159)
```

<!-- en: 5370d55985 -->
### Output degli errori (stderr)

```onion
IO::eprint("warning: ")
IO::eprintln("disk almost full")
IO::eprintf("failed after %d retries\n", 3)
```

<!-- en: fbb924f535 -->
### Input con controllo del tipo

Legge una riga e la interpreta come un tipo preciso, lanciando un'eccezione se l'input non è valido; ogni funzione ha un overload che stampa prima un prompt:

```onion
val age: Int = IO::readInt("Age: ")
val price: Long = IO::readLong("Price: ")
val ratio: Double = IO::readDouble("Ratio: ")
val ok: Boolean = IO::readBoolean("Continue? ")  // accepts true/yes/1, false/no/0
```

<!-- en: 11de23a8dc -->
### Input sicuro

Come le funzioni qui sopra, ma con input non valido o alla fine del flusso danno `null` invece di lanciare un'eccezione:

```onion
val n: Int? = IO::tryReadInt("N: ")
val d: Double? = IO::tryReadDouble("D: ")
val l: Long? = IO::tryReadLong("L: ")
```

<!-- en: 07a1cb0ca9 -->
### I/O riga per riga

```onion
val lines: List[String] = IO::readLines()  // reads until end of input
IO::eachLine { line -> IO::println(line) } // applies a callback to each remaining line
IO::printLines(["a", "b", "c"])            // one item per line
IO::printAll("a", "b", "c")                // varargs form of printLines
```

<!-- en: d34c4c4667 -->
### Utilità

```onion
IO::flush()    // flushes standard output
IO::newline()  // prints a blank line
IO::clear()    // clears the terminal screen (ANSI escape codes)
```

<!-- en: 47446c8cba -->
## Modulo Terminal

Per un comando che dialoga con la persona che lo esegue: domande, colori e avanzamento (`onion.Terminal`).

```onion
val name = Terminal::ask("Project name?", "demo")            // an empty answer is "demo"
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }   // Int; asks again until it is one
val plan = Terminal::choose("Which plan?", ["free", "pro"])  // by number or by text
if Terminal::confirm("Delete 3 files?", false) { println("deleted") }
val key = Terminal::password("API key?")                     // not shown while typing
```

| Domanda | Risultato |
|---|---|
| `Terminal::ask(q)` | un testo non vuoto |
| `Terminal::ask(q, preset)` | il testo, o `preset` |
| `Terminal::ask(q) { s -> ... }` | ciò che dà il blocco. Con `null` o una `IllegalArgumentException` chiede di nuovo |
| `Terminal::confirm(q)`, `Terminal::confirm(q, preset)` | un `Boolean`, da `y`/`yes`/`n`/`no` |
| `Terminal::choose(q, choices)`, `Terminal::choose(q, choices) { c -> label }` | una delle scelte |
| `Terminal::password(q)` | il testo, così come è stato digitato |

- Le domande e l'avanzamento vanno sullo standard error, quindi `tool > out.txt` conserva solo i risultati.
- Funzionano anche da una pipe: `yes | tool`. Quando l'input finisce, una domanda con una risposta preimpostata usa quella. Le altre lanciano `UncheckedIOException`.
- `Terminal::isInteractive()` è false quando l'input o l'output è una pipe o un file.

<!-- en: 9351fd6a07 -->
### Colori

```onion
println(Terminal::green("ok") + " " + Terminal::bold("3 files") + " " + Terminal::gray("(1.2 s)"))
println(Text::table([[Terminal::red("failed"), "2"], [Terminal::green("passed"), "40"]]))   // columns still line up
```

- `Terminal::red`, `Terminal::green`, `Terminal::yellow`, `Terminal::blue`, `Terminal::magenta`, `Terminal::cyan`, `Terminal::gray`, `Terminal::bold`, `Terminal::dim`, `Terminal::underline` accettano qualsiasi valore e danno una `String`.
- Colorano solo in un terminale. `NO_COLOR=1` li disattiva, `FORCE_COLOR=1` li attiva per una pipe.
- `Terminal::useColor(false)` serve per una tua opzione `--no-color`; `Terminal::useColor(null)` torna a seguire l'ambiente. `Terminal::usesColor()` dice quale dei due casi vale.
- `Terminal::plain(text)` toglie di nuovo i colori.

<!-- en: 6a4e21f2b6 -->
### Avanzamento

```onion
val files = ["a.txt", "b.txt"]
Terminal::progress("Copying", files) { f -> Thread::sleep(10L) }

try (val bar = Terminal::progress("Fetching", files.size)) {
  files.parallelMap(8) { f -> bar.step(); f.length() }
  bar.println("all fetched")              // a line above the bar
}
```

`Terminal::progress` disegna una barra con il tempo rimanente. Senza un terminale, come nella CI, non disegna nulla. Più thread possono chiamare `step()` o `step(n)`. `done()` è il conteggio raggiunto finora.

<!-- en: 3ab4d7333a -->
## Modulo System

Accesso alle operazioni di sistema tramite la classe `System` di Java.

<!-- en: 22479f92d5 -->
### System::out

Flusso di standard output:

```onion
System::out.println("Direct system output")
System::out.print("No newline")
```

<!-- en: 0382e99349 -->
### System::in

Flusso di standard input:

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

L'ora attuale in millisecondi:

```onion
val time: Long = System::currentTimeMillis()
IO::println("Current time: " + time)
```

<!-- en: 0aec2e9e43 -->
### System::getProperty

Legge le proprietà di sistema:

```onion
val os: String = System::getProperty("os.name")
val user: String = System::getProperty("user.name")
val home: String = System::getProperty("user.home")
```

<!-- en: 9be5228b6f -->
### System::exit

Termina il programma:

```onion
System::exit(0)  // Success
System::exit(1)  // Error
```

<!-- en: 3574ea9dc5 -->
## Modulo Math

Operazioni matematiche tramite la classe `Math` di Java.

<!-- en: b89dd99611 -->
### Math::random

Genera un numero casuale tra 0.0 e 1.0:

```onion
val r: Double = Math::random()
val randomInt: Int = (Math::random() * 100) as Int
```

<!-- en: 9f62a0c5e7 -->
### Math::sqrt

Radice quadrata:

```onion
val result: Double = Math::sqrt(16.0)  // 4.0
```

<!-- en: 57f8e9631d -->
### Math::pow

Elevamento a potenza:

```onion
val result: Double = Math::pow(2.0, 3.0)  // 8.0
```

<!-- en: 2829065d3a -->
### Math::abs

Valore assoluto:

```onion
val abs1: Int = Math::abs(-10)     // 10
val abs2: Double = Math::abs(-3.14)  // 3.14
```

<!-- en: 26e83fdde1 -->
### Math::max / Math::min

Massimo e minimo:

```onion
val max: Int = Math::max(10, 20)    // 20
val min: Int = Math::min(10, 20)    // 10
```

<!-- en: ba671f31a5 -->
### Math::floor / Math::ceil / Math::round

Funzioni di arrotondamento:

```onion
val floor: Double = Math::floor(3.7)  // 3.0
val ceil: Double = Math::ceil(3.2)    // 4.0
val round: Long = Math::round(3.5)    // 4
```

<!-- en: 6efee13ef6 -->
### Math::sin / Math::cos / Math::tan

Funzioni trigonometriche (radianti):

```onion
val sine: Double = Math::sin(Math::PI / 2)    // 1.0
val cosine: Double = Math::cos(0.0)           // 1.0
val tangent: Double = Math::tan(Math::PI / 4) // 1.0
```

<!-- en: 8c5fb05fb7 -->
### Costanti di Math

```onion
val pi: Double = Math::PI       // 3.14159...
val e: Double = Math::E         // 2.71828...
```

<!-- en: afc061556d -->
## Metodi dei numeri {: #number-methods }

`Int`, `Long` e `Double` hanno l'aritmetica comune sotto forma di metodi, così si legge in una catena.

```onion
(-3).abs()              // 3
10.max(3)               // 10, also min
120.clamp(0, 100)       // 100, the nearest value of the range
2.pow(10)               // 1024, an Int
255.toRadix(16)         // "ff"; the other way is "ff".toInt(16)
12.gcd(18)              // 6, the greatest common divisor
2.345.round(2)          // 2.35, a half away from zero
2.5.round()             // 3, a Long
2.0.sqrt()              // 1.4142135623730951, also floor, ceil, pow
2.9.toInt()             // 2, also toLong, toDouble
```

- `abs` e `pow` di un `Int` o di un `Long` lanciano `ArithmeticException` quando il risultato non ci sta.
- `min` e `max` di due tipi danno quello più ampio: `5.max(2.5)` è un `Double`.
- `-3.abs()` è `-(3.abs())`. Metti tra parentesi un letterale negativo.
- `toInt` e `toLong` eliminano la parte decimale e lanciano `ArithmeticException` quando il tipo non può contenere il valore. `(n as Int)` non lancia mai eccezioni: dà il valore più vicino o quello che ricomincia da capo.
- Per il denaro usa `BigDecimal`: `round(2)` dà comunque un `Double` binario.

<!-- en: dc00fb8fd5 -->
## Modulo OnionMath

Un modulo numerico `onion.*`, distinto dal `Math` del JDK, con trigonometria iperbolica, arrotondamenti e limitazioni sicuri e un `Double` casuale. Per un `Int` casuale in un intervallo usa `Rand::nextInt(min, max)`. È importato automaticamente come il resto della libreria standard, quindi non serve un import esplicito.

<!-- en: c582da3262 -->
### OnionMath::sin / OnionMath::cos / OnionMath::tan / OnionMath::asin / OnionMath::acos / OnionMath::atan / OnionMath::atan2

Funzioni trigonometriche e trigonometriche inverse (radianti):

```onion
val sine: Double = OnionMath::sin(OnionMath::PI / 2)     // 1.0
val angle: Double = OnionMath::atan2(1.0, 1.0)           // pi/4
```

<!-- en: ffb5ceb401 -->
### OnionMath::sinh / OnionMath::cosh / OnionMath::tanh

Funzioni trigonometriche iperboliche:

```onion
val h: Double = OnionMath::sinh(1.0)
```

<!-- en: 535e2ac67c -->
### OnionMath::exp / OnionMath::log / OnionMath::log10

Esponenziale e logaritmi:

```onion
val e2: Double = OnionMath::exp(1.0)     // e
val l: Double = OnionMath::log(OnionMath::E)   // 1.0
val l10: Double = OnionMath::log10(100.0)      // 2.0
```

<!-- en: 5daa5fdadd -->
### OnionMath::pow / OnionMath::sqrt / OnionMath::cbrt

Potenze e radici:

```onion
val cube: Double = OnionMath::pow(2.0, 3.0)  // 8.0
val root: Double = OnionMath::sqrt(16.0)     // 4.0
val croot: Double = OnionMath::cbrt(27.0)    // 3.0
```

<!-- en: 823bd1e65e -->
### OnionMath::abs / OnionMath::absFloat / OnionMath::absInt / OnionMath::absLong

Valore assoluto, per tipo primitivo:

```onion
val a1: Double = OnionMath::abs(-3.14)
val a2: Int = OnionMath::absInt(-10)      // 10
val a3: Long = OnionMath::absLong(-10L)   // 10
```

<!-- en: 49afda629a -->
### OnionMath::min / OnionMath::minInt / OnionMath::minLong / OnionMath::max / OnionMath::maxInt / OnionMath::maxLong

Minimo e massimo, per tipo primitivo:

```onion
val lo: Int = OnionMath::minInt(10, 20)   // 10
val hi: Int = OnionMath::maxInt(10, 20)   // 20
```

<!-- en: b06231bf12 -->
### OnionMath::floor / OnionMath::ceil / OnionMath::round / OnionMath::roundFloat

Funzioni di arrotondamento:

```onion
val f: Double = OnionMath::floor(3.7)     // 3.0
val c: Double = OnionMath::ceil(3.2)      // 4.0
val r: Long = OnionMath::round(3.5)       // 4
val rf: Int = OnionMath::roundFloat(3.5f) // 4
```

<!-- en: 688d0a61ab -->
### OnionMath::random

Un `Double` casuale, che il controllo degli effetti registra come effetto `Rand`. Per un `Int` casuale in un intervallo usa `Rand::nextInt(min, max)` (più sotto); il suo `max` è escluso.

```onion
val r: Double = OnionMath::random()          // [0.0, 1.0)
val n: Int = Rand::nextInt(1, 11)            // 1 to 10
```

<!-- en: 09882c8a58 -->
### OnionMath::signum / OnionMath::signumFloat

Segno di un numero (`-1.0`, `0.0` o `1.0`):

```onion
val s: Double = OnionMath::signum(-5.0)   // -1.0
```

<!-- en: d6ff0e3f1b -->
### OnionMath::toRadians / OnionMath::toDegrees

Conversione delle unità angolari:

```onion
val rad: Double = OnionMath::toRadians(180.0)  // pi
val deg: Double = OnionMath::toDegrees(OnionMath::PI)  // 180.0
```

<!-- en: e6af130688 -->
### OnionMath::clamp / OnionMath::clampInt

Limita un valore a un intervallo:

```onion
val c1: Double = OnionMath::clamp(15.0, 0.0, 10.0)  // 10.0
val c2: Int = OnionMath::clampInt(-5, 0, 10)        // 0
```

Limiti scambiati (`min > max`) lanciano `IllegalArgumentException`.

<!-- en: deff618c53 -->
### OnionMath::hypot

Ipotenusa senza overflow o underflow intermedi:

```onion
val h: Double = OnionMath::hypot(3.0, 4.0)  // 5.0
```

<!-- en: 7281490c57 -->
### Costanti di OnionMath

```onion
val pi: Double = OnionMath::PI  // 3.14159...
val e: Double = OnionMath::E    // 2.71828...
```

<!-- en: 8828aa5fd1 -->
## Origin

Un punto in un testo (`onion.Origin`), così che un errore possa dire dove si trova.

- `source` è un testo qualsiasi: un percorso di file, un URL, `"<stdin>"`.
- Righe e colonne partono da 1. Una colonna `0` significa che si conosce solo la riga.

```onion
import { onion.Origin; }

val o = Origin::at("access.log", 12, 5)
println(o.describe())          // access.log:12:5

val lineOnly = Origin::atLine("data.json", 4)
println(lineOnly.describe())   // data.json:4
println(lineOnly.hasColumn())  // false
```

<!-- en: 1594158736 -->
### Origin::at / Origin::atLine / Origin::spanning

- `at(source, line, column)`: un carattere
- `atLine(source, line)`: una riga, senza colonna
- `spanning(source, line, column, span)`: `span` caratteri

<!-- en: bbffcf46bf -->
### origin.onLine / origin.inSource

Un testo letto riga per riga dà posizioni all'interno di una riga. `onLine` assegna alla stessa posizione la sua riga nel testo intero, e `inSource` le assegna un'altra sorgente.

```onion
Origin::at("log.txt", 1, 3).onLine(40).describe()   // log.txt:40:3
```

<!-- en: e36b7dfd41 -->
### origin.describe

Dà `file:line:column`, oppure `file:line` quando si conosce solo la riga. Gli editor possono saltare a quel punto. `toString` dà lo stesso.

<!-- en: 5cbb1dbc18 -->
## Pair

`onion.Pair[A, B]` è un record di due valori, ciascuno con il proprio tipo: `record Pair[A, B](first: A, second: B)`. `xs.zip(ys)` ne dà una lista.

```onion
def minMax(xs: List[Int]): Pair[Int, Int] = new Pair(xs.min(), xs.max())

val (low, high) = minMax([3, 1, 2])
println(high - low)                              // 2

foreach (name, age) in ["Ann", "Bob"].zip([30, 25]) {
  println(name + " " + (age + 1))                // Ann 31, Bob 26
}
```

Quando i due valori hanno un significato proprio, dichiara un record che dia loro un nome.

<!-- en: 0c293c152f -->
## Outcome e Defect

Il risultato della lettura di dati esterni: un valore, oppure **tutti** i motivi per cui non è stato possibile leggerlo. Un `Outcome[T]` è il valore o una lista di `Defect`, e `isOk()` e `isBad()` dicono quale dei due.

Un `Defect` dice tre cose:

- dove nel testo: `origin()`, se `hasOrigin()` è vero
- dove nel valore: `path()`
- che cosa ci si aspettava e che cosa si è trovato

```onion
import { onion.Outcome; onion.Defect; onion.Origin; }

val d = Defect::at(Origin::atLine("config.json", 4), "port", "Int", "\"http\"")
println(d.describe())     // config.json:4: port: expected Int, found "http"
println(d.hasOrigin())    // true -- it knows where in config.json

val missing = Defect::of("name", "String", "absent")
println(missing.describe())     // name: expected String, found absent
println(missing.hasOrigin())    // false -- a missing key has no position to point at
```

<!-- en: e30da5af93 -->
### Perché non Result?

Un `Result` si ferma al primo errore. Quando tre campi di un record sono sbagliati, `zip` di `Outcome` li segnala tutti e tre:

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

`bind` si ferma al primo errore, perché il passo successivo può aver bisogno del valore. `do[Outcome]` usa `bind`.

<!-- en: f3f7dd11e0 -->
### Leggere molti valori

`all` dà tutti i valori, oppure tutti i difetti. Quando i valori buoni sono utili da soli, come in un file di log, usa `values` e `defects`:

```onion
val os: List[Outcome[JInteger]] =
  [Outcome::ok(1), Outcome::bad(Defect::of("a", "Int", "x")), Outcome::ok(3)]

println(Outcome::values(os).size)    // 2
println(Outcome::defects(os).size)   // 1
println(Outcome::all(os).isOk())     // false
```

<!-- en: d53554cffa -->
### Posizioni in una lettura annidata o riga per riga

`under` mette un prefisso davanti al percorso di ogni difetto. `onLine` assegna a una posizione all'interno di una riga la sua riga nel testo intero.

```onion
o.under("address")     // "city" becomes "address.city"
o.onLine(40)           // a defect at line 1 of a fragment becomes line 40 of the file
```

<!-- en: de35329e5b -->
## Shape

Come si corrispondono un testo e un valore tipizzato (`onion.Shape`). Una `Shape[T]` legge un testo in un `T`, e quasi tutte le shape sanno anche riscriverlo. La [guida](../guide/shapes.md) parte dall'inizio.

```onion
import { onion.Shape; onion.Shapes; onion.Outcome; }

val r = pointShape.parse("3,4")
if r.isOk() { println(r.get()) }
println(pointShape.print(pt))
```

<!-- en: 4846e113ac -->
### Due leggi, tenute separate di proposito

```
L1  round-trip      parse(print(v)) == Ok(v)     guaranteed wherever print exists
L2  normalization   print(parse(t)) == t         false in general
```

La seconda legge spesso non vale: `"007"` è un `Int` valido, ma viene scritto come `"7"`. Una shape che le rispetta entrambe è *senza perdite*.

<!-- en: 2979458d6c -->
### canPrint

Dice se `print` funziona. Una regex con `\s+` tra i gruppi può solo leggere, perché lo spazio si può scrivere in molti modi.

<!-- en: 4a5b67dfc0 -->
### printable

`printable(v)` dice se la shape può scrivere `v` in modo che si rilegga uguale. Per impostazione predefinita può farlo ogni valore. Ridefiniscilo quando alcuni non possono, come un nome più lungo della sua colonna.

La compilazione prova valori campione che `printable` accetta. Uno che non si rilegge uguale è **E0114**.

<!-- en: 9ea621455a -->
### describe

`describe()` dice che cosa legge la shape, per esempio `re"\d+-\d+"`. I messaggi di errore chiamano la shape in questo modo.

<!-- en: 9fab0260a2 -->
### Gli errori dei componenti si accumulano

Leggere due componenti `Int` da `"abc,def"` segnala **due** difetti, non solo il primo.

<!-- en: 4ec23a3029 -->
### Shape senza perdite e lenti

Una shape senza perdite cambia un valore in un file e lascia intatto ogni altro byte. `isLossless()` dice se una shape lo è.

```onion
val r   = file"app.conf".readLossless(configShape).get()
val out = r.edit { v -> v.copy(port = 9090) }.render()
// diff app.conf out  ->  one changed line
```

| Chiamata | Risultato |
|---|---|
| `shape.parseLossless(text)` | Un `Lossless[T]`: il valore, e il `Residue` che lo circonda (commenti, spazi, ordine delle chiavi) |
| `r.value()`, `r.residue()` | Le due parti |
| `r.withValue(v)`, `r.edit { v -> ... }` | Lo stesso con un altro valore |
| `r.render()` | Di nuovo il testo. Viene riscritto solo ciò che hai cambiato |
| `shape.printLossless(value, residue)` | Il testo di questi due. Il residuo deve venire dalla stessa shape |

Viene conservato anche un byte order mark (BOM) all'inizio di un file.

`Shapes::config` e `Shapes::yaml` creano le shape senza perdite dietro a `shape name = config` e `shape name = yaml`. `Shapes::regex` e `Shapes::json` creano quelle dietro a `shape name = re"..."` e `shape name = json`.

Un testo `config` ha un `key = value` per riga:

- Il primo `=` divide la riga. Gli spazi attorno sono liberi, e una riga vuota viene ignorata.
- Una riga che inizia con `#` è un commento. Dopo un valore non ci sono commenti: `host = a.com  # main` legge `host` come `"a.com  # main"`.
- Gli spazi ai lati di un valore vengono tolti. Le virgolette doppie li conservano: `name = "  padded  "`. Al loro interno solo `\"` e `\\` sono sequenze di escape, quindi `\n` resta due caratteri.
- `print` mette le virgolette attorno a un testo solo quando ha spazi ai lati o inizia con `"`.
- Un valore tra virgolette senza `"` di chiusura, o con un `"` semplice all'interno, è un `Defect`.

<!-- en: 20c2177991 -->
### JSON strutturato e JSON Schema

Un componente di una shape json può essere:

- uno scalare, un enum, un valore `java.time`, `BigDecimal`, `BigInteger`, `UUID` o `URI`
- un record che dichiara una shape json
- una `List[T]` o una `Map[String, T]` di questi
- un `T?` di uno qualsiasi di questi: la chiave può mancare o essere `null`

Un difetto all'interno ha il suo percorso, per esempio `actions[2].owner`.

`jsonSchema()` dà il JSON Schema di una shape json come testo. È adatto all'output strutturato di un LLM: gli oggetti sono chiusi, e `required` elenca ogni componente che non è `T?` e non ha un valore predefinito.

```onion
val schema = Json::parse(summaryShape.jsonSchema())   // embed in a request body
```

- `hasJsonSchema()` è vero solo per le shape json. Per un'altra shape, `jsonSchema()` lancia `UnsupportedOperationException`.
- `shape.describe("owner", "Who does it")` aggiunge allo schema la descrizione di un componente. Un nome che la shape non ha è una `IllegalArgumentException`.
- `Shapes::ofClass(type)` dà la shape dichiarata da una classe, oppure quella integrata di un enum, di una data e simili.
- `Shapes::json(names, tags, nested, build, explode)` costruisce una shape senza un record. La usa il compilatore.

<!-- en: 5e3c5fd15e -->
### Combinatori

| Chiamata | Risultato |
|---|---|
| `shape.eachLine(text)` | Un `Outcome[T]` per ogni riga, buona o cattiva. `Outcome::values` e `Outcome::defects` li separano |
| `shape.lines()` | Una `Shape[List[T]]` con un valore per riga; una riga sbagliata la fa fallire |
| `shape.sepBy(separator)` | Una `Shape[List[T]]` di valori tra separatori; un valore sbagliato la fa fallire |
| `shape.list()` | Una `Shape[List[T]]` di un array JSON, solo per le shape json |
| `shape.xmap(forward, backward)` | Una shape di un altro tipo, con una funzione per ciascuna direzione |
| `shape.orElse(other)` | Legge con `other` quando questa fallisce, e scrive con questa |

<!-- en: adffaadfc7 -->
## Modulo Scalars

Legge numeri e booleani in modo rigoroso (`onion.Scalars`). Lo usano i parser che Onion deriva per `from re"..."` e `shape`.

<!-- en: 84b77bd3ee -->
### Perché non `Boolean::parseBoolean`?

`Boolean::parseBoolean` trasforma in `false` tutto tranne `"true"`, anche `"yes"` e `"1"`. `Scalars::toBoolean` invece lancia un'eccezione:

```onion
Scalars::toBoolean("TRUE")     // true
Scalars::toBoolean("false")    // false
Scalars::toBoolean("yes")      // throws IllegalArgumentException
Scalars::isBoolean("yes")      // false -- check before you call toBoolean
```

<!-- en: 4fe91e5b29 -->
### Scalars::read

Legge un testo come il tipo indicato da un'etichetta: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short` o `Byte`. Un testo sbagliato dà un `Defect`, non un'eccezione:

```onion
import { onion.Scalars; onion.Outcome; }

val port: Outcome[Object] = Scalars::read("Int", "8080", null, "port")
println(port.get())                                    // 8080

val bad: Outcome[Object] = Scalars::read("Int", "http", null, "port")
println(bad.defects().get(0).describe())                // port: expected Int, found http
```

Il terzo argomento è l'`Origin` del testo, oppure `null`. Il quarto è il percorso indicato nel difetto.

<!-- en: 276dbd6898 -->
### Scalars::coerce

Lo stesso per un valore già letto, per esempio da `Json` o `Yaml`. Un valore di un altro genere è un difetto:

```onion
Scalars::coerce("Int", 8080, null, "port")        // Outcome::ok(8080)
Scalars::coerce("Int", "8080", null, "port")      // Outcome::ok(8080) -- numeric string still parses
Scalars::coerce("Int", [1, 2], null, "port")      // a defect: expected Int, found an array
```

<!-- en: fb4e7c0cc6 -->
### Scalars::isStrictDecimal e Scalars::integral

I due controlli su cui si basano `read` e `coerce`.

```onion
Scalars::isStrictDecimal("1.5e3")   // true: sign, digits, fraction, exponent
Scalars::isStrictDecimal("NaN")     // false, like "Infinity", "1.5f" and "0x1p3"
Scalars::integral(42, 0L, 255L)     // 42
Scalars::integral(42.5, 0L, 255L)   // null: not a whole number
Scalars::integral(300, 0L, 255L)    // null: outside the range
```

- `isStrictDecimal(text)`: vero per un numero decimale semplice o in notazione scientifica. `null` è falso.
- `integral(n, min, max)`: `n` come `Long` quando è un numero intero compreso in `[min, max]`, altrimenti `null`. Un numero non diventa mai un altro per overflow o troncamento.

<!-- en: 799dd66e80 -->
## Interfacce funzione

Tipi funzione integrati per lambda e chiusure. Scrivili con le frecce: `Int -> Int`, `(Int, Int) -> Int`, `() -> Int`, e `(Int -> Int)?` per uno che può essere null. Sono le interfacce da `onion.Function0` a `Function10` viste da Java. Puoi chiamare un valore con `f(args)`, forma breve di `f.call(args)`.

<!-- en: 4f105d636d -->
### Function0

Funzione senza parametri:

```onion
val func: () -> Int = () -> { return 42; }
val result: Int = func()
```

<!-- en: c262a3065c -->
### Function1

Funzione con un parametro:

```onion
val double: Int -> Int = (x: Int) -> { return x * 2; }
val result: Int = double(5)
```

<!-- en: cfe8a39d0b -->
### Function2

Funzione con due parametri:

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val result: Int = add(3, 7)
```

<!-- en: ca6227d2c9 -->
### Da Function3 a Function10

Le funzioni da 3 a 10 parametri seguono lo stesso schema.

<!-- en: 774910e20e -->
## Classi wrapper

Le classi di Java per i tipi primitivi, con nomi che iniziano per `J`.

<!-- en: 59ee7071bd -->
### JInteger

Operazioni su Integer:

```onion
val i: Int = JInteger::parseInt("42")
val s: String = JInteger::toString(42)
val max: Int = JInteger::MAX_VALUE
val min: Int = JInteger::MIN_VALUE
```

<!-- en: 2b119dbffa -->
### JLong

Operazioni su Long:

```onion
val l: Long = JLong::parseLong("1234567890")
val s: String = JLong::toString(1234567890L)
```

<!-- en: 0ac454b1e9 -->
### JDouble

Operazioni su Double:

```onion
val d: Double = JDouble::parseDouble("3.14")
val s: String = JDouble::toString(3.14)
```

<!-- en: 99c111638e -->
### JBoolean

Operazioni su Boolean:

```onion
val b: Boolean = JBoolean::parseBoolean("true")
val s: String = JBoolean::toString(true)
```

<!-- en: 019b45d330 -->
## Classi Java comuni

Classi della libreria standard di Java usate spesso.

<!-- en: cd55abbab6 -->
### String

Operazioni sulle stringhe (sempre disponibili):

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

<!-- en: d88112b478 -->
### StringBuilder

Costruzione efficiente di stringhe:

```onion
import { java.lang.StringBuilder; }

val builder: StringBuilder = new StringBuilder()
builder.append("Hello")
builder.append(" ")
builder.append("World")
val result: String = builder.toString()
```

<!-- en: 58f7c59c99 -->
### ArrayList

Array dinamici:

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

<!-- en: 7a23a7504c -->
### HashMap

Mappe chiave-valore:

```onion
import { java.util.HashMap; }

val map: HashMap[String, String] = new HashMap[String, String]
map.put("key1", "value1")
map.put("key2", "value2")
val value: Object = map.get("key1")
val has: Boolean = map.containsKey("key1")
val size: Int = map.size()
```

<!-- en: f4f635fdd3 -->
### File

Operazioni sui file:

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

<!-- en: 327916afe8 -->
### BufferedReader

Lettura di testo:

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

<!-- en: 4ececc4c8f -->
### BufferedWriter

Scrittura di testo:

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

Il tipo di runtime dietro ai letterali di intervallo `a..b` (estremo incluso) e `a..<b` (estremo escluso), `onion.Range`. È un `Iterable[Int]`, quindi funziona direttamente in `foreach` e con i [metodi di `Iterable`](#iterable-methods), ma ha anche alcuni membri propri:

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

<!-- en: 50f8371691 -->
### Intervalli di altri valori

Gli estremi che non sono entrambi `Int` danno una classe di `onion.Interval`:

| Si scrive | Tipo | In `foreach` |
|---|---|---|
| `1L..n` (un `Int` accanto a un `Long` viene ampliato) | `Interval.Longs` | sì |
| `'a'..'z'` | `Interval.Chars` | sì |
| `from..to`, due `LocalDate` | `Interval.Days` | sì, un giorno alla volta |
| `0.0..<1.0` | `Interval.Doubles` | no |
| due valori di qualsiasi altro `Comparable` | `Interval[T]` | no |

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 01-31, 02-01
(from..<from.plusDays(15)).step(7)      // once a week: a List of 01-30, 02-06, 02-13
(from..<from.plusDays(15)).size         // 15
0.5 in 0.0..<1.0                        // true
"m" in "a".."n"                         // true: any Comparable
```

- Tutti hanno `start()`, `end()`, `isInclusive()`, `isEmpty()` e `contains(x)`, che è ciò che `in` chiama.
- Quelli che `foreach` accetta hanno anche `size`, `step(n)` e i metodi descritti più sotto.
- Gli estremi che non hanno un ordine tra loro, come `1.."x"`, sono E0000.
- Per questi il compilatore chiama `Interval::longs`, `Interval::doubles`, `Interval::chars`, `Interval::days` e `Interval::of`. `Interval::of(a, b, true)` è `a..b`, e `false` esclude la fine.

<!-- en: a485820ff8 -->
## Lazy

`xs.lazy` dà i valori di qualsiasi `Iterable` uno alla volta, quando qualcosa chiede il successivo (`onion.Lazy`). Usalo quando un passaggio è lento, quando i valori sono molti o quando non hanno fine:

```onion
val hit = (1..1000).lazy.map { id -> id * id }.find { n -> n > 50 }   // 64, after 8 steps
Lazy::iterate(1) { n -> n * 2 }.takeWhile { n -> n < 100 }.toList     // [1, 2, 4, 8, 16, 32, 64]
val fib = Lazy::iterate(new Pair(0, 1)) { (a, b) -> new Pair(b, a + b) }.map { (a, _) -> a }
fib.take(6).toList                                                    // [0, 1, 1, 2, 3, 5]

var page = 0
val rows = Lazy::generate { page++; if page > 3 { null } else { [page, page * 10] } }.flatMap { p -> p }
rows.toList                                                           // [1, 10, 2, 20, 3, 30]
```

- Passaggi che danno un altro `Lazy` e non fanno ancora alcun lavoro: `map`, `filter`, `filterNot`, `mapNotNull`, `flatMap`, `take`, `drop`, `takeWhile`, `dropWhile`, `distinct`, `chunked`, `zip`, `onEach`.
- `foreach` e ogni altro metodo di un `Iterable` fanno il lavoro, ogni volta dall'inizio. `toList` conserva il risultato.
- `Lazy::iterate(first) { x -> next }` non ha fine. `Lazy::generate { ... }` finisce al primo `null`. `Lazy::of(xs)` è `xs.lazy`.
- A uno senza fine chiedi solo ciò che ha una risposta: `take(n)`, `find`, `first`, `any`. `toList` o `sum` non terminerebbero mai.

<!-- en: cd2c65da63 -->
## Metodi di Iterable

I metodi che ogni `Iterable` possiede: un intervallo, una `Deque`, `m.values()`, una `List`, un `Set`. Sono scritti in Onion, nel prelude, e non richiedono import. Il ricevitore non deve essere `null`. Hanno sostituito la classe `onion.Iterables`: vedi [Migrazione a 1.0](../migration/pre-1.0.md).

```onion
val r = 1..5
r.toList()                                  // [1, 2, 3, 4, 5]; a new mutable List
r.map((x: Int) -> x * 2)                    // [2, 4, 6, 8, 10]; a new mutable List
r.filter((x: Int) -> x % 2 == 0)            // [2, 4]; a new mutable List
r.foldl(0, (acc: Int, x: Int) -> acc + x)   // 15; the start value when there are no elements
r.exists((x: Int) -> x > 4)                 // true if at least one element is accepted
r.forAll((x: Int) -> x > 0)                 // true if every element is accepted (true when empty)
```

- `foldl` procede da sinistra a destra: `f(f(f(init, x1), x2), x3)`.
- `exists` e `forAll` si fermano al primo elemento che decide la risposta.
- Un predicato che restituisce `null` vale `false` in `filter`, `exists` e `forAll`.
- Funziona anche una lambda finale: `r.map { x -> x * 2 }`, `r.foldl(0) { acc, x -> acc + x }`.

<!-- en: 02b1369ce9 -->
### Raggruppamento, ordinamento e il resto

Fanno ciò che fa il metodo di `List` con lo stesso nome. Il ricevitore resta com'è.

```onion
val r = 1..5
r.groupBy(x -> x % 2)                               // {1=[1, 3, 5], 0=[2, 4]}
r.groupBy(x -> x % 2, x -> x * 10)                  // {1=[10, 30, 50], 0=[20, 40]}; what each element adds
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
r.toMap(x -> new Pair(x, x * x))                    // {1=1, 2=4, ...}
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
r.windowed(3, 2)                                    // [[1, 2, 3], [3, 4, 5]]; each window starts 2 later
r.zipWithNext((a, b) -> b - a)                      // [1, 1, 1, 1]; without a function, pairs of neighbours
r.splitAt(2)                                        // Pair([1, 2], [3, 4, 5])
r.zip(["a", "b"]).size                              // 2 pairs: Pair(1, a), Pair(2, b)
r.zip(["a", "b"], (n, s) -> s + n)                  // [a1, b2]
r.withIndex()                                       // {0=1, 1=2, ...}
r.mapIndexed((i, x) -> i * x)                       // [0, 2, 6, 12, 20]
r.forEachIndexed((i, x) -> println(i + ": " + x))
r.onEach(x -> println(x))                           // calls the function, then gives the elements on
r.indexOfFirst(x -> x > 3)                          // 3
r.lazy()                                            // the same values, one at a time: see Lazy above
r.indexOfLast(x -> x < 3)                           // 1; -1 when no element is accepted
r.findLast(x -> x < 3)                              // 2; null when no element is accepted
r.reverse()                                         // [5, 4, 3, 2, 1]
r.reversed()                                        // the same; works on Java 17 too
r.filterIsInstance(Circle::class)                   // the elements that are a Circle, as a List[Circle]
r.distinct()                                        // [1, 2, 3, 4, 5]
r.distinctBy(x -> x % 2)                            // [1, 2]; the first element for each key
r.parallelMap(x -> x * x)                           // [1, 4, 9, 16, 25]; as map, several at a time
r.filterNot(x -> x > 3)                             // [1, 2, 3]
r.chunkWhile((a, b) -> b % 3 != 0)                  // [[1, 2], [3, 4, 5]]; a new list starts where it is false
r.combinations(2)                                   // [[1, 2], [1, 3], ...]; each way to choose 2, 10 in all
r.permutations()                                    // each order of the elements; n! lists, so for a few elements only
r.maxOf(x -> x * 2)                                 // 10; the value, where maxBy gives the element
r.minOf(x -> x * 2)                                 // 2; null when there are no elements, as for maxOf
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

`maxBy`, `minBy`, `find`, `first`, `last` e `reduce` qui restituiscono `T?`: null quando quell'elemento non c'è. `take`, `takeWhile` e `first` non leggono più del necessario.

Gli elementi con un ordine naturale si possono ordinare, e i numeri hanno una media. Senza elementi, `min` e `max` lanciano `NoSuchElementException` e `average` è `0.0`:

```onion
val r = 1..5
r.sorted()              // [1, 2, 3, 4, 5]
r.sortedDescending()    // [5, 4, 3, 2, 1]
r.min()                 // 1
r.max()                 // 5
r.minOrNull()           // 1
r.maxOrNull()           // 5
r.isSorted()            // true; false when an element is greater than the next
r.average()             // 3.0
```

Elementi che possono essere null, e righe di una tabella:

```onion
val found: List[Int?] = [1, null, 3]
val known: List[Int] = found.filterNotNull()    // [1, 3]
[[1, 2], [3, 4]].transpose()                    // [[1, 3], [2, 4]]; rows of different lengths throw
```

<!-- en: 649832d2be -->
### `map`, `filter` e `toList` su una List o un Set

Una `List` e un `Set` hanno `map`, `filter` o `toList` propri. Quale di essi raggiunge una chiamata dipende dal tipo dichiarato del ricevitore:

| Tipo dichiarato | `map`, `filter` | `toList` |
|---------------|-----------------|----------|
| `Set`, `HashSet`, `TreeSet`, un'altra classe Set | un nuovo `Set` | una nuova `List` |
| Tutto il resto: `List`, `ArrayList`, `Range`, `ArrayDeque`, `Iterable`, ... | una nuova `List` | una nuova `List` |

<!-- en: e20263a5ab -->
### Un metodo di una collezione restituisce una nuova collezione che puoi modificare

Vale per ogni metodo di collezione chiamato su un valore: `xs.take(2)`, `m.keys()`, `s.union(t)`. Il ricevitore non cambia mai. Anche i risultati annidati (`groupBy`, `partition`, `zip`, `chunked`) sono nuovi e modificabili.

```onion
val xs: List[Int] = [1, 2, 3]
val ys = xs.map { x -> x * 2 }
ys.add(8)                           // ys is [2, 4, 6, 8]; xs is unchanged
```

- **Fanno eccezione i factory immutabili di Java.** Ciò che restituiscono non si può modificare.
- **Per un risultato in sola lettura,** avvolgilo: `java.util.Collections::unmodifiableList(xs.take(2))`.

`exists`, `forAll` e `foldl` sono uguali per ogni ricevitore.

<!-- en: d371f72d27 -->
### `fold`, `reduce` e `foldl` partono dal tuo valore

Il risultato di `xs.fold(init, f)`, `xs.reduce(init, f)` e `foldl` è il valore iniziale o un valore restituito da `f`. Quando il valore iniziale è un primitivo non null e la lambda restituisce solo primitivi, il risultato non è null, e assegnarlo a un `Int` non dà `[W0015]`:

```onion
val total: Int = xs.fold(0) { a, b -> a + b }        // no warning
val t: Int = keys.fold(0) { a, k -> m.get(k) }      // [W0015]: Map.get can return null
```

Una lambda che restituisce `null` riceve comunque `[W0012]`, e un valore iniziale che può essere null (`Int?`) è `E0070`, come prima. `[W0015]` rimane per una lambda che restituisce un valore Java come `m.get(k)`, per un valore funzione che non è una lambda, e per altri metodi statici generici come `Objects::requireNonNullElse`.

<!-- en: d9ec230867 -->
### Ordinare una List

```onion
val xs: List[Int] = [3, 1, 2]
xs.sort()                             // [1, 2, 3]; a new mutable List, xs is unchanged
xs.sort((a, b) -> b - a)              // xs is now [3, 2, 1]: java.util.List's own method, in place
val ys = xs.sort((a, b) -> a - b)     // [E0000]: that method returns void
```

- `xs.sort()` usa l'ordine naturale degli elementi, che devono essere `Comparable`: `[new Object()].sort()` è un errore di compilazione.
- Per una copia ordinata secondo una chiave usa `xs.sortedBy { x -> key }`.

<!-- en: 6106aa0628 -->
## Modulo Option

Fornito da `onion.Option`.

- `Option::some(value)` / `Option::none()` / `Option::of(value)`
- `opt.isDefined()` / `opt.isEmpty()` / `opt.get()` — `get()` lancia `NoSuchElementException` su `None`
- `opt.getOrElse(defaultValue)` / `opt.orElseGet(() -> default)` / `opt.orNull()`
- `opt.orElseThrow()` / `opt.orElseThrow(() -> customException)`
- `opt.orElse(otherOption)`
- `opt.map(f)` / `opt.flatMap(f)` / `opt.filter(predicate)` / `opt.forEach(action)`
- `opt.contains(value)` / `opt.exists(predicate)`
- `opt.fold(() -> ifEmpty, v -> ifPresent)` — riduce a un solo valore
- `opt.toList()` — lista con zero o un elemento

<!-- en: 49fd21b570 -->
## Modulo Result

Fornito da `onion.Result`.

- `Result::ok(value)` / `Result::err(error)`
- `Result::ofNullable(value, errorIfNull)` / `Result::trying(operation)`
- `Result::all(results)`: un `Ok` con tutti i valori in ordine, oppure il primo `Err`: `Result::all(lines.map(parse))`
- `res.isOk()` / `res.isErr()` / `res.get()` / `res.getError()` — `get()` lancia un'eccezione su `Err`, `getError()` su `Ok`
- `res.map(f)` / `res.mapError(f)` / `res.flatMap(f)` / `res.toOption()`
- `res.getOrElse(default)` / `res.orElseGet(() -> default)` / `res.orNull()`
- `res.getOrThrow()` / `res.getOrThrow(e -> customException)` — lancia l'errore (avvolto, se non è un `Throwable`) o un'eccezione ricavata da esso
- `res.forEach(action)` / `res.forEachError(action)`
- `res.fold(e -> ifErr, v -> ifOk)` — riduce a un solo valore
- `res.recover(e -> value)` / `res.recoverWith(e -> otherResult)` — recupera da un `Err`
- `res.exists(predicate)` / `res.toList()`
- Distingui i casi con il match: `case o: Result.Ok` / `case e: Result.Err`, poi `o.value()` / `e.error()` con gli argomenti di tipo del valore esaminato; un `match` con entrambi i casi è esaustivo (vedi [Corrispondenza con tipi Java annidati](../guide/control-flow.md#matching-nested-java-types)). `Option.Some`/`Option.None` e `Outcome.Ok`/`Outcome.Bad` funzionano allo stesso modo.

<!-- en: fd906bcfc4 -->
## Modulo Future

Fornito da `onion.Future`. Rappresenta calcoli asincroni.

<!-- en: 53885aa99e -->
### Creare Future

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

Un ritardo nullo o negativo si completa subito, quindi `Future::delay(deadline - Timing::millis())` è sicuro anche dopo la scadenza.

**Con Java 21 o successivo, ogni attività di `Future::async` ha un thread virtuale.** Decine di migliaia di attività possono attendere contemporaneamente, e un'attività può fare `await` su altre che ha avviato.

- Prima di Java 21 le attività condividono un thread per core. Lì mantieni poche le attività che si aspettano a vicenda, oppure usa un `Concurrent::pool`.
- `ONION_JAVA_OPTS=-Donion.future.virtualThreads=false` torna ai thread condivisi.
- `Future::delay` non occupa alcun thread durante l'attesa, con qualsiasi versione.

<!-- en: b949229f49 -->
### Metodi di trasformazione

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
### Gestione degli errori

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
### Callback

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
### Operazioni bloccanti

```onion
val f: Future[Int] = Future::successful(42)

f.await()              // Block and get result (throws on failure)
f.awaitTimeout(5000L)  // Block with timeout in ms
f.getOrElse(0)         // Get result or default on failure
```

<!-- en: 8dcb41015d -->
### Un limite di tempo

`f.timeout(limit)` è un Future che fallisce con una `TimeoutException` quando `f` non ha un risultato in tempo. A differenza di `awaitTimeout` non blocca nulla, quindi la reazione si può scrivere nella catena:

```onion
val price: Future[Int] = Future::async { askShop() }
  .timeout(duration"2s")          // or timeout(2000L), in milliseconds
  .recover { e -> 0 }
```

L'attività in sé non viene fermata. Semplicemente non si attende più il suo risultato.

<!-- en: aa8c88ab94 -->
### Interrogare lo stato

```onion
f.isCompleted()  // true if done (success or failure)
f.isSuccess()    // true if completed successfully
f.isFailure()    // true if completed with error
```

Questi metodi **non bloccano**: riferiscono lo stato *attuale* del future, quindi per un future ancora in corso sia `isSuccess()` sia `isFailure()` sono `false`. Per attendere l'esito usa `await()`/`getOrElse()` (oppure `onSuccess`/`onFailure`/`recover`) invece di interrogare ripetutamente `isFailure()`.

<!-- en: 0c0dba28b0 -->
### Combinare più Future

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
Future::first(f1, f2, f3)  // or a List[Future[T]]
```

<!-- en: 1458b55daf -->
### Conversioni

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
### Supporto della notazione do

Future funziona con la notazione do per comporre in sequenza operazioni asincrone:

```onion
val result: Future[Int] = do[Future] {
  x <- Future::async { fetchA() }
  y <- Future::async { fetchB(x) }
  yield x + y
}
```

<!-- en: 9a0e5bb037 -->
## Modulo Rand

Utilità per generare numeri casuali, tramite `onion.Rand`.

<!-- en: fd0b8e8a06 -->
### Rand::nextInt / nextLong / nextDouble / nextBoolean

Genera numeri casuali:

```onion
val randomInt: Int = Rand::nextInt()            // Random Int
val randomLong: Long = Rand::nextLong()         // Random Long
val randomDouble: Double = Rand::nextDouble()   // 0.0 to 1.0
val randomBool: Boolean = Rand::nextBoolean()   // Random Boolean
```

<!-- en: 260ca54a1c -->
### Rand::nextInt (con limiti)

Genera un intero casuale in un intervallo:

```onion
val dice: Int = Rand::nextInt(6) + 1      // 1 to 6
val percent: Int = Rand::nextInt(100)     // 0 to 99
val d20: Int = Rand::nextInt(1, 21)       // 1 to 20 (min, exclusive max)
```

`max` è escluso, come in `a..<b`, in `ThreadLocalRandom` di Java e in `Random.nextInt(from, until)` di Kotlin. Quindi `Rand::nextInt(0, xs.size)` è un indice valido di `xs`. `randomInt` di `OnionMath`, il cui `max` era incluso, è stato rimosso (vedi `docs/migration/pre-1.0.md`).

<!-- en: 5ccd910845 -->
### Rand::nextLong (con limiti)

Genera un long casuale in un intervallo:

```onion
val bigId: Long = Rand::nextLong(1000000L)   // 0 to 999999
```

<!-- en: 5ef452e222 -->
### Rand::nextDouble (con limiti)

```onion
val small: Double = Rand::nextDouble(10.0)         // 0.0 to 10.0
val ranged: Double = Rand::nextDouble(1.0, 2.0)    // 1.0 to 2.0
```

<!-- en: d933328eb5 -->
### Rand::choice

Sceglie un elemento a caso da una lista:

```onion
val colors: List[String] = ["red", "green", "blue"]
val picked: String = Rand::choice(colors)
```

<!-- en: ad08dd44ae -->
### Rand::shuffle

Dà una copia mescolata di una lista:

```onion
val cards: List[String] = ["A", "B", "C", "D"]
val shuffled: List[String] = Rand::shuffle(cards)
```

<!-- en: 9f6d727c0c -->
### Rand::sample

Sceglie `n` elementi casuali distinti da una lista, senza ripetizioni:

```onion
val deck: List[String] = ["A", "B", "C", "D", "E"]
val hand: List[String] = Rand::sample(deck, 3)   // 3 distinct cards
```

`choice`, `shuffle` e `sample` accettano un `java.util.Random` come ultimo argomento. Con lo stesso seme fanno le stesse scelte a ogni esecuzione:

```onion
val random = new java.util.Random(42L)
val order = Rand::shuffle(["A", "B", "C"], random)
```

<!-- en: 125e1f55e5 -->
### Rand::uuid

Genera una stringa UUID casuale:

```onion
val id: String = Rand::uuid()   // e.g. "3fa85f64-5717-4562-b3fc-2c963f66afa6"
```

<!-- en: 439935e02b -->
### Rand::token

Crea un segreto che nessuno può indovinare, per un link di reimpostazione o una chiave API:

```onion
val token: String = Rand::token()      // 43 characters, safe in a URL; 256 random bits
val short: String = Rand::token(16)    // from 16 random bytes, the least it accepts
```

<!-- en: a84aa96b84 -->
## Modulo Assert

Asserzioni per i test, tramite `onion.Assert`. In caso di fallimento lancia `AssertionError`.

<!-- en: 281ddcbb66 -->
### Asserzioni di base

```onion
Assert::isTrue(x > 0)
Assert::isFalse(list.isEmpty())
Assert::equals(expected, actual)
Assert::notEquals(a, b)
```

Ognuna ha anche un overload che accetta come ultimo argomento un messaggio di errore personalizzato:

```onion
Assert::isTrue(x > 0, "x must be positive")
Assert::isFalse(hasErrors, "must not have errors")
Assert::equals(expected, actual, "expected and actual should match")
Assert::notEquals(a, b, "a and b should differ")
```

`Assert::equals` su testi di più righe mostra quali righe differiscono:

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
### Asserzioni su null

```onion
Assert::notNull(result)
Assert::isNull(errorMessage)
```

Anche queste accettano un messaggio di errore personalizzato:

```onion
Assert::notNull(result, "result must not be null")
Assert::isNull(errorMessage, "errorMessage should be null")
```

<!-- en: 444763b0ee -->
### Fallimento esplicito

```onion
if invalidState {
  Assert::fail("Should not reach here")
}
```

<!-- en: 88e3f657bb -->
## Modulo Timing

Utilità per misurare il tempo, tramite `onion.Timing`.

<!-- en: a906f44dcf -->
### Ottenere l'ora attuale

```onion
val startNanos: Long = Timing::nanos()     // High-precision (System.nanoTime)
val startMillis: Long = Timing::millis()   // Wall clock (System.currentTimeMillis)
```

<!-- en: 1c33f4b282 -->
### Misurare il tempo trascorso

```onion
val start: Long = Timing::nanos()
// ... some operation ...
val elapsedNs: Long = Timing::elapsedNanos(start)      // Elapsed in nanoseconds
val elapsedMs: Double = Timing::elapsedMs(start)       // Elapsed in milliseconds (double, sub-ms precision)
val elapsedMillis: Long = Timing::elapsedMillis(start) // Elapsed in milliseconds since a Timing::millis() start
```

<!-- en: 8e9a6bc8b7 -->
### Formattare il tempo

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

Una durata nulla o negativa ritorna subito, quindi `Timing::sleep(deadline - Timing::millis())` è sicuro anche dopo la scadenza.

<!-- en: 21faf9bec4 -->
### Misurare l'esecuzione di una funzione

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
## Modulo Log

Righe di log sullo standard error, ciascuna con ora e livello (`onion.Log`).

```onion
Log::info("listening", ["port": 8080])
Log::warn("slow answer", ["ms": 1240, "path": path])
Log::error("could not save " + id, e)      // the stack trace follows
Log::debug("cache: " + cache)              // hidden unless asked for
```

```text
2026-12-22T09:25:23.120+09:00 INFO  listening port=8080
```

Ogni livello accetta un messaggio, oppure un messaggio e una `Map` di campi. `warn` ed `error` accettano anche un'eccezione; `error` accetta campi ed eccezione insieme.

È l'ambiente a stabilire che cosa viene mostrato, quindi il programma non va modificato:

| Variabile | Valori | Predefinito |
|---|---|---|
| `ONION_LOG` | `debug`, `info`, `warn`, `error`, `off` | `info` |
| `ONION_LOG_FORMAT` | `text`, `json` (un oggetto per riga) | `text` |

- `Log::setLevel("debug")` e `Log::setFormat("json")` fanno lo stesso dal programma, e prevalgono.
- `Log::isEnabled("debug")` dice se una riga verrebbe mostrata. Usalo per saltare un lavoro costoso.
- Un'interruzione di riga in un messaggio o in un campo viene scritta `\n`, così un testo esterno non può falsificare una riga.
- In JSON le chiavi proprie della riga sono `time`, `level`, `message` ed `error`. Un campo con uno di questi nomi viene scritto `field.<name>`.

<!-- en: ba6138c321 -->
## Modulo Strings

Utilità per le stringhe (`onion.Strings`, importato automaticamente):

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
Strings::contains(s, sub)      // sub may be one character
Strings::padLeft(s, 8, '0')
Strings::padRight(s, 8, ' ')
Strings::repeat(s, 3)
Strings::times("=", 40)     // the same as "=" * 40
```

Maiuscole, minuscole e controlli:

```onion
Strings::capitalize("hello")             // "Hello"
Strings::decapitalize("Hello")           // "hello"
Strings::capitalizeWords("a b c")        // "A B C"
Strings::toCamelCase("user_name")        // "userName"; also from `user-name`, `user name`, `UserName`
Strings::toPascalCase("user_name")       // "UserName"
Strings::toSnakeCase("HTTPServerPort")   // "http_server_port"
Strings::toKebabCase("userName")         // "user-name"
Strings::equalsIgnoreCase(a, b)
Strings::containsIgnoreCase(s, sub)
Strings::count("banana", "a")            // 3
Strings::count("a1b2", (c) -> c.isDigit()) // 2, also `"a1b2".count { c -> c.isDigit() }`
Strings::filter("a1b2", (c) -> c.isDigit()) // "12"
Strings::map("ab", (c) -> c.toUpperCase()) // [A, B], a List
Strings::all("42", (c) -> c.isDigit())    // true: every character passes; also `any`
Strings::any("a1", (c) -> c.isDigit())    // true
Strings::isEmpty("")  // true
Strings::isBlank("   ")  // true
Strings::reverse("abc")                  // "cba"
Strings::lines("a\nb\r\nc")              // List[String] ["a","b","c"]
```

Quattro metodi di un testo accettano un letterale regex:

```onion
Strings::matches("a1", re"\w+")                       // true: the whole text; also "a1".matches(re"\w+")
Strings::findAll("a1b22", re"\d+")                    // ["1", "22"]
Strings::replaceAll("a1b22", re"\d+", "#")            // "a#b#"; `$1` is the first group
Strings::replaceAll("a1b22", re"\d+", (m) -> "<" + m[0] + ">")   // "a<1>b<22>"
```

I caratteri hanno i propri controlli: `c.isDigit()`, `c.isLetter()`, `c.isLetterOrDigit()`, `c.isWhitespace()`, `c.isUpperCase()`, `c.isLowerCase()`, `c.toUpperCase()`, `c.toLowerCase()`, e `c.digit()`, il valore di `'7'` come `Int` (-1 quando non è una cifra). `'a'.code()` è 97.

Modellare e scomporre:

```onion
Strings::removePrefix("unhappy", "un")   // "happy"
Strings::substringBefore("a.tar.gz", ".")      // "a", also "a.tar.gz".substringBefore("."); the whole text when there is no separator
Strings::substringAfter("a.tar.gz", ".")       // "tar.gz"
Strings::substringBeforeLast("a.tar.gz", ".")  // "a.tar"
Strings::substringAfterLast("a.tar.gz", ".")   // "gz"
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

Parsing che lancia `NumberFormatException` (`"not an integer: \"abc\""`) con un input sbagliato, secondo le stesse regole delle forme sicure più sotto; si può chiamare anche come `"42".toInt()`:

```onion
Strings::toInt("42")
Strings::toLong("100")
Strings::toDouble("3.14")
```

Parsing sicuro rispetto a null (dà `null` o un valore di riserva invece di lanciare un'eccezione):

```onion
Strings::toIntOrNull("42")               // 42, or null if not an int
Strings::toLongOrNull("100")
Strings::toDoubleOrNull("3.14")
Strings::toIntOr("nope", 0)              // 0
```

`toDoubleOrNull` accetta solo un numero decimale semplice o in notazione scientifica (`3.14`, `-2.5e10`); le forme letterali di Java come `1d`, `0x1p3`, `NaN` e `Infinity` danno `null`.

Quasi tutte sono anche metodi di una stringa: `s.capitalize()`, `s.padLeft(8, '0')`. La `String` di Java ha alcuni metodi con lo stesso nome. Una chiamata sul valore esegue quello di Java:

| Chiamata su un valore | Che cosa fa | La forma `Strings::` |
|---|---|---|
| `s.split(",")` | accetta una regex, dà una `String[]`, elimina i campi vuoti finali | accetta testo semplice, dà una `List`, li conserva |
| `s.substring(10)` oltre la fine | lancia un'eccezione | dà `""` |
| `s.lines()`, `s.chars()` | danno uno stream di Java | danno una `List` |
| `s.repeat(-1)` | lancia un'eccezione | dà `""` |
| `s.isBlank()` | considera vuoto ogni spazio Unicode, come U+2003 | considera solo ciò che `trim()` elimina |
| `s.isEmpty()`, `s.trim()`, `s.contains(x)`, `s.startsWith(x)`, `s.endsWith(x)`, `s.indexOf(x)`, `s.lastIndexOf(x)`, `s.replace(a, b)`, `s.equalsIgnoreCase(x)` | lanciano `NullPointerException` quando `s` viene da Java ed è `null` | trattano `null` come un testo vuoto o assente |

`parts.join("-")` scrive un elemento `null` come `null`. `Strings::join(parts, "-")` in quel caso lancia `NullPointerException`.

<!-- en: ca51fe9223 -->
## Modulo Files

I/O su file (`onion.Files`). Il testo è letto e scritto in UTF-8 su ogni JDK e piattaforma; per un'altra codifica `Files::readText(path, charset)` e `Files::writeText(path, content, charset)` accettano un `java.nio.charset.Charset`:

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

Funzioni per i percorsi: nomi di file, directory superiori, unione ed estensioni:

```onion
Files::getFileName("a/b/c.txt")        // "c.txt"
Files::getParent("a/b/c.txt")          // "a/b"
Files::getAbsolutePath("a/b/c.txt")    // absolute path resolved against the cwd
Files::joinPath("a/b", "c.txt")        // "a/b/c.txt"
Files::ext("report.txt")               // "txt"   (extension, keyword-safe name)
Files::stem("report.txt")              // "report"
Files::withExtension("report.txt", "md")   // "report.md"
```

<!-- en: d6828b2a70 -->
### Osservare i file

`Files::watch(path)` dice quali file cambiano, in una directory con tutto ciò che contiene, oppure un solo file:

```onion
Files::watch("src") { changes ->       // runs for each group of changes, and does not return
  println("changed: " + changes)       // changed: [main.on, util/text.on]
}
```

Senza un'azione dà un `FileWatcher`, che attende quando glielo chiedi:

```onion
try (val watcher = Files::watch("src")) {
  val changes = watcher.next()         // waits; the changed files, sorted
  val more = watcher.next(1000L)       // an empty list when nothing changes in a second
}
```

- Una lista contiene i file aggiunti, modificati o eliminati, con i nomi che dà loro `Files::walk`.
- I file salvati insieme arrivano in un'unica lista.
- Ciò che inizia con un punto viene tralasciato: `.git`, i file di swap di un editor.
- `watcher.close()` termina un `next()` di un altro thread, con una lista vuota.
- Funziona su un'unità di rete e nella directory montata di un container. Controlla i file circa dieci volte al secondo, e meno spesso quando sono molti.

<!-- en: 477fe20f4b -->
## Modulo Resources

Le funzioni dietro ai letterali stringa con prefisso di Onion (`onion.Resources`). Sono nella lista predefinita di import statici, quindi si chiamano tutte senza qualificarle, proprio come i letterali che sostengono:

```onion
Resources::file(path)                  // same as file"path" / file(path), a FileResource
Resources::http(url)                   // same as http"url" / http(url), an HttpResource
Resources::re(pattern)                 // same as re"pattern" / re(pattern), a compiled Pattern
Resources::duration(text)              // same as duration"text" / duration(text), a java.time.Duration
```

`file"x"` si traduce nella chiamata non qualificata `file("x")`; un percorso dinamico usa direttamente la funzione (`file(pathVariable)`): letterale e funzione sono del tutto equivalenti. Lo stesso vale per `http"…"` / `http(url)` e `re"…"` / `re(pattern)`.

`duration"1h30m"` è una durata, scritta con le unità `w`, `d`, `h`, `m`, `s` e `ms`. Un letterale che non lo è dà un errore di compilazione (E0131). Un testo esterno passa per `Format::parseDuration`, che dà `null` invece di lanciare un'eccezione. Queste chiamate accettano una durata:

```onion
Timing::sleep(duration"1.5s")
val cleanup = Concurrent::every(duration"1m") { store.purge() }
Future::delay(duration"200ms")
f.timeout(duration"2s")
f.awaitTimeout(duration"2s")
Http::request("GET", url).timeout(duration"5s")
```

<!-- en: f6463ae8a4 -->
## FileResource

L'oggetto dietro al letterale `file"…"` (forma dinamica: `file(path)`), restituito da `onion.Resources::file`. Unisce un percorso alle operazioni di lettura e scrittura per quel file, così il parsing si sceglie con il metodo che chiami:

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

I metodi fissi qui sopra limitano ciò come cui un file può essere letto. `read(shape)` toglie il limite: il parsing viene dalla `Shape[T]` che passi, e un errore di lettura riporta il percorso di questo file nel `Defect` risultante (quindi dice *quale file*):

```onion
val o: Outcome[Config] = file"app.json".read(shape)     // Outcome[T], not an exception
```

`readLossless(shape)` è la controparte senza perdite: la metà di lettura di una lente su una configurazione. Insieme a `Lossless::edit`/`render` riscrive un valore sul posto e conserva commenti, spazi e ordine delle chiavi:

```onion
val lossless: Outcome[Lossless[Config]] = file"app.conf".readLossless(shape)
```

`eachLine(shape)` legge un valore per riga e conserva sia le righe riuscite sia i `Defect` di quelle fallite, ciascuno con la propria riga del file:

```onion
val results: List[Outcome[Row]] = file"data.log".eachLine(shape)
```

<!-- en: 3c6d2b71f4 -->
## Modulo Json

Lettura e scrittura di JSON (`onion.Json`). La rappresentazione intermedia è fatta di semplici `Map`/`List`/scalari Java (`String`/`Long`/`Double`/`Boolean`/`null`):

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

I semplici `getString`/`getInt`/`getLong`/`getDouble`/`getFloat`/`getBoolean`/`getShort`/`getByte` danno un valore boxed che è `null` quando la chiave manca o ha il tipo sbagliato: assegnarlo direttamente a un primitivo non null lancia `NullPointerException`. `getStringOr`/`getIntOr`/ `getLongOr`/`getDoubleOr`/`getFloatOr`/`getBooleanOr(obj, key, default)` danno invece un primitivo, con un valore di riserva esplicito:

```onion
val obj = Json::parse("{}")
Json::getIntOr(obj, "missing", 42)     // 42, no NPE
Json::getStringOr(obj, "name", "anon") // "anon"
```

Sul wrapper `Json::value`, una chiave mancante o un indice fuori dai limiti dà un `Value` che contiene null invece di lanciare un'eccezione. Così una catena come `v["users"][99]["name"]` resta sicura fino alla conversione: alla fine `asString()`/`asInt()`/ecc. danno `null`/`0`/`false`. `asInt()`/`asLong()` danno `0` anche per un numero con decimali (`3.7`) o fuori dall'intervallo del tipo, mai un valore troncato o alterato dall'overflow. `Value` ha anche `isNull()` (il valore contenuto era `null`?), `size()` (numero di elementi per un array o un oggetto, altrimenti `0`) e `raw()` (la `Map`/`List`/scalare/`null` contenuta).

`Json::parseOrNull(json)` si comporta come `Json::parse(json)`, ma con un input malformato dà `null` invece di lanciare `Json.JsonParseException`. È utile quando un parsing fallito è solo un altro caso di "assente" e non un errore da gestire a parte:

```onion
val obj = Json::parseOrNull("not json")   // null, no exception
```

L'annidamento è limitato a 512 livelli. Un input più profondo è una `Json.JsonParseException` ("Nesting too deep"), quindi per esso `parseOrNull` dà `null`.

Quando invece vuoi gestire un input malformato, `Json.JsonParseException` ha `getPosition()`, la posizione in caratteri a cui il parsing si è arreso, oltre al consueto `message()`:

```onion
try {
  Json::parse("{bad json")
} catch e: Json.JsonParseException {
  IO::println(e.message() + " at offset " + e.getPosition())
}
```

`Json::asObject(obj)` e `Json::asArray(obj)` sono conversioni sicure sulla semplice rappresentazione `Map`/`List`: ciascuna restituisce il suo argomento convertito in `Map`/`List` quando il tipo a runtime corrisponde, altrimenti `null`. Sono comode quando `Json::get`, `Json::parse` o `Json::parseOrNull` restituiscono `Object` e ti serve di nuovo la Map/List per iterare:

```onion
val obj = Json::parse("{\"tags\": [\"a\", \"b\"]}")
val tags = Json::asArray(Json::get(obj, "tags"))   // List, or null if "tags" wasn't an array
```

<!-- en: 0e54a302f9 -->
## Modulo Yaml

Legge e scrive YAML 1.2 così come lo usano i file di configurazione (`onion.Yaml`). I valori sono quelli di `Json`: un mapping è una `LinkedHashMap`, una sequenza una `ArrayList`, e gli scalari corrispondono agli stessi tipi Java. Un intero oltre `Long` è un `BigInteger`.

| Che cosa legge | Esempio |
|---|---|
| Mapping e sequenze annidati | `services:` con `web:` sotto, `- name: a` |
| Collezioni tra parentesi, anche su più righe | `[a, b]`, `{x: 1}`, e quindi JSON |
| Testi a blocco | `run: \|` conserva le interruzioni di riga, `>` unisce le righe; dopo di essi funzionano `-` e `+` |
| Ancore, alias e merge | `&base`, `*base`, `<<: *base` |
| Più documenti in un flusso | `Yaml::parseAll` |

Ciò che non legge è un errore con la sua riga, mai un dato perso: un tag (`!!str 5`, `!Ref x`), un'ancora su una chiave, un mapping o una sequenza come chiave, una chiave scritta due volte e un documento fatto di un solo scalare.

<!-- en: 263ecad1bc -->
### Yaml::parse

```onion
val data = Yaml::parse("name: Alice\nage: 30\ntags: [admin, dev]\n") as Map[String, Object]
println(data["age"])                     // 30, a Long
println(data["tags"])                    // [admin, dev], an ArrayList
val text = Yaml::parse(Files::readText("compose.yaml"))
val same = file"compose.yaml".yaml()     // the same, shorter
```

`Yaml::parse` legge un documento; un secondo è un errore. Un testo vuoto dà una mappa vuota. `Yaml::parseAll(text)` li legge tutti in una `List` e tralascia un documento senza contenuto:

```onion
val manifests = Yaml::parseAll("kind: Service\n---\nkind: Deployment\n")   // two maps
```

| Valore | Tipo |
|---|---|
| niente, `null`, `~` | `null` |
| `true`, `false` | `Boolean` |
| `42`, `-7` | `Long` |
| `3.14`, `1e3` | `Double` |
| `"..."` | `String`, con sequenze di escape come `\n` e `\u00e9` |
| `'...'` | `String`, così com'è; `''` è un solo `'` |
| qualsiasi altra cosa | `String` |

- Un `#` dopo uno spazio inizia un commento, ma non tra virgolette: `a: 1 # note` è il numero 1, e `b: 'q # no'` è il testo `q # no`.
- Una chiave può stare tra virgolette allo stesso modo: `'a: b': 1` ha la chiave `a: b`.
- Un testo che non è YAML lancia `Yaml.YamlParseException`; `getLine()` è la riga, a partire da 1. `Yaml::parseOrNull(text)` dà invece `null`.

```onion
try {
  Yaml::parse("no colon here")
} catch e: Yaml.YamlParseException {
  IO::println(e.message() + " at line " + e.getLine())
}
```

<!-- en: 395609b69d -->
### Yaml::stringify

Scrive una `Map` o una `List`. Un contenuto annidato rientra di due colonne, e uno vuoto è `{}` o `[]`:

```onion
val service: Map[String, Object] = ["image": "nginx", "ports": ["80:80"], "env": ["DEBUG": true]]
println(Yaml::stringify(service))
// image: nginx
// ports:
//   - "80:80"
// env:
//   DEBUG: true
```

Una chiave o un testo che si rileggerebbe come qualcos'altro va tra virgolette: se contiene `:` o `#`, se sembra un numero o un booleano, se inizia con un indicatore come `[` o `*`. Uno scalare al primo livello, `null`, un NaN o un infinito lanciano `IllegalArgumentException`.

<!-- en: 658cbd029b -->
### Garanzia di andata e ritorno

`Yaml::parse(Yaml::stringify(m))` è uguale a `m` per ogni `Map` o `List` data da `Yaml::parse`. Per un record con `derive!(Yaml)`, `fromYaml(toYaml(v)) == v`.

<!-- en: 420b91fc2a -->
### Uso con `derive!(Yaml)`

`derive!(Yaml)` dà a un record piatto `toYaml` e `fromYaml`, che è `null` per un testo che non si adatta. Vedi [Record — derive!](specification.md#derive-record-serde-derivation).

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val cfg = new ServerConfig("localhost", 8080, false)
val yaml = cfg.toYaml()
// "host: localhost\nport: 8080\ndebug: false\n"

val cfg2 = ServerConfig::fromYaml(yaml)   // ServerConfig? — null on parse/convert failure
```

- `fromYamlList(text)` legge una lista di record. Salta un elemento che non si adatta.
- `derive!(Json, Yaml)` dà entrambi i formati:

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

val u = new User("ko", 3)
val viaJson = User::fromJson(u.toJson())   // == u
val viaYaml = User::fromYaml(u.toYaml())  // == u
```

<!-- en: b30db183f3 -->
## Modulo Toml

Legge e scrive TOML 1.0, il formato di `onion.toml`, `Cargo.toml` e `pyproject.toml` (`onion.Toml`). Legge anche ciò che aggiunge TOML 1.1, come una tabella inline su più righe.

| TOML | Onion |
|---|---|
| tabella, tabella inline | `LinkedHashMap[String, Object]` |
| lista, `[[tables]]` | `ArrayList[Object]` |
| testo, intero, numero a virgola mobile, booleano | `String`, `Long`, `Double`, `Boolean` |
| data, ora, entrambe, entrambe con uno scostamento | `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime` |

```onion
val data = Toml::parse("title = \"x\"\n[server]\nport = 8080\n")
val server = data["server"] as Map[String, Object]
println(server["port"])                     // 8080, a Long
val project = file"onion.toml".toml()       // reads a file
```

- Un testo che non è TOML lancia `Toml.TomlParseException`; `getLine()` è la riga. `Toml::parseOrNull(text)` dà invece `null`.
- Per leggere un file in record, con ogni errore segnalato, usa [`shape doc = toml`](../guide/shapes.md).

`Toml::stringify(table)` scrive una `Map`. Le mappe annidate diventano `[tables]`, e le liste di mappe `[[tables]]`:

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

TOML non ha null. Una voce con valore `null` viene tralasciata, e un `null` in una lista lancia `IllegalArgumentException`.

<!-- en: dc1c197032 -->
## Modulo Xml

Legge e scrive XML (`onion.Xml`), come un feed, una fattura o un `pom.xml`.

```onion
val feed = Xml::parse("<feed><item id=\"1\"><title>First</title></item></feed>")
foreach item in feed.all("item") {
  println("" + item.attribute("id") + ": " + item.textOf("title"))     // 1: First
}
val pom = file"pom.xml".xml()                   // reads a file, in the encoding it names
```

`Xml::parse` dà la radice, un `Xml.Element`:

| Metodo | Che cosa dà |
|---|---|
| `e.name()` | Il nome, con il suo prefisso, come in `svg:rect` |
| `e.attribute(name)`, `e.attributes()` | Un attributo (o `null`), oppure una `Map` di tutti |
| `e.child(name)` | Il primo elemento direttamente all'interno con questo nome, o `null` |
| `e.children()`, `e.children(name)` | Gli elementi direttamente all'interno, tutti o con questo nome |
| `e.all(name)` | Ogni elemento con questo nome all'interno, a qualunque profondità |
| `e.text()` | Tutto il testo all'interno |
| `e.textOf(name)` | Il testo di `child(name)`, o `null` |
| `e.nodes()` | Elementi e testi direttamente all'interno, in ordine |

Per scrivere XML, costruisci gli elementi. Un attributo o un nodo può essere un valore qualsiasi; `&` e `<` ricevono l'escape:

```onion
val order = new Xml.Element("order", ["id": 7], [new Xml.Element("note", ["fast & safe"])])
println(Xml::stringify(order))      // <order id="7"><note>fast &amp; safe</note></order>
println(Xml::pretty(order))         // the same over several lines
```

- L'XML di uno sconosciuto si può leggere senza rischi. `Xml::parse` non apre mai un file o un indirizzo nominato dal testo, e rifiuta le entità definite dal testo.
- Un testo che non è XML lancia `Xml.XmlParseException`; `getLine()` è la riga. `Xml::parseOrNull(text)` dà invece `null`.
- `Xml::parseBytes(bytes)` legge byte nella codifica indicata dal documento, come Shift_JIS.
- `Xml::escape(text)` applica l'escape a un testo per l'XML che un programma compone da sé.
- Commenti e istruzioni di elaborazione vengono tralasciati.

<!-- en: 522157c278 -->
## Modulo Config

Legge impostazioni da JSON con percorsi a punti, che le variabili d'ambiente possono sostituire (`onion.Config`). Per YAML o TOML usa [`Yaml`](#yaml-module) o [`Toml`](#toml-module):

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

Un percorso attraversa oggetti e liste. Un numero al suo interno è l'indice di una lista:

```onion
val config = Config::parseJson("{\"users\": [{\"name\": \"Alice\"}, {\"name\": \"Bob\"}]}")
Config::getString(config, "users.0.name", "unknown")   // "Alice"
```

La configurazione può essere qualsiasi `Map` e `List`, non solo JSON già letto. Una mappa costruita con un letterale mappa o con una `HashMap` di Java funziona allo stesso modo.

Una chiave mancante, un indice fuori dai limiti e un valore di altro tipo danno tutti il valore predefinito. I metodi per i numeri leggono anche un numero scritto come testo. `hasPath` dice se un percorso esiste:

```onion
Config::hasPath(config, "database.host")   // true / false
```

`getEnv` legge una variabile d'ambiente. `getWithEnvOverride` legge un percorso, ma se la variabile è impostata vince lei:

```onion
Config::getEnv("PORT", "3000")
Config::getWithEnvOverride(config, "database.host", "DB_HOST", "localhost")
```

`Config::env` legge più variabili in un record, secondo la sua shape JSON:

```onion
record Settings(databaseUrl: String, workers: Int = 4) { shape doc = json }

val settings = Config::env(Settings::doc())   // DATABASE_URL and WORKERS
```

- Un campo è uno scalare, una data, un enum o un `BigDecimal`, non una lista o un record. Si può omettere solo un `T?` o un campo con valore predefinito, e una variabile vuota conta come non impostata.
- Una `IllegalStateException` nomina ogni variabile che manca o non si adatta.
- `Config::env(shape, variables)` legge invece una mappa, per un test.

<!-- en: 3779ad846f -->
## Modulo Csv

Lettura e scrittura di CSV secondo RFC 4180, senza dipendenze (`onion.Csv`, importato automaticamente): gestisce campi tra virgolette, virgole e interruzioni di riga al loro interno e virgolette raddoppiate. Un campo tra virgolette non chiuso lancia `IllegalArgumentException` con la riga in cui le virgolette si aprono, invece di inghiottire il resto dell'input.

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

<!-- en: 73c797b55d -->
## Modulo Hash

Digest crittografici e checksum (`onion.Hash`). Ogni funzione calcola l'hash dei byte UTF-8 di una stringa e restituisce un digest esadecimale minuscolo.

```onion
Hash::sha256("password")   // 64-char hex
Hash::sha512(text)         // 128-char hex
Hash::md5(text) / Hash::sha1(text)   // checksums / interop (not collision-safe)
Hash::crc32("123456789")   // "cbf43926", the checksum in a ZIP; it finds accidents, not forgeries
```

Per calcolare l'hash dei byte così come sono, per esempio di un file, usa le varianti `...Bytes`. Il loro digest coincide con `sha256sum`, anche per un file che non è testo UTF-8:

```onion
Hash::sha256Bytes(Files::readBytes("photo.jpg"))   // 64-char hex
Hash::crc32Bytes(Files::readBytes("photo.jpg"))    // 8 hex digits
Hash::md5Bytes(bytes) / Hash::sha1Bytes(bytes) / Hash::sha512Bytes(bytes)
```

Per una password usa invece queste due. Sono lente di proposito e aggiungono un sale a ogni password:

```onion
val stored = Hash::password("open sesame")       // the text to keep
Hash::checkPassword("open sesame", stored)       // true; false when stored is null
```

Per firmare un messaggio con una chiave condivisa, come fanno i webhook, usa `Hash::hmacSha256(key, text)`. Confronta le firme con `Hash::same`, che impiega lo stesso tempo ovunque due testi differiscano:

```onion
def isFromPartner(body: String, signature: String, key: String): Boolean =
  Hash::same(Hash::hmacSha256(key, body), signature)
```

`Hash::hmacSha256Bytes(key, bytes)` firma byte grezzi con una chiave grezza.

Ogni digest è anche un metodo di estensione integrato di `String`, quindi si può scrivere in una catena di metodi invece che come chiamata statica:

```onion
"password".sha256()        // same as Hash::sha256("password")
"x".base64Encode().sha256().substring(0, 8)   // chains with Codec below
```

`Hash::sha256(text)` e gli altri digest trattano un testo `null` come vuoto.

<!-- en: f990c6bc26 -->
## Modulo Codec

Codifica e decodifica di testo (`onion.Codec`): Base64, esadecimale e forma URL/percentuale.

```onion
val enc = Codec::base64Encode("Hello")    // "SGVsbG8="
Codec::base64Decode(enc)                  // "Hello"
Codec::hexEncode("Hi")
Codec::hexDecode("4869")
Codec::urlEncode("a b&c")
Codec::urlDecode(s)
Codec::htmlEscape("<b>T&J</b>")           // "&lt;b&gt;T&amp;J&lt;/b&gt;"; for what a user wrote, shown in a page
Codec::base64UrlEncode("a?b>")            // "YT9iPg", as in a JWT; Codec::base64UrlDecode reads it
```

Per i byte, come quelli di un'immagine, ogni forma ha una coppia che termina in `Bytes`:

| Da byte a testo | Da testo a byte |
|---|---|
| `Codec::base64EncodeBytes(bytes)` | `Codec::base64DecodeBytes(text)` |
| `Codec::base64UrlEncodeBytes(bytes)` | `Codec::base64UrlDecodeBytes(text)` |
| `Codec::hexEncodeBytes(bytes)` | `Codec::hexDecodeBytes(text)` |

- `base64Decode` salta gli spazi bianchi, quindi l'a capo finale di un file o le righe di 76 colonne di `base64` si decodificano così come sono. Viene saltato anche un byte order mark iniziale (un file salvato come "UTF-8 con BOM").
- Un input sbagliato a un decodificatore lancia `IllegalArgumentException` che nomina il problema, per esempio `invalid Base64 character '!' at index 10` (un carattere invisibile o non ASCII compare come `U+00A0`) o `invalid % escape at index 3 in "100%zz"`.

Anche questi sono metodi di estensione integrati di `String`:

```onion
"Hello".base64Encode().base64Decode()   // "Hello"
"Hi".hexEncode()
"4869".hexDecode()
"a b&c".urlEncode()
s.urlDecode()
```

<!-- en: 532ef96087 -->
## Modulo Url

Un indirizzo web scomposto, e ricomposto senza incollare testi (`onion.Url`).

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

| Chiamata | Risultato |
|---|---|
| `Url::parse(text)` | L'indirizzo, o `null` quando il testo non ne è uno con schema e host |
| `Url::of(text)` | Lo stesso, ma lancia `IllegalArgumentException` |
| `u.scheme()`, `u.path()`, `u.fragment()` | Le altre parti. `path` conserva le sequenze di escape |
| `u.query()`, `u.queryAll(name)` | La query come `Map`; ogni valore di un nome ripetuto |
| `u.child(name)` | Un livello più sotto, senza la query. `/` nel nome riceve l'escape; `..` è rifiutato |
| `u.withPath(path)`, `u.withFragment(text)` | Un altro percorso o frammento |
| `u.withQuery(name, value)`, `u.addQuery(name, value)`, `u.withoutQuery(name)` | Sostituisce, aggiunge o toglie un valore della query |
| `u.resolve(link)` | Dove porta un link di quella pagina |

Un `Url` non cambia mai: ciascuno di questi ne dà un altro. Passalo a `Http` come testo: `Http::get(u.toString())`.

<!-- en: b5a6d5288a -->
## Modulo Crypt

Cifra un testo o dei byte con una chiave che hanno entrambe le parti (`onion.Crypt`, AES-256-GCM).

```onion
val key = Crypt::newKey()                       // make it once, keep it in the environment
val hidden = Crypt::encrypt(key, "4111-1111")   // "v1.l40MPCTK..."
Crypt::decrypt(key, hidden)                     // "4111-1111"
```

- `Crypt::decrypt` dà `null` quando la chiave è un'altra, o quando è stato cambiato un carattere del testo.
- Ogni chiamata di `Crypt::encrypt` dà un testo diverso, quindi due segreti uguali non sembrano uguali.
- Il risultato contiene solo lettere, cifre, `.`, `-` e `_`. È adatto a un cookie, a un URL o a una colonna.
- Per i byte usa `Crypt::encryptBytes(key, bytes)` e `Crypt::decryptBytes(key, hidden)`.
- Un testo che non è una chiave lancia `IllegalArgumentException`.
- Per la password con cui una persona accede usa `Hash::password`. Non si può riconvertire.

<!-- en: 9c08332662 -->
## Modulo Stats

Aggregazione numerica su una lista di numeri (`onion.Stats`). `sum` è esatta per il tipo degli elementi; le altre aggregazioni accettano `List[Int]`, `List[Long]` o `List[Double]` e lavorano in doppia precisione.

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.sum()             // 100   (an Int; Stats::sum(xs) is the same call)
Stats::average(xs)   // 25.0       Stats::median(xs)   // 25.0
Stats::min(xs) / Stats::max(xs)    // 10.0 / 40.0
Stats::variance(xs) / Stats::stddev(xs)
Stats::percentile(xs, 95.0)          // 38.5, which 95 % of the numbers do not exceed; 50.0 is the median
Stats::mode(["a", "b", "b"])         // "b", the most frequent value; null for an empty list
Stats::correlation([1, 2, 3], [2.0, 4.0, 6.0])   // 1.0; -1.0 when one falls as the other grows
```

`sum` funziona su liste di `Int`, `Long`, `Double`, `Float`, `BigInteger` e `BigDecimal` (tramite `onion.typeclass.Numeric`). `Int` e `Long` lanciano `ArithmeticException` in caso di overflow, `BigDecimal` è esatto, e un elemento `null` viene saltato. Una lista di qualsiasi altro tipo di elemento (`Short`, `Number`) è E0119; scrivi `xs.sumBy { x -> x.doubleValue() }`. Per un totale `Double` di una lista di `Int` scrivi `(xs.sum() as Double)`.

`xs.min()` e `xs.max()` sono altri metodi, propri della lista. Danno il tipo degli elementi e lanciano `NoSuchElementException` per una lista vuota. `Stats::min` e `Stats::max` danno un `Double`, e `0.0` per una lista vuota:

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.min()             // 10   (Int — the list's own min, not onion.Stats::min)
Stats::min(xs)       // 10.0 (Double, and 0.0 rather than a throw for [])
```

<!-- en: 09e6753e9f -->
## Modulo Format

Formattazione leggibile e indipendente dalle impostazioni locali (`onion.Format`): separatori, decimali, dimensioni e durate. Per il separatore delle migliaia su un numero intero usa `Format::integer`; `Format::number` raggruppa le cifre di un `Double` e lo arrotonda a un numero fisso di decimali.

```onion
Format::integer(1234567)          // "1,234,567"  (thousands separator / digit grouping)
Format::number(1234.5678, 2)      // "1,234.57"
Format::fixed(3.14159, 2)         // "3.14"
Format::percent(0.756, 1)         // "75.6%"; percent(0.756) is "76%"
Format::bytes(1536)               // "1.5 KB"  (1024-based)
Format::duration(3661)            // "1h 1m 1s"
Format::duration(java.time.Duration::ofMillis(2500))   // "2s 500ms"
Format::parseDuration("1h30m")    // a java.time.Duration; also "2d 4h", "1.5s", "250ms", "PT1H30M"; null for "90"
Format::ordinal(21)               // "21st"
Format::format(java.time.LocalDate::of(2026, 12, 24), "d MMM yyyy")   // "24 Dec 2026"; any java.time value; also date.format("...")
```

In una stringa, scrivi il formato dopo i due punti. È quello di `printf`, senza il `%`:

```onion
val price = 1234.5
val n = 42
println("#{price:.2f}")       // 1234.50
println("#{price:,.2f}")      // 1,234.50
println("#{price:,}")         // 1,234.5: the decimals stay as they are
println("#{n:05d}")           // 00042
println("#{n:x}")             // 2a
println("#{0.1256:.1%}")      // 12.6%
println("[#{price,12:.1f}]")  // [      1234.5]: 12 columns wide
```

| Lettera | Per |
|---|---|
| `f`, `e`, `%` | qualsiasi numero; `%` moltiplica per 100 |
| `d`, `x`, `X`, `o` | numeri interi; qualsiasi altro numero lancia `IllegalArgumentException` |

`Format::number(price, ",.2f")` fa lo stesso con un formato tenuto in una variabile. Il separatore decimale è sempre `.`, quali che siano le impostazioni locali.

Ciascuna è anche un metodo di estensione integrato sul suo ricevitore numerico (`Long` per `integer`/`bytes`/`duration`/`ordinal`, `Double` per `number`/`fixed`/`percent`):

```onion
(1536L).bytes()                   // "1.5 KB"
(3661L).duration()                // "1h 1m 1s"
(21L).ordinal()                   // "21st"
(0.756).percent(1)                // "75.6%"
(3.14159).fixed(2)                // "3.14"
```

<!-- en: 9afda27306 -->
## Modulo Text

Impaginazione del testo in console (`onion.Text`): a capo tra le parole, rientri e tabelle allineate.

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

`wrap` e `table` misurano la larghezza in colonne del terminale: un carattere a larghezza piena (giapponese, cinese, coreano) vale due. `wrap` va a capo negli spazi e anche tra i caratteri a larghezza piena, quindi va a capo anche un testo senza spazi:

```onion
Text::wrap("吾輩は猫である。名前はまだ無い。", 10)
// ["吾輩は猫で", "ある。名前", "はまだ無", "い。"]
```

La punteggiatura di chiusura (`。`, `」`) non inizia mai una riga, e una parentesi di apertura (`「`) non ne termina mai una. Il coreano separa le parole con spazi, quindi una parola coreana non viene mai spezzata: `Text::wrap("나는 학교에 갑니다", 10)` è `["나는", "학교에", "갑니다"]`.

Ciascuna è anche un metodo di estensione integrato sul suo ricevitore (`String` per `wrap`/`indent`/`dedent`, `List` per `table`):

```onion
"a long sentence ...".wrap(40)    // List of wrapped lines
"a\nb".indent("> ")                // "> a\n> b"
[["Name", "Dept"], ["Alice", "Eng"]].table()
```

<!-- en: 0033bf8ce0 -->
## Modulo Proc

Esecuzione di processi per gli script (`onion.Proc`):

```onion
val r = Proc::capture("git", "status")  // r.status() / r.stdout() / r.stderr() / r.succeeded() / r.failed()
r.lines()                               // stdout as a List[String]
Proc::run("ls", "-la")                  // stdout as String (throws on failure)
Proc::exec("make", "build")             // exit code, output passes through
Proc::run(["git", "log"] + options)     // each of them also takes the command as a List
Proc::captureIn("/tmp", "ls")           // ...In variants set the working directory
Proc::runIn("/tmp", "ls")               // like run, but in the given working directory
Proc::execIn("/tmp", "make", "build")   // like exec, but in the given working directory
```

Ogni comando viene eseguito direttamente, senza shell: una singola stringa con pipe, reindirizzamenti o `&&` passa al sistema operativo alla lettera, senza essere interpretata. Per la sintassi della shell, esegui una shell in modo esplicito: `Proc::capture("sh", "-c", "ls | wc -l")`.

`Proc::command` costruisce un comando che richiede più dei suoi argomenti:

```onion
val sorted = Proc::command("sort", "-r")
  .input("b\na\n")              // its standard input; without it, the input is empty
  .env("LC_ALL", "C")           // on top of the inherited variables; null removes one
  .dir("/tmp")                  // working directory
  .timeoutSeconds(5)            // or timeoutMillis(n)
  .run()                        // or capture() or exec(), as above
```

- Ogni passo restituisce un nuovo comando, quindi se ne può conservare uno ed eseguirlo di nuovo.
- Un comando che supera il limite di tempo viene fermato, insieme ai processi che ha avviato. In quel caso `run()` e `exec()` lanciano un'eccezione, mentre `capture()` restituisce un risultato il cui `timedOut()` è vero.

Altri due modi di eseguirlo non aspettano la fine:

```onion
val status = Proc::command("make", "test").eachLine { line -> println("> " + line) }

try (val api = Proc::command("node", "api.js").start()) {
  println(Http::get("http://localhost:3000/health"))
}                                       // stopped here
```

- `eachLine` esegue il blocco su ogni riga dello standard output man mano che arriva, e restituisce il codice di uscita. Un'eccezione dal blocco ferma il comando.
- `start()` restituisce un `Proc.Running`: `isRunning()`, `pid()`, `await()` (il codice di uscita), `stop()` e `timedOut()`. `stop()` termina anche i processi avviati dal comando, e dopo cinque secondi uccide quelli rimasti.
- `start { line -> ... }` esegue inoltre il blocco su ogni riga dello standard output, in un altro thread: aspetta lì il "listening" di un server.
- Lo standard error va alla console, e così lo standard output di `start()`.

<!-- en: a8fa4fa521 -->
## Modulo Args

Lettura degli argomenti della riga di comando (`onion.Args`):

```onion
val parsed = Args::parse(args)
parsed.flag("verbose")                  // --verbose
parsed.option("out", "a.out")           // --out path (with default)
parsed.option("out")                    // --out path, or null if absent
parsed.intOption("level", 3)              // default only when absent; "--level x" throws
parsed.positional()                     // List of non-option arguments
```

Chiama `flag`/`option` prima di `positional()`: `--name value` può essere un'opzione, oppure un flag seguito da un argomento posizionale, e lo si decide quando lo chiedi. A un `positional()` letto prima manca quel valore.

<!-- en: 15efa2a1fc -->
## Modulo Cli

È ciò che usano un `def main(...)` al livello superiore e un `tool` per leggere i propri argomenti (`onion.Cli`; vedi [Tool e capacità](../guide/tools.md)). Per leggere gli argomenti a mano usa `Args`, qui sopra. `Cli` è per uno script che vuole le stesse regole del codice generato:

```onion
import { onion.Cli; }

// spec entries: "name" (positional), "name=" (--name VALUE), "name?" (--name switch)
val args: String[] = Cli::parse(rawArgs, "path,top=,verbose?")

// "name*" takes every argument left, "name*=" is a flag that may be repeated
val more: String[] = Cli::parse(rawArgs, "files*,tag*=")
val files = Cli::listOf("<files>", "String", more[0])       // a List of its values
val levels = Cli::constants("tag", Level::class, Cli::listOf("tag", "String", more[1]))  // of an enum

Cli::parseInt("count", "5")             // typed conversion; exits with a usage
Cli::parseLong("size", "100")           // message (not an exception) on a bad value
Cli::parseDouble("ratio", "3.14")
Cli::parseBoolean("loud", "true")       // accepts true/false only, unlike Boolean::parseBoolean

Cli::rest(rawArgs, 2)                   // trailing positionals from index 2 on, for a String[] rest param
Cli::requireArgs(rawArgs, 1, "<name> [more...]")  // usage-and-exit if fewer than 1 argument given

Cli::kebab("makeSample")                // "make-sample": the flag spelling usage shows
```

Una voce flag corrisponde sia al proprio nome sia alla sua grafia kebab-case, quindi `"makeSample?"` accetta `--make-sample` e `--makeSample`.

`Cli::tryParse(args, specString)` restituisce un `Outcome[String[]]`. Non stampa nulla e non termina il programma.

<!-- en: 33da8b06c7 -->
## Metodi delle collezioni

Una lista, un insieme, una mappa e un array hanno questi metodi senza import:

```onion
xs.map { x -> x * 2 }.filter { x -> x > 0 }
people.sortedBy { p -> p.age() }        // a new List, youngest first
people.sortedBy { p -> [-p.age(), p.name()] }   // oldest first, then by name
```

Una List o un `Pair` come chiave si confronta parte per parte. Una chiave null viene per prima.

Un array restituisce una `List`, anche un `Int[]` o un `Byte[]`: `bytes.map { b -> b & 0xff }` è una `List[Int]`.

<!-- en: c6b033e6dc -->
### Creare una collezione

| Per creare | Scrivi |
|---|---|
| una lista | `[1, 2, 3]`, oppure `[]` con un tipo dichiarato |
| una mappa | `["a": 1]`, oppure `[:]` con un tipo dichiarato |
| un insieme | `[1, 2].toSet`, oppure `new HashSet[Int]()` |
| interi consecutivi | `0..<5` (`(0..<5).toList` per una lista) |
| interi con un passo | `(0..<10).step(2)`, cioè `[0, 2, 4, 6, 8]` |
| una voce di mappa | `new AbstractMap.SimpleEntry[String, String]("name", "Alice")` |
| una lista da un array | `args.toList` |
| una lista che non può cambiare | `Collections::unmodifiableList(xs)` |

Non c'è una classe `Colls::` da chiamare. `Colls::map(xs, f)` è E0003: scrivi `xs.map(f)`.

<!-- en: e802a289f3 -->
### Utilità per liste, insiemi e mappe

Ciascuna si concatena in una pipeline:

```onion
xs.concat(ys)                     // elements of xs followed by elements of ys
xs + ys                           // same as concat (also xs.plus(ys), xs += ys); a new List
xs.associateBy { x -> key(x) }    // Map key -> element; a later element wins a shared key
xs.associateWith { x -> f(x) }    // Map element -> f(element), in order
xs.toMap { x -> new Pair(k, v) }  // Map of the pairs, in order; the later one wins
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
xs.flatMap { x -> [x, x] }        // maps each element to a list, a set or a range (`1..x`), then flattens one level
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
xs.reduce { a, b -> a + b }       // combined from the left; null for an empty list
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
xs.toIntArray                     // a List[Int] as an Int[]; also toLongArray, toDoubleArray, toByteArray
```

`contains`, `isEmpty`, `size`, `get`, `containsKey` e `forEach` sono metodi Java propri della collezione. Quando una lista viene da Java e può essere `null`, scrivi `xs?.forEach(action)`.

<!-- en: d7d4f5d98b -->
### Gruppi, finestre scorrevoli e aggregazione con selettore

Anche queste si concatenano in una pipeline:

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

Utilità per client HTTP (usa HttpClient di Java 11+).

<!-- en: badaf40bdc -->
### Richieste GET

```
Http::get(url): String
Http::get(url, headers): String    // headers: ["Name1", "Value1", ...]
```

<!-- en: 65b7cc1e2b -->
### Richieste POST

```
Http::post(url, body): String
Http::postJson(url, jsonBody): String    // Sets Content-Type: application/json
Http::post(url, body, headers): String   // headers: as for get
```

<!-- en: 3cc72fd353 -->
### Oggetto Response

```
Http::getResponse(url): Response                  // status/body/headers, instead of just the body
Http::getResponse(url, headers): Response         // headers: as for get
Http::postResponse(url, body): Response
Http::postResponse(url, body, headers): Response
```

`Response` ha i metodi di accesso `status(): Int`, `body(): String` e `headers(): List` (`r.status` senza parentesi chiama lo stesso metodo), oltre a `isOk(): Boolean` (2xx), `isError(): Boolean` (4xx/5xx) e `header(name): String?` (il primo valore di quell'intestazione, senza distinguere maiuscole e minuscole). Usali quando contano lo stato o le intestazioni, e non solo il corpo.

<!-- en: 77893e94cb -->
### Costruire una richiesta

Per qualsiasi metodo, intestazioni personalizzate, un corpo e un timeout, costruisci la richiesta e inviala con `send()`. `send()` restituisce un `Result[Http.Response, Http.HttpFailure]` (vedi il modulo Result più sopra), che tiene distinti due esiti:

- **`Ok(response)`**: il server ha risposto, *qualunque sia lo stato*. Anche un 404 o un 500 è un `Ok`; controlla `status`, `isOk()` o `isError()` sulla `Response`.
- **`Err(failure)`**: non è arrivata alcuna risposta. L'`Http.HttpFailure` dice perché.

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

I due esiti si possono distinguere anche con un match. I nomi legati prendono il tipo dagli argomenti di tipo del `Result`, quindi `ok.value()` è una `Http.Response` e `no.error()` un `Http.HttpFailure`, e il `match` non richiede `case _`:

```
Http::request("GET", url).send() match {
  case ok: Result.Ok => IO::println("HTTP #{ok.value().status}")
  case no: Result.Err => IO::println("no response (#{no.error().kind()})")
}
```

Valgono i consueti combinatori di `Result`. `fold` riduce entrambi gli esiti, `map` agisce sulla risposta, e `do[Result]` concatena richieste e si ferma alla prima senza risposta:

```
val line = r.fold((f) -> "no response: #{f.kind()}", (res) -> "HTTP #{res.status}")
val body = r.map { res -> res.body }.getOrElse("")
val both = do[Result] {
  a <- Http::request("GET", urlA).send()
  b <- Http::request("GET", urlB).send()
  yield a.status + b.status
}
```

Per uno script in cui "nessuna risposta" deve semplicemente fermare il programma, usa `sendOrThrow()`. Restituisce la `Response` e rilancia l'eccezione originale: `java.net.http.HttpTimeoutException`, o un'altra `java.io.IOException`. `send().getOrThrow()` invece avvolgerebbe il testo dell'errore in una `RuntimeException`.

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

- `kind` è uno di questi:
  - `"timeout"`: è scaduto il timeout della richiesta.
  - `"connect"`: nessuna connessione stabilita. Comprende connessione rifiutata, host sconosciuto o irraggiungibile, il timeout di connessione di 30 secondi e un handshake TLS fallito.
  - `"io"`: la connessione si è interrotta durante l'invio o la ricezione.
- La connessione ha un limite di 30 secondi, con o senza un timeout della richiesta.
- Una `Request` è immutabile: ogni passo ne restituisce una nuova, quindi una richiesta di base con le intestazioni di autenticazione si può condividere ed estendere.
- Gli errori di programmazione non sono esiti, quindi lanciano comunque `IllegalArgumentException` nel passo che li contiene, non in `send()`. Comprendono:
  - un URL o un metodo malformato
  - un nome o un valore di intestazione null
  - un'intestazione che il client del JDK gestisce da sé (`Host`, `Content-Length`, ...)
  - un timeout non positivo
- Un URL che viene dall'esterno del programma, come l'input di un utente, non è un errore di programmazione. Controllalo prima: `if !Http::isUrl(text) { ... }`. Il controllo guarda solo il testo, quindi l'host può comunque trovarsi all'interno della tua rete.
- Effetti: costruire è puro. `send()`/`sendOrThrow()` sono `net`, e `download` è `net` e `write`. `--plan` risale i passi della costruzione fino a un URL letterale e ne mostra l'host (`net api.example.com`).

<!-- en: 8762da3d53 -->
### Corpi binari e download

```
Http::getBytes(url): byte[]
Http::download(url, path): Long          // streams to disk; returns the size in bytes
response.bytes(): byte[]                 // on any Http.Response
```

- `getBytes` e `download` lanciano `IOException` con uno stato diverso da 2xx. Una pagina di errore non viene mai salvata come file.
- `download` non tiene mai in memoria l'intero corpo. Il file compare solo quando è arrivato tutto, quindi una connessione persa lascia il vecchio file com'era.
- Per un download che richiede un'intestazione, costruisci la richiesta: `Http::request("GET", url).header("Authorization", "Bearer t").download("report.pdf")`.
- `response.body()` decodifica con il set di caratteri indicato dal server, e in UTF-8 se non ne indica nessuno.

<!-- en: 304bc77c80 -->
### Altri metodi

```
Http::put(url, body): String
Http::delete(url): String
```

<!-- en: 4e94fc105a -->
### Client WebSocket

`Http::webSocket(url)` apre una connessione su cui entrambe le parti inviano quando vogliono:

```onion
import { onion.Http }

try (val socket = Http::webSocket("wss://example.com/feed", ["Authorization", "Bearer t"])) {
  socket.send("subscribe")
  socket.eachText { text -> println(text) }
}
```

| Metodo | Che cosa fa |
|---|---|
| `send(text)`, `send(bytes)` | invia un messaggio |
| `receive()` | attende il messaggio successivo, come testo; null quando la connessione è chiusa |
| `receive(millis)` | rinuncia dopo quel tempo, con null; `isOpen()` distingue i due casi |
| `receiveBytes()` | il messaggio successivo come byte |
| `eachText { text -> }` | si esegue per ogni messaggio finché la connessione non è chiusa |
| `close()`, `isOpen()`, `closeStatus()` | la termina; se è aperta; lo stato con cui l'altra parte ha chiuso |

- Le intestazioni sono facoltative: nomi e valori alternati.
- Una connessione mancata è una `IOException`, con lo stato quando il server rifiuta (`the server answered 404`).
- Una connessione che si interrompe fa lanciare a `receive()` una `IOException`. Una chiusura normale dà null.
- I messaggi attendono in ordine finché non li prendi. Dopo 1000 messaggi in attesa, deve aspettare anche chi invia.

<!-- en: c27a663dfd -->
### Utilità per URL

```
Http::isUrl(str): Boolean                // an absolute http or https URL
Http::encodeUrl(str): String
Http::decodeUrl(str): String            // same as Codec::urlDecode
Http::buildQuery(params): String        // params: alternating keys and values
Http::buildUrl(baseUrl, params): String // appends "?"/"&" + buildQuery(params)
```

<!-- en: 696d5ce6dd -->
### Esempio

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

L'oggetto dietro al letterale `http"…"` (forma dinamica: `http(url)`), restituito da `onion.Resources::http`. Unisce un URL ai metodi di richiesta per quel solo endpoint, così scaricare e interpretare è un'unica espressione:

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

`read(shape)` fa una GET sull'endpoint e interpreta il corpo con la `Shape[T]` che passi: il parsing viene dalla shape, e un errore (di trasporto o di parsing) riporta questo URL nel `Defect` risultante (quindi dice *quale endpoint*):

```onion
val o: Outcome[Config] = http"https://api.example.com/config".read(shape)   // Outcome[T], not an exception
```

`eachLine(shape)` fa una GET sull'endpoint e legge un valore per riga del corpo della risposta. Conserva sia le righe riuscite sia i `Defect` di quelle fallite, ciascuno con la propria riga della risposta. Un errore di trasporto è un solo difetto, non un'eccezione:

```onion
val results: List[Outcome[Row]] = http"https://api.example.com/feed".eachLine(shape)
```

`request(method)` passa alla costruzione completa di `Http::request`, già con l'URL di questa risorsa, per tutto ciò che i metodi fissi qui sopra non coprono: un'intestazione, un timeout, un corpo con qualsiasi metodo o lo stato della risposta:

```onion
val res = http"https://api.example.com/x".request("GET")
  .header("Authorization", "Bearer t")
  .timeoutSeconds(5)
  .send()                                // Result[Http.Response, Http.HttpFailure]
```

---

<!-- en: 6d1a0c8fca -->
## DateTime

Utilità per date e ore basate sui millisecondi dall'epoca.

<!-- en: 0a1db92965 -->
### Ora attuale

```
DateTime::now(): Long              // Current epoch milliseconds
DateTime::nowString(): String      // ISO format (local timezone)
DateTime::nowString(pattern): String
```

<!-- en: b7a8ecfb8a -->
### Lettura

```
DateTime::parse(isoString): Long
DateTime::parse(dateTime, pattern): Long
```

`parse(isoString)` accetta `2026-11-11`, `2026-11-11T10:00[:00]` (fuso locale) e un valore con `Z` o uno scostamento (`2026-11-11T10:00:00+09:00`), che è un istante esatto.

<!-- en: 86885d20b2 -->
### Formattazione

```
DateTime::format(epochMillis): String
DateTime::format(epochMillis, pattern): String
```

<!-- en: 2e46e64276 -->
### Componenti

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
### Aritmetica

```
DateTime::addDays(epochMillis, days): Long
DateTime::addHours(epochMillis, hours): Long
DateTime::addMinutes(epochMillis, minutes): Long
DateTime::addSeconds(epochMillis, seconds): Long
DateTime::addMonths(epochMillis, months): Long
DateTime::addYears(epochMillis, years): Long
```

`addDays`, `addMonths` e `addYears` spostano la data del calendario e mantengono l'ora locale, anche a cavallo di un cambio dell'ora legale. `addHours`, `addMinutes` e `addSeconds` aggiungono tempo trascorso.

<!-- en: 453bd32ab3 -->
### Confronto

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
### Creazione

```
DateTime::of(year, month, day): Long
DateTime::of(year, month, day, hour, minute, second): Long
DateTime::today(): Long                 // = startOfDay(now())
DateTime::startOfDay(epochMillis): Long
DateTime::endOfDay(epochMillis): Long
```

<!-- en: d7fed8272b -->
### Esempio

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

Socket TCP. `Http` fa richieste; questo modulo parla qualsiasi protocollo e accetta connessioni.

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

`Net::connect(host, port, timeoutMillis)` rinuncia allo scadere del tempo invece di attendere il limite predefinito del sistema operativo, che con un pacchetto perso può essere di un minuto o più.

Una connessione legge con `readLine()` (null alla fine del flusso), `readAll()` (UTF-8, finché l'altra parte non chiude) e `readBytes()`; scrive con `write(text)`, `writeLine(text)` (aggiunge CRLF, come si aspettano i protocolli a righe) e `writeBytes(bytes)`. Ogni scrittura viene inviata subito, quindi nulla resta in un buffer. `timeout(millis)` limita l'attesa di una lettura, `closeWrite()` chiude solo la scrittura per segnalare la fine mentre si legge ancora, `close()` si può ripetere, e `conn.isClosed()` dice se è già chiusa.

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

La porta 0 chiede al sistema operativo una porta libera, e `port()` dice quale ha scelto: così si può provare un server senza scegliere un numero sperando che sia libero. Associarsi a `"localhost"` lo tiene fuori dalla rete; passare `null` come host lo associa a ogni indirizzo locale. Per sbloccare un thread fermo in `accept()` si chiude il listener, e `listener.isClosed()` dice se è già avvenuto.

`Net::listen(port)` è la forma breve di quest'ultimo caso: si associa a ogni indirizzo locale con una coda predefinita di 50, come `Net::listen(null, port, 50)`.

Gli errori riportano l'indirizzo che ha fallito, quindi un `catch` in Onion nomina l'host invece di dire soltanto "connection refused".

---

<!-- en: 1568392534 -->
## Server

Un server HTTP/1.1 e WebSocket scritto in Onion, senza dipendenze.

<!-- en: 1151ded1ef -->
### Server::start

```onion
val server = Server::start("localhost", 8080)
server.get("/hello/:name") { req -> Server::text("hi " + req.param("name")) }
server.await()
```

`Server::start(port)` si associa a ogni indirizzo locale; `Server::start(host, port)` a uno solo. La porta 0 chiede al sistema operativo una porta libera, che poi `port()` riporta. `await()` blocca fino alla fine del processo. `stop()` ferma il server; vedi [Arresto](#stopping).

<!-- en: 728911f4e7 -->
### Routing

Una rotta è un metodo e un percorso. Un segmento scritto `:name` corrisponde a un segmento qualsiasi, e `req.param("name")` lo restituisce, decodificato:

```onion
server
  .get("/todos/:id") { req -> Server::text("todo " + req.param("id")) }
  .post("/todos") { req -> Server::text(req.body()).withStatus(201) }
  .delete("/todos/:id") { req -> Server::status(204, "") }
```

| Metodo | Quali richieste |
|---|---|
| `get`, `post`, `put`, `delete`, `patch` | quel metodo HTTP; `get` risponde anche a HEAD |
| `route(method, path, handler)` | qualsiasi altro metodo, come `"OPTIONS"` |
| `handle(path, handler)` | ogni metodo |
| `files(prefix, directory)` | i file sotto una directory (vedi più avanti) |
| `spa(directory)` | un'app a pagina singola: i suoi file, e `index.html` per gli indirizzi che gestisce da sé |
| `handleAll(handler)` | tutto ciò che non ha trovato altra corrispondenza |

- **Vince la rotta più letterale.** `/todos/new` è scelta prima di `/todos/:id`, in qualunque ordine siano state aggiunte.
- **Senza `handleAll`**, un percorso noto con un altro metodo è un 405 con un'intestazione `Allow`, e un percorso sconosciuto è un 404.
- **Un gestore che lancia un'eccezione** è un 500. Il server continua a funzionare.

`handleAll` è anche il posto in cui instradare con `match`, quando i percorsi richiedono un pattern:

```onion
server.handleAll((req) -> req.path() match {
  case re"/users/(\d+)" (id) => Server::json("{\"id\":" + id + "}")
  case "/health" => Server::text("ok")
  case _ => Server::notFound()
})
```

<!-- en: 30ab5ba745 -->
### File statici

```onion
server.files("/assets", "public")      // GET /assets/app.css is public/app.css
```

- Il tipo di contenuto viene dall'estensione.
- Una directory risponde con il suo `index.html`.
- I file sono inviati dal disco, quindi uno grande non riempie la memoria.
- Nulla al di fuori della directory viene servito: né con `..`, né attraverso un link simbolico.
- Un nome che inizia con un punto, come `.env`, è un 404. Fa eccezione `.well-known`.

`files`, `spa` e `Server::file` non inviano più di quanto serve al client:

| Il client | Riceve |
|---|---|
| ha già il file (`If-None-Match`, `If-Modified-Since`) | un 304 senza il contenuto |
| chiede una parte (`Range`), come un lettore video o `curl -C -` | un 206 con quella parte, o un 416 se non c'è |
| chiede più parti insieme | il file intero |

- Un file porta un `ETag` e `Last-Modified`, ricavati dalla sua data e dalla sua dimensione.
- È inviato con `Cache-Control: no-cache`: un browser lo conserva, ma ogni volta chiede se è cambiato.
- Un file con data anteriore al 1981 non riceve nulla di tutto ciò. Le build riproducibili danno a ogni file una data simile, che quindi non dice nulla sulla versione.

Per i file il cui nome cambia con il contenuto, come in una build di Vite, risparmia anche la domanda:

```onion
server.use { req, next ->
  val answer = next.handle(req)
  if req.path().startsWith("/assets/") && answer.status() == 200 {
    answer.withHeader("Cache-Control", "public, max-age=31536000, immutable")
  } else { answer }
}
```

<!-- en: 12063746ae -->
### Compressione

Testo, JSON, script, SVG e WebAssembly partono in gzip verso i client che lo accettano. Vale allo stesso modo per file, gestori e una `WebApi`. Le risposte sotto 1 KiB partono così come sono.

- `server.compress(false)` la disattiva.
- `withHeader("Cache-Control", "no-transform")` lascia una risposta così com'è. Fallo quando una risposta contiene sia un segreto sia un testo che un estraneo può scegliere: la sua lunghezza compressa rivela qualcosa del segreto.
- Anche un gestore che imposta `ETag` o `Last-Modified` su un 200 ottiene il 304.

<!-- en: 08b380d1cc -->
### Richiesta

| Metodo | Restituisce |
|---|---|
| `method()`, `path()` | il percorso è senza la query string |
| `param(name)` | ciò che ha trovato `:name`; un errore se la rotta non ha quel nome |
| `longParam(name)` | lo stesso come `Long`; qualsiasi cosa che non sia un numero intero è un 404 |
| `params(shape)` | i parametri della query come record, secondo la sua shape `json`; ciò che non si adatta è un 422 |
| `params()`, `query()` | i parametri della query come `Map`; la query string grezza, `""` se assente |
| `body()`, `bytes()` | il corpo come testo UTF-8, o com'è stato inviato |
| `header(name)`, `headers()` | un'intestazione o null; tutte come `Map` |
| `cookie(name)`, `cookies()` | un cookie o null; tutti come `Map` |

Il corpo è letto per intero prima che il gestore venga eseguito. Un corpo oltre 10 MiB è un 413 e non raggiunge alcun gestore. `server.maxBodySize(bytes)` cambia il limite, e `server.maxBodySize("/videos", bytes)` quello di un solo percorso.

<!-- en: 9b7ca06022 -->
### Moduli e upload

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

| Metodo | Restituisce |
|---|---|
| `form.value(name)`, `form.values(name)`, `form.names()` | il primo testo di un campo o null; tutti; i nomi dei campi |
| `form.file(name)`, `form.files(name)` | il primo file di un campo o null; tutti |
| `upload.saveTo(path)` | nulla; scrive un nuovo file |
| `upload.open()`, `upload.bytes()`, `upload.size()` | il contenuto come stream o in memoria; la sua lunghezza |
| `upload.fileName()`, `upload.contentType()` | ciò che dice il client. Non fidarti di nessuno dei due |

- `req.form()` legge `multipart/form-data` e `application/x-www-form-urlencoded`. Qualsiasi altra cosa è un 415.
- **Un corpo lungo non riempie la memoria.** Oltre 1 MiB attende in un file temporaneo, eliminato dopo la risposta. I file di tutte le richieste occupano al massimo metà dello spazio libero su disco.
- `req.open()` legge qualsiasi corpo come stream, e `req.size()` è la sua lunghezza.
- Salva un upload con un nome scelto da te. Quello del client può essere qualsiasi cosa.

<!-- en: 311acb82b8 -->
### Risposte lunghe

`Server::stream` scrive un corpo un po' alla volta, così non deve mai stare tutto in memoria:

```onion
server.get("/numbers.csv") { req ->
  Server::stream("text/csv") { out ->
    foreach i in 1..1000000 { out.write((i + "\n").getBytes("UTF-8")) }
  }
}
```

- Viene scritto dopo che il gestore è ritornato, quindi un client lento non occupa il turno di un gestore.
- Se lancia un'eccezione, la connessione viene interrotta. Così il client capisce che il corpo non è completo.
- `out.flush()` invia ciò che c'è finora.

<!-- en: e9a6bab46e -->
### Arresto

`stop()` non accetta più connessioni, attende le richieste in corso e poi chiude il resto. I feed e i WebSocket sono chiusi per primi.

- Attende al massimo 5 secondi. `server.graceSeconds(n)` cambia il limite. Ciò che non è finito per allora viene interrotto.
- Un server in `await()` si ferma allo stesso modo quando il processo riceve SIGTERM o Ctrl-C.
- `server.onStop { db.close() }` si esegue subito dopo. Più azioni si eseguono nell'ordine in cui sono state aggiunte, e una che lancia un'eccezione finisce nel log e non trattiene le altre.
- Tieni il tempo al di sotto di quanto concede il sistema prima di uccidere il processo: 10 secondi con Docker, 30 con Kubernetes.

<!-- en: 4ce277ea2e -->
### HTTPS

```onion
val server = Server::startHttps(443, Server::certificate("fullchain.pem", "privkey.pem"))
server.redirectHttp(80)          // sends plain HTTP to HTTPS
server.strictTransport(300L)     // tells browsers to use HTTPS only
```

- I file sono in formato PEM, come li scrivono certbot, acme.sh e mkcert. Una chiave protetta da passphrase viene rifiutata.
- **Un certificato rinnovato non richiede un riavvio.** I file sono controllati ogni minuto. Finché quelli nuovi non si possono leggere resta il vecchio certificato, e il log dice perché.
- Parla TLS 1.3, e TLS 1.2 con cifrari che offrono forward secrecy.
- **I browser usano HTTP/2 da soli**, e per i tuoi gestori non cambia nulla. Una connessione porta fino a 100 richieste insieme. `server.http2(false)` lo disattiva. I WebSocket e l'HTTP semplice restano su HTTP/1.1.
- `redirectHttp` restituisce il listener sull'altra porta, che si ferma insieme al server.
- `strictTransport(seconds)` non si può revocare prima che il tempo sia scaduto. Inizia con un tempo breve.
- `req.isSecure()` dice se il client ha usato HTTPS, e in quel caso `Sessions` contrassegna il suo cookie come `Secure`.
- `metrics()` contiene `tls_certificate_expires_timestamp_seconds`, per essere avvisati prima della scadenza.
- Più nomi: `Server::certificate(...) + Server::certificate(...)`. Ogni client riceve il certificato per il nome che chiede, e il primo se non ce n'è uno.

<!-- en: b4bbf416fb -->
### Certificati di Let's Encrypt

```onion
val server = Server::startHttps(443, Server::letsEncrypt("you@example.com", ["example.com"], "certificates"))
server.redirectHttp(80)          // needed: Let's Encrypt looks here for the proof
```

Il server ottiene il certificato da solo e lo rinnova quando resta un terzo della sua durata.

- I nomi devono già portare a questa macchina, e la porta 80 deve essere aperta verso internet.
- Finché non c'è il primo certificato, di solito per qualche secondo, le connessioni HTTPS sono rifiutate.
- **Conserva la directory**, qui `certificates`, da un deploy al successivo. Contiene la chiave dell'account e il certificato, e Let's Encrypt limita quanti ne concede per gli stessi nomi in una settimana.
- Quando fallisce, il log dice perché. Riprova dopo 15 minuti, poi sempre più di rado.
- Un nome con un asterisco (`*.example.com`) è rifiutato: la porta 80 non può dimostrarlo.
- Chiamare questa funzione significa accettare le condizioni di Let's Encrypt.
- `Server::acme(directoryUrl, email, names, directory)` usa un'altra autorità. Fai prima una prova con quella di staging di Let's Encrypt, `https://acme-staging-v02.api.letsencrypt.org/directory`.
- Con più server dietro un solo nome, ottieni il certificato altrove e usa `Server::certificate`.

<!-- en: 025b4bf048 -->
### Log degli accessi

`server.accessLog()` scrive una riga con [`Log`](#log-module) per ogni richiesta, dopo la risposta:

```text
2026-12-22T09:25:23.120+09:00 INFO  request id=5f0c2a91b3d4e687 method=GET path=/todos/7 status=200 ms=3 bytes=41 client=127.0.0.1
```

- `ONION_LOG_FORMAT=json` rende ogni riga un oggetto JSON, per un raccoglitore di log.
- Uno stato di 500 o più è un avviso, quindi `ONION_LOG=warn` mostra solo quelli.
- Un'eccezione di un gestore è una riga di errore con il suo stack trace e lo stesso `id`.
- `req.id()` dà l'`id`, da mettere nelle tue righe: `Log::info("paid", ["id": req.id()])`. Dopo `server.behindProxy(true)` è l'`X-Request-Id` del proxy, se c'è.
- `cut=true` significa che il client se n'è andato prima che la risposta fosse completa. Una riga `refused` è una connessione che non ha inviato una richiesta valida.
- La query, le intestazioni e i cookie sono tralasciati, perché possono contenere segreti.

<!-- en: ef024d7ddd -->
### Metriche

`server.metrics()` restituisce conteggi e tempi come il testo che legge Prometheus. Rendile disponibili solo dove può arrivare il tuo monitoraggio, per esempio in un secondo server su `localhost`:

```onion
Server::start("localhost", 9100).get("/metrics") { req -> Server::text(server.metrics()) }
```

| Metrica | Che cosa dice |
|---|---|
| `http_requests_total` | risposte, per `method`, `route` e `status` |
| `http_request_duration_seconds` | un istogramma di quanto hanno impiegato, per `method` e `route` |
| `http_requests_refused_total`, `http_requests_cut_total` | richieste malformate o lente; client andati via troppo presto |
| `http_requests_in_flight`, `http_requests_waiting` | richieste in questo momento; quelle in attesa di `maxConcurrent` |
| `http_connections_open`, `http_websockets_open` | connessioni in questo momento |
| `jvm_heap_used_bytes`, `jvm_heap_max_bytes` | memoria |

`route` è il pattern della rotta, come `/todos/:id`, quindi non ci sono mai più serie che rotte. I file sono `(file)`, le pagine di `spa` `(app)`, `handleAll` `(other)`, e tutto il resto `(none)`.

<!-- en: f7dd44497a -->
### Limiti

| Limite | Che cosa succede oltre |
|---|---|
| 64 gestori insieme; `server.maxConcurrent(n)` lo cambia | le altre richieste attendono il loro turno |
| 10.000 connessioni aperte | una nuova viene chiusa |
| 2500 di esse per un solo client; `server.maxConnectionsPerClient(n)` lo cambia | una nuova viene chiusa |
| nessun limite alle richieste; `server.limitRequests(600, 60L)` ne concede a un client 600 al minuto | 429 con `Retry-After` |
| 64 KiB di riga di richiesta e intestazioni | 431 |
| 10 s per l'handshake TLS | la connessione viene chiusa |
| 30 s per le intestazioni, e tra due richieste sulla stessa connessione | 408, oppure la connessione viene chiusa |
| un corpo che arriva a meno di 1000 byte al secondo, dopo un minuto di tolleranza | 408 |
| corpi di richieste in ricezione che riempiono un quarto dello heap | 503 |
| un client che in un minuto riceve meno di 64 KiB di una risposta più lunga | la connessione viene chiusa |

- Aumenta `maxConcurrent` quando i gestori attendono soprattutto un database o un altro servizio.
- Un client lento occupa una connessione, ma mai il turno di un gestore.
- **Con Java 24 o successivo, migliaia di connessioni insieme costano poco:** ricevono thread virtuali.
  - Anche i gestori brevi vi girano. Almeno un processore resta sempre libero dai gestori, quindi un lungo calcolo non trattiene nessuno.
  - Quando calcoli svolti altrove, per esempio in `Future::async`, occupano tutti i processori, il server aggiunge thread entro circa mezzo secondo.
  - `ONION_JAVA_OPTS=-Donion.server.virtualThreads=false` li disattiva. Con Java da 21 a 23, `=true` li attiva, ma allora i calcoli in `Future::async` possono trattenere il server.
- Un client è un indirizzo IPv4 o una rete IPv6 /64. Un ufficio o una rete mobile può condividere un solo indirizzo, quindi lascia un po' di margine.
- Dopo `server.behindProxy(true)` le connessioni non si contano per client, e `limitRequests` si basa su `X-Forwarded-For`.
- Il limite alle connessioni non si applica a questa stessa macchina, a meno che tu non lo imposti.

<!-- en: 5a48f7bf29 -->
### Risposta

| Funzione | Risposta |
|---|---|
| `Server::text`, `Server::json`, `Server::html` | 200 con testo di quel tipo |
| `Server::bytes(content, contentType)` | 200 con byte |
| `Server::file(path)` | 200 con un file, inviato dal disco |
| `Server::notFound()` | 404 |
| `Server::status(code, body)` | qualsiasi altra cosa |
| `throw Server::failure(code, message)` | un errore, da qualunque profondità in un gestore, come problem JSON |

`Server::file` serve esattamente il percorso che riceve. Per lasciare al client la scelta del file usa `files`.

Le risposte sono immutabili, quindi `withStatus`, `withHeader` e `withCookie` ne danno una nuova:

```onion
val r = Server::json("{\"a\":1}").withStatus(201).withHeader("X-Test", "yes")
```

Costruire una risposta non tocca alcun socket, quindi un gestore si può provare da solo: rileggi la risposta con `status()`, `body()`, `bytes()` e `header(name)`.

<!-- en: fbaa30d251 -->
### Cookie

```onion
val signedIn = Server::text("hi").withCookie("sid", token)
val forAnHour = Server::text("hi").withCookie(Server::cookie("sid", token).maxAgeSeconds(3600).secure(true))
val signedOut = Server::text("bye").withoutCookie("sid")
```

- Per impostazione predefinita un cookie dura finché il browser non si chiude, vale per ogni percorso ed è `HttpOnly` e `SameSite=Lax`.
- `Server::cookie` restituisce un `Server.Cookie`. I suoi passi sono `maxAgeSeconds`, `path`, `domain`, `secure`, `httpOnly` e `sameSite`.
- `req.setCookie(cookie)` ne imposta uno da un gestore che non restituisce una `Response`.
- Il valore può essere qualsiasi testo. Ciò che un cookie non può contenere è codificato con la percentuale, e `req.cookie` lo decodifica.

<!-- en: f1042f4b6c -->
### WebSocket

`server.webSocket(path) { socket -> ... }` instrada una connessione su cui entrambe le parti inviano quando vogliono:

```onion
server.webSocket("/rooms/:id") { socket ->
  if !rooms.contains(socket.param("id")) { throw Server::failure(404, "no such room") }
  socket.send("welcome")
  socket.onText { text -> socket.send("you said " + text) }
  socket.onClose { println("gone") }
}
```

| Metodo | Che cosa fa |
|---|---|
| `send(text)`, `send(bytes)` | invia un messaggio e ritorna subito; un client troppo lento per stare al passo viene disconnesso |
| `onText { text -> }`, `onBytes { bytes -> }` | si esegue per ogni messaggio, uno dopo l'altro |
| `onClose { }` | si esegue una volta, comunque sia finita la connessione |
| `close()`, `isOpen()` | la termina; se accetta ancora messaggi |
| `request()`, `param(name)` | la richiesta che l'ha aperta |

- Il gestore si esegue prima che la connessione si apra, e può rifiutarla lanciando `Server::failure`.
- Una pagina di un'altra origine è rifiutata con 403, perché il suo browser invierebbe anche i cookie dell'utente.
- Un messaggio è lungo al massimo quanto consente `maxBodySize`.
- Per inviare valori tipizzati a una pagina usa `events` di `WebApi`, che fa tutto questo per te.

<!-- en: ce1baec548 -->
### Filtri

`server.use { req, next -> ... next.handle(req) ... }` si esegue attorno a ogni richiesta. Il primo aggiunto è il più esterno. Un filtro può rispondere da sé o modificare ciò che ha risposto `next`.

<!-- en: f798451c45 -->
### WebApi

`server.api("/api")` restituisce una `WebApi`, un'API JSON i cui gestori lavorano con record:

```onion
val api = server.api("/api")
api.get("/todos").returns(Todo::doc().list()) { req -> store.all() }
api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> store.add(draft) }
api.delete("/todos/:id").runs { req -> store.remove(req.longParam("id")) }
```

| Metodo | Che cosa fa |
|---|---|
| `get`, `post`, `put`, `patch`, `delete` | inizia una rotta; `takes`, `returns` e `runs` la completano |
| `query(shape)` | dopo `get(path)` e simili: consegna al gestore i parametri della query come record |
| `events(path, shape)` | un feed; `send(value)` invia a ogni pagina in ascolto, `listeners()` le conta. Un `{ req -> ... }` finale può rifiutare un ascoltatore lanciando un'eccezione |
| `events(path, shape, query)` | lo stesso, per pagine che inviano parametri della query tipizzati; il controllo è `{ req, query -> ... }` |
| `feed.send(value) { page -> ... }` | invia solo alle pagine scelte dalla condizione, per esempio con `page.param("id")` |
| `feed.onOpen { page -> ... }`, `feed.onClose { page -> ... }` | si esegue quando una pagina inizia ad ascoltare, e quando se n'è andata; `page.send(value)` invia solo a quella pagina, `page.request()` è la sua richiesta |
| `typescript()`, `javascript()` | il client per il browser, con e senza tipi |
| `allowOrigin(origin)` | permette a un'app servita da un'altra origine di chiamare l'API |

Il client è servito anche come `client.js` sotto il prefisso. La guida è [Applicazioni web](../guide/web-apps.md).

<!-- en: 9937bd624b -->
### Sessions

`Sessions[T]` ricorda chi ha effettuato l'accesso, con un cookie. `T` è ciò che contiene una sessione, come l'id di un utente:

```onion
val logins = new Sessions[String]()
logins.start(req, "ali")                 // signs in, and sets the cookie
val name: String? = logins.find(req)     // null when nobody is signed in
val sure: String = logins.require(req)   // or answers 401
logins.end(req)                          // signs out
```

| Metodo | Imposta |
|---|---|
| `lifetimeSeconds(n)` | quanto dura una sessione inutilizzata; due settimane se non impostato |
| `cookieName(name)` | il nome del cookie; `sid` se non impostato |
| `secure(true)` | `Secure` sul cookie sempre, non solo dietro HTTPS |

Le sessioni sono tenute in memoria, a meno che non si indichi un archivio:

- `new Sessions[String](Sessions::database(db))` le tiene in un database, quindi sopravvivono a un riavvio.
- `Sessions::database(db, shape)` conserva un record; un terzo argomento dà il nome della tabella.
- Un tuo `Sessions.Store` le conserva in qualsiasi altro posto.

<!-- en: 45b6797439 -->
### RateLimit

`new RateLimit(times, seconds)` limita quante volte si può tentare qualcosa, contando per ogni chiave:

| Metodo | Che cosa fa |
|---|---|
| `take(key)` | conta un tentativo; uno di troppo è un 429 con `Retry-After` |
| `tryTake(key)` | lo stesso, ma restituisce `false` |
| `clear(key)` | fa ripartire il conteggio della chiave |

`req.clientAddress()` è una buona chiave. Dopo `server.behindProxy(true)` è l'indirizzo riportato dal proxy, non quello del proxy stesso.

---

<!-- en: b4431a7a99 -->
## Archive

Zip e gzip (`onion.Archive`). Non c'è tar.

```onion
Archive::zip("out.zip", ["a.txt", "b.txt"])
Archive::zipDir("site.zip", "site")          // keeps paths relative to "site"
val names = Archive::entries("out.zip")      // without extracting
val written = Archive::unzip("out.zip", "extracted")

Archive::gzipFile("big.log", "big.log.gz")   // streams, rather than reading it all in
Archive::gunzipFile("big.log.gz", "big.log") // and the reverse
val bytes = Archive::gunzip(Archive::gzip(text.getBytes()))
```

- **`unzip` non scrive nulla al di fuori della directory di destinazione.** Una voce chiamata `../../.ssh/authorized_keys` (l'attacco "zip slip") lancia un'eccezione, e il messaggio nomina la voce.
- `unzip` restituisce percorsi assoluti, anche per una `targetDir` relativa.
- La data delle voci è fissa, quindi gli stessi file danno sempre gli stessi byte. Dell'archivio si può calcolare il checksum, e lo si può mettere in cache.

---

<!-- en: c0aaf2d667 -->
## Concurrent

I thread, e ciò che serve loro per dividersi il lavoro in sicurezza (`onion.Concurrent`).

Un pool ha un numero fisso di thread ordinari: usalo per limitare quanto si esegue insieme. Per molte attività che per lo più attendono usa [`Future::async`](#future-module).

<!-- en: 711b488ebb -->
### Più elementi alla volta

`parallelMap` è `map` con più elementi in lavorazione insieme:

```onion
val thumbs = files.parallelMap { f -> resize(f) }          // one for each processor
val pages = urls.parallelMap(16) { u -> Http::get(u) }     // at most 16; good for work that waits
```

- I risultati sono nell'ordine della lista.
- Quando la funzione lancia un'eccezione, non si inizia nessun altro elemento, e quell'eccezione raggiunge il chiamante.

<!-- en: defc5db665 -->
### Pool

```onion
val pool = Concurrent::pool(4)                     // or Concurrent::pool() for one per CPU
val bodies = pool.mapAll(urls, (u) -> Http::get(u))
pool.close()
```

- `mapAll` dà i risultati **nell'ordine dell'input**, chiunque finisca per primo. Quando un elemento fallisce, attende gli altri e poi lancia l'eccezione.
- Chiudi un pool quando hai finito. Uno dimenticato non tiene in vita il programma.

API completa:

- `Concurrent::cpus()` - i processori disponibili su questa macchina (la dimensione che si dà `Concurrent::pool()` senza argomenti)
- `pool.size()` - quanti thread ha questo pool
- `pool.submit(f)` - esegue `f` su un worker, restituisce un `Future`
- `pool.mapAll(items, f)` - vedi sopra
- `pool.close()` - smette di accettare lavoro e interrompe quello in corso
- `pool.awaitClose(timeoutMillis)` - smette di accettare lavoro e attende quello in corso; dice se tutto è finito entro il tempo

<!-- en: 93c890d766 -->
### Lavoro ripetuto

```onion
val cleanup = Concurrent::every(60000L) { store.purge() }   // now, then a minute after each run ends
cleanup.close()                                             // waits for the run in progress
```

- Le esecuzioni avvengono su un solo thread, quindi due non si sovrappongono mai.
- Un'esecuzione che lancia un'eccezione finisce nel log come errore, e la successiva avviene comunque.
- `close()` non interrompe mai un'esecuzione. `awaitClose(timeoutMillis)` attende al massimo quel tempo, e dice se il lavoro è terminato.
- Il blocco può chiamare `close()` da sé: quell'esecuzione è allora l'ultima.
- `isClosed()` dice se è stato chiuso. Il thread è un daemon e non tiene in vita il programma.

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

- Preferisci `withLock` ad `acquire` e `release`. Quando il codice tra quei due lancia un'eccezione, il lock resta preso e gli altri thread attendono per sempre.
- Un canale ha sempre un limite, quindi chi invia in fretta non può riempire la memoria. Rifiuta `null`, che significa "non è arrivato nulla".

API completa:

- `Concurrent::counter()` / `Concurrent::counter(initial)`
- `counter.get()` / `counter.increment()` / `counter.decrement()` / `counter.add(delta)` / `counter.set(next)`
- `counter.compareAndSet(expected, next)` - imposta il valore solo se è ancora uguale a `expected`
- `Concurrent::lock()`
- `lock.withLock(body)` - vedi sopra
- `lock.acquire()` / `lock.release()` - prende e restituisce il lock a mano
- `lock.tryAcquire()` - prende il lock solo se è libero; dice se l'ha preso
- `lock.isHeld()` - se il lock è preso in questo momento
- `Concurrent::channel(capacity)` - un `Channel[T]`; indica `T` con il tipo dichiarato (`val c: Concurrent.Channel[String] = ...`) o con `Concurrent::channel[String](capacity)`. Senza indicarlo, il canale accetta qualsiasi valore e `receive()` dà un `Object`
- `chan.send(item)` / `chan.trySend(item)` - con il canale pieno, il primo attende e il secondo restituisce false
- `chan.receive()` / `chan.receiveTimeout(timeoutMillis)` - il primo attende finché arriva qualcosa (null quando il canale è chiuso e svuotato), il secondo restituisce null allo scadere del tempo
- `chan.size()` / `chan.isEmpty()`
- `chan.close()` / `chan.isClosed()` - rifiuta altri invii, anche uno in attesa di spazio; ciò che è già in coda si può ancora ricevere, poi `receive()` restituisce null
- `chan.drain()` - tutto ciò che è in coda in questo momento, lasciando vuoto il canale

---

<!-- en: 6094fc3998 -->
## Retry

Ritenta ciò che ogni tanto fallisce, come una chiamata in rete (`onion.Retry`).

```onion
val page = new Retry(3).run { download(url) }        // three tries at most
```

- Quando fallisce l'ultimo tentativo, viene lanciata la sua eccezione.
- Attende 200 ms prima del secondo tentativo, poi ogni volta il doppio, ma mai più di 30 secondi.
- Ogni attesa è accorciata a caso fino alla metà, così molti programmi non ritornano nello stesso istante.
- `new Retry(5, 100L)` parte da 100 ms. `new Retry(5, 100L, 2000L)` attende al massimo due secondi.

`onlyIf` dice quali eccezioni meritano un altro tentativo. Le altre vengono lanciate subito:

```onion
val text = new Retry(3).onlyIf((e) -> e is java.io.IOException).run { download(url) }
```

`runUntil` è per una chiamata che restituisce il proprio fallimento. Dopo l'ultimo tentativo dà ciò che ha ricevuto:

```onion
val reply = new Retry(3).runUntil(() -> Http::request("GET", url).send()) { r -> r.isOk() }
```

Ritenta solo ciò che si può eseguire due volte senza danni. Un ordine può essere arrivato anche quando la sua risposta non è arrivata.

<!-- en: 83ca616e75 -->
## Cache

Conserva risultati lenti da ottenere (`onion.Cache`), fino a un certo numero di voci e per un tempo limitato.

```onion
val users = new Cache[Long, String](1000, 60000L)    // 1000 entries, each for a minute
val name = users.get(42L) { loadName(42L) }          // loads it only when it is not there
```

- Più thread possono condividere una cache. Quando in diversi chiedono insieme una chiave mancante, uno carica e gli altri attendono il suo risultato.
- Quando è piena, esce la voce non usata da più tempo.
- `new Cache[K, V](1000)`, senza un tempo, conserva una voce finché non viene spinta fuori.
- Un caricamento che lancia un'eccezione non viene conservato, quindi il `get` successivo ritenta.

| Metodo | Che cosa fa |
|---|---|
| `cache.get(key) { ... }` | Il valore, caricato quando manca o è troppo vecchio |
| `cache.find(key)` | Il valore, o `null` quando manca |
| `cache.put(key, value)` | Conserva un valore |
| `cache.remove(key)`, `cache.clear()` | Dimentica una chiave, o tutte |
| `cache.size` | Quante voci contiene |

<!-- en: 01a17a5ecd -->
## Db

SQL tramite JDBC. Il driver non è incluso: è quello dichiarato dal progetto:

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

`Db::connect(url)` esiste anche con un solo argomento, senza credenziali, per i database che non ne richiedono (SQLite, H2): `Db::connect("jdbc:sqlite:local.db")` è `Db::connect(url, null, null)`.

I valori sono sempre **associati**, mai incollati nell'SQL, quindi `WHERE name = ?` è sicuro con qualsiasi nome e non c'è modo di comporre la stringa per sbaglio.

- Una List riempie `in (?)`: `db.query("... WHERE id IN (?)", ids)` diventa `IN (?, ?, ?)`. Una List vuota non trova alcuna riga. Una List vuota per `not in (?)`, e una List in qualsiasi altro punto, è un errore.
- Una costante di un enum è scritta con il suo nome, così come `queryAs` la rilegge.

Una transazione viene confermata quando il blocco ritorna, e annullata quando lancia un'eccezione, che poi viene rilanciata. Restituisce ciò che restituisce il blocco: `val id = db.transaction { t -> t.insert("...") }`. Anche un blocco che restituisce un `Result.Err` viene annullato, e la chiamata restituisce quell'`Err`. Non c'è una coppia `begin`/`commit` da dimenticare: se il codice tra una coppia manuale lancia un'eccezione, la connessione resta con una transazione aperta e l'istruzione successiva, estranea, vi si unisce.

Una riga è una `Map` dall'etichetta della colonna al valore, nell'ordine della selezione. Conta l'etichetta, quindi `SELECT x AS y` dà `y`. Due colonne con la stessa etichetta sono rifiutate, invece di perderne una in silenzio; dai un alias a una con `AS`. Una colonna si trova per nome, senza distinguere maiuscole e minuscole: H2 riporta `ID` per `select id`, e `row["id"]` la legge comunque.

<!-- en: dfe5e761c4 -->
### Righe come record

`queryAs` legge ogni riga in un record, e `queryOneAs` legge la prima o restituisce null:

```onion
record User(id: Long, name: String, age: Int?, createdAt: java.time.LocalDate)

val users: List[User] = db.queryAs(User::class, "SELECT * FROM users")
val one: User?        = db.queryOneAs(User::class, "SELECT * FROM users WHERE id = ?", 7)
```

- Un componente legge la colonna con lo stesso nome, ignorando maiuscole, minuscole e `_`: `createdAt` legge `created_at`. Le altre colonne sono ignorate.
- Un componente senza colonna prende il suo valore predefinito: `tags: List[String] = []`.
- Questi sono errori che nominano la colonna e il componente: nessuna colonna e nessun valore predefinito, un NULL per un componente che non è `T?`, e un valore che non si adatta al tipo (3000000000 per un `Int`).
- Un componente può essere un numero, `String`, `Boolean` (valgono 0 e 1, per SQLite), un enum letto per nome, `LocalDate`, `LocalDateTime`, `Instant` o il tipo proprio del driver.

<!-- en: 406eb23575 -->
### Pool di connessioni

Una `Conn` appartiene a un solo thread. Per un server, o per qualsiasi codice su più thread, usa un pool:

```onion
val db = Db::pool("jdbc:postgresql://localhost/app", "user", "secret", 20)   // at most 20 connections

db.query("SELECT * FROM users")                    // borrows a connection for this call
db.transaction { conn -> conn.update("...") }      // one connection for the whole body
val n = db.withConnection { conn -> conn.queryValue("SELECT 1") }
db.close()
```

- Nel blocco di `transaction` o `withConnection` usa la connessione che ricevi. Lì una chiamata sul pool prende una seconda connessione, fuori dalla transazione.
- Quando ogni connessione resta in uso per 30 secondi, la chiamata fallisce.
- Senza una dimensione, `Db::pool(url)` e `Db::pool(url, user, password)` ne tengono al massimo 10.

<!-- en: 87d5b6dded -->
### Migrazioni dello schema

Una migrazione è una classe che estende `Migration`. Un progetto ne tiene una in ogni file di `db/migrate`, e [`onion db:migrate`](../tools/project-cli.md#onion-generate-migration-onion-db) le esegue. La [guida ai database](../guide/database.md#change-the-schema) parte dall'inizio.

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

`createTable` aggiunge da sé la colonna chiave `id`. `createTableWithoutId` no.

| Nel blocco di `createTable` | Colonna |
|---|---|
| `string` (`limit`, 255 se non indicato), `text` | testo |
| `integer`, `bigint`, `float`, `decimal` (`precision`, `scale`) | numeri |
| `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` | il tipo proprio del database per quel caso |
| `column(name, "tsvector")` | un tipo scritto come lo scrive il database |
| `references("user")` | `user_id` e un indice su di essa; `foreignKey = true` controlla che l'utente esista |
| `timestamps()` | `created_at` e `updated_at`, impostate quando la riga viene inserita |
| `index(["a", "b"])` | un indice, non una colonna |
| `foreignKey("boss_id", "users")` | una chiave esterna di una colonna precedente |
| `primaryKey(["a", "b"])` | la chiave di una tabella creata con `createTableWithoutId` |

- Ogni colonna accetta `nullable = false`. Quasi tutte accettano `default = ...`; `sql("...")` come valore predefinito è SQL.
- `string`, `integer`, `bigint`, `uuid` e `column` accettano `unique = true`.

| In `change` | Un rollback |
|---|---|
| `createTable`, `createTableWithoutId` | elimina la tabella |
| `renameTable`, `renameColumn` | ripristina il vecchio nome |
| `addColumn(table, name, type, ...)`, `addTimestamps(table)` | toglie la colonna |
| `addIndex(table, columns)`, `addReference(table, name)`, `addForeignKey(table, toTable)` | lo toglie |
| `removeIndex`, `removeReference`, `removeForeignKey` | la aggiunge di nuovo, con le opzioni indicate |
| `removeColumn(table, name, type, ...)`, `dropTable(table) { t -> ... }` | la crea di nuovo, senza i suoi dati |
| `changeColumnNull(table, name, nullable)`, `changeColumnDefault(table, name, from, to)` | reimposta il vecchio |
| `reversible { dir -> dir.up { ... }; dir.down { ... } }` | esegue `down` |
| `removeColumn(table, name)`, `dropTable(table)`, `changeColumn`, `execute(sql)`, `db()` | è un errore, prima che cambi qualsiasi cosa |

Per l'ultima riga della tabella, scrivi `up` e `down` al posto di `change`, oppure usa `reversible`. `db()` è la connessione, per leggere o modificare righe.

- **Ogni migrazione è una transazione.** Quando fallisce, PostgreSQL e SQLite la annullano per intero. MySQL, MariaDB e H2 non possono annullare una modifica allo schema: lì tieni una sola modifica per migrazione.
- **Un'istruzione che rifiuta una transazione**, come `CREATE INDEX CONCURRENTLY` di PostgreSQL, va in una migrazione a sé con `override def transactional(): Boolean = false`.
- **La tabella `schema_migrations`** contiene le versioni già eseguite. Una migrazione più vecchia dell'ultima, arrivata con l'unione di un branch, viene comunque eseguita.
- **SQLite non può modificare una colonna** né aggiungere una chiave esterna a una tabella esistente. Lì `changeColumn`, `changeColumnNull`, `changeColumnDefault` e `addForeignKey` sono errori. MySQL non ha `changeColumnNull`: usa `changeColumn`.

Un programma esegue le migrazioni con cui è stato compilato, oppure quelle che contiene:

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

<!-- en: 5283c1715b -->
### Schema e dati iniziali

`db/schema.on` contiene la classe `DbSchema`, che estende `Schema`. `onion db:migrate`, `db:rollback` e `db:migrate:redo` la scrivono a partire dalle tabelle del database. `db/seeds.on` contiene la tua classe `DbSeeds`, che estende `Seeds`.

```onion
db.loadSchema()                            // the tables of db/schema.on, on a Conn or a Pool
db.migrate()                               // only what is newer than the schema
db.seed()                                  // db/seeds.on

new Migrations(conn).schema()              // the source of db/schema.on, from the tables now
```

- **`loadSchema` vuole un database vuoto.** Non elimina mai una tabella.
- **I dati iniziali sono una transazione.** In `run`, `db()` è la connessione e `insertOnce(table, key, others)` aggiunge una riga, a meno che non ce ne sia già una con le colonne di `key`.
- **Che cosa contiene lo schema:** tabelle, colonne, chiavi, chiavi esterne e indici, anche quelli con una condizione o un'espressione. Tralascia viste, trigger, vincoli check, colonne calcolate, e gli enum e le estensioni di PostgreSQL. Un progetto che ne ha bisogno esegue invece le sue migrazioni: `onion db:migrate --no-dump`.
- **Caricalo nello stesso genere di database da cui proviene.** Un tipo per cui Onion non ha un nome è scritto come lo scrive quel database.

<!-- en: d4f8d0d53b -->
### Un tipo per entrambi

`Db.Session` è l'interfaccia sia di `Conn` sia di `Pool`: ricevi un `Db.Session` in una classe che esegue solo istruzioni, e un test potrà passare una singola connessione.

---

<!-- en: 089c53ed06 -->
## Regex

Utilità per le espressioni regolari.

<!-- en: 7d6132c571 -->
### Corrispondenza

```
Regex::matches(input, pattern): Boolean   // Entire string matches
Regex::find(input, pattern): Boolean      // Pattern found anywhere
```

<!-- en: f854518a7e -->
### Estrazione

```
Regex::findAll(input, pattern): List[String]
Regex::findFirst(input, pattern): String
Regex::groups(input, pattern): List[String]   // First match groups
Regex::groupsAll(input, pattern): List[List[String]]  // All matches groups
```

<!-- en: c784f67561 -->
### Sostituzione

```
Regex::replace(input, pattern, replacement): String
Regex::replaceFirst(input, pattern, replacement): String
```

`replacement` segue la sintassi di sostituzione di `java.util.regex.Matcher`, non è testo semplice: `$1`, `$2`, ... inseriscono i gruppi catturati, e un `$` letterale deve arrivare a Java come `\$`. In un letterale stringa di Onion quella barra rovesciata richiede a sua volta l'escape, quindi scrivi `\\$`. (Un semplice `"\$"` è un errore di compilazione: `\$` non è una sequenza di escape supportata.)

```
Regex::replace("2024-05", "(\\d+)-(\\d+)", "$2/$1")   // "05/2024"
Regex::replace("a.b", ".", "\\$")                      // "$$$"  -- literal dollar signs
```

Una funzione calcola ogni sostituzione. Riceve i gruppi della corrispondenza, dove l'indice 0 è l'intera corrispondenza, e il suo risultato è inserito così com'è:

```
Regex::replace("a1b22", re"\d+") { g -> "<" + g[0].length() + ">" }        // "a<1>b<2>"
Regex::replace("x **b** y", re"\*\*(.+?)\*\*") { g -> "<b>" + g[1] + "</b>" }   // "x <b>b</b> y"
```

<!-- en: 202d2c88b3 -->
### Divisione

```
Regex::split(input, pattern): List[String]   // trailing empty fields are kept: ("x;y;;", ";") is 4 fields
Regex::split(input, pattern, limit): List[String]
```

<!-- en: d4c4cdd840 -->
### Utilità

```
Regex::quote(literal): String    // Escape special characters
Regex::isValid(pattern): Boolean
```

<!-- en: 6ace1c672b -->
### Chiamate su una stringa

`Regex` non aggiunge metodi a una stringa: scrivi `Regex::findAll(s, p)`, non `s.findAll(p)`. La `String` di Java ha quattro metodi con gli stessi nomi di funzioni di questo modulo, e si comportano diversamente:

| Chiamata su un valore | Che cosa fa | La forma `Regex::` |
|---|---|---|
| `s.replace(a, b)` | tratta `a` come testo semplice | tratta `a` come regex |
| `s.split(p)` | dà una `String[]`, elimina i campi vuoti finali | dà una `List`, li conserva |
| `s.matches(p)`, `s.replaceFirst(p, r)` | lanciano `NullPointerException` quando `s` viene da Java ed è `null` | danno `false` e `""` |

```
"a1b22c333".replace("\\d+", "-")          // "a1b22c333": there is no text \d+ in it
Regex::replace("a1b22c333", "\\d+", "-")  // "a-b-c-"
```

<!-- en: 46cc5f0e26 -->
### Corrispondenza completa

```
Regex::matchGroups(input, pattern): List[String]
```

I gruppi quando corrisponde l'**intero** `input`, altrimenti `null`. L'indice 0 è il gruppo 1, e un gruppo che non ha partecipato alla corrispondenza è `""`. Lo usa il pattern `case re"..." (a, b) =>`.

```
Regex::captureGroup(input, pattern, group): String?
```

Il testo di un singolo gruppo, o `null`. Il primo ha il numero 1. È `null` quando l'input non corrisponde, e anche quando quella parte del pattern è assente, quindi assente è diverso da vuoto. Lo usa un componente `T?` di `record ... from re"..."`.

<!-- en: d0e52ee92d -->
### Overload con letterali Pattern

Un letterale `re"..."` è un `java.util.regex.Pattern`. Ogni metodo qui sopra ne accetta uno al posto del testo:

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
### Esempio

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
## Metodi di Map

I metodi che una `Map` ha oltre a quelli di `java.util.Map`, e i due metodi di `List` che costruiscono una mappa. Sono scritti in Onion, nel prelude, e non richiedono import. Il ricevitore non deve essere `null`. Hanno sostituito la classe `onion.Maps`: vedi [Migrazione a 1.0](../migration/pre-1.0.md).

<!-- en: 325e0125f8 -->
### Costruzione

```onion
val m: Map[String, Int] = ["a": 1, "b": 2]   // a LinkedHashMap: insertion order, mutable
val empty: Map[String, Int] = [:]            // empty, mutable
```

<!-- en: 0877de1944 -->
### Accesso

| Chiamata | Risultato |
|------|--------|
| `m.getOrElse("x") { compute() }` | il valore della chiave; il blocco si esegue solo quando la chiave è assente |
| `m.getOrPut("x") { make() }` | il valore della chiave; quando non c'è, il blocco si esegue e il suo risultato viene conservato. Il blocco può usare la mappa stessa, come fa una memoizzazione ricorsiva |
| `m.keys()` | le chiavi come `List`, in ordine; un'istantanea, separata dalla mappa |
| `m.toList()` | le voci come `List[Map.Entry[K, V]]`, in ordine |
| `m.getOrDefault("x", 0)` | metodo proprio di `java.util.Map` |
| `m.values()` | metodo proprio di `java.util.Map`: una vista viva della mappa, non un'istantanea |

<!-- en: 0dba842083 -->
### Trasformazione

Una mappa risultante conserva l'ordine di iterazione del ricevitore.

```onion
m.mapValues((v: Int) -> v * 2)                 // same keys, new values; mutable
m.mapKeys((k: String) -> k.toUpperCase())      // new keys; mutable. Equal new keys: the later entry wins
m.filter((k: String, v: Int) -> v > 0)         // the accepted entries; mutable
m.filterKeys((k: String) -> k.startsWith("a")) // by key; mutable
m.filterValues((v: Int) -> v > 0)              // by value; mutable
m.invert()                                     // keys and values swapped; mutable
m.sortedByKey()                                // in the order of the keys; mutable
m.mapMap((e) -> new AbstractMap.SimpleEntry[Int, String](e.getValue(), e.getKey()))   // a new Map of what f makes of each entry; mutable
m.map((k: String, v: Int) -> k + "=" + v)      // one value per entry, as a mutable List
m.toList((k: String, v: Int) -> k + "=" + v)   // the same as map
m.forEach((k: String, v: Int) -> println(k))   // java.util.Map's own method
```

Una lambda finale non richiede i tipi dei parametri: `m.map { k, v -> k + "=" + v }`.

<!-- en: dd34263ba5 -->
### Interrogazione

```onion
m.count((k: String, v: Int) -> v > 0)          // how many entries are accepted
m.anyEntry((k: String, v: Int) -> v < 0)       // true if at least one is accepted
m.allEntries((k: String, v: Int) -> v >= 0)    // true if every one is accepted (true when empty)
m.any((k: String, v: Int) -> v < 0)            // `any`, `all` and `none`, as on a list
m.all((k: String, v: Int) -> v >= 0)
m.none((k: String, v: Int) -> v < 0)
m.contains("a")                                // true if the map has the key; also `"a" in m`
```

<!-- en: a02ae82f24 -->
### Costruire da liste

```onion
xs.groupBy((x: Item) -> x.category())   // Map[K, List[Item]]; the map and its lists are mutable
xs.countBy((x: Item) -> x.category())   // Map[K, Int] of frequencies; mutable
xs.addFirst(item)                       // these four change xs itself
xs.addLast(item)
xs.removeFirst()                        // gives the element; NoSuchElementException when xs is empty
xs.removeLast()
xs.getOrNull(9)                         // null outside the list, where xs[9] throws
foreach i in xs.indices() { ... }       // the positions, 0..<xs.size
xs.lastIndex()                          // the last position; -1 for an empty list
```

Le chiavi compaiono nell'ordine in cui si incontrano la prima volta. Entrambi funzionano anche su un array.

<!-- en: 52e528e4fd -->
### Combinazione

Ciascuno restituisce una nuova mappa modificabile e lascia invariato il ricevitore.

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

`m.merge(key, value, f)` con tre argomenti è il metodo proprio di `java.util.Map`, che modifica `m`.

---

<!-- en: a59d3c15c1 -->
## Metodi di Set

I metodi che un `Set` ha oltre a quelli di `java.util.Set`. Sono scritti in Onion, nel prelude, e non richiedono import. Il ricevitore non deve essere `null`. Hanno sostituito la classe `onion.Sets`: vedi [Migrazione a 1.0](../migration/pre-1.0.md).

<!-- en: 6b62b8521f -->
### Costruzione

```onion
val a = Set::of(1, 2, 3)               // unmodifiable (java.util.Set)
val b = new HashSet[Int]()             // empty, mutable
val c = [1, 1, 2, 3].toSet()           // distinct, first-seen order, mutable
a.toList()                             // back to a List: mutable, iteration order
```

<!-- en: e01a39acf5 -->
### Algebra degli insiemi

Un insieme risultante conserva l'ordine di iterazione del ricevitore.

| Chiamata | Risultato |
|------|--------|
| `a.union(b)`, `a + b`, `a.plus(b)` | ogni elemento dell'uno o dell'altro insieme; modificabile |
| `a.intersection(b)` | gli elementi presenti in entrambi; modificabile |
| `a.difference(b)`, `a - b`, `a.minus(b)` | gli elementi di `a` che non sono in `b`; modificabile |
| `a.symmetricDifference(b)` | gli elementi presenti in uno solo dei due; modificabile |
| `a.isSubsetOf(b)` | `true` se ogni elemento di `a` è in `b` |
| `a.isSupersetOf(b)` | `true` se ogni elemento di `b` è in `a` |
| `a.isDisjoint(b)` | `true` se i due non hanno elementi in comune |
| `a.containsAll(b)` | metodo proprio di `java.util.Set`; lancia `NullPointerException` per un argomento `null` |

<!-- en: ba79cbbc59 -->
### Operazioni funzionali

```onion
a.map((x: Int) -> x * 2)               // Set of the distinct results; mutable
a.filter((x: Int) -> x > 1)            // Set of the accepted elements; mutable
a.count((x: Int) -> x > 1)             // how many elements are accepted
a.any((x: Int) -> x > 2)               // true if at least one is accepted
a.all((x: Int) -> x > 0)               // true if every one is accepted (true when empty)
a.find((x: Int) -> x > 2)              // the first accepted element, or null
a.forEach((x: Int) -> println(x))      // java.lang.Iterable's own method
```

`map` e `filter` raccolgono in un `LinkedHashSet`, quindi il risultato conserva l'ordine in cui gli elementi sono stati prodotti la prima volta.

---

<!-- en: 24a9b9c84c -->
## Prossimi passi

- [Specifica del linguaggio](specification.md) - La specifica formale del linguaggio
- [Architettura del compilatore](compiler-architecture.md) - L'interno del compilatore
- [Interoperabilità con Java](../guide/java-interop.md) - Usare le librerie Java
