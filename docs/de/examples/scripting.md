<!-- en: 30948890a4 -->
# Beispiele für Skripte und Kommandozeile

Onion eignet sich gut für Kommandozeilenskripte und kleine Automatisierungsaufgaben. Diese Seite zeigt praktische Muster, um Argumente auszuwerten, Prozesse auszuführen und Dateien zu lesen und zu schreiben.

<!-- en: cc857aecb2 -->
## Kommandozeilenargumente auswerten

Verwenden Sie das Modul `Args`, um Schalter, Optionen und Positionsargumente auszuwerten.

```onion
val parsed = Args::parse(args)

val name: String = parsed.option("name", "World")
val count: Int = parsed.intOption("count", 1)
val verbose: Boolean = parsed.flag("verbose")
val rest: List[String] = parsed.positional()

if verbose {
  println("name=" + name + " count=" + count)
}

for var i: Int = 0; i < count; i = i + 1 {
  println("Hello, " + name + "!")
}
```

Ausführen mit:

```bash
onion greet.on --name Alice --count 3 --verbose
```

<!-- en: 251f0aaa47 -->
## Dateien lesen und schreiben

Verwenden Sie Ressourcenliterale der Form `file"..."` oder die Funktion `file(...)` für dynamische Pfade.

```onion
val content: String = file("input.txt").text()
println("Read " + content.length() + " characters")

file("output.txt").write("Hello from Onion\n")
```

CSV-Dateien werden ebenfalls unterstützt:

```onion
val rows: List[Map[String, String]] = file("data.csv").csvRows()
foreach row: Object in rows {
  val m = row as Map
  println("name=" + m.get("name") + " age=" + m.get("age"))
}
```

<!-- en: d7aed3cb24 -->
## Shell-Befehle ausführen

Mit dem Modul `Proc` führen Sie externe Programme leicht aus und fangen ihre Ausgabe ein.

```onion
val result = Proc::capture("git", "status")
if result.succeeded() {
  println(result.stdout())
} else {
  println("failed: " + result.stderr())
}
```

Sie können auch Pipelines über die Shell ausführen:

```onion
val sorted = Proc::capture("sh", "-c", "cat words.txt | sort | uniq -c")
println(sorted.stdout())
```

<!-- en: 223a3c8ce8 -->
## Statische Importe für übersichtlichere Skripte

Importieren Sie einzelne statische Methoden, damit Sie den Klassennamen nicht wiederholen müssen:

```onion
import { java.lang.Math::max; java.lang.Math::min; }

println(max(10, 20))
println(min(10, 20))
```

Sie können auch alle statischen Member einer Klasse importieren:

```onion
import { java.lang.Math }

println(max(10, 20))
println(Math::PI)
```

<!-- en: 6c7c37b0c4 -->
## Vollständiges Beispiel: Kommandozeile und Konfigurationsdatei

**`ConfigApp.on`** verbindet die Auswertung von Argumenten mit einer YAML-Konfigurationsdatei.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

def defaultConfig(): ServerConfig {
  return new ServerConfig("localhost", 8080, false)
}

val parsed = Args::parse(args)
val configPath: String = parsed.option("config", "")
val portOverride: Int = parsed.intOption("port", -1)
val debugFlag: Boolean = parsed.flag("debug")

val base: ServerConfig =
  if configPath.length() > 0 {
    val loaded = ServerConfig::fromYaml(file(configPath).text())
    if loaded != null { loaded } else { defaultConfig() }
  } else {
    defaultConfig()
  }

val port = if portOverride >= 0 { portOverride } else { base.port() }
val debug = if debugFlag { true } else { base.debug() }

println("host=" + base.host())
println("port=" + port)
println("debug=" + debug)
```

Ausführen mit:

```bash
onion ConfigApp.on --config server.yaml --port 9000 --debug
```

<!-- en: 6b3779d669 -->
## Beispiel für eine Prozesspipeline

**`ShellPipeline.on`** führt `wc`, `sort` und `head` als Pipeline aus.

```onion
val inputPath = "words.txt"

val countResult = Proc::capture("wc", "-l", inputPath)
println("wc exit=" + countResult.status() + " out=" + countResult.stdout().trim())

val pipelineResult = Proc::capture("sh", "-c", "sort " + inputPath + " | head -n 3")
println(pipelineResult.stdout())
```

<!-- en: b5a512c21c -->
## Einheitenumrechner mit Erweiterungsmethoden

**`UnitConverter.on`** ergänzt `Double` durch Erweiterungsmethoden um Einheitenumrechnungen.

```onion
extension Double {
  def celsiusToFahrenheit(): Double {
    return this * 9.0 / 5.0 + 32.0
  }
  def kilometersToMiles(): Double {
    return this * 0.621371
  }
  def rounded(decimals: Int): Double {
    val factor = Math::pow(10.0, decimals as Double)
    return (Math::round(this * factor) as Double) / factor
  }
}

val celsius = 25.0
println(celsius + "C = " + celsius.celsiusToFahrenheit().rounded(2) + "F")
```

<!-- en: 841fe08d68 -->
## Ein Log lesen und die unlesbaren Zeilen melden

`parseAll` verwirft eine fehlerhafte Zeile spurlos. Ein Shape gibt pro Zeile ein `Outcome` zurück. So haben Sie sowohl die gelesenen Zeilen als auch die Gründe, warum die übrigen gescheitert sind, jeweils mit Zeilennummer.

**`LogLines.on`**

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

def main(): void {
  val log = "10.0.0.1 GET /a 200\nbroken line\n10.0.0.2 GET /b 404"
  val each = Access::common().eachLine(log, Origin::atLine("access.log", 1))

  val rows = Outcome::values(each)
  val bad = Outcome::defects(each)

  println(rows.size + " read, " + bad.size + " not read")
  foreach d: Defect in bad {
    println("  line " + d.origin().line() + ": " + d.expected())
  }

  val first = rows[0] as Access
  println(Access::common().print(first))
}
```

<!-- en: 722b67310f -->
## Eine Konfiguration bearbeiten, ohne sie zu zerstören

**ConfigEdit.on**

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
}

tool setport(path: String, port: Int): Int
  requires { read(path), write(path), console }
{
  val read = file(path).readLossless(Server::cfg())
  if read.isBad() { return 1 }
  val out = read.get().edit { v -> v.copy(port = port) }.render()
  Files::writeText(path, out)
  IO::println("port -> " + port)
  return 0
}
```

Kommentare, Leerzeilen, die Reihenfolge der Schlüssel, Abstände und unbekannte Schlüssel bleiben erhalten; `diff` zeigt eine einzige Zeile. `--plan` zeigt das Lesen und Schreiben, bevor irgendetwas geschieht.

<!-- en: 33ccf282a7 -->
## Nächste Schritte

- [JSON und HTTP](json-http.md) - Skripte für Netzwerk und Datenformate
- [Fehlerbehandlung](error-handling.md) - Eingaben prüfen und Fehlschläge behandeln
- [Skriptstarter](../tools/script-runner.md) - Skripte direkt ausführen
