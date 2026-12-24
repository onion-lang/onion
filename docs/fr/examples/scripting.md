<!-- en: 30948890a4 -->
# Exemples de scripts et de ligne de commande

Onion convient bien aux scripts en ligne de commande et aux petites tâches d'automatisation. Cette page montre des modèles pratiques pour analyser des arguments, exécuter des processus, et lire et écrire des fichiers.

<!-- en: cc857aecb2 -->
## Analyser les arguments de la ligne de commande

Utilisez le module `Args` pour analyser les indicateurs, les options et les arguments positionnels.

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

Lancez-le avec :

```bash
onion greet.on --name Alice --count 3 --verbose
```

<!-- en: 251f0aaa47 -->
## Lire et écrire des fichiers

Utilisez les littéraux de ressource `file"..."`, ou la fonction `file(...)` pour les chemins dynamiques.

```onion
val content: String = file("input.txt").text()
println("Read " + content.length() + " characters")

file("output.txt").write("Hello from Onion\n")
```

Les fichiers CSV sont aussi pris en charge :

```onion
val rows: List[Map[String, String]] = file("data.csv").csvRows()
foreach row: Object in rows {
  val m = row as Map
  println("name=" + m.get("name") + " age=" + m.get("age"))
}
```

<!-- en: d7aed3cb24 -->
## Exécuter des commandes shell

Le module `Proc` permet d'exécuter facilement des programmes externes et de capturer leur sortie.

```onion
val result = Proc::capture("git", "status")
if result.succeeded() {
  println(result.stdout())
} else {
  println("failed: " + result.stderr())
}
```

Vous pouvez aussi exécuter des pipelines par l'intermédiaire du shell :

```onion
val sorted = Proc::capture("sh", "-c", "cat words.txt | sort | uniq -c")
println(sorted.stdout())
```

<!-- en: 223a3c8ce8 -->
## Des importations statiques pour des scripts plus clairs

Importez des méthodes statiques une par une pour ne pas répéter le nom de la classe :

```onion
import { java.lang.Math::max; java.lang.Math::min; }

println(max(10, 20))
println(min(10, 20))
```

Vous pouvez aussi importer tous les membres statiques d'une classe :

```onion
import { java.lang.Math }

println(max(10, 20))
println(Math::PI)
```

<!-- en: 6c7c37b0c4 -->
## Exemple complet : ligne de commande et fichier de configuration

**`ConfigApp.on`** combine l'analyse des arguments avec un fichier de configuration YAML.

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

Lancez-le avec :

```bash
onion ConfigApp.on --config server.yaml --port 9000 --debug
```

<!-- en: 6b3779d669 -->
## Exemple de pipeline de processus

**`ShellPipeline.on`** exécute `wc`, `sort` et `head` sous forme de pipeline.

```onion
val inputPath = "words.txt"

val countResult = Proc::capture("wc", "-l", inputPath)
println("wc exit=" + countResult.status() + " out=" + countResult.stdout().trim())

val pipelineResult = Proc::capture("sh", "-c", "sort " + inputPath + " | head -n 3")
println(pipelineResult.stdout())
```

<!-- en: b5a512c21c -->
## Convertisseur d'unités avec des méthodes d'extension

**`UnitConverter.on`** utilise des méthodes d'extension pour ajouter des conversions d'unités à `Double`.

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
## Lire un journal et signaler les lignes illisibles

`parseAll` écarte sans laisser de trace une ligne mal formée. Un shape renvoie un `Outcome` par ligne : vous avez donc à la fois les lignes lues et les raisons de l'échec des autres, avec les numéros de ligne.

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
## Modifier une configuration sans la détruire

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

Les commentaires, les lignes vides, l'ordre des clés, les espaces et les clés inconnues sont conservés ; `diff` montre une seule ligne. `--plan` montre la lecture et l'écriture avant que quoi que ce soit ne se produise.

<!-- en: 33ccf282a7 -->
## Étapes suivantes

- [JSON et HTTP](json-http.md) - Des scripts pour le réseau et les formats de données
- [Gestion des erreurs](error-handling.md) - Valider les entrées et traiter les échecs
- [Lanceur de scripts](../tools/script-runner.md) - Exécuter des scripts directement
