<!-- en: 30948890a4 -->
# Esempi di script e CLI

Onion è adatto agli script da riga di comando e alle piccole automazioni. Questa pagina mostra modelli pratici per la lettura degli argomenti, l'esecuzione di processi e l'I/O su file.

<!-- en: cc857aecb2 -->
## Leggere gli argomenti della riga di comando

Usa il modulo `Args` per leggere flag, opzioni e argomenti posizionali.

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

Esegui con:

```bash
onion greet.on --name Alice --count 3 --verbose
```

<!-- en: 251f0aaa47 -->
## Leggere e scrivere file

Usa i letterali di risorsa `file"..."`, o la funzione `file(...)` per i percorsi dinamici.

```onion
val content: String = file("input.txt").text()
println("Read " + content.length() + " characters")

file("output.txt").write("Hello from Onion\n")
```

Sono supportati anche i file CSV:

```onion
val rows: List[Map[String, String]] = file("data.csv").csvRows()
foreach row: Object in rows {
  val m = row as Map
  println("name=" + m.get("name") + " age=" + m.get("age"))
}
```

<!-- en: d7aed3cb24 -->
## Eseguire comandi della shell

Il modulo `Proc` rende semplice eseguire programmi esterni e catturarne l'output.

```onion
val result = Proc::capture("git", "status")
if result.succeeded() {
  println(result.stdout())
} else {
  println("failed: " + result.stderr())
}
```

Puoi anche eseguire pipeline tramite la shell:

```onion
val sorted = Proc::capture("sh", "-c", "cat words.txt | sort | uniq -c")
println(sorted.stdout())
```

<!-- en: 223a3c8ce8 -->
## Importazioni statiche per script più puliti

Importa singoli metodi statici per non ripetere il nome della classe:

```onion
import { java.lang.Math::max; java.lang.Math::min; }

println(max(10, 20))
println(min(10, 20))
```

Puoi anche importare tutti i membri statici di una classe:

```onion
import { java.lang.Math }

println(max(10, 20))
println(Math::PI)
```

<!-- en: 6c7c37b0c4 -->
## Esempio completo: CLI e file di configurazione

**`ConfigApp.on`** combina la lettura degli argomenti con un file di configurazione YAML.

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

Esegui con:

```bash
onion ConfigApp.on --config server.yaml --port 9000 --debug
```

<!-- en: 6b3779d669 -->
## Esempio di pipeline di processi

**`ShellPipeline.on`** esegue `wc`, `sort` e `head` come pipeline.

```onion
val inputPath = "words.txt"

val countResult = Proc::capture("wc", "-l", inputPath)
println("wc exit=" + countResult.status() + " out=" + countResult.stdout().trim())

val pipelineResult = Proc::capture("sh", "-c", "sort " + inputPath + " | head -n 3")
println(pipelineResult.stdout())
```

<!-- en: b5a512c21c -->
## Convertitore di unità con metodi di estensione

**`UnitConverter.on`** usa i metodi di estensione per aggiungere conversioni di unità a `Double`.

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
## Leggere un log e segnalare le righe illeggibili

`parseAll` scarta una riga malformata senza lasciare traccia. Una shape restituisce un `Outcome` per riga, quindi hai sia le righe lette sia i motivi per cui le altre non sono riuscite, con i numeri di riga.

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
## Modificare una configurazione senza rovinarla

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

Commenti, righe vuote, ordine delle chiavi, spaziatura e chiavi sconosciute si conservano tutti; `diff` mostra una sola riga. `--plan` mostra la lettura e la scrittura prima che accada qualcosa.

<!-- en: 33ccf282a7 -->
## Prossimi passi

- [Esempi JSON e HTTP](json-http.md) - Script per la rete e i formati di dati
- [Esempi di gestione degli errori](error-handling.md) - Convalidare gli input e gestire gli errori
- [Strumenti: Esecuzione di script](../tools/script-runner.md) - Eseguire direttamente gli script
