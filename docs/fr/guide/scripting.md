<!-- en: 592c9d6056 -->
# Scripts

Onion est conçu pour remplacer les scripts shell quand bash ne leur suffit plus. Cette page parcourt de bout en bout les outils d'écriture de scripts.

<!-- en: 275a0da261 -->
## Exécuter des scripts

```bash
onion script.on arg1 arg2     # compile in memory and run
onion --watch script.on       # rerun on every save
onion repl                    # interactive REPL
```

Un script peut commencer par un shebang :

```onion
#!/usr/bin/env onion
println("hello")
```

Les instructions de premier niveau s'exécutent dans l'ordre ; `args` contient la ligne de commande. En cas d'erreur de compilation, le code de sortie est différent de zéro.

<!-- en: fa4e5194d6 -->
## Arguments de la ligne de commande

```onion
val opts = Args::parse(args)

if opts.flag("verbose") { ... }          // --verbose (-v is flag("v"))
val out = opts.option("output", "a.txt") // --output=x or --output x
val n = opts.intOption("count", 1)       // numeric with default
val files = opts.positional()            // everything else
```

Appelez `flag(..)` et `option(..)` **avant** `positional()`. `--verbose a.txt` peut être un indicateur suivi d'un fichier ou une option avec sa valeur ; l'analyseur tranche quand vous posez la question. Si vous ne demandez que `flag("verbose")`, `a.txt` revient dans `positional()`. Si vous lisez d'abord `positional()`, `a.txt` n'y est pas encore.

<!-- en: c64dc96ceb -->
## Exécuter des commandes externes

```onion
val branch = Proc::run("git", "branch", "--show-current")  // capture stdout, throw on failure

val r = Proc::capture("sh", "-c", "ls missing")            // never throws
if r.failed() { println(r.stderr()) }

val code = Proc::exec("make", "build")                     // inherit console, exit status
```

Les variantes `Proc::runIn(dir, ...)` prennent un répertoire de travail. `Proc::command("make").eachLine { l -> ... }` donne la sortie à mesure qu'elle arrive, et `Proc::command("node", "api.js").start()` exécute une commande [à côté du script](../reference/stdlib.md#proc-module).

<!-- en: 5c0426ca91 -->
## Questions, couleurs et progression

```onion
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }
if Terminal::confirm("Start on #{port}?", true) { println(Terminal::green("started")) }
Terminal::progress("Copying", Files::glob(".", "*.txt")) { f -> Files::copy(f, f + ".bak") }
```

Tout se comporte bien dans un tube et en CI : pas de couleurs, pas de barre, et une question qui a une réponse prédéfinie la prend. Voir [le module Terminal](../reference/stdlib.md#terminal-module).

<!-- en: fcc4af613c -->
## Fichiers et motifs glob

```onion
val text = Files::readText("config.txt")
Files::writeText("out.txt", text.toUpperCase())

foreach f: String in Files::glob(".", "*.on") {
  println(f)
}
Files::glob("src", "**/*.java")    // recursive
```

<!-- en: 74f8e50199 -->
## JSON et HTTP

```onion
val body = Http::get("https://api.github.com/repos/onion-lang/onion")
val v = Json::value(body)
println(v["name"].asString() + " stars=" + v["stargazers_count"].asInt())
```

`Json::value` renvoie une valeur navigable : entrez dans les objets et les tableaux par indice, puis convertissez avec `asString` / `asInt` / `asDouble` / `asBoolean` ; `isNull()` signale les chemins absents au lieu de lever une exception.

<!-- en: ebf03e4cff -->
## Littéraux à préfixe

`re"..."` / `file"..."` / `http"..."` sont des littéraux de chaîne BRUTS (les barres obliques inverses passent telles quelles, inutile d'écrire `\\d`) qui deviennent les appels `re(...)`, `file(...)`, `http(...)` :

```onion
val p    = re"\d+-\d+"                        // compiled Pattern
val rows = file"data.csv".csvRows()           // read + RFC 4180 parse, header-mapped
val text = file"notes.txt".text()             // also: lines() / json() / write() / append()
val body = http"https://api.example.com".get() // also: getJson() / post() / postJson()
```

Le littéral et la fonction sont équivalents ; pour une valeur dynamique, utilisez simplement `file(path)`.

Le préfixe ne se limite pas à `re`/`file`/`http` : **tout identificateur** immédiatement suivi d'une chaîne brute est un littéral qui devient `prefix("...")`. Vous pouvez donc créer les vôtres en définissant une fonction de ce nom, sans autre mécanisme :

```onion
def sql(query: String): String = "[SQL] " + query.trim()
def money(raw: String): Double = Double::parseDouble(raw.substring(1))

sql"SELECT * FROM users WHERE id = 5"   // -> sql("SELECT ...")
money"$19.99"                            // -> money("$19.99") -> 19.99
```

L'identificateur doit être collé au guillemet (`prefix"..."`) ; avec une espace (`prefix "..."`), c'est un identificateur ordinaire suivi d'une chaîne. Un mot-clé réservé suivi d'une chaîne n'est pas concerné : `return"x"` reste `return "x"`, et non un appel. Un préfixe non défini donne l'erreur ordinaire « méthode introuvable », et non une erreur lexicale.

<!-- en: d2171cc26b -->
## Enregistrements avec motif

Attachez une expression régulière à un enregistrement et un analyseur typé en est dérivé : les groupes de capture sont convertis vers les types des composants :

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val hits = Access::parseAll(file"access.log".text())   // List[Access], bad lines skipped
val one  = Access::parse(line)                          // Access? (null on no match)
```

Pour savoir pourquoi une ligne a échoué au lieu de recevoir `null`, utilisez une clause `shape`. Le guide des shapes contient un tableau indiquant [laquelle utiliser](shapes.md#from-re-or-shape).

<!-- en: 6014fea5de -->
## Dériver la sérialisation avec `derive!`

`derive!(Json)` / `derive!(Yaml)` produisent les deux sens d'un format à partir de la forme de l'enregistrement, sans sérialiseur écrit à la main. `derive!` est une macro (le `!` marque l'expansion au point d'utilisation), et non une classe de types. Écrivez avec `u.toJson()` et lisez avec `User::fromJson(s)`.

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

u.toJson()                   // {"name":"ko","age":3}
val a = User::fromJson(s)    // User?  (null on bad input)
u.toYaml()                   // name: ko\nage: 3
val b = User::fromYaml(s)    // User?
```

Tous les formats partagent un même noyau `toMap` / `fromMap` ; pour ajouter un format, il suffit donc d'un type de la bibliothèque standard avec `parse` / `stringify` sur la `Map` commune, et la macro ne change pas. `derive!(...)` et une clause `from re"..."` peuvent coexister sur un enregistrement. Les types de composant pris en charge sont les scalaires String / Int / Long / Double / Float / Boolean / Short / Byte, un enum, une valeur de `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, et le `T?` de chacun ; une liste ou un enregistrement imbriqué est une erreur de compilation (E0062). Un marqueur inconnu est E0063.

<!-- en: 57c99ab3eb -->
## Vérifications exécutées à la compilation

Le compilateur exécute une `static def` qui renvoie `Boolean` et déclare `ensures result` chaque fois qu'il compile le script. La spécification se trouve à côté du code, et non dans une suite de tests séparée :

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

- **Sans paramètre :** la méthode doit renvoyer `true`.
- **Avec des paramètres :** le compilateur génère des valeurs d'échantillon, et la méthode doit renvoyer `true` pour toutes. `roundtrip` vérifie que `parse` relit ce que `format` a écrit.
- **Une vérification qui échoue** est une erreur de compilation (E0113). Le message montre les valeurs en cause.
- **Un type de paramètre impossible à échantillonner** est aussi E0113, et non une omission silencieuse.

<!-- en: 3ba22ea000 -->
## Opérateur de pipeline

`e |> f` appelle `f(e)` ; `e |> f(a)` insère `e` comme premier argument. Un saut de ligne avant `|>` poursuit le pipeline :

```onion
file"access.log".lines()
  .map { l -> classify(l) }
  .groupBy { c -> c }
  .mapValues { xs -> xs.size }
  |> println
```

<!-- en: 12f5a57859 -->
## CLI automatique

D'un `main` de premier niveau aux paramètres typés découle toute l'interface en ligne de commande : les paramètres obligatoires sont positionnels, ceux qui ont une valeur par défaut deviennent des options `--name` (les `Boolean` deviennent des interrupteurs), et une ligne d'utilisation est générée en cas d'erreur :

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

Les options acceptent `--name value` et `--name=value` ; `--help` (ou `-h`) affiche l'aide générée et quitte. Un paramètre en camelCase est aussi une option en kebab-case : `def main(makeSample: Boolean = false)` accepte `--make-sample` (celle qu'affiche l'aide) et `--makeSample`.

Une `List` accepte plusieurs valeurs. Sans valeur par défaut, elle recueille les arguments restants ; avec, c'est une option qui peut être répétée :

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void {
  println("#{files.size} files, tags #{tags}, depth #{depth}")
}
```

```console
$ onion index.on a.md b.md --tags x --tags y
2 files, tags [x, y], depth 3
```

L'`Int` que renvoie `main` est le code de sortie ; un shell ou une tâche de CI peut donc détecter un échec :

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
## Tout assembler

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
