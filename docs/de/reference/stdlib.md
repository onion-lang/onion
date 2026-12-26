<!-- en: 1e31a587ce -->
# Standardbibliothek

Die Standardbibliothek von Onion besteht aus eingebauten Modulen und Interfaces für häufige Aufgaben.

<!-- en: 614d36526c -->
## Die Module im Überblick

| Bereich | Module |
|------|---------|
| **Ein-/Ausgabe und System** | `IO` (Konsole), `Terminal` (Fragen, Farben, Fortschritt), `Files` (Dateien und Pfade), `FileResource` (das Literal `file"…"`), `Resources` (die Literale `file"…"`/`http"…"`/`re"…"` als gewöhnliche Funktionen), `System`, `Proc` (Unterprozesse), `Args` (Kommandozeile), `Cli` (Laufzeitunterstützung der automatischen CLI) |
| **Netzwerk** | `Http` (HTTP-Client), `Url` (Adressen, Teil für Teil), `HttpResource` (das Literal `http"…"`), `Net` (TCP-Sockets), `Server` (HTTP-Server), `WebApi` (typisierte JSON-API für eine Single-Page-Anwendung), `Sessions` (wer angemeldet ist), `RateLimit` (wie oft etwas versucht werden darf) |
| **Datenspeicher** | `Db` (SQL über JDBC) |
| **Archive** | `Archive` (zip, gzip) |
| **Nebenläufigkeit** | `Future`, `Concurrent` (Pools, wiederholte Arbeit, Zähler, Sperren, Kanäle) |
| **Collections** | [Methoden der Collections](#collection-methods) (map/filter/fold, chunked/windowed, sumBy/maxBy), [Methoden von `Iterable`](#iterable-methods), [Methoden von `Map`](#map-methods), [Methoden von `Set`](#set-methods), `Range` (der Typ der Literale `a..b`/`a..<b`), [`Lazy`](#lazy) (ein Wert nach dem anderen), `Pair` (zwei Werte mit je eigenem Typ) |
| **Text** | `Strings` (Groß-/Kleinschreibung, Teilen, Auffüllen, Einlesen), `Text` (Umbruch/Einrückung/Tabelle), `Regex` |
| **Zahlen** | [Methoden der Zahlen](#number-methods) (`n.abs()`, `d.round(2)`), `Math`, `OnionMath` (Hyperbelfunktionen, `clamp`, `hypot`), `Stats` (Summe/Durchschnitt/Median/Standardabweichung), `Format` (Tausendertrennung, Bytes, Zeitdauern) |
| **Datenformate** | `Json`, `Yaml`, `Toml`, `Xml`, `Csv`, `Config` (Konfiguration über Pfade mit Punkten) |
| **Kodierung** | `Codec` (base64/hex/url), `Hash` (md5/sha256/…) |
| **Funktional** | `Option`, `Result`, `Future`, `Outcome` + `Defect` (externe Daten lesen) |
| **Positionen** | `Origin` (woher ein Wert in dem Text stammt, aus dem er gelesen wurde) |
| **Grenzen** | `Shape` + `Shapes` (Text <-> typisierter Wert), `Scalars`, `Lossless` + `Residue` (eine Linse über einem verlustfreien Shape, die den Text beim Zurückschreiben erhält) |
| **Datum und Zufall** | `DateTime`, `Rand` (choice/shuffle/sample/uuid) |
| **Testen und Zeitmessung** | `Assert`, `Timing` |
| **Protokollierung** | `Log` (Stufen, Zeiten, Text- oder JSON-Zeilen) |

Die meisten Funktionen lassen sich auch als Methoden verketten, nicht nur statisch als `Module::` aufrufen: Collections (`list.filter { ... }.map { ... }`, `m.mapValues { ... }`), Strings (`"s".capitalize()`), Hashing und Kodierung (`"pw".sha256()`, `"x".base64Encode()`), Textlayout (`text.wrap(40)`), Auswertungen über Zahlenlisten (`nums.sum()`, `nums.average()`) und Zahlenformatierung (`(1536L).bytes()`, `(21L).ordinal()`).

<!-- en: 2bafa4604c -->
## Modul IO

Ein- und Ausgabe auf der Konsole.

Ist die Standardeingabe eine Pipe oder eine Datei, wird sie auf jedem JDK als UTF-8 dekodiert; eine Windows-Konsole wird mit ihrer eigenen Codepage dekodiert (siehe [Zeichenkodierung der Konsole](../getting-started/installation.md#console-encoding-windows)).

<!-- en: 39ad26599b -->
### IO::println

Schreibt eine Zeile in die Standardausgabe:

```onion
IO::println("Hello, World!")
IO::println("Value: " + value)
IO::println()                          // an empty line
```

<!-- en: 7369e3ff67 -->
### IO::print

Schreibt ohne Zeilenumbruch:

```onion
IO::print("Enter name: ")
val name: String = IO::readln()
```

<!-- en: 25a8c9f1e5 -->
### IO::readln

Liest eine Zeile, die der Benutzer eingibt:

```onion
val name: String = IO::readln("What's your name? ")
IO::println("Hello, " + name)
```

`IO::input(prompt)` ist dieselbe Operation unter einem anderen Namen; `readln(prompt)` baut darauf auf:

```onion
val name: String = IO::input("What's your name? ")
```

<!-- en: 3b065dfa09 -->
### IO::readLine

Liest eine Zeile aus der Standardeingabe, am Ende der Eingabe `null`. `IO::readln()` (ohne Eingabeaufforderung) ist ein Alias dafür:

```onion
val line: String? = IO::readLine()
```

<!-- en: 2420f4df18 -->
### IO::readAll

Liest den ganzen Rest der Standardeingabe als einen String:

```onion
val everything: String = IO::readAll()
```

<!-- en: 996f79017c -->
### Formatierte Ausgabe

```onion
IO::printf("%s is %d\n", "age", 30)
val s: String = IO::format("%.2f", 3.14159)
```

<!-- en: 5370d55985 -->
### Fehlerausgabe (stderr)

```onion
IO::eprint("warning: ")
IO::eprintln("disk almost full")
IO::eprintf("failed after %d retries\n", 3)
```

<!-- en: fbb924f535 -->
### Typsichere Eingabe

Liest eine Zeile und wandelt sie in einen bestimmten Typ um; bei ungültiger Eingabe wird eine Ausnahme geworfen. Jede Funktion hat eine Überladung, die zuerst eine Eingabeaufforderung ausgibt:

```onion
val age: Int = IO::readInt("Age: ")
val price: Long = IO::readLong("Price: ")
val ratio: Double = IO::readDouble("Ratio: ")
val ok: Boolean = IO::readBoolean("Continue? ")  // accepts true/yes/1, false/no/0
```

<!-- en: 11de23a8dc -->
### Sichere Eingabe

Wie die Funktionen oben, geben aber `null` zurück, statt eine Ausnahme zu werfen, wenn die Eingabe ungültig oder zu Ende ist:

```onion
val n: Int? = IO::tryReadInt("N: ")
val d: Double? = IO::tryReadDouble("D: ")
val l: Long? = IO::tryReadLong("L: ")
```

<!-- en: 07a1cb0ca9 -->
### Zeilenweise Ein-/Ausgabe

```onion
val lines: List[String] = IO::readLines()  // reads until end of input
IO::eachLine { line -> IO::println(line) } // applies a callback to each remaining line
IO::printLines(["a", "b", "c"])            // one item per line
IO::printAll("a", "b", "c")                // varargs form of printLines
```

<!-- en: d34c4c4667 -->
### Hilfsfunktionen

```onion
IO::flush()    // flushes standard output
IO::newline()  // prints a blank line
IO::clear()    // clears the terminal screen (ANSI escape codes)
```

<!-- en: 47446c8cba -->
## Modul Terminal

Für einen Befehl, der mit der Person spricht, die ihn ausführt: Fragen, Farben und Fortschritt (`onion.Terminal`).

```onion
val name = Terminal::ask("Project name?", "demo")            // an empty answer is "demo"
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }   // Int; asks again until it is one
val plan = Terminal::choose("Which plan?", ["free", "pro"])  // by number or by text
if Terminal::confirm("Delete 3 files?", false) { println("deleted") }
val key = Terminal::password("API key?")                     // not shown while typing
```

| Frage | Ergibt |
|---|---|
| `Terminal::ask(q)` | einen nicht leeren Text |
| `Terminal::ask(q, preset)` | den Text oder `preset` |
| `Terminal::ask(q) { s -> ... }` | was der Block liefert. Bei `null` oder einer `IllegalArgumentException` wird erneut gefragt |
| `Terminal::confirm(q)`, `Terminal::confirm(q, preset)` | einen `Boolean`, aus `y`/`yes`/`n`/`no` |
| `Terminal::choose(q, choices)`, `Terminal::choose(q, choices) { c -> label }` | eine der Auswahlmöglichkeiten |
| `Terminal::password(q)` | den Text, wie er eingegeben wurde |

- Fragen und Fortschritt gehen auf die Standardfehlerausgabe, daher enthält `tool > out.txt` nur die Ergebnisse.
- Sie funktionieren auch aus einer Pipe: `yes | tool`. Endet die Eingabe, nimmt eine Frage mit vorgegebener Antwort diese. Die anderen werfen `UncheckedIOException`.
- `Terminal::isInteractive()` ist false, wenn die Eingabe oder die Ausgabe eine Pipe oder eine Datei ist.

<!-- en: 9351fd6a07 -->
### Farben

```onion
println(Terminal::green("ok") + " " + Terminal::bold("3 files") + " " + Terminal::gray("(1.2 s)"))
println(Text::table([[Terminal::red("failed"), "2"], [Terminal::green("passed"), "40"]]))   // columns still line up
```

- `Terminal::red`, `Terminal::green`, `Terminal::yellow`, `Terminal::blue`, `Terminal::magenta`, `Terminal::cyan`, `Terminal::gray`, `Terminal::bold`, `Terminal::dim`, `Terminal::underline` nehmen jeden Wert und liefern einen `String`.
- Sie färben nur in einem Terminal. `NO_COLOR=1` schaltet sie ab, `FORCE_COLOR=1` schaltet sie für eine Pipe ein.
- `Terminal::useColor(false)` ist für Ihre eigene Option `--no-color` gedacht; `Terminal::useColor(null)` richtet sich wieder nach der Umgebung. `Terminal::usesColor()` sagt, was gerade gilt.
- `Terminal::plain(text)` entfernt die Farben wieder.

<!-- en: 6a4e21f2b6 -->
### Fortschritt

```onion
val files = ["a.txt", "b.txt"]
Terminal::progress("Copying", files) { f -> Thread::sleep(10L) }

try (val bar = Terminal::progress("Fetching", files.size)) {
  files.parallelMap(8) { f -> bar.step(); f.length() }
  bar.println("all fetched")              // a line above the bar
}
```

`Terminal::progress` zeichnet einen Balken mit der verbleibenden Zeit. Ohne Terminal, etwa in der CI, zeichnet es nichts. Mehrere Threads dürfen `step()` oder `step(n)` aufrufen. `done()` ist der bisherige Stand.

<!-- en: 3ab4d7333a -->
## Modul System

Zugriff auf Systemoperationen über die Java-Klasse `System`.

<!-- en: 22479f92d5 -->
### System::out

Standardausgabestrom:

```onion
System::out.println("Direct system output")
System::out.print("No newline")
```

<!-- en: 0382e99349 -->
### System::in

Standardeingabestrom:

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

Liefert die aktuelle Zeit in Millisekunden:

```onion
val time: Long = System::currentTimeMillis()
IO::println("Current time: " + time)
```

<!-- en: 0aec2e9e43 -->
### System::getProperty

Liefert Systemeigenschaften:

```onion
val os: String = System::getProperty("os.name")
val user: String = System::getProperty("user.name")
val home: String = System::getProperty("user.home")
```

<!-- en: 9be5228b6f -->
### System::exit

Beendet das Programm:

```onion
System::exit(0)  // Success
System::exit(1)  // Error
```

<!-- en: 3574ea9dc5 -->
## Modul Math

Mathematische Operationen über die Java-Klasse `Math`.

<!-- en: b89dd99611 -->
### Math::random

Erzeugt eine Zufallszahl zwischen 0.0 und 1.0:

```onion
val r: Double = Math::random()
val randomInt: Int = (Math::random() * 100) as Int
```

<!-- en: 9f62a0c5e7 -->
### Math::sqrt

Quadratwurzel:

```onion
val result: Double = Math::sqrt(16.0)  // 4.0
```

<!-- en: 57f8e9631d -->
### Math::pow

Potenz:

```onion
val result: Double = Math::pow(2.0, 3.0)  // 8.0
```

<!-- en: 2829065d3a -->
### Math::abs

Absolutwert:

```onion
val abs1: Int = Math::abs(-10)     // 10
val abs2: Double = Math::abs(-3.14)  // 3.14
```

<!-- en: 26e83fdde1 -->
### Math::max / Math::min

Maximum und Minimum:

```onion
val max: Int = Math::max(10, 20)    // 20
val min: Int = Math::min(10, 20)    // 10
```

<!-- en: ba671f31a5 -->
### Math::floor / Math::ceil / Math::round

Rundungsfunktionen:

```onion
val floor: Double = Math::floor(3.7)  // 3.0
val ceil: Double = Math::ceil(3.2)    // 4.0
val round: Long = Math::round(3.5)    // 4
```

<!-- en: 6efee13ef6 -->
### Math::sin / Math::cos / Math::tan

Trigonometrische Funktionen (Bogenmaß):

```onion
val sine: Double = Math::sin(Math::PI / 2)    // 1.0
val cosine: Double = Math::cos(0.0)           // 1.0
val tangent: Double = Math::tan(Math::PI / 4) // 1.0
```

<!-- en: 8c5fb05fb7 -->
### Konstanten von Math

```onion
val pi: Double = Math::PI       // 3.14159...
val e: Double = Math::E         // 2.71828...
```

<!-- en: afc061556d -->
## Methoden der Zahlen {: #number-methods }

`Int`, `Long` und `Double` bieten die übliche Arithmetik als Methoden, sodass sie sich verketten lässt.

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

- `abs` und `pow` eines `Int` oder `Long` werfen `ArithmeticException`, wenn das Ergebnis nicht in den Typ passt.
- `min` und `max` zweier Typen liefern den breiteren: `5.max(2.5)` ist ein `Double`.
- `-3.abs()` ist `-(3.abs())`. Setzen Sie ein negatives Literal in Klammern.
- `toInt` und `toLong` verwerfen die Nachkommastellen und werfen `ArithmeticException`, wenn der Typ den Wert nicht aufnehmen kann. `(n as Int)` wirft nie: Es liefert den nächstliegenden oder den übergelaufenen Wert.
- Für Geldbeträge verwenden Sie `BigDecimal`: `round(2)` liefert weiterhin ein binäres `Double`.

<!-- en: dc00fb8fd5 -->
## Modul OnionMath

Ein numerisches Modul aus `onion.*`, verschieden vom `Math` des JDK: Hyperbelfunktionen, sicheres Runden und Begrenzen sowie ein zufälliges `Double`. Für ein zufälliges `Int` in einem Bereich verwenden Sie `Rand::nextInt(min, max)`. Es wird wie der Rest der Standardbibliothek standardmäßig importiert; ein ausdrücklicher Import ist nicht nötig.

<!-- en: c582da3262 -->
### OnionMath::sin / OnionMath::cos / OnionMath::tan / OnionMath::asin / OnionMath::acos / OnionMath::atan / OnionMath::atan2

Trigonometrische Funktionen und ihre Umkehrungen (Bogenmaß):

```onion
val sine: Double = OnionMath::sin(OnionMath::PI / 2)     // 1.0
val angle: Double = OnionMath::atan2(1.0, 1.0)           // pi/4
```

<!-- en: ffb5ceb401 -->
### OnionMath::sinh / OnionMath::cosh / OnionMath::tanh

Hyperbelfunktionen:

```onion
val h: Double = OnionMath::sinh(1.0)
```

<!-- en: 535e2ac67c -->
### OnionMath::exp / OnionMath::log / OnionMath::log10

Exponentialfunktion und Logarithmen:

```onion
val e2: Double = OnionMath::exp(1.0)     // e
val l: Double = OnionMath::log(OnionMath::E)   // 1.0
val l10: Double = OnionMath::log10(100.0)      // 2.0
```

<!-- en: 5daa5fdadd -->
### OnionMath::pow / OnionMath::sqrt / OnionMath::cbrt

Potenzen und Wurzeln:

```onion
val cube: Double = OnionMath::pow(2.0, 3.0)  // 8.0
val root: Double = OnionMath::sqrt(16.0)     // 4.0
val croot: Double = OnionMath::cbrt(27.0)    // 3.0
```

<!-- en: 823bd1e65e -->
### OnionMath::abs / OnionMath::absFloat / OnionMath::absInt / OnionMath::absLong

Absolutwert, je nach primitivem Typ:

```onion
val a1: Double = OnionMath::abs(-3.14)
val a2: Int = OnionMath::absInt(-10)      // 10
val a3: Long = OnionMath::absLong(-10L)   // 10
```

<!-- en: 49afda629a -->
### OnionMath::min / OnionMath::minInt / OnionMath::minLong / OnionMath::max / OnionMath::maxInt / OnionMath::maxLong

Minimum und Maximum, je nach primitivem Typ:

```onion
val lo: Int = OnionMath::minInt(10, 20)   // 10
val hi: Int = OnionMath::maxInt(10, 20)   // 20
```

<!-- en: b06231bf12 -->
### OnionMath::floor / OnionMath::ceil / OnionMath::round / OnionMath::roundFloat

Rundungsfunktionen:

```onion
val f: Double = OnionMath::floor(3.7)     // 3.0
val c: Double = OnionMath::ceil(3.2)      // 4.0
val r: Long = OnionMath::round(3.5)       // 4
val rf: Int = OnionMath::roundFloat(3.5f) // 4
```

<!-- en: 688d0a61ab -->
### OnionMath::random

Ein zufälliges `Double`, das die Effektprüfung als `Rand`-Effekt erfasst. Für ein zufälliges `Int` in einem Bereich verwenden Sie `Rand::nextInt(min, max)` (weiter unten); dessen `max` ist ausgeschlossen.

```onion
val r: Double = OnionMath::random()          // [0.0, 1.0)
val n: Int = Rand::nextInt(1, 11)            // 1 to 10
```

<!-- en: 09882c8a58 -->
### OnionMath::signum / OnionMath::signumFloat

Vorzeichen einer Zahl (`-1.0`, `0.0` oder `1.0`):

```onion
val s: Double = OnionMath::signum(-5.0)   // -1.0
```

<!-- en: d6ff0e3f1b -->
### OnionMath::toRadians / OnionMath::toDegrees

Umrechnung von Winkeleinheiten:

```onion
val rad: Double = OnionMath::toRadians(180.0)  // pi
val deg: Double = OnionMath::toDegrees(OnionMath::PI)  // 180.0
```

<!-- en: e6af130688 -->
### OnionMath::clamp / OnionMath::clampInt

Begrenzt einen Wert auf einen Bereich:

```onion
val c1: Double = OnionMath::clamp(15.0, 0.0, 10.0)  // 10.0
val c2: Int = OnionMath::clampInt(-5, 0, 10)        // 0
```

Vertauschte Grenzen (`min > max`) werfen `IllegalArgumentException`.

<!-- en: deff618c53 -->
### OnionMath::hypot

Hypotenuse ohne Über- oder Unterlauf bei den Zwischenwerten:

```onion
val h: Double = OnionMath::hypot(3.0, 4.0)  // 5.0
```

<!-- en: 7281490c57 -->
### Konstanten von OnionMath

```onion
val pi: Double = OnionMath::PI  // 3.14159...
val e: Double = OnionMath::E    // 2.71828...
```

<!-- en: 8828aa5fd1 -->
## Origin

Eine Stelle in einem Text (`onion.Origin`), damit ein Fehler sagen kann, wo er liegt.

- `source` ist ein beliebiger Text: ein Dateipfad, eine URL, `"<stdin>"`.
- Zeilen und Spalten beginnen bei 1. Die Spalte `0` bedeutet, dass nur die Zeile bekannt ist.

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

- `at(source, line, column)`: ein Zeichen
- `atLine(source, line)`: eine Zeile, ohne Spalte
- `spanning(source, line, column, span)`: `span` Zeichen

<!-- en: bbffcf46bf -->
### origin.onLine / origin.inSource

Ein zeilenweise gelesener Text ergibt Stellen innerhalb einer Zeile. `onLine` gibt ihnen ihre Zeile im ganzen Text, `inSource` eine andere Quelle.

```onion
Origin::at("log.txt", 1, 3).onLine(40).describe()   // log.txt:40:3
```

<!-- en: e36b7dfd41 -->
### origin.describe

Ergibt `file:line:column`, oder `file:line`, wenn nur die Zeile bekannt ist. Editoren können dorthin springen. `toString` ergibt dasselbe.

<!-- en: 5cbb1dbc18 -->
## Pair

`onion.Pair[A, B]` ist ein Record aus zwei Werten mit je eigenem Typ: `record Pair[A, B](first: A, second: B)`. `xs.zip(ys)` liefert eine Liste davon.

```onion
def minMax(xs: List[Int]): Pair[Int, Int] = new Pair(xs.min(), xs.max())

val (low, high) = minMax([3, 1, 2])
println(high - low)                              // 2

foreach (name, age) in ["Ann", "Bob"].zip([30, 25]) {
  println(name + " " + (age + 1))                // Ann 31, Bob 26
}
```

Haben die beiden Werte eine eigene Bedeutung, deklarieren Sie einen Record, der sie benennt.

<!-- en: 0c293c152f -->
## Outcome und Defect

Was das Lesen externer Daten ergibt: einen Wert oder **alle** Gründe, warum er nicht gelesen werden konnte. Ein `Outcome[T]` ist der Wert oder eine Liste von `Defect` (Defekten); `isOk()` und `isBad()` sagen, was davon.

Ein `Defect` sagt drei Dinge:

- wo im Text: `origin()`, wenn `hasOrigin()` true ist
- wo im Wert: `path()`
- was erwartet und was gefunden wurde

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
### Warum nicht Result?

Ein `Result` hält beim ersten Fehler an. Sind drei Felder eines Records falsch, meldet `zip` von `Outcome` alle drei:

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

`bind` hält beim ersten Fehler an, da der nächste Schritt den Wert brauchen kann. `do[Outcome]` verwendet `bind`.

<!-- en: f3f7dd11e0 -->
### Viele Werte lesen

`all` ergibt alle Werte oder alle Defekte. Wenn die guten Werte für sich nützlich sind, wie in einer Logdatei, verwenden Sie `values` und `defects`:

```onion
val os: List[Outcome[JInteger]] =
  [Outcome::ok(1), Outcome::bad(Defect::of("a", "Int", "x")), Outcome::ok(3)]

println(Outcome::values(os).size)    // 2
println(Outcome::defects(os).size)   // 1
println(Outcome::all(os).isOk())     // false
```

<!-- en: d53554cffa -->
### Verschachteltes oder zeilenweises Lesen verorten

`under` setzt ein Präfix vor den Pfad jedes Defekts. `onLine` gibt einer Stelle in einer Zeile ihre Zeile im ganzen Text.

```onion
o.under("address")     // "city" becomes "address.city"
o.onLine(40)           // a defect at line 1 of a fragment becomes line 40 of the file
```

<!-- en: de35329e5b -->
## Shape

Wie ein Text und ein typisierter Wert einander entsprechen (`onion.Shape`). Ein `Shape[T]` liest einen Text als `T`, und die meisten Shapes schreiben ihn auch wieder. Der [Leitfaden](../guide/shapes.md) beginnt ganz von vorn.

```onion
import { onion.Shape; onion.Shapes; onion.Outcome; }

val r = pointShape.parse("3,4")
if r.isOk() { println(r.get()) }
println(pointShape.print(pt))
```

<!-- en: 4846e113ac -->
### Zwei Gesetze, absichtlich getrennt

```
L1  round-trip      parse(print(v)) == Ok(v)     guaranteed wherever print exists
L2  normalization   print(parse(t)) == t         false in general
```

Das zweite Gesetz gilt oft nicht: `"007"` ist ein gültiger `Int`, wird aber als `"7"` geschrieben. Ein Shape, der beide erfüllt, ist *verlustfrei*.

<!-- en: 2979458d6c -->
### canPrint

Sagt, ob `print` funktioniert. Ein regulärer Ausdruck mit `\s+` zwischen den Gruppen kann nur lesen, weil es viele Arten gibt, den Leerraum zu schreiben.

<!-- en: 4a5b67dfc0 -->
### printable

`printable(v)` sagt, ob der Shape `v` so schreiben kann, dass es gleich zurückgelesen wird. Standardmäßig geht das mit jedem Wert. Überschreiben Sie es, wenn es mit manchen nicht geht, etwa mit einem Namen, der länger als seine Spalte ist.

Der Build probiert Beispielwerte aus, die `printable` annimmt. Wird einer nicht gleich zurückgelesen, ist das **E0114**.

<!-- en: 9ea621455a -->
### describe

`describe()` sagt, was der Shape liest, etwa `re"\d+-\d+"`. Fehlermeldungen nennen ihn so.

<!-- en: 9fab0260a2 -->
### Fehler der Komponenten sammeln sich an

Wer zwei `Int`-Komponenten aus `"abc,def"` liest, bekommt **zwei** Defekte gemeldet, nicht nur den ersten.

<!-- en: 4ec23a3029 -->
### Verlustfreie Shapes und Linsen

Ein verlustfreier Shape ändert einen Wert in einer Datei und lässt jedes andere Byte, wie es ist. `isLossless()` sagt, ob ein Shape einer ist.

```onion
val r   = file"app.conf".readLossless(configShape).get()
val out = r.edit { v -> v.copy(port = 9090) }.render()
// diff app.conf out  ->  one changed line
```

| Aufruf | Ergibt |
|---|---|
| `shape.parseLossless(text)` | Einen `Lossless[T]`: den Wert und das `Residue` um ihn herum (Kommentare, Leerraum, Reihenfolge der Schlüssel) |
| `r.value()`, `r.residue()` | Die zwei Teile |
| `r.withValue(v)`, `r.edit { v -> ... }` | Dasselbe mit einem anderen Wert |
| `r.render()` | Wieder den Text. Nur was Sie geändert haben, wird neu geschrieben |
| `shape.printLossless(value, residue)` | Den Text aus diesen beiden. Das Residue muss vom selben Shape stammen |

Auch eine Byte-Reihenfolge-Markierung (BOM) am Anfang einer Datei bleibt erhalten.

`Shapes::config` und `Shapes::yaml` erzeugen die verlustfreien Shapes hinter `shape name = config` und `shape name = yaml`. `Shapes::regex` und `Shapes::json` erzeugen die hinter `shape name = re"..."` und `shape name = json`.

Ein `config`-Text hat ein `key = value` pro Zeile:

- Das erste `=` teilt die Zeile. Der Leerraum darum ist frei, und eine leere Zeile wird ignoriert.
- Eine Zeile, die mit `#` beginnt, ist ein Kommentar. Nach einem Wert gibt es keinen Kommentar: `host = a.com  # main` liest `host` als `"a.com  # main"`.
- Leerzeichen an den Enden eines Werts werden entfernt. Doppelte Anführungszeichen erhalten sie: `name = "  padded  "`. Darin sind nur `\"` und `\\` Escapes, `\n` bleibt also zwei Zeichen.
- `print` setzt einen Text nur dann in Anführungszeichen, wenn er Leerzeichen an den Enden hat oder mit `"` beginnt.
- Ein Wert in Anführungszeichen, dem das schließende `"` fehlt oder der ein einzelnes `"` enthält, ist ein `Defect`.

<!-- en: 20c2177991 -->
### Strukturiertes JSON und JSON Schema

Eine Komponente eines json-Shapes kann sein:

- ein Skalar, ein Enum, ein Wert aus `java.time`, `BigDecimal`, `BigInteger`, `UUID` oder `URI`
- ein Record, der einen json-Shape deklariert
- eine `List[T]` oder `Map[String, T]` davon
- ein `T?` von alledem: Der Schlüssel darf fehlen oder `null` sein

Ein Defekt im Inneren trägt seinen Pfad, etwa `actions[2].owner`.

`jsonSchema()` ergibt das JSON Schema eines json-Shapes als Text. Es eignet sich für die strukturierte Ausgabe eines LLM: Die Objekte sind geschlossen, und `required` nennt jede Komponente, die nicht `T?` ist und keinen Standardwert hat.

```onion
val schema = Json::parse(summaryShape.jsonSchema())   // embed in a request body
```

- `hasJsonSchema()` ist nur bei json-Shapes true. Bei jedem anderen wirft `jsonSchema()` eine `UnsupportedOperationException`.
- `shape.describe("owner", "Who does it")` fügt dem Schema die Beschreibung einer Komponente hinzu. Ein Name, den der Shape nicht hat, ist eine `IllegalArgumentException`.
- `Shapes::ofClass(type)` ergibt den Shape, den eine Klasse deklariert, oder den eingebauten eines Enums, eines Datums und dergleichen.
- `Shapes::json(names, tags, nested, build, explode)` baut einen Shape ohne Record. Der Compiler verwendet es.

<!-- en: 5e3c5fd15e -->
### Kombinatoren

| Aufruf | Ergibt |
|---|---|
| `shape.eachLine(text)` | Ein `Outcome[T]` pro Zeile, gut oder schlecht. `Outcome::values` und `Outcome::defects` trennen sie |
| `shape.lines()` | Ein `Shape[List[T]]` mit einem Wert pro Zeile; eine schlechte Zeile lässt ihn scheitern |
| `shape.sepBy(separator)` | Ein `Shape[List[T]]` von Werten zwischen Trennzeichen; ein schlechter Wert lässt ihn scheitern |
| `shape.list()` | Ein `Shape[List[T]]` eines JSON-Arrays, nur für json-Shapes |
| `shape.xmap(forward, backward)` | Ein Shape eines anderen Typs, durch je eine Funktion in jede Richtung |
| `shape.orElse(other)` | Liest mit `other`, wenn dieser scheitert, und schreibt mit diesem |

<!-- en: adffaadfc7 -->
## Modul Scalars

Liest Zahlen und Wahrheitswerte streng (`onion.Scalars`). Die Parser, die Onion für `from re"..."` und `shape` ableitet, verwenden es.

<!-- en: 84b77bd3ee -->
### Warum nicht `Boolean::parseBoolean`?

`Boolean::parseBoolean` macht aus allem, was nicht `"true"` ist, `false`, auch aus `"yes"` und `"1"`. `Scalars::toBoolean` wirft stattdessen eine Ausnahme:

```onion
Scalars::toBoolean("TRUE")     // true
Scalars::toBoolean("false")    // false
Scalars::toBoolean("yes")      // throws IllegalArgumentException
Scalars::isBoolean("yes")      // false -- check before you call toBoolean
```

<!-- en: 4fe91e5b29 -->
### Scalars::read

Liest einen Text als den Typ, den ein Tag nennt: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short` oder `Byte`. Ein schlechter Text ergibt einen `Defect`, keine Ausnahme:

```onion
import { onion.Scalars; onion.Outcome; }

val port: Outcome[Object] = Scalars::read("Int", "8080", null, "port")
println(port.get())                                    // 8080

val bad: Outcome[Object] = Scalars::read("Int", "http", null, "port")
println(bad.defects().get(0).describe())                // port: expected Int, found http
```

Das dritte Argument ist der `Origin` des Textes oder `null`. Das vierte ist der Pfad, den der Defekt nennt.

<!-- en: 276dbd6898 -->
### Scalars::coerce

Dasselbe für einen schon gelesenen Wert, etwa aus `Json` oder `Yaml`. Ein Wert anderer Art ist ein Defekt:

```onion
Scalars::coerce("Int", 8080, null, "port")        // Outcome::ok(8080)
Scalars::coerce("Int", "8080", null, "port")      // Outcome::ok(8080) -- numeric string still parses
Scalars::coerce("Int", [1, 2], null, "port")      // a defect: expected Int, found an array
```

<!-- en: fb4e7c0cc6 -->
### Scalars::isStrictDecimal und Scalars::integral

Die zwei Prüfungen, auf denen `read` und `coerce` beruhen.

```onion
Scalars::isStrictDecimal("1.5e3")   // true: sign, digits, fraction, exponent
Scalars::isStrictDecimal("NaN")     // false, like "Infinity", "1.5f" and "0x1p3"
Scalars::integral(42, 0L, 255L)     // 42
Scalars::integral(42.5, 0L, 255L)   // null: not a whole number
Scalars::integral(300, 0L, 255L)    // null: outside the range
```

- `isStrictDecimal(text)`: true bei einer einfachen Dezimalzahl oder einer in wissenschaftlicher Schreibweise. `null` ergibt false.
- `integral(n, min, max)`: `n` als `Long`, wenn es eine ganze Zahl in `[min, max]` ist, sonst `null`. Eine Zahl wird nie durch Überlauf oder Abschneiden zu einer anderen.

<!-- en: 799dd66e80 -->
## Funktionsinterfaces

Eingebaute Funktionstypen für Lambdas und Closures. Man schreibt sie mit Pfeilen: `Int -> Int`, `(Int, Int) -> Int`, `() -> Int` und `(Int -> Int)?` für einen, der null sein darf. Java sieht sie als die Interfaces `onion.Function0` bis `Function10`. Einen Wert rufen Sie mit `f(args)` auf, kurz für `f.call(args)`.

<!-- en: 4f105d636d -->
### Function0

Funktion ohne Parameter:

```onion
val func: () -> Int = () -> { return 42; }
val result: Int = func()
```

<!-- en: c262a3065c -->
### Function1

Funktion mit einem Parameter:

```onion
val double: Int -> Int = (x: Int) -> { return x * 2; }
val result: Int = double(5)
```

<!-- en: cfe8a39d0b -->
### Function2

Funktion mit zwei Parametern:

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val result: Int = add(3, 7)
```

<!-- en: ca6227d2c9 -->
### Function3 bis Function10

Funktionen mit 3 bis 10 Parametern folgen demselben Muster.

<!-- en: 774910e20e -->
## Wrapper-Klassen

Javas Klassen für die primitiven Typen, unter Namen, die mit `J` beginnen.

<!-- en: 59ee7071bd -->
### JInteger

Operationen mit Integer:

```onion
val i: Int = JInteger::parseInt("42")
val s: String = JInteger::toString(42)
val max: Int = JInteger::MAX_VALUE
val min: Int = JInteger::MIN_VALUE
```

<!-- en: 2b119dbffa -->
### JLong

Operationen mit Long:

```onion
val l: Long = JLong::parseLong("1234567890")
val s: String = JLong::toString(1234567890L)
```

<!-- en: 0ac454b1e9 -->
### JDouble

Operationen mit Double:

```onion
val d: Double = JDouble::parseDouble("3.14")
val s: String = JDouble::toString(3.14)
```

<!-- en: 99c111638e -->
### JBoolean

Operationen mit Boolean:

```onion
val b: Boolean = JBoolean::parseBoolean("true")
val s: String = JBoolean::toString(true)
```

<!-- en: 019b45d330 -->
## Häufige Java-Klassen

Oft verwendete Klassen aus der Standardbibliothek von Java.

<!-- en: cd55abbab6 -->
### String

String-Operationen (ohne Import verfügbar):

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

Strings effizient aufbauen:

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

Dynamische Arrays:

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

Maps von Schlüsseln auf Werte:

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

Dateioperationen:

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

Text lesen:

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

Text schreiben:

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

Der Laufzeittyp hinter den Bereichsliteralen `a..b` (mit Ende) und `a..<b` (ohne Ende), `onion.Range`. Er ist ein `Iterable[Int]`, funktioniert also direkt in `foreach` und mit den [Methoden von `Iterable`](#iterable-methods), und hat dazu einige eigene Member:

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
### Bereiche anderer Werte

Grenzen, die nicht beide `Int` sind, ergeben eine Klasse von `onion.Interval`:

| Geschrieben | Typ | In `foreach` |
|---|---|---|
| `1L..n` (ein `Int` neben einem `Long` wird erweitert) | `Interval.Longs` | ja |
| `'a'..'z'` | `Interval.Chars` | ja |
| `from..to`, zwei `LocalDate` | `Interval.Days` | ja, Tag für Tag |
| `0.0..<1.0` | `Interval.Doubles` | nein |
| zwei Werte eines beliebigen anderen `Comparable` | `Interval[T]` | nein |

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 01-31, 02-01
(from..<from.plusDays(15)).step(7)      // once a week: a List of 01-30, 02-06, 02-13
(from..<from.plusDays(15)).size         // 15
0.5 in 0.0..<1.0                        // true
"m" in "a".."n"                         // true: any Comparable
```

- Alle haben `start()`, `end()`, `isInclusive()`, `isEmpty()` und `contains(x)`, das `in` aufruft.
- Diejenigen, die `foreach` annimmt, haben außerdem `size`, `step(n)` und die Methoden weiter unten.
- Grenzen ohne Ordnung untereinander, etwa `1.."x"`, sind E0000.
- Der Compiler ruft dafür `Interval::longs`, `Interval::doubles`, `Interval::chars`, `Interval::days` und `Interval::of` auf. `Interval::of(a, b, true)` ist `a..b`, und `false` lässt das Ende weg.

<!-- en: a485820ff8 -->
## Lazy

`xs.lazy` liefert die Werte eines beliebigen `Iterable` einzeln, sobald etwas nach dem nächsten fragt (`onion.Lazy`). Verwenden Sie es, wenn ein Schritt langsam ist, wenn es viele Werte gibt oder wenn sie kein Ende haben:

```onion
val hit = (1..1000).lazy.map { id -> id * id }.find { n -> n > 50 }   // 64, after 8 steps
Lazy::iterate(1) { n -> n * 2 }.takeWhile { n -> n < 100 }.toList     // [1, 2, 4, 8, 16, 32, 64]
val fib = Lazy::iterate(new Pair(0, 1)) { (a, b) -> new Pair(b, a + b) }.map { (a, _) -> a }
fib.take(6).toList                                                    // [0, 1, 1, 2, 3, 5]

var page = 0
val rows = Lazy::generate { page++; if page > 3 { null } else { [page, page * 10] } }.flatMap { p -> p }
rows.toList                                                           // [1, 10, 2, 20, 3, 30]
```

- Schritte, die ein weiteres `Lazy` liefern und noch keine Arbeit tun: `map`, `filter`, `filterNot`, `mapNotNull`, `flatMap`, `take`, `drop`, `takeWhile`, `dropWhile`, `distinct`, `chunked`, `zip`, `onEach`.
- `foreach` und jede andere Methode eines `Iterable` erledigen die Arbeit, jedes Mal von vorn. `toList` hebt das Ergebnis auf.
- `Lazy::iterate(first) { x -> next }` hat kein Ende. `Lazy::generate { ... }` endet beim ersten `null`. `Lazy::of(xs)` ist `xs.lazy`.
- Verlangen Sie von einem ohne Ende nur, was eine Antwort hat: `take(n)`, `find`, `first`, `any`. `toList` oder `sum` würden nie zurückkehren.

<!-- en: cd2c65da63 -->
## Methoden von Iterable

Die Methoden, die jedes `Iterable` hat: ein Bereich, ein `Deque`, `m.values()`, eine `List`, ein `Set`. Sie sind im Prelude in Onion geschrieben und brauchen keinen Import. Der Empfänger darf nicht `null` sein. Sie haben die Klasse `onion.Iterables` ersetzt: siehe [Umstieg auf 1.0](../migration/pre-1.0.md).

```onion
val r = 1..5
r.toList()                                  // [1, 2, 3, 4, 5]; a new mutable List
r.map((x: Int) -> x * 2)                    // [2, 4, 6, 8, 10]; a new mutable List
r.filter((x: Int) -> x % 2 == 0)            // [2, 4]; a new mutable List
r.foldl(0, (acc: Int, x: Int) -> acc + x)   // 15; the start value when there are no elements
r.exists((x: Int) -> x > 4)                 // true if at least one element is accepted
r.forAll((x: Int) -> x > 0)                 // true if every element is accepted (true when empty)
```

- `foldl` geht von links nach rechts: `f(f(f(init, x1), x2), x3)`.
- `exists` und `forAll` halten beim ersten Element an, das die Antwort entscheidet.
- Ein Prädikat, das `null` zurückgibt, zählt in `filter`, `exists` und `forAll` als `false`.
- Ein nachgestelltes Lambda geht auch: `r.map { x -> x * 2 }`, `r.foldl(0) { acc, x -> acc + x }`.

<!-- en: 02b1369ce9 -->
### Gruppieren, Sortieren und der Rest

Diese tun dasselbe wie die gleichnamige Methode von `List`. Der Empfänger bleibt, wie er ist.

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

`maxBy`, `minBy`, `find`, `first`, `last` und `reduce` geben hier `T?` zurück: null, wenn es kein solches Element gibt. `take`, `takeWhile` und `first` lesen nicht weiter als nötig.

Elemente mit einer natürlichen Ordnung lassen sich sortieren, und Zahlen haben einen Durchschnitt. Ohne Elemente werfen `min` und `max` `NoSuchElementException`, und `average` ist `0.0`:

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

Elemente, die null sein können, und Zeilen einer Tabelle:

```onion
val found: List[Int?] = [1, null, 3]
val known: List[Int] = found.filterNotNull()    // [1, 3]
[[1, 2], [3, 4]].transpose()                    // [[1, 3], [2, 4]]; rows of different lengths throw
```

<!-- en: 649832d2be -->
### `map`, `filter` und `toList` auf einer List oder einem Set

`List` und `Set` haben ein eigenes `map`, `filter` oder `toList`. Welches ein Aufruf erreicht, hängt vom deklarierten Typ des Empfängers ab:

| Deklarierter Typ | `map`, `filter` | `toList` |
|---------------|-----------------|----------|
| `Set`, `HashSet`, `TreeSet` oder eine andere Set-Klasse | ein neues `Set` | eine neue `List` |
| Alles andere: `List`, `ArrayList`, `Range`, `ArrayDeque`, `Iterable`, ... | eine neue `List` | eine neue `List` |

<!-- en: e20263a5ab -->
### Eine Collection-Methode gibt eine neue, veränderbare Collection zurück

Das gilt für jede Collection-Methode, die auf einem Wert aufgerufen wird: `xs.take(2)`, `m.keys()`, `s.union(t)`. Der Empfänger ändert sich nie. Auch verschachtelte Ergebnisse (`groupBy`, `partition`, `zip`, `chunked`) sind neu und veränderbar.

```onion
val xs: List[Int] = [1, 2, 3]
val ys = xs.map { x -> x * 2 }
ys.add(8)                           // ys is [2, 4, 6, 8]; xs is unchanged
```

- **Javas eigene unveränderliche Fabrikmethoden sind die Ausnahme.** Was sie zurückgeben, lässt sich nicht ändern.
- **Für ein schreibgeschütztes Ergebnis** verpacken Sie es: `java.util.Collections::unmodifiableList(xs.take(2))`.

`exists`, `forAll` und `foldl` sind für jeden Empfänger gleich.

<!-- en: d371f72d27 -->
### `fold`, `reduce` und `foldl` beginnen mit Ihrem Wert

Das Ergebnis von `xs.fold(init, f)`, `xs.reduce(init, f)` und `foldl` ist der Startwert oder ein Wert, den `f` zurückgab. Ist der Startwert ein primitiver Wert ungleich null und gibt das Lambda nur primitive Werte zurück, ist das Ergebnis nicht null, und die Zuweisung an ein `Int` ergibt kein `[W0015]`:

```onion
val total: Int = xs.fold(0) { a, b -> a + b }        // no warning
val t: Int = keys.fold(0) { a, k -> m.get(k) }      // [W0015]: Map.get can return null
```

Ein Lambda, das `null` zurückgibt, erhält weiterhin `[W0012]`, und ein nullable Startwert (`Int?`) ist weiterhin `E0070`. `[W0015]` bleibt für ein Lambda, das einen Java-Wert wie `m.get(k)` zurückgibt, für einen Funktionswert, der kein Lambda ist, und für andere generische statische Methoden wie `Objects::requireNonNullElse`.

<!-- en: d9ec230867 -->
### Eine List sortieren

```onion
val xs: List[Int] = [3, 1, 2]
xs.sort()                             // [1, 2, 3]; a new mutable List, xs is unchanged
xs.sort((a, b) -> b - a)              // xs is now [3, 2, 1]: java.util.List's own method, in place
val ys = xs.sort((a, b) -> a - b)     // [E0000]: that method returns void
```

- `xs.sort()` verwendet die natürliche Ordnung der Elemente. Sie müssen `Comparable` sein: `[new Object()].sort()` ist ein Kompilierfehler.
- Für eine nach einem Schlüssel sortierte Kopie verwenden Sie `xs.sortedBy { x -> key }`.

<!-- en: 6106aa0628 -->
## Modul Option

Bereitgestellt von `onion.Option`.

- `Option::some(value)` / `Option::none()` / `Option::of(value)`
- `opt.isDefined()` / `opt.isEmpty()` / `opt.get()`: `get()` wirft bei `None` `NoSuchElementException`
- `opt.getOrElse(defaultValue)` / `opt.orElseGet(() -> default)` / `opt.orNull()`
- `opt.orElseThrow()` / `opt.orElseThrow(() -> customException)`
- `opt.orElse(otherOption)`
- `opt.map(f)` / `opt.flatMap(f)` / `opt.filter(predicate)` / `opt.forEach(action)`
- `opt.contains(value)` / `opt.exists(predicate)`
- `opt.fold(() -> ifEmpty, v -> ifPresent)`: auf einen einzelnen Wert zusammenführen
- `opt.toList()`: Liste mit null oder einem Element

<!-- en: 49fd21b570 -->
## Modul Result

Bereitgestellt von `onion.Result`.

- `Result::ok(value)` / `Result::err(error)`
- `Result::ofNullable(value, errorIfNull)` / `Result::trying(operation)`
- `Result::all(results)`: ein `Ok` mit allen Werten der Reihe nach oder das erste `Err`: `Result::all(lines.map(parse))`
- `res.isOk()` / `res.isErr()` / `res.get()` / `res.getError()`: `get()` wirft bei `Err`, `getError()` wirft bei `Ok`
- `res.map(f)` / `res.mapError(f)` / `res.flatMap(f)` / `res.toOption()`
- `res.getOrElse(default)` / `res.orElseGet(() -> default)` / `res.orNull()`
- `res.getOrThrow()` / `res.getOrThrow(e -> customException)`: wirft den Fehler (verpackt, wenn er kein `Throwable` ist) oder die von der Funktion gelieferte Ausnahme
- `res.forEach(action)` / `res.forEachError(action)`
- `res.fold(e -> ifErr, v -> ifOk)`: auf einen einzelnen Wert zusammenführen
- `res.recover(e -> value)` / `res.recoverWith(e -> otherResult)`: ein `Err` auffangen
- `res.exists(predicate)` / `res.toList()`
- Nach Fällen unterscheiden: `case o: Result.Ok` / `case e: Result.Err`, dann `o.value()` / `e.error()` mit den Typargumenten des geprüften Werts; ein `match` mit beiden Fällen ist vollständig (siehe [verschachtelte Java-Typen](../guide/control-flow.md#matching-nested-java-types)). `Option.Some`/`Option.None` und `Outcome.Ok`/`Outcome.Bad` funktionieren genauso.

<!-- en: fd906bcfc4 -->
## Modul Future

Bereitgestellt von `onion.Future`. Steht für asynchrone Berechnungen.

<!-- en: 53885aa99e -->
### Futures erzeugen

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

Eine Verzögerung von null oder weniger ist sofort abgeschlossen; `Future::delay(deadline - Timing::millis())` ist also auch nach Ablauf der Frist sicher.

**Ab Java 21 hat jede Aufgabe von `Future::async` einen virtuellen Thread.** Zehntausende Aufgaben können gleichzeitig warten, und eine Aufgabe darf mit `await` auf andere warten, die sie gestartet hat.

- Vor Java 21 teilen sich die Aufgaben einen Thread pro Kern. Halten Sie dort die Zahl der Aufgaben klein, die aufeinander warten, oder verwenden Sie einen `Concurrent::pool`.
- `ONION_JAVA_OPTS=-Donion.future.virtualThreads=false` kehrt zu den geteilten Threads zurück.
- `Future::delay` belegt beim Warten in keiner Version einen Thread.

<!-- en: b949229f49 -->
### Methoden zum Umformen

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
### Fehlerbehandlung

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
### Blockierende Operationen

```onion
val f: Future[Int] = Future::successful(42)

f.await()              // Block and get result (throws on failure)
f.awaitTimeout(5000L)  // Block with timeout in ms
f.getOrElse(0)         // Get result or default on failure
```

<!-- en: 8dcb41015d -->
### Eine Zeitgrenze

`f.timeout(limit)` ist ein Future, das mit einer `TimeoutException` fehlschlägt, wenn `f` nicht rechtzeitig ein Ergebnis hat. Anders als `awaitTimeout` blockiert es nichts, und die Antwort darauf kann in der Kette stehen:

```onion
val price: Future[Int] = Future::async { askShop() }
  .timeout(duration"2s")          // or timeout(2000L), in milliseconds
  .recover { e -> 0 }
```

Die Aufgabe selbst wird nicht angehalten. Nur auf ihr Ergebnis wird nicht mehr gewartet.

<!-- en: aa8c88ab94 -->
### Zustandsabfragen

```onion
f.isCompleted()  // true if done (success or failure)
f.isSuccess()    // true if completed successfully
f.isFailure()    // true if completed with error
```

Sie **blockieren nicht**: Sie melden den *aktuellen* Zustand des Futures. Ein noch laufendes Future meldet also bei `isSuccess()` und bei `isFailure()` `false`. Um auf das Ergebnis zu warten, verwenden Sie `await()`/`getOrElse()` (oder `onSuccess`/`onFailure`/`recover`), statt `isFailure()` wiederholt abzufragen.

<!-- en: 0c0dba28b0 -->
### Futures kombinieren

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
### Umwandlungen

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
### Unterstützung der do-Notation

Future lässt sich mit der do-Notation verwenden, um asynchrone Operationen nacheinander auszuführen:

```onion
val result: Future[Int] = do[Future] {
  x <- Future::async { fetchA() }
  y <- Future::async { fetchB(x) }
  yield x + y
}
```

<!-- en: 9a0e5bb037 -->
## Modul Rand

Hilfsfunktionen für Zufallszahlen in `onion.Rand`.

<!-- en: fd0b8e8a06 -->
### Rand::nextInt / nextLong / nextDouble / nextBoolean

Erzeugt Zufallszahlen:

```onion
val randomInt: Int = Rand::nextInt()            // Random Int
val randomLong: Long = Rand::nextLong()         // Random Long
val randomDouble: Double = Rand::nextDouble()   // 0.0 to 1.0
val randomBool: Boolean = Rand::nextBoolean()   // Random Boolean
```

<!-- en: 260ca54a1c -->
### Rand::nextInt (mit Grenzen)

Erzeugt eine zufällige ganze Zahl in einem Bereich:

```onion
val dice: Int = Rand::nextInt(6) + 1      // 1 to 6
val percent: Int = Rand::nextInt(100)     // 0 to 99
val d20: Int = Rand::nextInt(1, 21)       // 1 to 20 (min, exclusive max)
```

`max` ist ausgeschlossen, wie bei `a..<b`, bei Javas `ThreadLocalRandom` und bei Kotlins `Random.nextInt(from, until)`. `Rand::nextInt(0, xs.size)` ist also ein gültiger Index von `xs`. Das `randomInt` von `OnionMath`, dessen `max` eingeschlossen war, wurde entfernt (siehe `docs/migration/pre-1.0.md`).

<!-- en: 5ccd910845 -->
### Rand::nextLong (mit Grenzen)

Erzeugt ein zufälliges Long in einem Bereich:

```onion
val bigId: Long = Rand::nextLong(1000000L)   // 0 to 999999
```

<!-- en: 5ef452e222 -->
### Rand::nextDouble (mit Grenzen)

```onion
val small: Double = Rand::nextDouble(10.0)         // 0.0 to 10.0
val ranged: Double = Rand::nextDouble(1.0, 2.0)    // 1.0 to 2.0
```

<!-- en: d933328eb5 -->
### Rand::choice

Wählt ein zufälliges Element aus einer Liste:

```onion
val colors: List[String] = ["red", "green", "blue"]
val picked: String = Rand::choice(colors)
```

<!-- en: ad08dd44ae -->
### Rand::shuffle

Liefert eine gemischte Kopie einer Liste:

```onion
val cards: List[String] = ["A", "B", "C", "D"]
val shuffled: List[String] = Rand::shuffle(cards)
```

<!-- en: 9f6d727c0c -->
### Rand::sample

Wählt zufällig `n` verschiedene Elemente aus einer Liste, ohne Zurücklegen:

```onion
val deck: List[String] = ["A", "B", "C", "D", "E"]
val hand: List[String] = Rand::sample(deck, 3)   // 3 distinct cards
```

`choice`, `shuffle` und `sample` nehmen als letztes Argument einen `java.util.Random`. Mit demselben Startwert wählen sie bei jedem Lauf gleich:

```onion
val random = new java.util.Random(42L)
val order = Rand::shuffle(["A", "B", "C"], random)
```

<!-- en: 125e1f55e5 -->
### Rand::uuid

Erzeugt einen zufälligen UUID-String:

```onion
val id: String = Rand::uuid()   // e.g. "3fa85f64-5717-4562-b3fc-2c963f66afa6"
```

<!-- en: 439935e02b -->
### Rand::token

Erzeugt ein Geheimnis, das niemand erraten kann, für einen Link zum Zurücksetzen oder einen API-Schlüssel:

```onion
val token: String = Rand::token()      // 43 characters, safe in a URL; 256 random bits
val short: String = Rand::token(16)    // from 16 random bytes, the least it accepts
```

<!-- en: a84aa96b84 -->
## Modul Assert

Prüfungen für Tests in `onion.Assert`. Bei einem Fehlschlag wird `AssertionError` geworfen.

<!-- en: 281ddcbb66 -->
### Grundlegende Prüfungen

```onion
Assert::isTrue(x > 0)
Assert::isFalse(list.isEmpty())
Assert::equals(expected, actual)
Assert::notEquals(a, b)
```

Jede hat auch eine Überladung, die als letztes Argument eine eigene Fehlermeldung nimmt:

```onion
Assert::isTrue(x > 0, "x must be positive")
Assert::isFalse(hasErrors, "must not have errors")
Assert::equals(expected, actual, "expected and actual should match")
Assert::notEquals(a, b, "a and b should differ")
```

`Assert::equals` zeigt bei mehrzeiligen Texten, welche Zeilen sich unterscheiden:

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
### Prüfungen auf null

```onion
Assert::notNull(result)
Assert::isNull(errorMessage)
```

Auch sie nehmen eine eigene Fehlermeldung an:

```onion
Assert::notNull(result, "result must not be null")
Assert::isNull(errorMessage, "errorMessage should be null")
```

<!-- en: 444763b0ee -->
### Ausdrücklicher Fehlschlag

```onion
if invalidState {
  Assert::fail("Should not reach here")
}
```

<!-- en: 88e3f657bb -->
## Modul Timing

Hilfsfunktionen zur Zeitmessung in `onion.Timing`.

<!-- en: a906f44dcf -->
### Aktuelle Zeit abfragen

```onion
val startNanos: Long = Timing::nanos()     // High-precision (System.nanoTime)
val startMillis: Long = Timing::millis()   // Wall clock (System.currentTimeMillis)
```

<!-- en: 1c33f4b282 -->
### Verstrichene Zeit messen

```onion
val start: Long = Timing::nanos()
// ... some operation ...
val elapsedNs: Long = Timing::elapsedNanos(start)      // Elapsed in nanoseconds
val elapsedMs: Double = Timing::elapsedMs(start)       // Elapsed in milliseconds (double, sub-ms precision)
val elapsedMillis: Long = Timing::elapsedMillis(start) // Elapsed in milliseconds since a Timing::millis() start
```

<!-- en: 8e9a6bc8b7 -->
### Zeit formatieren

```onion
val nanos: Long = 1234567890L
val formatted: String = Timing::formatNanos(nanos)   // "1.23s"
// Output formats: "123ns", "45.67us", "12.34ms", "1.23s"

val millis: Long = 125000L
val formattedMs: String = Timing::formatMillis(millis)  // "2m5s"
// Output formats: "500ms", "1.23s", "2m30s"
```

<!-- en: 209b21562f -->
### Pausieren

```onion
Timing::sleep(1000L)        // Sleep for 1000 milliseconds
Timing::sleepNanos(500000L) // Sleep for 500,000 nanoseconds
```

Eine Dauer von null oder weniger kehrt sofort zurück; `Timing::sleep(deadline - Timing::millis())` ist also auch nach Ablauf der Frist sicher.

<!-- en: 21faf9bec4 -->
### Die Laufzeit einer Funktion messen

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
## Modul Log

Protokollzeilen auf der Fehlerausgabe, jede mit Zeit und Stufe (`onion.Log`).

```onion
Log::info("listening", ["port": 8080])
Log::warn("slow answer", ["ms": 1240, "path": path])
Log::error("could not save " + id, e)      // the stack trace follows
Log::debug("cache: " + cache)              // hidden unless asked for
```

```text
2026-12-22T09:25:23.120+09:00 INFO  listening port=8080
```

Jede Stufe nimmt eine Meldung oder eine Meldung und eine `Map` mit Feldern. `warn` und `error` nehmen auch eine Ausnahme; `error` nimmt Felder und Ausnahme zusammen.

Die Umgebung legt fest, was angezeigt wird; das Programm muss dafür nicht geändert werden:

| Variable | Werte | Standard |
|---|---|---|
| `ONION_LOG` | `debug`, `info`, `warn`, `error`, `off` | `info` |
| `ONION_LOG_FORMAT` | `text`, `json` (ein Objekt pro Zeile) | `text` |

- `Log::setLevel("debug")` und `Log::setFormat("json")` tun im Programm dasselbe und haben Vorrang.
- `Log::isEnabled("debug")` sagt, ob eine Zeile angezeigt würde. Damit lässt sich aufwendige Arbeit überspringen.
- Ein Zeilenumbruch in einer Meldung oder einem Feld wird als `\n` geschrieben; Text von außen kann also keine Zeile fälschen.
- In JSON sind die eigenen Schlüssel der Zeile `time`, `level`, `message` und `error`. Ein Feld mit einem dieser Namen wird als `field.<name>` geschrieben.

<!-- en: ba6138c321 -->
## Modul Strings

Hilfsfunktionen für Strings (`onion.Strings`, automatisch importiert):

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

Groß-/Kleinschreibung und Prüfungen:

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

Vier Methoden eines Textes nehmen ein Regex-Literal an:

```onion
Strings::matches("a1", re"\w+")                       // true: the whole text; also "a1".matches(re"\w+")
Strings::findAll("a1b22", re"\d+")                    // ["1", "22"]
Strings::replaceAll("a1b22", re"\d+", "#")            // "a#b#"; `$1` is the first group
Strings::replaceAll("a1b22", re"\d+", (m) -> "<" + m[0] + ">")   // "a<1>b<22>"
```

Zeichen haben eigene Prüfungen: `c.isDigit()`, `c.isLetter()`, `c.isLetterOrDigit()`, `c.isWhitespace()`, `c.isUpperCase()`, `c.isLowerCase()`, `c.toUpperCase()`, `c.toLowerCase()` und `c.digit()`, das den Wert von `'7'` als `Int` liefert (-1, wenn es keine Ziffer ist). `'a'.code()` ist 97.

Formen und Zerlegen:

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

Umwandlung, die bei ungültiger Eingabe `NumberFormatException` (`"not an integer: \"abc\""`) wirft, nach denselben Regeln wie die nullsicheren Formen weiter unten; auch als `"42".toInt()` aufrufbar:

```onion
Strings::toInt("42")
Strings::toLong("100")
Strings::toDouble("3.14")
```

Nullsichere Umwandlung (gibt `null` oder einen Ersatzwert zurück, statt eine Ausnahme zu werfen):

```onion
Strings::toIntOrNull("42")               // 42, or null if not an int
Strings::toLongOrNull("100")
Strings::toDoubleOrNull("3.14")
Strings::toIntOr("nope", 0)              // 0
```

`toDoubleOrNull` nimmt nur eine gewöhnliche Dezimalzahl oder wissenschaftliche Schreibweise an (`3.14`, `-2.5e10`); Java-Literalformen wie `1d`, `0x1p3`, `NaN` und `Infinity` ergeben `null`.

Die meisten davon sind auch Methoden eines Strings: `s.capitalize()`, `s.padLeft(8, '0')`. Javas `String` hat einige Methoden mit demselben Namen. Ein Aufruf auf dem Wert führt die von Java aus:

| Aufruf auf einem Wert | Was er tut | Die Form `Strings::` |
|---|---|---|
| `s.split(",")` | nimmt einen regulären Ausdruck, liefert ein `String[]`, verwirft leere Felder am Ende | nimmt gewöhnlichen Text, liefert eine `List`, behält sie |
| `s.substring(10)` hinter dem Ende | wirft eine Ausnahme | liefert `""` |
| `s.lines()`, `s.chars()` | liefern einen Java-Stream | liefern eine `List` |
| `s.repeat(-1)` | wirft eine Ausnahme | liefert `""` |
| `s.isBlank()` | zählt jedes Unicode-Leerzeichen als leer, etwa U+2003 | zählt nur, was `trim()` entfernt |
| `s.isEmpty()`, `s.trim()`, `s.contains(x)`, `s.startsWith(x)`, `s.endsWith(x)`, `s.indexOf(x)`, `s.lastIndexOf(x)`, `s.replace(a, b)`, `s.equalsIgnoreCase(x)` | werfen `NullPointerException`, wenn `s` aus Java kam und `null` ist | behandeln `null` als leeren oder fehlenden Text |

`parts.join("-")` schreibt ein `null`-Element als `null`. `Strings::join(parts, "-")` wirft dabei `NullPointerException`.

<!-- en: ca51fe9223 -->
## Modul Files

Lesen und Schreiben von Dateien (`onion.Files`). Text wird auf jedem JDK und jeder Plattform als UTF-8 gelesen und geschrieben; für eine andere Kodierung nehmen `Files::readText(path, charset)` und `Files::writeText(path, content, charset)` ein `java.nio.charset.Charset`:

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

Funktionen für Pfade: Dateinamen, übergeordnetes Verzeichnis, Zusammensetzen und Endungen:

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
### Dateien beobachten

`Files::watch(path)` sagt, welche Dateien sich ändern, in einem Verzeichnis mit allem darunter oder bei einer einzelnen Datei:

```onion
Files::watch("src") { changes ->       // runs for each group of changes, and does not return
  println("changed: " + changes)       // changed: [main.on, util/text.on]
}
```

Ohne Aktion ergibt es einen `FileWatcher`, der wartet, wenn Sie ihn darum bitten:

```onion
try (val watcher = Files::watch("src")) {
  val changes = watcher.next()         // waits; the changed files, sorted
  val more = watcher.next(1000L)       // an empty list when nothing changes in a second
}
```

- Eine Liste enthält die hinzugefügten, geänderten oder gelöschten Dateien, benannt wie bei `Files::walk`.
- Zusammen gespeicherte Dateien kommen in einer Liste.
- Was mit einem Punkt beginnt, wird ausgelassen: `.git`, die Auslagerungsdateien eines Editors.
- `watcher.close()` beendet ein `next()` eines anderen Threads, mit einer leeren Liste.
- Es funktioniert auf einem Netzlaufwerk und im eingebundenen Verzeichnis eines Containers. Es sieht etwa zehnmal pro Sekunde nach den Dateien, und seltener, wenn es viele sind.

<!-- en: 477fe20f4b -->
## Modul Resources

Die Funktionen hinter Onions String-Literalen mit Präfix (`onion.Resources`). Sie stehen in der Liste der standardmäßigen statischen Importe. Deshalb lassen sich alle ohne Qualifizierung aufrufen, genau wie das zugehörige Literal:

```onion
Resources::file(path)                  // same as file"path" / file(path), a FileResource
Resources::http(url)                   // same as http"url" / http(url), an HttpResource
Resources::re(pattern)                 // same as re"pattern" / re(pattern), a compiled Pattern
Resources::duration(text)              // same as duration"text" / duration(text), a java.time.Duration
```

`file"x"` wird zum unqualifizierten Aufruf `file("x")`; für einen dynamischen Pfad verwenden Sie direkt die Funktion (`file(pathVariable)`). Literal und Funktion sind völlig gleichwertig. Dasselbe gilt für `http"…"` / `http(url)` und `re"…"` / `re(pattern)`.

`duration"1h30m"` ist eine Zeitdauer, geschrieben mit den Einheiten `w`, `d`, `h`, `m`, `s` und `ms`. Ein Literal, das keine ist, ist ein Kompilierfehler (E0131). Ein Text von außen geht durch `Format::parseDuration`, das `null` ergibt, statt eine Ausnahme zu werfen. Diese Aufrufe nehmen eine Zeitdauer an:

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

Das Objekt hinter dem Literal `file"…"` (dynamische Form: `file(path)`), das `onion.Resources::file` zurückgibt. Es fasst einen Pfad mit den Lese- und Schreiboperationen dieser Datei zusammen; die aufgerufene Methode bestimmt, wie der Inhalt gelesen wird:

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

Die Methoden oben lesen eine Datei nur in einigen festen Formen. `read(shape)` öffnet diese Liste: Wie gelesen wird, bestimmt das übergebene `Shape[T]`, und ein Lesefehler trägt den Pfad dieser Datei im resultierenden `Defect` (er sagt also, *welche Datei*):

```onion
val o: Outcome[Config] = file"app.json".read(shape)     // Outcome[T], not an exception
```

`readLossless(shape)` ist das verlustfreie Gegenstück, die lesende Hälfte einer Konfigurationslinse. Zusammen mit `Lossless::edit`/`render` schreibt es einen Wert an Ort und Stelle um und erhält Kommentare, Abstände und die Reihenfolge der Schlüssel:

```onion
val lossless: Outcome[Lossless[Config]] = file"app.conf".readLossless(shape)
```

`eachLine(shape)` liest einen Wert pro Zeile und behält sowohl die gelesenen Zeilen als auch die `Defect`s der übrigen, jeweils mit ihrer Zeile in der Datei:

```onion
val results: List[Outcome[Row]] = file"data.log".eachLine(shape)
```

<!-- en: 3c6d2b71f4 -->
## Modul Json

JSON lesen und schreiben (`onion.Json`). Die Zwischendarstellung besteht aus gewöhnlichen Java-`Map`/`List`/Skalaren (`String`/`Long`/`Double`/`Boolean`/`null`):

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

`getString`/`getInt`/`getLong`/`getDouble`/`getFloat`/`getBoolean`/`getShort`/`getByte` geben einen geboxten Wert zurück, der `null` ist, wenn der Schlüssel fehlt oder der Typ nicht passt; ihn direkt einem primitiven Typ zuzuweisen, wirft `NullPointerException`. `getStringOr`/`getIntOr`/`getLongOr`/`getDoubleOr`/`getFloatOr`/`getBooleanOr(obj, key, default)` geben stattdessen einen primitiven Wert mit ausdrücklichem Ersatzwert zurück:

```onion
val obj = Json::parse("{}")
Json::getIntOr(obj, "missing", 42)     // 42, no NPE
Json::getStringOr(obj, "name", "anon") // "anon"
```

Bei der Hülle von `Json::value` ergibt ein fehlender Schlüssel oder ein Index außerhalb des Bereichs einen `Value`, der null enthält, statt einer Ausnahme. Eine Kette wie `v["users"][99]["name"]` ist also bis zur Umwandlung sicher; am Ende geben `asString()`/`asInt()`/usw. `null`/`0`/`false` zurück. `asInt()`/`asLong()` liefern auch für eine Zahl mit Nachkommastellen (`3.7`) oder außerhalb des Wertebereichs `0`, nie einen abgeschnittenen oder übergelaufenen Wert. `Value` hat außerdem `isNull()` (war der innere Wert `null`?), `size()` (Anzahl der Elemente eines Arrays oder Objekts, sonst `0`) und `raw()` (der innere `Map`/`List`/Skalar/`null`).

`Json::parseOrNull(json)` verhält sich wie `Json::parse(json)`, gibt aber bei fehlerhafter Eingabe `null` zurück, statt `Json.JsonParseException` zu werfen. Das ist nützlich, wenn ein Lesefehler nur ein weiterer Fall von „kein Wert“ ist:

```onion
val obj = Json::parseOrNull("not json")   // null, no exception
```

Die Verschachtelung ist auf 512 Ebenen begrenzt. Tiefere Eingaben sind eine `Json.JsonParseException` ("Nesting too deep"); `parseOrNull` gibt dafür also `null` zurück.

Wenn Sie eine fehlerhafte Eingabe behandeln möchten, bietet `Json.JsonParseException` neben dem üblichen `message()` auch `getPosition()`, die Zeichenposition, an der das Lesen abbrach:

```onion
try {
  Json::parse("{bad json")
} catch e: Json.JsonParseException {
  IO::println(e.message() + " at offset " + e.getPosition())
}
```

`Json::asObject(obj)` und `Json::asArray(obj)` sind typsichere Umwandlungen für die gewöhnliche Darstellung aus `Map`/`List`: Sie geben ihr Argument als `Map`/`List` zurück, wenn der Laufzeittyp passt, sonst `null`. Sie sind praktisch, wenn `Json::get`, `Json::parse` oder `Json::parseOrNull` ein `Object` liefern und Sie es als Map oder List durchlaufen möchten:

```onion
val obj = Json::parse("{\"tags\": [\"a\", \"b\"]}")
val tags = Json::asArray(Json::get(obj, "tags"))   // List, or null if "tags" wasn't an array
```

<!-- en: 0e54a302f9 -->
## Modul Yaml

Liest und schreibt YAML 1.2, wie Konfigurationsdateien es verwenden (`onion.Yaml`). Die Werte sind die von `Json`: Ein Mapping ist eine `LinkedHashMap`, eine Sequenz eine `ArrayList`, und Skalare werden zu denselben Java-Typen. Eine ganze Zahl jenseits von `Long` ist ein `BigInteger`.

| Liest | Beispiel |
|---|---|
| Verschachtelte Mappings und Sequenzen | `services:` mit `web:` darunter, `- name: a` |
| Sammlungen in Klammern, auch über mehrere Zeilen | `[a, b]`, `{x: 1}` und damit JSON |
| Blocktexte | `run: \|` behält Zeilenumbrüche, `>` verbindet Zeilen; `-` und `+` dahinter funktionieren |
| Anker, Aliasse und Zusammenführungen | `&base`, `*base`, `<<: *base` |
| Mehrere Dokumente in einem Strom | `Yaml::parseAll` |

Was es nicht liest, ist ein Fehler mit Zeilenangabe und nie ein Datenverlust: ein Tag (`!!str 5`, `!Ref x`), ein Anker an einem Schlüssel, ein Mapping oder eine Sequenz als Schlüssel, ein doppelt geschriebener Schlüssel und ein Dokument, das nur ein Skalar ist.

<!-- en: 263ecad1bc -->
### Yaml::parse

```onion
val data = Yaml::parse("name: Alice\nage: 30\ntags: [admin, dev]\n") as Map[String, Object]
println(data["age"])                     // 30, a Long
println(data["tags"])                    // [admin, dev], an ArrayList
val text = Yaml::parse(Files::readText("compose.yaml"))
val same = file"compose.yaml".yaml()     // the same, shorter
```

`Yaml::parse` liest ein Dokument; ein zweites ist ein Fehler. Ein leerer Text ergibt eine leere Map. `Yaml::parseAll(text)` liest alle in eine `List` und lässt Dokumente ohne Inhalt weg:

```onion
val manifests = Yaml::parseAll("kind: Service\n---\nkind: Deployment\n")   // two maps
```

| Wert | Typ |
|---|---|
| nichts, `null`, `~` | `null` |
| `true`, `false` | `Boolean` |
| `42`, `-7` | `Long` |
| `3.14`, `1e3` | `Double` |
| `"..."` | `String`, mit Escapes wie `\n` und `\u00e9` |
| `'...'` | `String`, wie geschrieben; `''` ist ein `'` |
| alles andere | `String` |

- Ein `#` nach einem Leerzeichen beginnt einen Kommentar, aber nicht in Anführungszeichen: `a: 1 # note` ist die Zahl 1, und `b: 'q # no'` ist der Text `q # no`.
- Ein Schlüssel kann auf dieselben Arten in Anführungszeichen stehen: `'a: b': 1` hat den Schlüssel `a: b`.
- Ein Text, der kein YAML ist, wirft `Yaml.YamlParseException`; `getLine()` ist die Zeile, ab 1 gezählt. `Yaml::parseOrNull(text)` ergibt stattdessen `null`.

```onion
try {
  Yaml::parse("no colon here")
} catch e: Yaml.YamlParseException {
  IO::println(e.message() + " at line " + e.getLine())
}
```

<!-- en: 395609b69d -->
### Yaml::stringify

Schreibt eine `Map` oder `List`. Verschachteltes steht zwei Spalten weiter innen, und Leeres ist `{}` oder `[]`:

```onion
val service: Map[String, Object] = ["image": "nginx", "ports": ["80:80"], "env": ["DEBUG": true]]
println(Yaml::stringify(service))
// image: nginx
// ports:
//   - "80:80"
// env:
//   DEBUG: true
```

Ein Schlüssel oder Text, der als etwas anderes zurückgelesen würde, kommt in Anführungszeichen: mit einem `:` oder `#`, mit dem Aussehen einer Zahl oder eines Wahrheitswerts, oder mit einem Indikator wie `[` oder `*` am Anfang. Ein Skalar auf oberster Ebene, `null`, ein NaN oder ein unendlicher Wert wirft `IllegalArgumentException`.

<!-- en: 658cbd029b -->
### Garantie für Hin und Zurück

`Yaml::parse(Yaml::stringify(m))` ist gleich `m` für jede `Map` oder `List`, die `Yaml::parse` ergeben hat. Für einen Record mit `derive!(Yaml)` gilt `fromYaml(toYaml(v)) == v`.

<!-- en: 420b91fc2a -->
### Verwendung mit `derive!(Yaml)`

`derive!(Yaml)` gibt einem flachen Record `toYaml` und `fromYaml`, das bei einem unpassenden Text `null` ist. Siehe [Records — derive!](specification.md#derive-record-serde-derivation).

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val cfg = new ServerConfig("localhost", 8080, false)
val yaml = cfg.toYaml()
// "host: localhost\nport: 8080\ndebug: false\n"

val cfg2 = ServerConfig::fromYaml(yaml)   // ServerConfig? — null on parse/convert failure
```

- `fromYamlList(text)` liest eine Liste von Records. Unpassende Elemente überspringt es.
- `derive!(Json, Yaml)` ergibt beide Formate:

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

val u = new User("ko", 3)
val viaJson = User::fromJson(u.toJson())   // == u
val viaYaml = User::fromYaml(u.toYaml())  // == u
```

<!-- en: b30db183f3 -->
## Modul Toml

Liest und schreibt TOML 1.0, das Format von `onion.toml`, `Cargo.toml` und `pyproject.toml` (`onion.Toml`). Was TOML 1.1 hinzufügt, wird auch gelesen, etwa eine Inline-Tabelle über mehrere Zeilen.

| TOML | Onion |
|---|---|
| Tabelle, Inline-Tabelle | `LinkedHashMap[String, Object]` |
| Liste, `[[tables]]` | `ArrayList[Object]` |
| Text, Ganzzahl, Gleitkommazahl, Wahrheitswert | `String`, `Long`, `Double`, `Boolean` |
| Datum, Uhrzeit, beides, beides mit Zeitverschiebung | `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime` |

```onion
val data = Toml::parse("title = \"x\"\n[server]\nport = 8080\n")
val server = data["server"] as Map[String, Object]
println(server["port"])                     // 8080, a Long
val project = file"onion.toml".toml()       // reads a file
```

- Ein Text, der kein TOML ist, wirft `Toml.TomlParseException`; `getLine()` ist die Zeile. `Toml::parseOrNull(text)` ergibt stattdessen `null`.
- Um eine Datei in Records zu lesen und jeden Fehler gemeldet zu bekommen, verwenden Sie [`shape doc = toml`](../guide/shapes.md).

`Toml::stringify(table)` schreibt eine `Map`. Verschachtelte Maps werden zu `[tables]`, Listen von Maps zu `[[tables]]`:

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

TOML kennt kein null. Ein Eintrag mit dem Wert `null` wird weggelassen, und ein `null` in einer Liste wirft `IllegalArgumentException`.

<!-- en: dc1c197032 -->
## Modul Xml

Liest und schreibt XML (`onion.Xml`), etwa einen Feed, eine Rechnung oder eine `pom.xml`.

```onion
val feed = Xml::parse("<feed><item id=\"1\"><title>First</title></item></feed>")
foreach item in feed.all("item") {
  println("" + item.attribute("id") + ": " + item.textOf("title"))     // 1: First
}
val pom = file"pom.xml".xml()                   // reads a file, in the encoding it names
```

`Xml::parse` ergibt die Wurzel, ein `Xml.Element`:

| Methode | Was es ergibt |
|---|---|
| `e.name()` | Den Namen mit seinem Präfix, wie in `svg:rect` |
| `e.attribute(name)`, `e.attributes()` | Ein Attribut (oder `null`) oder eine `Map` von allen |
| `e.child(name)` | Das erste direkt enthaltene Element mit diesem Namen, oder `null` |
| `e.children()`, `e.children(name)` | Die direkt enthaltenen Elemente, alle oder die mit diesem Namen |
| `e.all(name)` | Jedes enthaltene Element mit diesem Namen, in beliebiger Tiefe |
| `e.text()` | Den ganzen enthaltenen Text |
| `e.textOf(name)` | Den Text von `child(name)`, oder `null` |
| `e.nodes()` | Direkt enthaltene Elemente und Texte, der Reihe nach |

Um XML zu schreiben, bauen Sie Elemente. Ein Attribut oder Knoten kann ein beliebiger Wert sein; `&` und `<` werden maskiert:

```onion
val order = new Xml.Element("order", ["id": 7], [new Xml.Element("note", ["fast & safe"])])
println(Xml::stringify(order))      // <order id="7"><note>fast &amp; safe</note></order>
println(Xml::pretty(order))         // the same over several lines
```

- XML von Fremden lässt sich gefahrlos lesen. `Xml::parse` öffnet nie eine Datei oder Adresse, die der Text nennt, und lehnt Entitäten ab, die der Text definiert.
- Ein Text, der kein XML ist, wirft `Xml.XmlParseException`; `getLine()` ist die Zeile. `Xml::parseOrNull(text)` ergibt stattdessen `null`.
- `Xml::parseBytes(bytes)` liest Bytes in der Kodierung, die das Dokument nennt, etwa Shift_JIS.
- `Xml::escape(text)` maskiert einen Text für XML, das ein Programm selbst zusammensetzt.
- Kommentare und Verarbeitungsanweisungen werden weggelassen.

<!-- en: 522157c278 -->
## Modul Config

Liest Einstellungen aus JSON über Pfade mit Punkten; Umgebungsvariablen können sie überschreiben (`onion.Config`). Für YAML oder TOML verwenden Sie [`Yaml`](#yaml-module) oder [`Toml`](#toml-module):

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

Ein Pfad geht durch Objekte und Listen. Eine Zahl darin ist ein Listenindex:

```onion
val config = Config::parseJson("{\"users\": [{\"name\": \"Alice\"}, {\"name\": \"Bob\"}]}")
Config::getString(config, "users.0.name", "unknown")   // "Alice"
```

Die Konfiguration kann aus beliebigen `Map`- und `List`-Werten bestehen, nicht nur aus gelesenem JSON. Eine Map aus einem Map-Literal oder eine Java-`HashMap` funktioniert genauso.

Ein fehlender Schlüssel, ein Index außerhalb des Bereichs und ein Wert eines anderen Typs ergeben alle den Standardwert. Die Zahlenmethoden lesen auch eine als Text geschriebene Zahl. `hasPath` sagt, ob ein Pfad existiert:

```onion
Config::hasPath(config, "database.host")   // true / false
```

`getEnv` liest eine Umgebungsvariable. `getWithEnvOverride` liest einen Pfad, doch eine gesetzte Variable hat Vorrang:

```onion
Config::getEnv("PORT", "3000")
Config::getWithEnvOverride(config, "database.host", "DB_HOST", "localhost")
```

`Config::env` liest mehrere Variablen anhand seines JSON-Shapes in einen Record:

```onion
record Settings(databaseUrl: String, workers: Int = 4) { shape doc = json }

val settings = Config::env(Settings::doc())   // DATABASE_URL and WORKERS
```

- Ein Feld ist ein Skalar, ein Datum, ein Enum oder ein `BigDecimal`, keine Liste und kein Record. Nur ein Feld vom Typ `T?` oder eines mit Standardwert darf fehlen, und eine leere Variable gilt als nicht gesetzt.
- Eine `IllegalStateException` nennt jede Variable, die fehlt oder nicht passt.
- `Config::env(shape, variables)` liest stattdessen eine Map, für einen Test.

<!-- en: 3779ad846f -->
## Modul Csv

Eigenständiges Lesen und Schreiben von CSV nach RFC 4180 (`onion.Csv`, automatisch importiert). Felder in Anführungszeichen, Kommas und Zeilenumbrüche im Feld und verdoppelte Anführungszeichen werden unterstützt. Ein nicht geschlossenes Feld in Anführungszeichen wirft `IllegalArgumentException` und nennt die Zeile, in der das Anführungszeichen geöffnet wurde, statt den Rest der Eingabe zu verschlucken.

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
## Modul Hash

Kryptografische Hashes und Prüfsummen (`onion.Hash`). Jede Funktion hasht die UTF-8-Bytes eines Strings und gibt den Hash hexadezimal in Kleinbuchstaben zurück.

```onion
Hash::sha256("password")   // 64-char hex
Hash::sha512(text)         // 128-char hex
Hash::md5(text) / Hash::sha1(text)   // checksums / interop (not collision-safe)
Hash::crc32("123456789")   // "cbf43926", the checksum in a ZIP; it finds accidents, not forgeries
```

Um Bytes unverändert zu hashen, etwa die einer Datei, verwenden Sie die Varianten `...Bytes`. Ihr Ergebnis stimmt mit `sha256sum` überein, auch wenn die Datei kein UTF-8-Text ist:

```onion
Hash::sha256Bytes(Files::readBytes("photo.jpg"))   // 64-char hex
Hash::crc32Bytes(Files::readBytes("photo.jpg"))    // 8 hex digits
Hash::md5Bytes(bytes) / Hash::sha1Bytes(bytes) / Hash::sha512Bytes(bytes)
```

Für ein Passwort verwenden Sie stattdessen diese beiden. Sie sind absichtlich langsam und versehen jedes Passwort mit einem Salt:

```onion
val stored = Hash::password("open sesame")       // the text to keep
Hash::checkPassword("open sesame", stored)       // true; false when stored is null
```

Um eine Nachricht mit einem gemeinsamen Schlüssel zu signieren, wie es Webhooks tun, verwenden Sie `Hash::hmacSha256(key, text)`. Vergleichen Sie Signaturen mit `Hash::same`; es braucht gleich lange, egal wo sich zwei Texte unterscheiden:

```onion
def isFromPartner(body: String, signature: String, key: String): Boolean =
  Hash::same(Hash::hmacSha256(key, body), signature)
```

`Hash::hmacSha256Bytes(key, bytes)` signiert Bytes mit einem Schlüssel aus Bytes.

Jede Hashfunktion ist auch eine eingebaute Erweiterungsmethode von `String` und lässt sich deshalb verketten, statt statisch aufgerufen zu werden:

```onion
"password".sha256()        // same as Hash::sha256("password")
"x".base64Encode().sha256().substring(0, 8)   // chains with Codec below
```

`Hash::sha256(text)` und die anderen Hashfunktionen behandeln einen `null`-Text als leeren Text.

<!-- en: f990c6bc26 -->
## Modul Codec

Kodieren und Dekodieren von Text (`onion.Codec`): Base64, Hexadezimal und die URL-Form (mit Prozentzeichen).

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

Für Bytes, etwa die eines Bildes, hat jede Form ein Funktionspaar, das auf `Bytes` endet:

| Bytes zu Text | Text zu Bytes |
|---|---|
| `Codec::base64EncodeBytes(bytes)` | `Codec::base64DecodeBytes(text)` |
| `Codec::base64UrlEncodeBytes(bytes)` | `Codec::base64UrlDecodeBytes(text)` |
| `Codec::hexEncodeBytes(bytes)` | `Codec::hexDecodeBytes(text)` |

- `base64Decode` überspringt Leerraum; der Zeilenumbruch am Dateiende oder die 76-Spalten-Zeilen von `base64` lassen sich also unverändert dekodieren. Eine Byte-Reihenfolge-Markierung am Anfang (eine als „UTF-8 mit BOM“ gespeicherte Datei) wird ebenfalls übersprungen.
- Ungültige Eingaben werfen beim Dekodieren `IllegalArgumentException` und benennen das Problem, zum Beispiel `invalid Base64 character '!' at index 10` (ein unsichtbares oder Nicht-ASCII-Zeichen erscheint als `U+00A0`) oder `invalid % escape at index 3 in "100%zz"`.

Auch sie sind eingebaute Erweiterungsmethoden von `String`:

```onion
"Hello".base64Encode().base64Decode()   // "Hello"
"Hi".hexEncode()
"4869".hexDecode()
"a b&c".urlEncode()
s.urlDecode()
```

<!-- en: 532ef96087 -->
## Modul Url

Eine Webadresse in Teile zerlegt und ohne Zusammenkleben von Texten gebildet (`onion.Url`).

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

| Aufruf | Ergebnis |
|---|---|
| `Url::parse(text)` | Die Adresse, oder `null`, wenn der Text keine mit Schema und Host ist |
| `Url::of(text)` | Dasselbe, wirft aber `IllegalArgumentException` |
| `u.scheme()`, `u.path()`, `u.fragment()` | Die übrigen Teile. `path` bleibt maskiert |
| `u.query()`, `u.queryAll(name)` | Die Abfrage als `Map`; alle Werte eines mehrfachen Namens |
| `u.child(name)` | Eine Stufe tiefer, ohne die Abfrage. Ein `/` im Namen wird maskiert; `..` wird abgelehnt |
| `u.withPath(path)`, `u.withFragment(text)` | Ein anderer Pfad oder ein anderes Fragment |
| `u.withQuery(name, value)`, `u.addQuery(name, value)`, `u.withoutQuery(name)` | Ersetzt, ergänzt oder entfernt einen Abfragewert |
| `u.resolve(link)` | Wohin ein Link auf dieser Seite führt |

Eine `Url` ändert sich nie: Jede dieser Methoden ergibt eine andere. Übergeben Sie sie an `Http` als Text: `Http::get(u.toString())`.

<!-- en: b5a6d5288a -->
## Modul Crypt

Verschlüsselt einen Text oder Bytes mit einem Schlüssel, den beide Seiten besitzen (`onion.Crypt`, AES-256-GCM).

```onion
val key = Crypt::newKey()                       // make it once, keep it in the environment
val hidden = Crypt::encrypt(key, "4111-1111")   // "v1.l40MPCTK..."
Crypt::decrypt(key, hidden)                     // "4111-1111"
```

- `Crypt::decrypt` liefert `null`, wenn der Schlüssel ein anderer ist oder auch nur ein Zeichen des Textes geändert wurde.
- Jeder Aufruf von `Crypt::encrypt` liefert einen anderen Text; zwei gleiche Geheimnisse sehen also nicht gleich aus.
- Das Ergebnis enthält nur Buchstaben, Ziffern, `.`, `-` und `_`. Es passt in ein Cookie, eine URL oder eine Spalte.
- Für Bytes verwenden Sie `Crypt::encryptBytes(key, bytes)` und `Crypt::decryptBytes(key, hidden)`.
- Ein Text, der kein Schlüssel ist, wirft `IllegalArgumentException`.
- Für das Passwort, mit dem sich jemand anmeldet, verwenden Sie `Hash::password`. Es lässt sich nicht zurückrechnen.

<!-- en: 9c08332662 -->
## Modul Stats

Auswertungen über eine Liste von Zahlen (`onion.Stats`). `sum` ist für den Elementtyp exakt; die anderen Auswertungen nehmen `List[Int]`, `List[Long]` oder `List[Double]` an und rechnen mit doppelter Genauigkeit.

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

`sum` funktioniert für Listen aus `Int`, `Long`, `Double`, `Float`, `BigInteger` und `BigDecimal` (über `onion.typeclass.Numeric`). `Int` und `Long` werfen bei Überlauf `ArithmeticException`, `BigDecimal` ist exakt, und ein `null`-Element wird übersprungen. Eine Liste mit einem anderen Elementtyp (`Short`, `Number`) ist E0119; schreiben Sie `xs.sumBy { x -> x.doubleValue() }`. Für die Summe einer `Int`-Liste als `Double` schreiben Sie `(xs.sum() as Double)`.

`xs.min()` und `xs.max()` sind andere Methoden, nämlich die der Liste selbst. Sie liefern den Elementtyp und werfen bei einer leeren Liste `NoSuchElementException`. `Stats::min` und `Stats::max` liefern ein `Double`, bei einer leeren Liste `0.0`:

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.min()             // 10   (Int — the list's own min, not onion.Stats::min)
Stats::min(xs)       // 10.0 (Double, and 0.0 rather than a throw for [])
```

<!-- en: 09e6753e9f -->
## Modul Format

Gut lesbare, vom Gebietsschema unabhängige Formatierung (`onion.Format`): Tausendertrennung, Nachkommastellen, Größen und Zeitdauern. Für die Tausendertrennung einer ganzen Zahl verwenden Sie `Format::integer`; `Format::number` trennt die Tausender eines `Double` und rundet auf eine feste Zahl von Nachkommastellen.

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

Innerhalb eines Strings steht das Format nach einem Doppelpunkt. Es ist das von `printf`, ohne das `%`:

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

| Buchstabe | Für |
|---|---|
| `f`, `e`, `%` | jede Zahl; `%` multipliziert mit 100 |
| `d`, `x`, `X`, `o` | ganze Zahlen; jede andere Zahl wirft `IllegalArgumentException` |

`Format::number(price, ",.2f")` tut dasselbe mit einem Format aus einer Variablen. Das Dezimalzeichen ist immer `.`, unabhängig vom Gebietsschema.

Jede Funktion ist auch eine eingebaute Erweiterungsmethode ihres Zahlentyps (`Long` für `integer`/`bytes`/`duration`/`ordinal`, `Double` für `number`/`fixed`/`percent`):

```onion
(1536L).bytes()                   // "1.5 KB"
(3661L).duration()                // "1h 1m 1s"
(21L).ordinal()                   // "21st"
(0.756).percent(1)                // "75.6%"
(3.14159).fixed(2)                // "3.14"
```

<!-- en: 9afda27306 -->
## Modul Text

Textlayout für die Konsole (`onion.Text`): Zeilenumbruch, Einrückung und ausgerichtete Tabellen.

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

`wrap` und `table` messen die Breite in Terminalspalten: Ein Zeichen voller Breite (Japanisch, Chinesisch, Koreanisch) zählt als zwei. `wrap` bricht an Leerzeichen um und auch zwischen Zeichen voller Breite, sodass auch Text ohne Leerzeichen umbrochen wird:

```onion
Text::wrap("吾輩は猫である。名前はまだ無い。", 10)
// ["吾輩は猫で", "ある。名前", "はまだ無", "い。"]
```

Ein schließendes Satzzeichen (`。`, `」`) steht nie am Zeilenanfang, eine öffnende Klammer (`「`) nie am Zeilenende. Im Koreanischen trennen Leerzeichen die Wörter, deshalb wird ein koreanisches Wort nie geteilt: `Text::wrap("나는 학교에 갑니다", 10)` ist `["나는", "학교에", "갑니다"]`.

Jede Funktion ist auch eine eingebaute Erweiterungsmethode ihres Empfängers (`String` für `wrap`/`indent`/`dedent`, `List` für `table`):

```onion
"a long sentence ...".wrap(40)    // List of wrapped lines
"a\nb".indent("> ")                // "> a\n> b"
[["Name", "Dept"], ["Alice", "Eng"]].table()
```

<!-- en: 0033bf8ce0 -->
## Modul Proc

Prozesse aus Skripten starten (`onion.Proc`):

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

Jeder Befehl läuft direkt, ohne Shell: Ein String mit Pipes, Umleitungen oder `&&` geht unverändert an das Betriebssystem und wird nicht interpretiert. Für Shell-Syntax starten Sie ausdrücklich eine Shell: `Proc::capture("sh", "-c", "ls | wc -l")`.

`Proc::command` baut einen Befehl, der mehr als seine Argumente braucht:

```onion
val sorted = Proc::command("sort", "-r")
  .input("b\na\n")              // its standard input; without it, the input is empty
  .env("LC_ALL", "C")           // on top of the inherited variables; null removes one
  .dir("/tmp")                  // working directory
  .timeoutSeconds(5)            // or timeoutMillis(n)
  .run()                        // or capture() or exec(), as above
```

- Jeder Schritt gibt einen neuen Befehl zurück; Sie können also einen aufheben und erneut ausführen.
- Ein Befehl, der sein Zeitlimit überschreitet, wird samt den von ihm gestarteten Prozessen beendet. `run()` und `exec()` werfen dann eine Ausnahme, und `capture()` gibt ein Ergebnis zurück, dessen `timedOut()` true ist.

Zwei weitere Arten der Ausführung warten nicht auf das Ende:

```onion
val status = Proc::command("make", "test").eachLine { line -> println("> " + line) }

try (val api = Proc::command("node", "api.js").start()) {
  println(Http::get("http://localhost:3000/health"))
}                                       // stopped here
```

- `eachLine` führt den Block für jede Zeile der Standardausgabe aus, sobald sie eintrifft, und gibt den Exit-Status zurück. Eine Ausnahme aus dem Block hält den Befehl an.
- `start()` gibt ein `Proc.Running` zurück: `isRunning()`, `pid()`, `await()` (den Exit-Status), `stop()` und `timedOut()`. `stop()` beendet auch die Prozesse, die der Befehl gestartet hat, und bricht nach fünf Sekunden ab, was noch übrig ist.
- `start { line -> ... }` führt außerdem den Block für jede Zeile der Standardausgabe aus, in einem anderen Thread: Warten Sie dort auf das "listening" eines Servers.
- Die Standardfehlerausgabe geht an die Konsole, ebenso die Standardausgabe von `start()`.

<!-- en: a8fa4fa521 -->
## Modul Args

Kommandozeilenargumente lesen (`onion.Args`):

```onion
val parsed = Args::parse(args)
parsed.flag("verbose")                  // --verbose
parsed.option("out", "a.out")           // --out path (with default)
parsed.option("out")                    // --out path, or null if absent
parsed.intOption("level", 3)              // default only when absent; "--level x" throws
parsed.positional()                     // List of non-option arguments
```

Rufen Sie `flag`/`option` vor `positional()` auf: `--name value` ist entweder eine Option oder ein Schalter mit einem Positionsargument, und das entscheidet sich erst bei der Abfrage. Einem früher gelesenen `positional()` fehlt dieser Wert.

<!-- en: 15efa2a1fc -->
## Modul Cli

Damit lesen ein `def main(...)` auf oberster Ebene und ein `tool` ihre Argumente (`onion.Cli`; siehe [Tools und Berechtigungen](../guide/tools.md)). Um Argumente selbst zu lesen, verwenden Sie `Args` oben. `Cli` ist für ein Skript, das dieselben Regeln wie der erzeugte Code möchte:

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

Ein Schaltereintrag passt auf seinen eigenen Namen und auf dessen kebab-case-Schreibweise; `"makeSample?"` nimmt also `--make-sample` und `--makeSample` an.

`Cli::tryParse(args, specString)` gibt ein `Outcome[String[]]` zurück. Es gibt nichts aus und beendet das Programm nicht.

<!-- en: 33da8b06c7 -->
## Methoden der Collections

Eine Liste, eine Menge, eine Map und ein Array haben diese Methoden ohne Import:

```onion
xs.map { x -> x * 2 }.filter { x -> x > 0 }
people.sortedBy { p -> p.age() }        // a new List, youngest first
people.sortedBy { p -> [-p.age(), p.name()] }   // oldest first, then by name
```

Eine List oder ein `Pair` als Schlüssel wird Teil für Teil verglichen. Ein Schlüssel null kommt zuerst.

Ein Array gibt eine `List` zurück, auch ein `Int[]` oder ein `Byte[]`: `bytes.map { b -> b & 0xff }` ist eine `List[Int]`.

<!-- en: c6b033e6dc -->
### Eine Collection erzeugen

| Um zu erzeugen | Schreiben Sie |
|---|---|
| eine Liste | `[1, 2, 3]`, oder `[]` mit deklariertem Typ |
| eine Map | `["a": 1]`, oder `[:]` mit deklariertem Typ |
| eine Menge | `[1, 2].toSet`, oder `new HashSet[Int]()` |
| aufeinanderfolgende ganze Zahlen | `0..<5` (`(0..<5).toList` für eine Liste) |
| ganze Zahlen mit Schrittweite | `(0..<10).step(2)`, also `[0, 2, 4, 6, 8]` |
| einen Map-Eintrag | `new AbstractMap.SimpleEntry[String, String]("name", "Alice")` |
| eine Liste aus einem Array | `args.toList` |
| eine unveränderliche Liste | `Collections::unmodifiableList(xs)` |

Es gibt keine Klasse `Colls::`, die man aufrufen könnte. `Colls::map(xs, f)` ist E0003: Schreiben Sie `xs.map(f)`.

<!-- en: e802a289f3 -->
### Hilfsmethoden für Listen, Mengen und Maps

Alle lassen sich verketten:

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

`contains`, `isEmpty`, `size`, `get`, `containsKey` und `forEach` sind die eigenen Java-Methoden der Collection. Kam eine Liste aus Java und kann `null` sein, schreiben Sie `xs?.forEach(action)`.

<!-- en: d7d4f5d98b -->
### Stapel, Fenster und Auswertung mit einer Auswahlfunktion

Auch diese lassen sich verketten:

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

Hilfsfunktionen für einen HTTP-Client (mit dem HttpClient von Java 11+).

<!-- en: badaf40bdc -->
### GET-Anfragen

```
Http::get(url): String
Http::get(url, headers): String    // headers: ["Name1", "Value1", ...]
```

<!-- en: 65b7cc1e2b -->
### POST-Anfragen

```
Http::post(url, body): String
Http::postJson(url, jsonBody): String    // Sets Content-Type: application/json
Http::post(url, body, headers): String   // headers: as for get
```

<!-- en: 3cc72fd353 -->
### Das Response-Objekt

```
Http::getResponse(url): Response                  // status/body/headers, instead of just the body
Http::getResponse(url, headers): Response         // headers: as for get
Http::postResponse(url, body): Response
Http::postResponse(url, body, headers): Response
```

`Response` hat die Zugriffsmethoden `status(): Int`, `body(): String` und `headers(): List` (`r.status` ohne Klammern ruft dieselbe Methode auf), dazu `isOk(): Boolean` (2xx), `isError(): Boolean` (4xx/5xx) und `header(name): String?` (der erste Wert dieses Headers, Groß-/Kleinschreibung egal). Verwenden Sie sie, wenn Statuscode oder Header zählen und nicht nur der Body.

<!-- en: 77893e94cb -->
### Eine Anfrage zusammenstellen

Für eine beliebige Methode, eigene Header, einen Body und ein Zeitlimit stellen Sie die Anfrage zusammen und senden sie mit `send()`. `send()` gibt ein `Result[Http.Response, Http.HttpFailure]` zurück (siehe Modul Result oben), das zwei Ausgänge trennt:

- **`Ok(response)`**: Der Server hat geantwortet, *egal mit welchem Status*. Auch ein 404 oder 500 ist ein `Ok`; prüfen Sie `status`, `isOk()` oder `isError()` am `Response`.
- **`Err(failure)`**: Es kam keine Antwort. Das `Http.HttpFailure` sagt, warum.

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

Beide Ausgänge lassen sich auch nach Fällen unterscheiden. Die Typen kommen aus den Typargumenten des `Result`: `ok.value()` ist also ein `Http.Response` und `no.error()` ein `Http.HttpFailure`, und das `match` braucht kein `case _`:

```
Http::request("GET", url).send() match {
  case ok: Result.Ok => IO::println("HTTP #{ok.value().status}")
  case no: Result.Err => IO::println("no response (#{no.error().kind()})")
}
```

Die üblichen Kombinatoren von `Result` gelten. `fold` führt beide Ausgänge zu einem Wert zusammen, `map` bearbeitet die Antwort, und `do[Result]` verkettet Anfragen und hält bei der ersten an, die keine Antwort bekam:

```
val line = r.fold((f) -> "no response: #{f.kind()}", (res) -> "HTTP #{res.status}")
val body = r.map { res -> res.body }.getOrElse("")
val both = do[Result] {
  a <- Http::request("GET", urlA).send()
  b <- Http::request("GET", urlB).send()
  yield a.status + b.status
}
```

Für ein Skript, das ohne Antwort einfach anhalten soll, verwenden Sie `sendOrThrow()`. Es gibt das `Response` zurück und wirft die ursprüngliche Ausnahme weiter: `java.net.http.HttpTimeoutException` oder eine andere `java.io.IOException`. `send().getOrThrow()` würde dagegen den Text des Fehlers in eine `RuntimeException` verpacken.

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

- `kind` ist einer dieser Werte:
  - `"timeout"`: Das Zeitlimit der Anfrage ist abgelaufen.
  - `"connect"`: Es kam keine Verbindung zustande. Dazu zählen eine Ablehnung, ein unbekannter oder nicht erreichbarer Host, das 30-Sekunden-Limit für den Verbindungsaufbau und ein gescheiterter TLS-Handshake.
  - `"io"`: Die Verbindung brach beim Senden oder Empfangen ab.
- Der Verbindungsaufbau ist auf 30 Sekunden begrenzt, mit oder ohne Zeitlimit der Anfrage.
- Eine `Request` ist unveränderlich: Jeder Schritt gibt eine neue zurück. Eine Grundanfrage mit Headern zur Anmeldung lässt sich also gemeinsam nutzen und erweitern.
- Programmierfehler sind keine Ausgänge. Sie werfen `IllegalArgumentException` in dem Schritt, der sie enthält, nicht erst bei `send()`. Dazu gehören:
  - eine fehlerhafte URL oder Methode
  - ein Headername oder -wert, der null ist
  - ein Header, den der JDK-Client selbst verwaltet (`Host`, `Content-Length`, ...)
  - ein Zeitlimit, das nicht positiv ist
- Eine URL von außerhalb des Programms, etwa eine Benutzereingabe, ist kein Programmierfehler. Prüfen Sie sie zuerst: `if !Http::isUrl(text) { ... }`. Das betrachtet nur den Text; der Host kann also immer noch in Ihrem eigenen Netz liegen.
- Effekte: Das Zusammenstellen ist rein. `send()`/`sendOrThrow()` sind `net`, und `download` ist `net` und `write`. `--plan` verfolgt die Schritte bis zu einer literalen URL zurück und zeigt deren Host (`net api.example.com`).

<!-- en: 8762da3d53 -->
### Binäre Bodys und Downloads

```
Http::getBytes(url): byte[]
Http::download(url, path): Long          // streams to disk; returns the size in bytes
response.bytes(): byte[]                 // on any Http.Response
```

- `getBytes` und `download` werfen bei einem anderen Status als 2xx `IOException`. Eine Fehlerseite wird nie als die Datei gespeichert.
- `download` hält nie den ganzen Body im Speicher. Die Datei erscheint erst, wenn alles angekommen ist; eine verlorene Verbindung lässt die alte Datei also unverändert.
- Für einen Download, der einen Header braucht, stellen Sie die Anfrage zusammen: `Http::request("GET", url).header("Authorization", "Bearer t").download("report.pdf")`.
- `response.body()` dekodiert mit dem Zeichensatz, den der Server nennt, und mit UTF-8, wenn er keinen nennt.

<!-- en: 304bc77c80 -->
### Weitere Methoden

```
Http::put(url, body): String
Http::delete(url): String
```

<!-- en: 4e94fc105a -->
### WebSocket-Client

`Http::webSocket(url)` öffnet eine Verbindung, auf der beide Seiten jederzeit senden können:

```onion
import { onion.Http }

try (val socket = Http::webSocket("wss://example.com/feed", ["Authorization", "Bearer t"])) {
  socket.send("subscribe")
  socket.eachText { text -> println(text) }
}
```

| Methode | Wirkung |
|---|---|
| `send(text)`, `send(bytes)` | sendet eine Nachricht |
| `receive()` | wartet auf die nächste Nachricht, als Text; null, sobald die Verbindung geschlossen ist |
| `receive(millis)` | gibt nach dieser Zeit auf, mit null; `isOpen()` unterscheidet die beiden Fälle |
| `receiveBytes()` | die nächste Nachricht als Bytes |
| `eachText { text -> }` | läuft für jede Nachricht, bis die Verbindung geschlossen wird |
| `close()`, `isOpen()`, `closeStatus()` | beendet sie; ob sie offen ist; der Status, mit dem die andere Seite geschlossen hat |

- Die Header sind optional: Namen und Werte im Wechsel.
- Keine Verbindung ist eine `IOException`, mit dem Status, wenn der Server ablehnt (`the server answered 404`).
- Bricht die Verbindung ab, wirft `receive()` eine `IOException`. Ein normales Ende ergibt null.
- Nachrichten warten der Reihe nach, bis Sie sie abholen. Ab 1000 wartenden Nachrichten muss auch der Absender warten.

<!-- en: c27a663dfd -->
### Hilfsfunktionen für URLs

```
Http::isUrl(str): Boolean                // an absolute http or https URL
Http::encodeUrl(str): String
Http::decodeUrl(str): String            // same as Codec::urlDecode
Http::buildQuery(params): String        // params: alternating keys and values
Http::buildUrl(baseUrl, params): String // appends "?"/"&" + buildQuery(params)
```

<!-- en: 696d5ce6dd -->
### Beispiel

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

Das Objekt hinter dem Literal `http"…"` (dynamische Form: `http(url)`), das `onion.Resources::http` zurückgibt. Es fasst eine URL mit den Anfragemethoden für diesen Endpunkt zusammen; Abrufen und Lesen passt also in einen Ausdruck:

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

`read(shape)` sendet ein GET und liest den Body mit dem übergebenen `Shape[T]`. Ein Fehler bei der Übertragung oder beim Lesen trägt diese URL im resultierenden `Defect` (er sagt also, *welcher Endpunkt*):

```onion
val o: Outcome[Config] = http"https://api.example.com/config".read(shape)   // Outcome[T], not an exception
```

`eachLine(shape)` sendet ein GET und liest einen Wert pro Zeile des Bodys. Es behält sowohl die gelesenen Zeilen als auch die `Defect`s der übrigen, jeweils mit ihrer Zeile in der Antwort. Ein Übertragungsfehler ist ein einzelner Defekt, keine Ausnahme:

```onion
val results: List[Outcome[Row]] = http"https://api.example.com/feed".eachLine(shape)
```

`request(method)` gibt Ihnen die volle Zusammenstellung von `Http::request`, bereits mit der URL dieser Ressource, für alles, was die Methoden oben nicht abdecken: einen Header, ein Zeitlimit, einen Body bei beliebiger Methode oder den Status der Antwort:

```onion
val res = http"https://api.example.com/x".request("GET")
  .header("Authorization", "Bearer t")
  .timeoutSeconds(5)
  .send()                                // Result[Http.Response, Http.HttpFailure]
```

---

<!-- en: 6d1a0c8fca -->
## DateTime

Hilfsfunktionen für Datum und Uhrzeit mit Millisekunden seit der Unix-Epoche.

<!-- en: 0a1db92965 -->
### Aktuelle Zeit

```
DateTime::now(): Long              // Current epoch milliseconds
DateTime::nowString(): String      // ISO format (local timezone)
DateTime::nowString(pattern): String
```

<!-- en: b7a8ecfb8a -->
### Einlesen

```
DateTime::parse(isoString): Long
DateTime::parse(dateTime, pattern): Long
```

`parse(isoString)` nimmt `2026-11-11`, `2026-11-11T10:00[:00]` (lokale Zeitzone) und einen Wert mit `Z` oder Versatz (`2026-11-11T10:00:00+09:00`) an, der ein genauer Zeitpunkt ist.

<!-- en: 86885d20b2 -->
### Formatieren

```
DateTime::format(epochMillis): String
DateTime::format(epochMillis, pattern): String
```

<!-- en: 2e46e64276 -->
### Bestandteile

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
### Rechnen

```
DateTime::addDays(epochMillis, days): Long
DateTime::addHours(epochMillis, hours): Long
DateTime::addMinutes(epochMillis, minutes): Long
DateTime::addSeconds(epochMillis, seconds): Long
DateTime::addMonths(epochMillis, months): Long
DateTime::addYears(epochMillis, years): Long
```

`addDays`, `addMonths` und `addYears` verschieben das Kalenderdatum und behalten die Ortszeit bei, auch über eine Umstellung auf Sommer- oder Winterzeit hinweg. `addHours`, `addMinutes` und `addSeconds` addieren verstrichene Zeit.

<!-- en: 453bd32ab3 -->
### Vergleichen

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
### Erzeugen

```
DateTime::of(year, month, day): Long
DateTime::of(year, month, day, hour, minute, second): Long
DateTime::today(): Long                 // = startOfDay(now())
DateTime::startOfDay(epochMillis): Long
DateTime::endOfDay(epochMillis): Long
```

<!-- en: d7fed8272b -->
### Beispiel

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

TCP-Sockets. `Http` stellt Anfragen; dieses Modul spricht jedes Protokoll und nimmt Verbindungen an.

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

`Net::connect(host, port, timeoutMillis)` gibt nach dieser Zeit auf, statt auf das Limit des Betriebssystems zu warten, das bei einem verlorenen Paket über eine Minute betragen kann.

Eine Verbindung liest mit `readLine()` (null am Ende des Stroms), `readAll()` (UTF-8, bis die Gegenseite schließt) und `readBytes()`; sie schreibt mit `write(text)`, `writeLine(text)` (hängt CRLF an, wie es zeilenbasierte Protokolle erwarten) und `writeBytes(bytes)`. Jeder Schreibvorgang wird sofort gesendet, nichts bleibt in einem Puffer liegen. `timeout(millis)` begrenzt das Warten beim Lesen, `closeWrite()` schließt nur das Schreiben, um das Ende anzuzeigen, während weiter gelesen wird, `close()` darf mehrfach aufgerufen werden, und `conn.isClosed()` sagt, ob sie schon geschlossen ist.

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

Port 0 bittet das Betriebssystem um einen freien Port, und `port()` nennt den gewählten; so lässt sich ein Server testen, ohne eine Nummer zu raten. Mit `"localhost"` bleibt er vom Netz getrennt; mit `null` als Host lauscht er an allen lokalen Adressen. Um einen in `accept()` wartenden Thread zu lösen, schließen Sie den Listener; `listener.isClosed()` sagt, ob das geschehen ist.

`Net::listen(port)` ist die Kurzform dieses letzten Falls: Es lauscht an allen lokalen Adressen mit einer Warteschlange von 50 Verbindungen, wie `Net::listen(null, port, 50)`.

Fehler enthalten die betroffene Adresse; ein `catch` in Onion nennt also den Host, statt nur „connection refused“ zu sagen.

---

<!-- en: 1568392534 -->
## Server

Ein Server für HTTP/1.1 und WebSocket, in Onion geschrieben und ohne Abhängigkeiten.

<!-- en: 1151ded1ef -->
### Server::start

```onion
val server = Server::start("localhost", 8080)
server.get("/hello/:name") { req -> Server::text("hi " + req.param("name")) }
server.await()
```

`Server::start(port)` lauscht an allen lokalen Adressen, `Server::start(host, port)` an einer. Port 0 bittet das Betriebssystem um einen freien Port, den `port()` dann nennt. `await()` wartet, bis der Prozess endet. `stop()` hält den Server an; siehe [Anhalten](#stopping).

<!-- en: 728911f4e7 -->
### Routen

Eine Route besteht aus einer Methode und einem Pfad. Ein Abschnitt `:name` passt auf jeden Abschnitt, und `req.param("name")` gibt ihn dekodiert zurück:

```onion
server
  .get("/todos/:id") { req -> Server::text("todo " + req.param("id")) }
  .post("/todos") { req -> Server::text(req.body()).withStatus(201) }
  .delete("/todos/:id") { req -> Server::status(204, "") }
```

| Methode | Bedient |
|---|---|
| `get`, `post`, `put`, `delete`, `patch` | diese HTTP-Methode; `get` beantwortet auch HEAD |
| `route(method, path, handler)` | jede andere Methode, etwa `"OPTIONS"` |
| `handle(path, handler)` | alle Methoden |
| `files(prefix, directory)` | die Dateien in einem Verzeichnis (siehe unten) |
| `spa(directory)` | eine Single-Page-Anwendung: ihre Dateien und `index.html` für die Adressen, die sie selbst verarbeitet |
| `handleAll(handler)` | alles, worauf sonst nichts passte |

- **Die wörtlichere Route gewinnt.** `/todos/new` wird vor `/todos/:id` gewählt, egal in welcher Reihenfolge sie hinzukamen.
- **Ohne `handleAll`** ergibt ein bekannter Pfad mit einer anderen Methode ein 405 mit `Allow`-Header und ein unbekannter Pfad ein 404.
- **Ein Handler, der eine Ausnahme wirft**, ergibt ein 500. Der Server läuft weiter.

In `handleAll` können Sie auch mit `match` unterscheiden, wenn Pfade ein Muster brauchen:

```onion
server.handleAll((req) -> req.path() match {
  case re"/users/(\d+)" (id) => Server::json("{\"id\":" + id + "}")
  case "/health" => Server::text("ok")
  case _ => Server::notFound()
})
```

<!-- en: 30ab5ba745 -->
### Statische Dateien

```onion
server.files("/assets", "public")      // GET /assets/app.css is public/app.css
```

- Der Inhaltstyp ergibt sich aus der Dateiendung.
- Ein Verzeichnis antwortet mit seiner `index.html`.
- Dateien werden von der Platte gesendet; eine große füllt also nicht den Speicher.
- Nichts außerhalb des Verzeichnisses wird ausgeliefert: weder über `..` noch über einen symbolischen Link.
- Ein Name, der mit einem Punkt beginnt, etwa `.env`, ergibt ein 404. `.well-known` ist die Ausnahme.

`files`, `spa` und `Server::file` senden nicht mehr, als der Client braucht:

| Der Client | Erhält |
|---|---|
| hat die Datei schon (`If-None-Match`, `If-Modified-Since`) | ein 304 ohne den Inhalt |
| fragt nach einem Teil (`Range`), wie ein Videoplayer oder `curl -C -` | ein 206 mit diesem Teil, oder ein 416, wenn es ihn nicht gibt |
| fragt nach mehreren Teilen zugleich | die ganze Datei |

- Eine Datei trägt `ETag` und `Last-Modified`, gebildet aus ihrer Zeit und Größe.
- Sie wird mit `Cache-Control: no-cache` gesendet: Der Browser behält sie, fragt aber jedes Mal, ob sie sich geändert hat.
- Eine Datei mit einem Datum vor 1981 erhält nichts davon. Reproduzierbare Builds geben jeder Datei ein solches Datum; es sagt also nichts über die Version.

Bei Dateien, deren Name sich mit dem Inhalt ändert, wie in einem Vite-Build, sparen Sie sogar die Frage:

```onion
server.use { req, next ->
  val answer = next.handle(req)
  if req.path().startsWith("/assets/") && answer.status() == 200 {
    answer.withHeader("Cache-Control", "public, max-age=31536000, immutable")
  } else { answer }
}
```

<!-- en: 12063746ae -->
### Komprimierung

Text, JSON, Skripte, SVG und WebAssembly gehen als gzip an Clients, die es annehmen. Das gilt für Dateien, Handler und eine `WebApi` gleichermaßen. Antworten unter 1 KiB werden unverändert gesendet.

- `server.compress(false)` schaltet sie ab.
- `withHeader("Cache-Control", "no-transform")` lässt eine Antwort unverändert. Tun Sie das, wenn eine Antwort sowohl ein Geheimnis als auch Text enthält, den ein Fremder wählen kann: Die komprimierte Länge verrät etwas über das Geheimnis.
- Auch ein Handler, der bei einem 200 `ETag` oder `Last-Modified` setzt, bekommt das 304.

<!-- en: 08b380d1cc -->
### Anfrage

| Methode | Rückgabe |
|---|---|
| `method()`, `path()` | der Pfad ohne den Abfragestring |
| `param(name)` | worauf `:name` passte; ein Fehler, wenn die Route keinen solchen Namen hat |
| `longParam(name)` | dasselbe als `Long`; alles außer einer ganzen Zahl ergibt ein 404 |
| `params(shape)` | die Abfrageparameter als Record, anhand seines `json`-Shapes; was nicht passt, ergibt ein 422 |
| `params()`, `query()` | die Abfrageparameter als `Map`; der rohe Abfragestring, `""`, wenn er fehlt |
| `body()`, `bytes()` | der Body als UTF-8-Text oder so, wie er gesendet wurde |
| `header(name)`, `headers()` | ein Header oder null; alle als `Map` |
| `cookie(name)`, `cookies()` | ein Cookie oder null; alle als `Map` |

Der Body wird vollständig gelesen, bevor der Handler läuft. Ein Body über 10 MiB ergibt ein 413 und erreicht keinen Handler. `server.maxBodySize(bytes)` ändert die Grenze, `server.maxBodySize("/videos", bytes)` die eines einzelnen Pfads.

<!-- en: 9b7ca06022 -->
### Formulare und Uploads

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

| Methode | Rückgabe |
|---|---|
| `form.value(name)`, `form.values(name)`, `form.names()` | der erste Text eines Feldes oder null; alle; die Namen der Felder |
| `form.file(name)`, `form.files(name)` | die erste Datei eines Feldes oder null; alle |
| `upload.saveTo(path)` | nichts; schreibt eine neue Datei |
| `upload.open()`, `upload.bytes()`, `upload.size()` | der Inhalt als Strom oder im Speicher; seine Länge |
| `upload.fileName()`, `upload.contentType()` | was der Client angibt. Vertrauen Sie keinem von beiden |

- `req.form()` liest `multipart/form-data` und `application/x-www-form-urlencoded`. Alles andere ergibt ein 415.
- **Ein langer Body füllt nicht den Speicher.** Über 1 MiB wartet er in einer temporären Datei, die gelöscht wird, sobald die Anfrage beantwortet ist. Die Dateien aller Anfragen belegen höchstens die Hälfte des freien Plattenplatzes.
- `req.open()` liest jeden Body als Strom, und `req.size()` ist seine Länge.
- Speichern Sie einen Upload unter einem Namen, den Sie gewählt haben. Der Name des Clients kann alles Mögliche sein.

<!-- en: 311acb82b8 -->
### Lange Antworten

`Server::stream` schreibt einen Body Stück für Stück; er muss also nie in den Speicher passen:

```onion
server.get("/numbers.csv") { req ->
  Server::stream("text/csv") { out ->
    foreach i in 1..1000000 { out.write((i + "\n").getBytes("UTF-8")) }
  }
}
```

- Er wird geschrieben, nachdem der Handler zurückgekehrt ist; ein langsamer Client belegt also keinen Handler-Platz.
- Wirft er eine Ausnahme, wird die Verbindung getrennt. Der Client erkennt daran, dass der Body nicht vollständig ist.
- `out.flush()` sendet, was bisher vorliegt.

<!-- en: e9a6bab46e -->
### Anhalten

`stop()` nimmt keine Verbindungen mehr an, wartet auf die laufenden Anfragen und schließt dann den Rest. Feeds und WebSockets werden zuerst geschlossen.

- Es wartet höchstens 5 Sekunden; `server.graceSeconds(n)` ändert das. Was bis dahin nicht fertig ist, wird abgebrochen.
- Ein Server in `await()` hält genauso an, wenn der Prozess SIGTERM oder Ctrl-C erhält.
- `server.onStop { db.close() }` läuft, sobald das erledigt ist. Mehrere Aktionen laufen in der Reihenfolge, in der sie hinzukamen; eine, die eine Ausnahme wirft, wird protokolliert und hält die anderen nicht auf.
- Bleiben Sie unter der Zeit, die das System lässt, bevor es den Prozess beendet: 10 Sekunden bei Docker, 30 bei Kubernetes.

<!-- en: 4ce277ea2e -->
### HTTPS

```onion
val server = Server::startHttps(443, Server::certificate("fullchain.pem", "privkey.pem"))
server.redirectHttp(80)          // sends plain HTTP to HTTPS
server.strictTransport(300L)     // tells browsers to use HTTPS only
```

- Die Dateien sind im PEM-Format, wie certbot, acme.sh und mkcert sie schreiben. Ein Schlüssel mit Passphrase wird abgelehnt.
- **Ein erneuertes Zertifikat braucht keinen Neustart.** Die Dateien werden jede Minute geprüft. Solange die neuen nicht lesbar sind, bleibt das alte Zertifikat, und das Log sagt, warum.
- Er spricht TLS 1.3 sowie TLS 1.2 mit Chiffren, die Forward Secrecy bieten.
- **Browser verwenden von selbst HTTP/2**, und für Ihre Handler ändert sich nichts. Eine Verbindung trägt bis zu 100 Anfragen gleichzeitig. `server.http2(false)` schaltet es ab. WebSockets und einfaches HTTP bleiben bei HTTP/1.1.
- `redirectHttp` gibt den Listener des anderen Ports zurück, der mit dem Server anhält.
- `strictTransport(seconds)` lässt sich nicht zurücknehmen, bis die Zeit um ist. Beginnen Sie mit einer kurzen.
- `req.isSecure()` sagt, ob der Client HTTPS verwendet hat; `Sessions` markiert sein Cookie dann als `Secure`.
- `metrics()` enthält `tls_certificate_expires_timestamp_seconds`, damit Sie vor dem Ablauf gewarnt werden.
- Mehrere Namen: `Server::certificate(...) + Server::certificate(...)`. Jeder Client erhält das Zertifikat für den Namen, nach dem er fragt, und das erste, wenn es keines gibt.

<!-- en: b4bbf416fb -->
### Zertifikate von Let's Encrypt

```onion
val server = Server::startHttps(443, Server::letsEncrypt("you@example.com", ["example.com"], "certificates"))
server.redirectHttp(80)          // needed: Let's Encrypt looks here for the proof
```

Der Server holt das Zertifikat selbst und erneuert es, wenn noch ein Drittel seiner Zeit übrig ist.

- Die Namen müssen bereits auf diese Maschine zeigen, und Port 80 muss vom Internet aus erreichbar sein.
- Bis das erste Zertifikat da ist, meist einige Sekunden, werden HTTPS-Verbindungen abgelehnt.
- **Behalten Sie das Verzeichnis**, hier `certificates`, von einem Deployment zum nächsten. Es enthält den Schlüssel des Kontos und das Zertifikat, und Let's Encrypt begrenzt, wie viele es pro Woche für dieselben Namen ausstellt.
- Schlägt es fehl, sagt das Log, warum. Es versucht es nach 15 Minuten erneut, danach immer seltener.
- Ein Name mit Stern (`*.example.com`) wird abgelehnt: Über Port 80 lässt er sich nicht nachweisen.
- Mit diesem Aufruf akzeptieren Sie die Bedingungen von Let's Encrypt.
- `Server::acme(directoryUrl, email, names, directory)` verwendet eine andere Zertifizierungsstelle. Probieren Sie es zuerst mit der Testumgebung von Let's Encrypt, `https://acme-staging-v02.api.letsencrypt.org/directory`.
- Stehen mehrere Server hinter einem Namen, beziehen Sie das Zertifikat anderswo und verwenden `Server::certificate`.

<!-- en: 025b4bf048 -->
### Zugriffslog

`server.accessLog()` schreibt über [`Log`](#log-module) eine Zeile für jede Anfrage, sobald sie beantwortet ist:

```text
2026-12-22T09:25:23.120+09:00 INFO  request id=5f0c2a91b3d4e687 method=GET path=/todos/7 status=200 ms=3 bytes=41 client=127.0.0.1
```

- `ONION_LOG_FORMAT=json` macht aus jeder Zeile ein JSON-Objekt, für einen Log-Sammler.
- Ein Status ab 500 ist eine Warnung; `ONION_LOG=warn` zeigt also nur diese.
- Eine Ausnahme aus einem Handler ist eine Fehlerzeile mit ihrem Stacktrace und derselben `id`.
- `req.id()` liefert diese `id` für Ihre eigenen Zeilen: `Log::info("paid", ["id": req.id()])`. Nach `server.behindProxy(true)` ist es die `X-Request-Id` des Proxys, falls vorhanden.
- `cut=true` bedeutet, dass der Client weg war, bevor die Antwort draußen war. Eine Zeile mit `refused` ist eine Verbindung, die keine gültige Anfrage gesendet hat.
- Abfrage, Header und Cookies werden ausgelassen, denn sie können Geheimnisse enthalten.

<!-- en: ef024d7ddd -->
### Metriken

`server.metrics()` gibt Zähler und Zeiten als den Text zurück, den Prometheus liest. Liefern Sie ihn dort aus, wo nur Ihre Überwachung hinkommt, etwa über einen zweiten Server auf `localhost`:

```onion
Server::start("localhost", 9100).get("/metrics") { req -> Server::text(server.metrics()) }
```

| Metrik | Aussage |
|---|---|
| `http_requests_total` | Antworten, nach `method`, `route` und `status` |
| `http_request_duration_seconds` | ein Histogramm ihrer Dauer, nach `method` und `route` |
| `http_requests_refused_total`, `http_requests_cut_total` | fehlerhafte oder langsame Anfragen; zu früh gegangene Clients |
| `http_requests_in_flight`, `http_requests_waiting` | aktuelle Anfragen; die, die auf `maxConcurrent` warten |
| `http_connections_open`, `http_websockets_open` | aktuelle Verbindungen |
| `jvm_heap_used_bytes`, `jvm_heap_max_bytes` | Speicher |

`route` ist das Muster der Route, etwa `/todos/:id`; es gibt also nie mehr Zeitreihen als Routen. Dateien sind `(file)`, die Seiten von `spa` `(app)`, `handleAll` `(other)` und alles andere `(none)`.

<!-- en: f7dd44497a -->
### Grenzen

| Grenze | Was darüber hinaus geschieht |
|---|---|
| 64 Handler gleichzeitig; `server.maxConcurrent(n)` ändert das | weitere Anfragen warten, bis sie an der Reihe sind |
| 10.000 offene Verbindungen | eine neue wird geschlossen |
| davon 2500 für einen Client; `server.maxConnectionsPerClient(n)` ändert das | eine neue wird geschlossen |
| keine Grenze für Anfragen; `server.limitRequests(600, 60L)` erlaubt einem Client 600 pro Minute | 429 mit `Retry-After` |
| 64 KiB für Anfragezeile und Header | 431 |
| 10 s für den TLS-Handshake | die Verbindung wird geschlossen |
| 30 s für die Header und zwischen Anfragen auf einer Verbindung | 408, oder die Verbindung wird geschlossen |
| ein Body, der nach einer Minute Schonfrist langsamer als mit 1000 Bytes pro Sekunde ankommt | 408 |
| gerade empfangene Bodys, die ein Viertel des Heaps füllen | 503 |
| ein Client, der von einer längeren Antwort weniger als 64 KiB pro Minute abnimmt | die Verbindung wird geschlossen |

- Erhöhen Sie `maxConcurrent`, wenn Handler meist auf eine Datenbank oder einen anderen Dienst warten.
- Ein langsamer Client belegt eine Verbindung, aber nie einen Handler-Platz.
- **Ab Java 24 kosten Tausende gleichzeitiger Verbindungen wenig:** Sie bekommen virtuelle Threads.
  - Kurze Handler laufen ebenfalls darauf. Mindestens ein Prozessor bleibt immer frei von Handlern; eine lange Berechnung hält also niemanden auf.
  - Wenn Berechnungen an anderer Stelle, etwa in `Future::async`, alle Prozessoren belegen, fügt der Server innerhalb von etwa einer halben Sekunde Threads hinzu.
  - `ONION_JAVA_OPTS=-Donion.server.virtualThreads=false` schaltet sie ab. Unter Java 21 bis 23 schaltet `=true` sie ein, aber Berechnungen in `Future::async` können den Server dann aufhalten.
- Ein Client ist eine IPv4-Adresse oder ein IPv6-/64-Netz. Ein Büro oder ein Mobilfunknetz kann sich eine Adresse teilen; lassen Sie also etwas Spielraum.
- Nach `server.behindProxy(true)` werden Verbindungen nicht pro Client gezählt, und `limitRequests` richtet sich nach `X-Forwarded-For`.
- Die Verbindungsgrenze nimmt diese Maschine selbst aus, sofern Sie sie nicht setzen.

<!-- en: 5a48f7bf29 -->
### Antwort

| Funktion | Antwort |
|---|---|
| `Server::text`, `Server::json`, `Server::html` | 200 mit Text dieses Typs |
| `Server::bytes(content, contentType)` | 200 mit Bytes |
| `Server::file(path)` | 200 mit einer Datei, von der Platte gesendet |
| `Server::notFound()` | 404 |
| `Server::status(code, body)` | alles andere |
| `throw Server::failure(code, message)` | ein Fehler, aus beliebiger Tiefe in einem Handler, als Problem-JSON |

`Server::file` liefert genau den angegebenen Pfad aus. Damit der Client die Datei wählen kann, verwenden Sie `files`.

Antworten sind unveränderlich; `withStatus`, `withHeader` und `withCookie` geben also eine neue zurück:

```onion
val r = Server::json("{\"a\":1}").withStatus(201).withHeader("X-Test", "yes")
```

Eine Antwort zu bilden berührt keinen Socket; ein Handler lässt sich also für sich testen: Lesen Sie die Antwort mit `status()`, `body()`, `bytes()` und `header(name)` aus.

<!-- en: fbaa30d251 -->
### Cookies

```onion
val signedIn = Server::text("hi").withCookie("sid", token)
val forAnHour = Server::text("hi").withCookie(Server::cookie("sid", token).maxAgeSeconds(3600).secure(true))
val signedOut = Server::text("bye").withoutCookie("sid")
```

- Standardmäßig hält ein Cookie, bis der Browser geschlossen wird, gilt für alle Pfade und ist `HttpOnly` und `SameSite=Lax`.
- `Server::cookie` gibt ein `Server.Cookie` zurück. Seine Schritte sind `maxAgeSeconds`, `path`, `domain`, `secure`, `httpOnly` und `sameSite`.
- `req.setCookie(cookie)` setzt eines aus einem Handler, der kein `Response` zurückgibt.
- Der Wert darf beliebiger Text sein. Was ein Cookie nicht enthalten kann, wird prozentkodiert, und `req.cookie` dekodiert es.

<!-- en: f1042f4b6c -->
### WebSocket

`server.webSocket(path) { socket -> ... }` legt eine Route für eine Verbindung an, auf der beide Seiten jederzeit senden können:

```onion
server.webSocket("/rooms/:id") { socket ->
  if !rooms.contains(socket.param("id")) { throw Server::failure(404, "no such room") }
  socket.send("welcome")
  socket.onText { text -> socket.send("you said " + text) }
  socket.onClose { println("gone") }
}
```

| Methode | Wirkung |
|---|---|
| `send(text)`, `send(bytes)` | sendet eine Nachricht und kehrt sofort zurück; ein zu langsamer Client wird getrennt |
| `onText { text -> }`, `onBytes { bytes -> }` | läuft für jede Nachricht, eine nach der anderen |
| `onClose { }` | läuft einmal, wie auch immer die Verbindung endete |
| `close()`, `isOpen()` | beendet sie; ob sie noch Nachrichten annimmt |
| `request()`, `param(name)` | die Anfrage, die sie geöffnet hat |

- Der Handler läuft, bevor die Verbindung geöffnet wird, und kann sie ablehnen, indem er `Server::failure` wirft.
- Eine Seite mit anderem Ursprung wird mit 403 abgelehnt, denn ihr Browser würde die Cookies des Benutzers mitsenden.
- Eine Nachricht ist höchstens so lang, wie `maxBodySize` erlaubt.
- Um typisierte Werte an eine Seite zu senden, verwenden Sie `events` von `WebApi`; das nimmt Ihnen all dies ab.

<!-- en: ce1baec548 -->
### Filter

`server.use { req, next -> ... next.handle(req) ... }` läuft um jede Anfrage herum. Der zuerst hinzugefügte ist der äußerste. Ein Filter kann selbst antworten oder die Antwort von `next` ändern.

<!-- en: f798451c45 -->
### WebApi

`server.api("/api")` gibt eine `WebApi` zurück, eine JSON-API, deren Handler mit Records arbeiten:

```onion
val api = server.api("/api")
api.get("/todos").returns(Todo::doc().list()) { req -> store.all() }
api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> store.add(draft) }
api.delete("/todos/:id").runs { req -> store.remove(req.longParam("id")) }
```

| Methode | Wirkung |
|---|---|
| `get`, `post`, `put`, `patch`, `delete` | beginnt eine Route; `takes`, `returns` und `runs` schließen sie ab |
| `query(shape)` | nach `get(path)` und Ähnlichem: übergibt dem Handler die Abfrageparameter als Record |
| `events(path, shape)` | ein Feed; `send(value)` sendet an jede lauschende Seite, `listeners()` zählt sie. Ein abschließendes `{ req -> ... }` kann einen Zuhörer ablehnen, indem es eine Ausnahme wirft |
| `events(path, shape, query)` | dasselbe für Seiten, die typisierte Abfrageparameter senden; die Prüfung ist `{ req, query -> ... }` |
| `feed.send(value) { page -> ... }` | sendet nur an die Seiten, die die Bedingung auswählt, etwa anhand von `page.param("id")` |
| `feed.onOpen { page -> ... }`, `feed.onClose { page -> ... }` | läuft, wenn eine Seite zu lauschen beginnt, und sobald sie weg ist; `page.send(value)` sendet nur an diese Seite, `page.request()` ist ihre Anfrage |
| `typescript()`, `javascript()` | der Client für den Browser, mit und ohne Typen |
| `allowOrigin(origin)` | lässt eine von anderem Ursprung ausgelieferte Anwendung die API aufrufen |

Der Client wird auch als `client.js` unter dem Präfix ausgeliefert. Die Anleitung ist [Webanwendungen](../guide/web-apps.md).

<!-- en: 9937bd624b -->
### Sessions

`Sessions[T]` merkt sich über ein Cookie, wer angemeldet ist. `T` ist, was eine Sitzung enthält, etwa die ID eines Benutzers:

```onion
val logins = new Sessions[String]()
logins.start(req, "ali")                 // signs in, and sets the cookie
val name: String? = logins.find(req)     // null when nobody is signed in
val sure: String = logins.require(req)   // or answers 401
logins.end(req)                          // signs out
```

| Methode | Legt fest |
|---|---|
| `lifetimeSeconds(n)` | wie lange eine unbenutzte Sitzung hält; ohne Angabe zwei Wochen |
| `cookieName(name)` | den Namen des Cookies; ohne Angabe `sid` |
| `secure(true)` | immer `Secure` am Cookie, nicht nur hinter HTTPS |

Sitzungen bleiben im Speicher, sofern kein Speicherort angegeben ist:

- `new Sessions[String](Sessions::database(db))` hält sie in einer Datenbank; sie überstehen also einen Neustart.
- `Sessions::database(db, shape)` speichert einen Record; ein drittes Argument benennt die Tabelle.
- Ein eigener `Sessions.Store` hält sie an jedem anderen Ort.

<!-- en: 45b6797439 -->
### RateLimit

`new RateLimit(times, seconds)` begrenzt, wie oft etwas versucht werden darf, gezählt für jeden Schlüssel:

| Methode | Wirkung |
|---|---|
| `take(key)` | zählt einen Versuch; einer zu viel ergibt ein 429 mit `Retry-After` |
| `tryTake(key)` | dasselbe, gibt aber `false` zurück |
| `clear(key)` | beginnt für den Schlüssel von vorn |

`req.clientAddress()` ist ein guter Schlüssel. Nach `server.behindProxy(true)` ist es die Adresse, die der Proxy meldet, nicht seine eigene.

---

<!-- en: b4431a7a99 -->
## Archive

Zip und gzip (`onion.Archive`). Tar gibt es nicht.

```onion
Archive::zip("out.zip", ["a.txt", "b.txt"])
Archive::zipDir("site.zip", "site")          // keeps paths relative to "site"
val names = Archive::entries("out.zip")      // without extracting
val written = Archive::unzip("out.zip", "extracted")

Archive::gzipFile("big.log", "big.log.gz")   // streams, rather than reading it all in
Archive::gunzipFile("big.log.gz", "big.log") // and the reverse
val bytes = Archive::gunzip(Archive::gzip(text.getBytes()))
```

- **`unzip` schreibt nichts außerhalb des Zielverzeichnisses.** Ein Eintrag namens `../../.ssh/authorized_keys` (der „Zip Slip“-Angriff) wirft eine Ausnahme, deren Meldung den Eintrag nennt.
- `unzip` gibt absolute Pfade zurück, auch bei einem relativen `targetDir`.
- Die Zeit der Einträge ist fest; dieselben Dateien ergeben also immer dieselben Bytes. Für das Archiv lässt sich eine Prüfsumme bilden, und es lässt sich zwischenspeichern.

---

<!-- en: c0aaf2d667 -->
## Concurrent

Threads und was sie brauchen, um sich Arbeit sicher zu teilen (`onion.Concurrent`).

Ein Pool hat eine feste Zahl gewöhnlicher Threads: Verwenden Sie ihn, um zu begrenzen, wie viel gleichzeitig läuft. Für viele Aufgaben, die meist warten, verwenden Sie [`Future::async`](#future-module).

<!-- en: 711b488ebb -->
### Mehrere Elemente gleichzeitig

`parallelMap` ist `map`, bei dem mehrere Elemente gleichzeitig in Arbeit sind:

```onion
val thumbs = files.parallelMap { f -> resize(f) }          // one for each processor
val pages = urls.parallelMap(16) { u -> Http::get(u) }     // at most 16; good for work that waits
```

- Die Ergebnisse stehen in der Reihenfolge der Liste.
- Wirft die Funktion eine Ausnahme, wird kein weiteres Element begonnen, und diese Ausnahme erreicht den Aufrufer.

<!-- en: defc5db665 -->
### Pool

```onion
val pool = Concurrent::pool(4)                     // or Concurrent::pool() for one per CPU
val bodies = pool.mapAll(urls, (u) -> Http::get(u))
pool.close()
```

- `mapAll` liefert die Ergebnisse **in der Reihenfolge der Eingabe**, egal was zuerst fertig ist. Schlägt ein Element fehl, wartet es auf die anderen und wirft dann.
- Schließen Sie einen Pool, wenn Sie fertig sind. Ein vergessener hält das Programm nicht am Leben.

Vollständige API:

- `Concurrent::cpus()`: verfügbare Prozessoren dieser Maschine (die Größe, die `Concurrent::pool()` ohne Argument wählt)
- `pool.size()`: wie viele Threads dieser Pool hat
- `pool.submit(f)`: führt `f` auf einem Thread des Pools aus und gibt ein `Future` zurück
- `pool.mapAll(items, f)`: siehe oben
- `pool.close()`: nimmt keine Arbeit mehr an und unterbricht die laufende
- `pool.awaitClose(timeoutMillis)`: nimmt keine Arbeit mehr an und wartet auf die laufende; gibt zurück, ob alles innerhalb des Zeitlimits fertig wurde

<!-- en: 93c890d766 -->
### Wiederholte Arbeit

```onion
val cleanup = Concurrent::every(60000L) { store.purge() }   // now, then a minute after each run ends
cleanup.close()                                             // waits for the run in progress
```

- Alle Durchläufe finden auf einem Thread statt, zwei überschneiden sich also nie.
- Ein Durchlauf, der eine Ausnahme wirft, wird als Fehler protokolliert, und der nächste findet trotzdem statt.
- `close()` unterbricht nie einen Durchlauf. `awaitClose(timeoutMillis)` wartet höchstens so lange und gibt zurück, ob die Arbeit beendet ist.
- Der Block darf `close()` selbst aufrufen: Dieser Durchlauf ist dann der letzte.
- `isClosed()` sagt, ob geschlossen wurde. Der Thread ist ein Daemon und hält das Programm nicht am Leben.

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

- Ziehen Sie `withLock` den Methoden `acquire` und `release` vor. Wirft der Code zwischen beiden eine Ausnahme, bleibt die Sperre belegt, und die anderen Threads warten für immer.
- Ein Kanal hat immer eine Obergrenze; ein schneller Sender kann den Speicher also nicht füllen. `null` lehnt er ab, denn es bedeutet „nichts angekommen“.

Vollständige API:

- `Concurrent::counter()` / `Concurrent::counter(initial)`
- `counter.get()` / `counter.increment()` / `counter.decrement()` / `counter.add(delta)` / `counter.set(next)`
- `counter.compareAndSet(expected, next)`: setzt den Wert nur, wenn er noch gleich `expected` ist
- `Concurrent::lock()`
- `lock.withLock(body)`: siehe oben
- `lock.acquire()` / `lock.release()`: nimmt die Sperre von Hand und gibt sie zurück
- `lock.tryAcquire()`: nimmt die Sperre nur, wenn sie frei ist; gibt zurück, ob das gelang
- `lock.isHeld()`: ob die Sperre gerade belegt ist
- `Concurrent::channel(capacity)`: ein `Channel[T]`; geben Sie `T` mit dem deklarierten Typ (`val c: Concurrent.Channel[String] = ...`) oder mit `Concurrent::channel[String](capacity)` an. Ohne Angabe nimmt der Kanal jeden Wert an, und `receive()` liefert ein `Object`
- `chan.send(item)` / `chan.trySend(item)`: bei vollem Kanal wartet das erste, das zweite gibt false zurück
- `chan.receive()` / `chan.receiveTimeout(timeoutMillis)`: das erste wartet, bis etwas ankommt (null, wenn der Kanal geschlossen und leer ist); das zweite gibt nach dem Zeitlimit null zurück
- `chan.size()` / `chan.isEmpty()`
- `chan.close()` / `chan.isClosed()`: lehnt weitere Sendungen ab, auch eine, die auf Platz wartet; was schon in der Warteschlange ist, lässt sich noch empfangen, danach gibt `receive()` null zurück
- `chan.drain()`: alles, was gerade in der Warteschlange ist; leert den Kanal

---

<!-- en: 6094fc3998 -->
## Retry

Versucht erneut, was gelegentlich fehlschlägt, etwa einen Aufruf über das Netz (`onion.Retry`).

```onion
val page = new Retry(3).run { download(url) }        // three tries at most
```

- Schlägt der letzte Versuch fehl, wird dessen Ausnahme geworfen.
- Vor dem zweiten Versuch wartet es 200 ms, danach jedes Mal doppelt so lange, aber nie mehr als 30 Sekunden.
- Jede Wartezeit wird zufällig um bis zur Hälfte verkürzt; viele Programme kommen also nicht im selben Moment wieder.
- `new Retry(5, 100L)` beginnt mit 100 ms. `new Retry(5, 100L, 2000L)` wartet höchstens zwei Sekunden.

`onlyIf` sagt, bei welchen Ausnahmen sich ein weiterer Versuch lohnt. Jede andere wird sofort geworfen:

```onion
val text = new Retry(3).onlyIf((e) -> e is java.io.IOException).run { download(url) }
```

`runUntil` ist für einen Aufruf, der seinen Fehlschlag zurückgibt. Nach dem letzten Versuch liefert es, was zurückkam:

```onion
val reply = new Retry(3).runUntil(() -> Http::request("GET", url).send()) { r -> r.isOk() }
```

Wiederholen Sie nur, was gefahrlos zweimal laufen darf. Eine Bestellung kann angekommen sein, auch wenn die Antwort ausblieb.

<!-- en: 83ca616e75 -->
## Cache

Bewahrt Ergebnisse auf, die langsam zu beschaffen sind (`onion.Cache`), bis zu einer Zahl von Einträgen und für begrenzte Zeit.

```onion
val users = new Cache[Long, String](1000, 60000L)    // 1000 entries, each for a minute
val name = users.get(42L) { loadName(42L) }          // loads it only when it is not there
```

- Threads dürfen einen Cache gemeinsam nutzen. Fragen mehrere gleichzeitig nach einem fehlenden Schlüssel, lädt einer, und die anderen warten auf sein Ergebnis.
- Ist er voll, geht der Eintrag, der am längsten nicht benutzt wurde.
- `new Cache[K, V](1000)`, ohne Zeit, behält einen Eintrag, bis er verdrängt wird.
- Ein Ladevorgang, der eine Ausnahme wirft, wird nicht aufbewahrt; das nächste `get` versucht es also erneut.

| Methode | Was er tut |
|---|---|
| `cache.get(key) { ... }` | Der Wert, der geladen wird, wenn er fehlt oder zu alt ist |
| `cache.find(key)` | Der Wert oder `null`, wenn er fehlt |
| `cache.put(key, value)` | Bewahrt einen Wert auf |
| `cache.remove(key)`, `cache.clear()` | Vergisst einen Schlüssel oder alle |
| `cache.size` | Wie viele Einträge er enthält |

<!-- en: 01a17a5ecd -->
## Db

SQL über JDBC. Der Treiber ist nicht enthalten: Es ist der, den das Projekt angibt:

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

`Db::connect(url)` gibt es auch ohne Zugangsdaten, mit einem Argument, für Datenbanken, die keine brauchen (SQLite, H2): `Db::connect("jdbc:sqlite:local.db")` ist `Db::connect(url, null, null)`.

Werte werden immer **gebunden**, nie in das SQL eingefügt; `WHERE name = ?` ist also mit jedem Namen sicher, und der String lässt sich nicht versehentlich zusammenbauen.

- Eine List füllt `in (?)`: Aus `db.query("... WHERE id IN (?)", ids)` wird `IN (?, ?, ?)`. Eine leere List passt auf keine Zeile. Eine leere List für `not in (?)` und eine List an jeder anderen Stelle sind ein Fehler.
- Eine Enum-Konstante wird mit ihrem Namen geschrieben, so wie `queryAs` sie wieder einliest.

Eine Transaktion wird bestätigt, wenn der Block zurückkehrt, und zurückgerollt, wenn er eine Ausnahme wirft, die dann weitergeworfen wird. Sie gibt zurück, was der Block zurückgibt: `val id = db.transaction { t -> t.insert("...") }`. Ein Block, der ein `Result.Err` zurückgibt, wird ebenfalls zurückgerollt, und der Aufruf gibt dieses `Err` zurück. Es gibt kein Paar aus `begin` und `commit`, das man vergessen könnte: Wirft der Code dazwischen, behält die Verbindung eine offene Transaktion, und die nächste, völlig unabhängige Anweisung gerät hinein.

Eine Zeile ist eine `Map` von der Spaltenbezeichnung zum Wert, in der Reihenfolge der Abfrage. Es ist die Bezeichnung; `SELECT x AS y` ergibt also `y`. Zwei Spalten mit derselben Bezeichnung sind ein Fehler, statt dass eine still verloren geht; geben Sie einer mit `AS` einen Alias. Eine Spalte wird ohne Rücksicht auf Groß-/Kleinschreibung gefunden: H2 meldet `ID` für `select id`, und `row["id"]` liest sie trotzdem.

<!-- en: dfe5e761c4 -->
### Zeilen als Records

`queryAs` liest jede Zeile in einen Record, und `queryOneAs` liest die erste oder gibt null zurück:

```onion
record User(id: Long, name: String, age: Int?, createdAt: java.time.LocalDate)

val users: List[User] = db.queryAs(User::class, "SELECT * FROM users")
val one: User?        = db.queryOneAs(User::class, "SELECT * FROM users WHERE id = ?", 7)
```

- Eine Komponente liest die Spalte gleichen Namens, ohne Rücksicht auf Groß-/Kleinschreibung und `_`: `createdAt` liest `created_at`. Andere Spalten werden ignoriert.
- Eine Komponente ohne Spalte erhält ihren Standardwert: `tags: List[String] = []`.
- Diese Fehler nennen die Spalte und die Komponente: Es gibt weder eine solche Spalte noch einen Standardwert, ein NULL für eine Komponente, die nicht `T?` ist, und ein Wert, der nicht zum Typ passt (3000000000 für ein `Int`).
- Eine Komponente darf eine Zahl sein, `String`, `Boolean` (0 und 1 zählen, wegen SQLite), ein über den Namen gelesenes Enum, `LocalDate`, `LocalDateTime`, `Instant` oder der eigene Typ des Treibers.

<!-- en: 406eb23575 -->
### Verbindungspools

Ein `Conn` gehört zu einem Thread. Für einen Server oder jeden Code auf mehreren Threads verwenden Sie einen Pool:

```onion
val db = Db::pool("jdbc:postgresql://localhost/app", "user", "secret", 20)   // at most 20 connections

db.query("SELECT * FROM users")                    // borrows a connection for this call
db.transaction { conn -> conn.update("...") }      // one connection for the whole body
val n = db.withConnection { conn -> conn.queryValue("SELECT 1") }
db.close()
```

- In einem Block von `transaction` oder `withConnection` verwenden Sie die übergebene Verbindung. Ein Aufruf am Pool nimmt dort eine zweite Verbindung, außerhalb der Transaktion.
- Bleiben alle Verbindungen 30 Sekunden lang belegt, schlägt der Aufruf fehl.
- Ohne Größe enthalten `Db::pool(url)` und `Db::pool(url, user, password)` höchstens 10.

<!-- en: 87d5b6dded -->
### Schemamigrationen

Eine Migration ist eine Klasse, die `Migration` erweitert. Ein Projekt hält eine in jeder Datei von `db/migrate`, und [`onion db:migrate`](../tools/project-cli.md#onion-generate-migration-onion-db) führt sie aus. Die [Datenbankanleitung](../guide/database.md#change-the-schema) beginnt ganz von vorn.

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

`createTable` fügt die Schlüsselspalte `id` selbst hinzu. `createTableWithoutId` tut das nicht.

| Im Block von `createTable` | Spalte |
|---|---|
| `string` (`limit`, standardmäßig 255), `text` | Text |
| `integer`, `bigint`, `float`, `decimal` (`precision`, `scale`) | Zahlen |
| `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` | der Typ der Datenbank dafür |
| `column(name, "tsvector")` | ein Typ in der Schreibweise der Datenbank |
| `references("user")` | `user_id` und ein Index darauf; `foreignKey = true` prüft, dass der Benutzer existiert |
| `timestamps()` | `created_at` und `updated_at`, beim Einfügen der Zeile gesetzt |
| `index(["a", "b"])` | ein Index, keine Spalte |
| `foreignKey("boss_id", "users")` | ein Fremdschlüssel einer Spalte weiter oben |
| `primaryKey(["a", "b"])` | der Schlüssel einer mit `createTableWithoutId` erstellten Tabelle |

- Jede Spalte nimmt `nullable = false` an. Die meisten nehmen `default = ...` an; `sql("...")` als Standardwert ist SQL.
- `string`, `integer`, `bigint`, `uuid` und `column` nehmen `unique = true` an.

| In `change` | Beim Zurückrollen |
|---|---|
| `createTable`, `createTableWithoutId` | löscht die Tabelle |
| `renameTable`, `renameColumn` | gibt den alten Namen zurück |
| `addColumn(table, name, type, ...)`, `addTimestamps(table)` | entfernt die Spalte |
| `addIndex(table, columns)`, `addReference(table, name)`, `addForeignKey(table, toTable)` | entfernt ihn |
| `removeIndex`, `removeReference`, `removeForeignKey` | fügt sie mit den angegebenen Optionen wieder hinzu |
| `removeColumn(table, name, type, ...)`, `dropTable(table) { t -> ... }` | erstellt sie neu, ohne ihre Daten |
| `changeColumnNull(table, name, nullable)`, `changeColumnDefault(table, name, from, to)` | setzt den alten |
| `reversible { dir -> dir.up { ... }; dir.down { ... } }` | führt `down` aus |
| `removeColumn(table, name)`, `dropTable(table)`, `changeColumn`, `execute(sql)`, `db()` | ist ein Fehler, bevor sich etwas ändert |

Für die letzte Zeile schreiben Sie `up` und `down` statt `change`, oder verwenden Sie `reversible`. `db()` ist die Verbindung, um Zeilen zu lesen oder zu ändern.

- **Jede Migration ist eine Transaktion.** Schlägt sie fehl, machen PostgreSQL und SQLite alles rückgängig. MySQL, MariaDB und H2 können eine Schemaänderung nicht rückgängig machen: Nehmen Sie dort nur eine Änderung in eine Migration.
- **Eine Anweisung, die keine Transaktion zulässt**, wie `CREATE INDEX CONCURRENTLY` von PostgreSQL, kommt in eine eigene Migration mit `override def transactional(): Boolean = false`.
- **Die Tabelle `schema_migrations`** enthält die ausgeführten Versionen. Eine Migration, die älter als die letzte ist und mit einem zusammengeführten Branch ankommt, läuft trotzdem.
- **SQLite kann eine Spalte nicht ändern** und einer bestehenden Tabelle keinen Fremdschlüssel hinzufügen. `changeColumn`, `changeColumnNull`, `changeColumnDefault` und `addForeignKey` sind dort Fehler. MySQL hat kein `changeColumnNull`: Verwenden Sie `changeColumn`.

Ein Programm führt die Migrationen aus, mit denen es gebaut wurde, oder solche, die es selbst enthält:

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
### Schema und Anfangsdaten

`db/schema.on` enthält die Klasse `DbSchema`, die `Schema` erweitert. `onion db:migrate`, `db:rollback` und `db:migrate:redo` schreiben sie anhand der Tabellen der Datenbank. `db/seeds.on` enthält Ihre Klasse `DbSeeds`, die `Seeds` erweitert.

```onion
db.loadSchema()                            // the tables of db/schema.on, on a Conn or a Pool
db.migrate()                               // only what is newer than the schema
db.seed()                                  // db/seeds.on

new Migrations(conn).schema()              // the source of db/schema.on, from the tables now
```

- **`loadSchema` verlangt eine leere Datenbank.** Es löscht nie eine Tabelle.
- **Die Anfangsdaten sind eine Transaktion.** In `run` ist `db()` die Verbindung, und `insertOnce(table, key, others)` fügt eine Zeile hinzu, sofern es keine mit den Spalten von `key` gibt.
- **Was das Schema enthält:** Tabellen, Spalten, Schlüssel, Fremdschlüssel und Indizes, auch solche mit einer Bedingung oder einem Ausdruck. Es lässt Views, Trigger, Check-Constraints, berechnete Spalten sowie die Enums und Erweiterungen von PostgreSQL weg. Ein Projekt, das sie braucht, führt stattdessen seine Migrationen aus: `onion db:migrate --no-dump`.
- **Laden Sie es in dieselbe Art von Datenbank, aus der es stammt.** Ein Typ, für den Onion keinen Namen hat, steht in der Schreibweise dieser Datenbank.

<!-- en: d4f8d0d53b -->
### Ein Typ für beide

`Db.Session` ist das gemeinsame Interface von `Conn` und `Pool`: Nehmen Sie eine `Db.Session` in einer Klasse entgegen, die nur Anweisungen ausführt, dann kann ein Test eine einzelne Verbindung übergeben.

---

<!-- en: 089c53ed06 -->
## Regex

Hilfsfunktionen für reguläre Ausdrücke.

<!-- en: 7d6132c571 -->
### Prüfen

```
Regex::matches(input, pattern): Boolean   // Entire string matches
Regex::find(input, pattern): Boolean      // Pattern found anywhere
```

<!-- en: f854518a7e -->
### Herausziehen

```
Regex::findAll(input, pattern): List[String]
Regex::findFirst(input, pattern): String
Regex::groups(input, pattern): List[String]   // First match groups
Regex::groupsAll(input, pattern): List[List[String]]  // All matches groups
```

<!-- en: c784f67561 -->
### Ersetzen

```
Regex::replace(input, pattern, replacement): String
Regex::replaceFirst(input, pattern, replacement): String
```

`replacement` folgt der Ersetzungssyntax von `java.util.regex.Matcher` und ist kein gewöhnlicher Text: `$1`, `$2`, ... fügen Gruppen ein, und ein wörtliches `$` muss Java als `\$` erreichen. In einem String-Literal von Onion muss dieser Backslash selbst maskiert werden; schreiben Sie also `\\$`. (Ein bloßes `"\$"` ist ein Kompilierfehler: Die Escape-Sequenz `\$` gibt es nicht.)

```
Regex::replace("2024-05", "(\\d+)-(\\d+)", "$2/$1")   // "05/2024"
Regex::replace("a.b", ".", "\\$")                      // "$$$"  -- literal dollar signs
```

Eine Funktion berechnet jede Ersetzung. Sie erhält die Gruppen des Treffers, wobei Index 0 der ganze Treffer ist, und ihr Ergebnis wird unverändert eingefügt:

```
Regex::replace("a1b22", re"\d+") { g -> "<" + g[0].length() + ">" }        // "a<1>b<2>"
Regex::replace("x **b** y", re"\*\*(.+?)\*\*") { g -> "<b>" + g[1] + "</b>" }   // "x <b>b</b> y"
```

<!-- en: 202d2c88b3 -->
### Teilen

```
Regex::split(input, pattern): List[String]   // trailing empty fields are kept: ("x;y;;", ";") is 4 fields
Regex::split(input, pattern, limit): List[String]
```

<!-- en: d4c4cdd840 -->
### Hilfsfunktionen

```
Regex::quote(literal): String    // Escape special characters
Regex::isValid(pattern): Boolean
```

<!-- en: 6ace1c672b -->
### Aufrufe auf einem String

`Regex` fügt Strings keine Methoden hinzu: Schreiben Sie `Regex::findAll(s, p)`, nicht `s.findAll(p)`. Javas `String` hat vier Methoden mit denselben Namen wie Funktionen hier, und sie verhalten sich anders:

| Aufruf auf einem Wert | Was er tut | Die Form `Regex::` |
|---|---|---|
| `s.replace(a, b)` | behandelt `a` als gewöhnlichen Text | behandelt `a` als regulären Ausdruck |
| `s.split(p)` | liefert ein `String[]`, verwirft leere Felder am Ende | liefert eine `List`, behält sie |
| `s.matches(p)`, `s.replaceFirst(p, r)` | werfen `NullPointerException`, wenn `s` aus Java kam und `null` ist | liefern `false` und `""` |

```
"a1b22c333".replace("\\d+", "-")          // "a1b22c333": there is no text \d+ in it
Regex::replace("a1b22c333", "\\d+", "-")  // "a-b-c-"
```

<!-- en: 46cc5f0e26 -->
### Vollständiger Treffer

```
Regex::matchGroups(input, pattern): List[String]
```

Die Gruppen, wenn das **ganze** `input` passt, sonst `null`. Index 0 ist Gruppe 1, und eine nicht beteiligte Gruppe ist `""`. Das Muster `case re"..." (a, b) =>` verwendet diese Funktion.

```
Regex::captureGroup(input, pattern, group): String?
```

Der Text einer einzelnen Gruppe oder `null`. Die erste hat die Nummer 1. Das Ergebnis ist `null`, wenn die Eingabe nicht passt, und auch, wenn dieser Teil des Musters fehlt; „fehlt“ und „leer“ lassen sich also unterscheiden. Eine `T?`-Komponente von `record ... from re"..."` verwendet diese Funktion.

<!-- en: d0e52ee92d -->
### Überladungen für Pattern-Literale

Ein Literal `re"..."` ist ein `java.util.regex.Pattern`. Jede Methode oben nimmt es anstelle des Textes an:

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
### Beispiel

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
## Methoden von Map

Die Methoden, die eine `Map` über die von `java.util.Map` hinaus hat, und die beiden `List`-Methoden, die eine Map bauen. Sie sind im Prelude in Onion geschrieben und brauchen keinen Import. Der Empfänger darf nicht `null` sein. Sie haben die Klasse `onion.Maps` ersetzt: siehe [Umstieg auf 1.0](../migration/pre-1.0.md).

<!-- en: 325e0125f8 -->
### Erzeugen

```onion
val m: Map[String, Int] = ["a": 1, "b": 2]   // a LinkedHashMap: insertion order, mutable
val empty: Map[String, Int] = [:]            // empty, mutable
```

<!-- en: 0877de1944 -->
### Zugriff

| Aufruf | Ergebnis |
|------|--------|
| `m.getOrElse("x") { compute() }` | der Wert zum Schlüssel; der Block läuft nur, wenn der Schlüssel fehlt |
| `m.getOrPut("x") { make() }` | der Wert zum Schlüssel; gibt es keinen, läuft der Block, und sein Ergebnis wird gespeichert. Der Block darf die Map selbst verwenden, wie es eine rekursive Memoisierung tut |
| `m.keys()` | die Schlüssel als `List`, in Reihenfolge; eine von der Map gelöste Kopie |
| `m.toList()` | die Einträge als `List[Map.Entry[K, V]]`, in Reihenfolge |
| `m.getOrDefault("x", 0)` | eigene Methode von `java.util.Map` |
| `m.values()` | eigene Methode von `java.util.Map`: eine lebende Sicht auf die Map, keine Kopie |

<!-- en: 0dba842083 -->
### Umformen

Die Ergebnis-Map behält die Durchlaufreihenfolge des Empfängers.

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

Ein nachgestelltes Lambda braucht keine Parametertypen: `m.map { k, v -> k + "=" + v }`.

<!-- en: dd34263ba5 -->
### Abfragen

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
### Aus Listen aufbauen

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

Die Schlüssel stehen in der Reihenfolge ihres ersten Auftretens. Beide Methoden funktionieren auch auf einem Array.

<!-- en: 52e528e4fd -->
### Zusammenführen

Jede gibt eine neue, veränderbare Map zurück und lässt den Empfänger unverändert.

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

`m.merge(key, value, f)` mit drei Argumenten ist die eigene Methode von `java.util.Map`, die `m` verändert.

---

<!-- en: a59d3c15c1 -->
## Methoden von Set

Die Methoden, die ein `Set` über die von `java.util.Set` hinaus hat. Sie sind im Prelude in Onion geschrieben und brauchen keinen Import. Der Empfänger darf nicht `null` sein. Sie haben die Klasse `onion.Sets` ersetzt: siehe [Umstieg auf 1.0](../migration/pre-1.0.md).

<!-- en: 6b62b8521f -->
### Erzeugen

```onion
val a = Set::of(1, 2, 3)               // unmodifiable (java.util.Set)
val b = new HashSet[Int]()             // empty, mutable
val c = [1, 1, 2, 3].toSet()           // distinct, first-seen order, mutable
a.toList()                             // back to a List: mutable, iteration order
```

<!-- en: e01a39acf5 -->
### Mengenoperationen

Die Ergebnismenge behält die Durchlaufreihenfolge des Empfängers.

| Aufruf | Ergebnis |
|------|--------|
| `a.union(b)`, `a + b`, `a.plus(b)` | alle Elemente aus einer der beiden Mengen; veränderbar |
| `a.intersection(b)` | die Elemente, die in beiden sind; veränderbar |
| `a.difference(b)`, `a - b`, `a.minus(b)` | die Elemente von `a`, die nicht in `b` sind; veränderbar |
| `a.symmetricDifference(b)` | die Elemente, die in genau einer der beiden sind; veränderbar |
| `a.isSubsetOf(b)` | `true`, wenn jedes Element von `a` in `b` ist |
| `a.isSupersetOf(b)` | `true`, wenn jedes Element von `b` in `a` ist |
| `a.isDisjoint(b)` | `true`, wenn beide kein gemeinsames Element haben |
| `a.containsAll(b)` | eigene Methode von `java.util.Set`; wirft bei einem `null`-Argument `NullPointerException` |

<!-- en: ba79cbbc59 -->
### Funktionale Operationen

```onion
a.map((x: Int) -> x * 2)               // Set of the distinct results; mutable
a.filter((x: Int) -> x > 1)            // Set of the accepted elements; mutable
a.count((x: Int) -> x > 1)             // how many elements are accepted
a.any((x: Int) -> x > 2)               // true if at least one is accepted
a.all((x: Int) -> x > 0)               // true if every one is accepted (true when empty)
a.find((x: Int) -> x > 2)              // the first accepted element, or null
a.forEach((x: Int) -> println(x))      // java.lang.Iterable's own method
```

`map` und `filter` sammeln in ein `LinkedHashSet`; das Ergebnis behält also die Reihenfolge, in der die Elemente zuerst erzeugt wurden.

---

<!-- en: 24a9b9c84c -->
## Nächste Schritte

- [Sprachspezifikation](specification.md): die formale Spezifikation
- [Aufbau des Compilers](compiler-architecture.md): das Innere des Compilers
- [Zusammenspiel mit Java](../guide/java-interop.md): Java-Bibliotheken verwenden
