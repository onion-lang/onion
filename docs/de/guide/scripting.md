<!-- en: 592c9d6056 -->
# Skripte

Onion ist dafür gemacht, Shell-Skripte abzulösen, die für bash zu groß geworden sind. Diese Seite führt einmal ganz durch die Werkzeuge für Skripte.

<!-- en: 275a0da261 -->
## Skripte ausführen

```bash
onion script.on arg1 arg2     # compile in memory and run
onion --watch script.on       # rerun on every save
onion repl                    # interactive REPL
```

Skripte können einen Shebang verwenden:

```onion
#!/usr/bin/env onion
println("hello")
```

Anweisungen auf oberster Ebene laufen der Reihe nach; `args` enthält die Kommandozeile. Bei Kompilierfehlern ist der Exit-Code ungleich null.

<!-- en: fa4e5194d6 -->
## Kommandozeilenargumente

```onion
val opts = Args::parse(args)

if opts.flag("verbose") { ... }          // --verbose (-v is flag("v"))
val out = opts.option("output", "a.txt") // --output=x or --output x
val n = opts.intOption("count", 1)       // numeric with default
val files = opts.positional()            // everything else
```

Fragen Sie `flag(..)` und `option(..)` **vor** `positional()` ab. `--verbose a.txt` könnte ein Schalter mit einer Datei dahinter sein oder eine Option mit Wert; der Parser entscheidet, wenn Sie fragen. Ist `flag("verbose")` die einzige Abfrage, kehrt `a.txt` zu `positional()` zurück. Lesen Sie `positional()` zuerst, ist `a.txt` noch nicht dabei.

<!-- en: c64dc96ceb -->
## Externe Befehle ausführen

```onion
val branch = Proc::run("git", "branch", "--show-current")  // capture stdout, throw on failure

val r = Proc::capture("sh", "-c", "ls missing")            // never throws
if r.failed() { println(r.stderr()) }

val code = Proc::exec("make", "build")                     // inherit console, exit status
```

Die Varianten `Proc::runIn(dir, ...)` nehmen ein Arbeitsverzeichnis entgegen. `Proc::command("make").eachLine { l -> ... }` liefert die Ausgabe, sobald sie eintrifft, und `Proc::command("node", "api.js").start()` führt einen Befehl [neben dem Skript](../reference/stdlib.md#proc-module) aus.

<!-- en: 5c0426ca91 -->
## Fragen, Farben und Fortschritt

```onion
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }
if Terminal::confirm("Start on #{port}?", true) { println(Terminal::green("started")) }
Terminal::progress("Copying", Files::glob(".", "*.txt")) { f -> Files::copy(f, f + ".bak") }
```

Sie verhalten sich auch in einer Pipe und in der CI richtig: keine Farben, kein Balken, und eine Frage mit vorgegebener Antwort nimmt diese. Siehe [das Modul Terminal](../reference/stdlib.md#terminal-module).

<!-- en: fcc4af613c -->
## Dateien und Globs

```onion
val text = Files::readText("config.txt")
Files::writeText("out.txt", text.toUpperCase())

foreach f: String in Files::glob(".", "*.on") {
  println(f)
}
Files::glob("src", "**/*.java")    // recursive
```

<!-- en: 74f8e50199 -->
## JSON und HTTP

```onion
val body = Http::get("https://api.github.com/repos/onion-lang/onion")
val v = Json::value(body)
println(v["name"].asString() + " stars=" + v["stargazers_count"].asInt())
```

`Json::value` liefert einen Wert, in dem Sie navigieren können: Greifen Sie per Index in Objekte und Arrays und wandeln Sie dann mit `asString` / `asInt` / `asDouble` / `asBoolean` um; `isNull()` meldet fehlende Pfade, statt eine Exception zu werfen.

<!-- en: ebf03e4cff -->
## Literale mit Präfix

`re"..."` / `file"..."` / `http"..."` sind ROHE Zeichenkettenliterale (Backslashes bleiben erhalten, `\\d` ist nicht nötig), die zu den Aufrufen `re(...)`, `file(...)`, `http(...)` werden:

```onion
val p    = re"\d+-\d+"                        // compiled Pattern
val rows = file"data.csv".csvRows()           // read + RFC 4180 parse, header-mapped
val text = file"notes.txt".text()             // also: lines() / json() / write() / append()
val body = http"https://api.example.com".get() // also: getJson() / post() / postJson()
```

Literal und Funktion sind gleichwertig, für dynamische Werte verwenden Sie also einfach `file(path)`.

Das Präfix ist nicht auf `re`/`file`/`http` beschränkt: **Jeder Bezeichner**, auf den unmittelbar eine rohe Zeichenkette folgt, ist ein solches Literal und wird zu `prefix("...")`. Eigene Literale erhalten Sie also, indem Sie eine Funktion dieses Namens definieren, ohne weiteren Mechanismus:

```onion
def sql(query: String): String = "[SQL] " + query.trim()
def money(raw: String): Double = Double::parseDouble(raw.substring(1))

sql"SELECT * FROM users WHERE id = 5"   // -> sql("SELECT ...")
money"$19.99"                            // -> money("$19.99") -> 19.99
```

Der Bezeichner muss direkt am Anführungszeichen stehen (`prefix"..."`); mit Leerzeichen (`prefix "..."`) ist er ein gewöhnlicher Bezeichner, auf den eine Zeichenkette folgt. Ein reserviertes Schlüsselwort direkt vor einer Zeichenkette ist nicht betroffen: `return"x"` bleibt `return "x"` und wird kein Aufruf. Ein nicht definiertes Präfix ergibt den normalen Fehler „Methode nicht gefunden“ und keinen lexikalischen Fehler.

<!-- en: d2171cc26b -->
## Records mit Muster

Versehen Sie einen Record mit einem regulären Ausdruck, und daraus wird ein typisierter Parser abgeleitet: Die Fanggruppen werden in die Typen der Komponenten umgewandelt:

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val hits = Access::parseAll(file"access.log".text())   // List[Access], bad lines skipped
val one  = Access::parse(line)                          // Access? (null on no match)
```

Wenn Sie wissen möchten, warum eine Zeile scheiterte, statt `null` zu erhalten, verwenden Sie eine `shape`-Klausel. Die Seite über Shapes enthält eine Tabelle, [was wann passt](shapes.md#from-re-or-shape).

<!-- en: 6014fea5de -->
## Serialisierung ableiten mit `derive!`

`derive!(Json)` / `derive!(Yaml)` erzeugen beide Richtungen eines Formats aus der Form des Records, ohne handgeschriebenen Serialisierer. `derive!` ist ein Makro (das `!` markiert die Expansion an der Verwendungsstelle) und keine Typklasse. Schreiben Sie mit `u.toJson()` und lesen Sie mit `User::fromJson(s)`.

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

u.toJson()                   // {"name":"ko","age":3}
val a = User::fromJson(s)    // User?  (null on bad input)
u.toYaml()                   // name: ko\nage: 3
val b = User::fromYaml(s)    // User?
```

Alle Formate teilen sich einen Kern aus `toMap` / `fromMap`. Für ein weiteres Format genügt daher ein Typ der Standardbibliothek mit `parse` / `stringify` über der gemeinsamen `Map`; das Makro bleibt unverändert. `derive!(...)` und eine Klausel `from re"..."` dürfen an einem Record nebeneinanderstehen. Unterstützte Komponententypen sind die Skalare String / Int / Long / Double / Float / Boolean / Short / Byte, ein Enum, ein Wert aus `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI` und jeweils `T?`; eine Liste oder ein verschachtelter Record ist ein Kompilierfehler (E0062). Eine unbekannte Markierung ist E0063.

<!-- en: 57c99ab3eb -->
## Prüfungen, die der Build ausführt

Ein `static def`, das `Boolean` liefert und `ensures result` angibt, führt der Compiler bei jedem Bauen des Skripts aus. Die Spezifikation steht neben dem Code und nicht in einer getrennten Testsuite:

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

- **Ohne Parameter:** Die Methode muss `true` liefern.
- **Mit Parametern:** Der Compiler erzeugt Stichproben, und die Methode muss für alle `true` liefern. `roundtrip` prüft, dass `parse` wieder liest, was `format` geschrieben hat.
- **Eine fehlgeschlagene Prüfung** ist ein Kompilierfehler (E0113). Die Meldung zeigt die Werte, an denen sie scheiterte.
- **Ein Parametertyp ohne mögliche Stichproben** ist ebenfalls E0113 und wird nicht stillschweigend übersprungen.

<!-- en: 3ba22ea000 -->
## Pipeline-Operator

`e |> f` ruft `f(e)` auf; `e |> f(a)` setzt `e` als erstes Argument ein. Ein Zeilenumbruch vor `|>` führt die Pipeline fort:

```onion
file"access.log".lines()
  .map { l -> classify(l) }
  .groupBy { c -> c }
  .mapValues { xs -> xs.size }
  |> println
```

<!-- en: 12f5a57859 -->
## Automatische CLI

Aus einem `main` auf oberster Ebene mit typisierten Parametern wird die ganze Kommandozeilenschnittstelle abgeleitet: Pflichtparameter sind Positionsargumente, Parameter mit Vorgabewert werden zu Optionen `--name` (bei `Boolean` zu Schaltern), und bei einem Fehler wird eine Hilfezeile erzeugt:

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void {
  var msg = "hello " + name + " x" + count
  if loud { msg = msg.toUpperCase() }
  println(msg)
}
```

```console
$ onion greet.on world --count 5 --loud
HELLO WORLD X5
$ onion greet.on world --count=5 --loud     # --name=value form works too
HELLO WORLD X5
$ onion greet.on --help                      # prints usage and exits 0
usage: greet.on <name> [--count VALUE] [--loud] [--help]
$ onion greet.on
error: missing argument: name
usage: greet.on <name> [--count VALUE] [--loud] [--help]
```

Optionen dürfen als `--name value` und als `--name=value` geschrieben werden; `--help` (oder `-h`) zeigt die erzeugte Hilfe und beendet das Programm. Ein Parameter in camelCase ist zugleich eine Option in kebab-case: `def main(makeSample: Boolean = false)` nimmt `--make-sample` (so steht es in der Hilfe) und `--makeSample` an.

Eine `List` nimmt mehrere Werte auf. Ohne Standardwert sammelt sie die übrigen Argumente; mit einem ist sie eine Option, die sich wiederholen lässt:

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void {
  println("#{files.size} files, tags #{tags}, depth #{depth}")
}
```

```console
$ onion index.on a.md b.md --tags x --tags y
2 files, tags [x, y], depth 3
```

Ein `Int`, das `main` zurückgibt, ist der Exit-Code. So kann eine Shell oder ein CI-Job einen Fehlschlag erkennen:

```onion
def main(path: String): Int {
  if !Files::exists(path) {
    System::err.println("no such file: " + path)
    return 1
  }
  println(Files::readLines(path).size)
  return 0
}
```

<!-- en: eccfe8ed0f -->
## Alles zusammen

```onion
#!/usr/bin/env onion
record Hit(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

def main(log: String, minStatus: Int = 500): void {
  Hit::parseAll(file(log).text())
    .filter { h -> h.status() >= minStatus }
    .groupBy { h -> h.path() }
    .mapValues { xs -> xs.size }
    |> println
}
```
