<!-- en: 1e31a587ce -->
# Bibliothèque standard

La bibliothèque standard d'Onion réunit des modules et des interfaces intégrés pour les besoins courants.

<!-- en: 614d36526c -->
## Les modules en un coup d'œil

| Domaine | Modules |
|------|---------|
| **E/S et système** | `IO` (console), `Terminal` (questions, couleurs, progression), `Files` (fichiers et chemins), `FileResource` (le littéral `file"…"`), `Resources` (les littéraux `file"…"`/`http"…"`/`re"…"` sous forme de fonctions ordinaires), `System`, `Proc` (sous-processus), `Args` (ligne de commande), `Cli` (support d'exécution de la CLI automatique) |
| **Réseau** | `Http` (client HTTP), `Url` (les adresses, partie par partie), `HttpResource` (le littéral `http"…"`), `Net` (sockets TCP), `Server` (serveur HTTP), `WebApi` (API JSON typée pour une application monopage), `Sessions` (qui est connecté), `RateLimit` (à quelle fréquence une action peut être tentée) |
| **Stockage de données** | `Db` (SQL via JDBC) |
| **Archives** | `Archive` (zip, gzip) |
| **Concurrence** | `Future`, `Concurrent` (pools, travail répété, compteurs, verrous, canaux) |
| **Collections** | [méthodes des collections](#collection-methods) (map/filter/fold, chunked/windowed, sumBy/maxBy), [méthodes d'`Iterable`](#iterable-methods), [méthodes de `Map`](#map-methods), [méthodes de `Set`](#set-methods), `Range` (le type des littéraux `a..b`/`a..<b`), [`Lazy`](#lazy) (une valeur à la fois), `Pair` (deux valeurs, chacune avec son type) |
| **Texte** | `Strings` (casse, découpage, remplissage, lecture), `Text` (retour à la ligne/retrait/tableau), `Regex` |
| **Nombres** | [méthodes des nombres](#number-methods) (`n.abs()`, `d.round(2)`), `Math`, `OnionMath` (trigonométrie hyperbolique, `clamp`, `hypot`), `Stats` (somme/moyenne/médiane/écart type), `Format` (séparateurs de milliers, octets, durées) |
| **Formats de données** | `Json`, `Yaml`, `Toml`, `Xml`, `Csv`, `Config` (configuration lue par chemins à points) |
| **Encodage** | `Codec` (base64/hex/url), `Hash` (md5/sha256/…) |
| **Fonctionnel** | `Option`, `Result`, `Future`, `Outcome` + `Defect` (lecture de données externes) |
| **Positions** | `Origin` (d'où vient une valeur, dans le texte où elle a été lue) |
| **Frontières** | `Shape` + `Shapes` (texte <-> valeur typée), `Scalars`, `Lossless` + `Residue` (une lentille sur un shape sans perte, qui conserve le texte à la réécriture) |
| **Dates et hasard** | `DateTime`, `Rand` (choice/shuffle/sample/uuid) |
| **Tests et mesure du temps** | `Assert`, `Timing` |
| **Journalisation** | `Log` (niveaux, heures, lignes de texte ou JSON) |

La plupart des fonctions s'enchaînent aussi comme des méthodes, au lieu d'un appel statique `Module::` : collections (`list.filter { ... }.map { ... }`, `m.mapValues { ... }`), chaînes (`"s".capitalize()`), hachage et encodage (`"pw".sha256()`, `"x".base64Encode()`), mise en page de texte (`text.wrap(40)`), calculs sur des listes de nombres (`nums.sum()`, `nums.average()`) et mise en forme de nombres (`(1536L).bytes()`, `(21L).ordinal()`).

<!-- en: 2bafa4604c -->
## Module IO

Entrées et sorties sur la console.

L'entrée standard est décodée en UTF-8 quand c'est un tube ou un fichier, sur tous les JDK ; une console Windows est décodée avec sa propre page de codes (voir [Encodage de la console](../getting-started/installation.md#console-encoding-windows)).

<!-- en: 39ad26599b -->
### IO::println

Écrit une ligne sur la sortie standard :

```onion
IO::println("Hello, World!")
IO::println("Value: " + value)
IO::println()                          // an empty line
```

<!-- en: 7369e3ff67 -->
### IO::print

Écrit sans retour à la ligne :

```onion
IO::print("Enter name: ")
val name: String = IO::readln()
```

<!-- en: 25a8c9f1e5 -->
### IO::readln

Lit une ligne saisie par l'utilisateur :

```onion
val name: String = IO::readln("What's your name? ")
IO::println("Hello, " + name)
```

`IO::input(prompt)` est la même opération sous un autre nom ; `readln(prompt)` s'appuie sur elle :

```onion
val name: String = IO::input("What's your name? ")
```

<!-- en: 3b065dfa09 -->
### IO::readLine

Lit une ligne de l'entrée standard, ou `null` à la fin de l'entrée. `IO::readln()` (sans invite) en est un alias :

```onion
val line: String? = IO::readLine()
```

<!-- en: 2420f4df18 -->
### IO::readAll

Lit tout le reste de l'entrée standard dans une seule chaîne :

```onion
val everything: String = IO::readAll()
```

<!-- en: 996f79017c -->
### Sortie mise en forme

```onion
IO::printf("%s is %d\n", "age", 30)
val s: String = IO::format("%.2f", 3.14159)
```

<!-- en: 5370d55985 -->
### Sortie d'erreur (stderr)

```onion
IO::eprint("warning: ")
IO::eprintln("disk almost full")
IO::eprintf("failed after %d retries\n", 3)
```

<!-- en: fbb924f535 -->
### Entrée typée

Lit une ligne et la convertit dans un type donné ; lève une exception si la saisie est invalide. Chaque fonction a une surcharge qui affiche d'abord une invite :

```onion
val age: Int = IO::readInt("Age: ")
val price: Long = IO::readLong("Price: ")
val ratio: Double = IO::readDouble("Ratio: ")
val ok: Boolean = IO::readBoolean("Continue? ")  // accepts true/yes/1, false/no/0
```

<!-- en: 11de23a8dc -->
### Entrée sans exception

Comme les fonctions ci-dessus, mais elles renvoient `null` au lieu de lever une exception quand la saisie est invalide ou terminée :

```onion
val n: Int? = IO::tryReadInt("N: ")
val d: Double? = IO::tryReadDouble("D: ")
val l: Long? = IO::tryReadLong("L: ")
```

<!-- en: 07a1cb0ca9 -->
### E/S par lignes

```onion
val lines: List[String] = IO::readLines()  // reads until end of input
IO::eachLine { line -> IO::println(line) } // applies a callback to each remaining line
IO::printLines(["a", "b", "c"])            // one item per line
IO::printAll("a", "b", "c")                // varargs form of printLines
```

<!-- en: d34c4c4667 -->
### Utilitaires

```onion
IO::flush()    // flushes standard output
IO::newline()  // prints a blank line
IO::clear()    // clears the terminal screen (ANSI escape codes)
```

<!-- en: 47446c8cba -->
## Module Terminal

Pour une commande qui dialogue avec la personne qui l'exécute : questions, couleurs et progression (`onion.Terminal`).

```onion
val name = Terminal::ask("Project name?", "demo")            // an empty answer is "demo"
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }   // Int; asks again until it is one
val plan = Terminal::choose("Which plan?", ["free", "pro"])  // by number or by text
if Terminal::confirm("Delete 3 files?", false) { println("deleted") }
val key = Terminal::password("API key?")                     // not shown while typing
```

| Question | Donne |
|---|---|
| `Terminal::ask(q)` | un texte non vide |
| `Terminal::ask(q, preset)` | le texte, ou `preset` |
| `Terminal::ask(q) { s -> ... }` | ce que donne le bloc. Avec `null` ou une `IllegalArgumentException`, la question est reposée |
| `Terminal::confirm(q)`, `Terminal::confirm(q, preset)` | un `Boolean`, à partir de `y`/`yes`/`n`/`no` |
| `Terminal::choose(q, choices)`, `Terminal::choose(q, choices) { c -> label }` | l'un des choix |
| `Terminal::password(q)` | le texte, tel qu'il a été saisi |

- Les questions et la progression vont sur la sortie d'erreur : `tool > out.txt` ne garde donc que les résultats.
- Elles fonctionnent aussi depuis un tube : `yes | tool`. Quand l'entrée se termine, une question qui a une réponse prédéfinie la prend. Les autres lèvent `UncheckedIOException`.
- `Terminal::isInteractive()` vaut false quand l'entrée ou la sortie est un tube ou un fichier.

<!-- en: 9351fd6a07 -->
### Couleurs

```onion
println(Terminal::green("ok") + " " + Terminal::bold("3 files") + " " + Terminal::gray("(1.2 s)"))
println(Text::table([[Terminal::red("failed"), "2"], [Terminal::green("passed"), "40"]]))   // columns still line up
```

- `Terminal::red`, `Terminal::green`, `Terminal::yellow`, `Terminal::blue`, `Terminal::magenta`, `Terminal::cyan`, `Terminal::gray`, `Terminal::bold`, `Terminal::dim`, `Terminal::underline` acceptent n'importe quelle valeur et donnent une `String`.
- Elles ne colorent que dans un terminal. `NO_COLOR=1` les désactive, `FORCE_COLOR=1` les active dans un tube.
- `Terminal::useColor(false)` sert à votre propre option `--no-color` ; `Terminal::useColor(null)` revient à ce que dit l'environnement. `Terminal::usesColor()` indique ce qu'il en est.
- `Terminal::plain(text)` retire les couleurs.

<!-- en: 6a4e21f2b6 -->
### Progression

```onion
val files = ["a.txt", "b.txt"]
Terminal::progress("Copying", files) { f -> Thread::sleep(10L) }

try (val bar = Terminal::progress("Fetching", files.size)) {
  files.parallelMap(8) { f -> bar.step(); f.length() }
  bar.println("all fetched")              // a line above the bar
}
```

`Terminal::progress` dessine une barre avec le temps restant. Sans terminal, comme en CI, il ne dessine rien. Plusieurs threads peuvent appeler `step()` ou `step(n)`. `done()` est le compte atteint.

<!-- en: 3ab4d7333a -->
## Module System

Accès aux opérations du système par la classe `System` de Java.

<!-- en: 22479f92d5 -->
### System::out

Flux de sortie standard :

```onion
System::out.println("Direct system output")
System::out.print("No newline")
```

<!-- en: 0382e99349 -->
### System::in

Flux d'entrée standard :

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

Donne l'heure actuelle en millisecondes :

```onion
val time: Long = System::currentTimeMillis()
IO::println("Current time: " + time)
```

<!-- en: 0aec2e9e43 -->
### System::getProperty

Donne les propriétés du système :

```onion
val os: String = System::getProperty("os.name")
val user: String = System::getProperty("user.name")
val home: String = System::getProperty("user.home")
```

<!-- en: 9be5228b6f -->
### System::exit

Termine le programme :

```onion
System::exit(0)  // Success
System::exit(1)  // Error
```

<!-- en: 3574ea9dc5 -->
## Module Math

Opérations mathématiques par la classe `Math` de Java.

<!-- en: b89dd99611 -->
### Math::random

Produit un nombre aléatoire entre 0.0 et 1.0 :

```onion
val r: Double = Math::random()
val randomInt: Int = (Math::random() * 100) as Int
```

<!-- en: 9f62a0c5e7 -->
### Math::sqrt

Racine carrée :

```onion
val result: Double = Math::sqrt(16.0)  // 4.0
```

<!-- en: 57f8e9631d -->
### Math::pow

Puissance :

```onion
val result: Double = Math::pow(2.0, 3.0)  // 8.0
```

<!-- en: 2829065d3a -->
### Math::abs

Valeur absolue :

```onion
val abs1: Int = Math::abs(-10)     // 10
val abs2: Double = Math::abs(-3.14)  // 3.14
```

<!-- en: 26e83fdde1 -->
### Math::max / Math::min

Maximum et minimum :

```onion
val max: Int = Math::max(10, 20)    // 20
val min: Int = Math::min(10, 20)    // 10
```

<!-- en: ba671f31a5 -->
### Math::floor / Math::ceil / Math::round

Fonctions d'arrondi :

```onion
val floor: Double = Math::floor(3.7)  // 3.0
val ceil: Double = Math::ceil(3.2)    // 4.0
val round: Long = Math::round(3.5)    // 4
```

<!-- en: 6efee13ef6 -->
### Math::sin / Math::cos / Math::tan

Fonctions trigonométriques (radians) :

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

<!-- en: afc061556d -->
## Méthodes des nombres {: #number-methods }

`Int`, `Long` et `Double` proposent l'arithmétique courante sous forme de méthodes, ce qui permet de les enchaîner.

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

- `abs` et `pow` d'un `Int` ou d'un `Long` lèvent `ArithmeticException` quand le résultat ne tient pas dans le type.
- `min` et `max` entre deux types donnent le plus large : `5.max(2.5)` est un `Double`.
- `-3.abs()` vaut `-(3.abs())`. Mettez un littéral négatif entre parenthèses.
- `toInt` et `toLong` suppriment la partie décimale et lèvent `ArithmeticException` quand le type ne peut pas contenir la valeur. `(n as Int)` ne lève jamais d'exception : il donne la valeur la plus proche ou le résultat du débordement.
- Pour de l'argent, utilisez `BigDecimal` : `round(2)` donne toujours un `Double` binaire.

<!-- en: dc00fb8fd5 -->
## Module OnionMath

Un module numérique d'`onion.*`, distinct du `Math` du JDK : trigonométrie hyperbolique, arrondi et bornage sûrs, et un `Double` aléatoire. Pour un `Int` aléatoire dans un intervalle, utilisez `Rand::nextInt(min, max)`. Il est importé par défaut comme le reste de la bibliothèque standard ; aucun import explicite n'est nécessaire.

<!-- en: c582da3262 -->
### OnionMath::sin / OnionMath::cos / OnionMath::tan / OnionMath::asin / OnionMath::acos / OnionMath::atan / OnionMath::atan2

Fonctions trigonométriques et leurs réciproques (radians) :

```onion
val sine: Double = OnionMath::sin(OnionMath::PI / 2)     // 1.0
val angle: Double = OnionMath::atan2(1.0, 1.0)           // pi/4
```

<!-- en: ffb5ceb401 -->
### OnionMath::sinh / OnionMath::cosh / OnionMath::tanh

Fonctions hyperboliques :

```onion
val h: Double = OnionMath::sinh(1.0)
```

<!-- en: 535e2ac67c -->
### OnionMath::exp / OnionMath::log / OnionMath::log10

Exponentielle et logarithmes :

```onion
val e2: Double = OnionMath::exp(1.0)     // e
val l: Double = OnionMath::log(OnionMath::E)   // 1.0
val l10: Double = OnionMath::log10(100.0)      // 2.0
```

<!-- en: 5daa5fdadd -->
### OnionMath::pow / OnionMath::sqrt / OnionMath::cbrt

Puissances et racines :

```onion
val cube: Double = OnionMath::pow(2.0, 3.0)  // 8.0
val root: Double = OnionMath::sqrt(16.0)     // 4.0
val croot: Double = OnionMath::cbrt(27.0)    // 3.0
```

<!-- en: 823bd1e65e -->
### OnionMath::abs / OnionMath::absFloat / OnionMath::absInt / OnionMath::absLong

Valeur absolue, par type primitif :

```onion
val a1: Double = OnionMath::abs(-3.14)
val a2: Int = OnionMath::absInt(-10)      // 10
val a3: Long = OnionMath::absLong(-10L)   // 10
```

<!-- en: 49afda629a -->
### OnionMath::min / OnionMath::minInt / OnionMath::minLong / OnionMath::max / OnionMath::maxInt / OnionMath::maxLong

Minimum et maximum, par type primitif :

```onion
val lo: Int = OnionMath::minInt(10, 20)   // 10
val hi: Int = OnionMath::maxInt(10, 20)   // 20
```

<!-- en: b06231bf12 -->
### OnionMath::floor / OnionMath::ceil / OnionMath::round / OnionMath::roundFloat

Fonctions d'arrondi :

```onion
val f: Double = OnionMath::floor(3.7)     // 3.0
val c: Double = OnionMath::ceil(3.2)      // 4.0
val r: Long = OnionMath::round(3.5)       // 4
val rf: Int = OnionMath::roundFloat(3.5f) // 4
```

<!-- en: 688d0a61ab -->
### OnionMath::random

Un `Double` aléatoire, que le vérificateur d'effets enregistre comme un effet `Rand`. Pour un `Int` aléatoire dans un intervalle, utilisez `Rand::nextInt(min, max)` (plus bas) ; son `max` est exclu.

```onion
val r: Double = OnionMath::random()          // [0.0, 1.0)
val n: Int = Rand::nextInt(1, 11)            // 1 to 10
```

<!-- en: 09882c8a58 -->
### OnionMath::signum / OnionMath::signumFloat

Signe d'un nombre (`-1.0`, `0.0` ou `1.0`) :

```onion
val s: Double = OnionMath::signum(-5.0)   // -1.0
```

<!-- en: d6ff0e3f1b -->
### OnionMath::toRadians / OnionMath::toDegrees

Conversion d'unités d'angle :

```onion
val rad: Double = OnionMath::toRadians(180.0)  // pi
val deg: Double = OnionMath::toDegrees(OnionMath::PI)  // 180.0
```

<!-- en: e6af130688 -->
### OnionMath::clamp / OnionMath::clampInt

Limite une valeur à un intervalle :

```onion
val c1: Double = OnionMath::clamp(15.0, 0.0, 10.0)  // 10.0
val c2: Int = OnionMath::clampInt(-5, 0, 10)        // 0
```

Des bornes inversées (`min > max`) lèvent `IllegalArgumentException`.

<!-- en: deff618c53 -->
### OnionMath::hypot

Hypoténuse sans dépassement intermédiaire, ni par excès ni par défaut :

```onion
val h: Double = OnionMath::hypot(3.0, 4.0)  // 5.0
```

<!-- en: 7281490c57 -->
### Constantes d'OnionMath

```onion
val pi: Double = OnionMath::PI  // 3.14159...
val e: Double = OnionMath::E    // 2.71828...
```

<!-- en: 8828aa5fd1 -->
## Origin

Un endroit dans un texte (`onion.Origin`), pour qu'une erreur puisse dire où elle se trouve.

- `source` est un texte quelconque : le chemin d'un fichier, une URL, `"<stdin>"`.
- Les lignes et les colonnes commencent à 1. Une colonne `0` signifie que seule la ligne est connue.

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

- `at(source, line, column)` : un caractère
- `atLine(source, line)` : une ligne, sans colonne
- `spanning(source, line, column, span)` : `span` caractères

<!-- en: bbffcf46bf -->
### origin.onLine / origin.inSource

Un texte lu ligne par ligne donne des endroits à l'intérieur d'une ligne. `onLine` leur donne leur ligne dans le texte entier, et `inSource` une autre source.

```onion
Origin::at("log.txt", 1, 3).onLine(40).describe()   // log.txt:40:3
```

<!-- en: e36b7dfd41 -->
### origin.describe

Donne `file:line:column`, ou `file:line` quand seule la ligne est connue. Les éditeurs savent s'y rendre. `toString` donne la même chose.

<!-- en: 5cbb1dbc18 -->
## Pair

`onion.Pair[A, B]` est un enregistrement de deux valeurs, chacune avec son type : `record Pair[A, B](first: A, second: B)`. `xs.zip(ys)` en donne une liste.

```onion
def minMax(xs: List[Int]): Pair[Int, Int] = new Pair(xs.min(), xs.max())

val (low, high) = minMax([3, 1, 2])
println(high - low)                              // 2

foreach (name, age) in ["Ann", "Bob"].zip([30, 25]) {
  println(name + " " + (age + 1))                // Ann 31, Bob 26
}
```

Quand les deux valeurs ont un sens propre, déclarez un enregistrement qui les nomme.

<!-- en: 0c293c152f -->
## Outcome et Defect

Ce que donne la lecture de données externes : une valeur, ou **toutes** les raisons pour lesquelles elle n'a pas pu être lue. Un `Outcome[T]` est la valeur ou une liste de `Defect` (défauts), et `isOk()` et `isBad()` disent lequel des deux.

Un `Defect` dit trois choses :

- où dans le texte : `origin()`, si `hasOrigin()` vaut true
- où dans la valeur : `path()`
- ce qui était attendu, et ce qui a été trouvé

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
### Pourquoi pas Result ?

Un `Result` s'arrête à la première erreur. Quand trois champs d'un enregistrement sont faux, le `zip` d'`Outcome` signale les trois :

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

`bind` s'arrête à la première erreur, puisque l'étape suivante peut avoir besoin de la valeur. `do[Outcome]` utilise `bind`.

<!-- en: f3f7dd11e0 -->
### Lire plusieurs valeurs

`all` donne toutes les valeurs, ou tous les défauts. Quand les bonnes valeurs sont utiles à elles seules, comme dans un fichier journal, utilisez `values` et `defects` :

```onion
val os: List[Outcome[JInteger]] =
  [Outcome::ok(1), Outcome::bad(Defect::of("a", "Int", "x")), Outcome::ok(3)]

println(Outcome::values(os).size)    // 2
println(Outcome::defects(os).size)   // 1
println(Outcome::all(os).isOk())     // false
```

<!-- en: d53554cffa -->
### Situer une lecture imbriquée ou ligne par ligne

`under` met un préfixe devant le chemin de chaque défaut. `onLine` donne à un endroit d'une ligne sa ligne dans le texte entier.

```onion
o.under("address")     // "city" becomes "address.city"
o.onLine(40)           // a defect at line 1 of a fragment becomes line 40 of the file
```

<!-- en: de35329e5b -->
## Shape

Comment un texte et une valeur typée se correspondent (`onion.Shape`). Un `Shape[T]` lit un texte comme un `T`, et la plupart des shapes savent aussi en écrire un. Le [guide](../guide/shapes.md) part du début.

```onion
import { onion.Shape; onion.Shapes; onion.Outcome; }

val r = pointShape.parse("3,4")
if r.isOk() { println(r.get()) }
println(pointShape.print(pt))
```

<!-- en: 4846e113ac -->
### Deux lois, séparées exprès

```
L1  round-trip      parse(print(v)) == Ok(v)     guaranteed wherever print exists
L2  normalization   print(parse(t)) == t         false in general
```

La seconde loi échoue souvent : `"007"` est un bon `Int`, mais il s'écrit `"7"`. Un shape qui respecte les deux est *sans perte*.

<!-- en: 2979458d6c -->
### canPrint

Dit si `print` fonctionne. Une expression régulière avec `\s+` entre ses groupes sait seulement lire, car il y a bien des façons d'écrire l'espace.

<!-- en: 4a5b67dfc0 -->
### printable

`printable(v)` dit si le shape peut écrire `v` de sorte qu'il soit relu à l'identique. Par défaut, toute valeur le peut. Redéfinissez-le quand certaines ne le peuvent pas, comme un nom plus long que sa colonne.

La compilation essaie des valeurs d'échantillon que `printable` accepte. Une valeur qui n'est pas relue à l'identique est **E0114**.

<!-- en: 9ea621455a -->
### describe

`describe()` dit ce que le shape lit, comme `re"\d+-\d+"`. Les messages d'erreur le désignent ainsi.

<!-- en: 9fab0260a2 -->
### Les échecs des composants s'accumulent

Lire deux composants `Int` dans `"abc,def"` signale **deux** défauts, pas seulement le premier.

<!-- en: 4ec23a3029 -->
### Shapes sans perte et lentilles

Un shape sans perte change une valeur dans un fichier et garde tous les autres octets tels quels. `isLossless()` dit si un shape en est un.

```onion
val r   = file"app.conf".readLossless(configShape).get()
val out = r.edit { v -> v.copy(port = 9090) }.render()
// diff app.conf out  ->  one changed line
```

| Appel | Donne |
|---|---|
| `shape.parseLossless(text)` | Un `Lossless[T]` : la valeur, et le `Residue` autour d'elle (commentaires, espaces, ordre des clés) |
| `r.value()`, `r.residue()` | Les deux parties |
| `r.withValue(v)`, `r.edit { v -> ... }` | Le même avec une autre valeur |
| `r.render()` | Le texte à nouveau. Seul ce que vous avez changé est réécrit |
| `shape.printLossless(value, residue)` | Le texte de ces deux-là. Le résidu doit venir du même shape |

Une marque d'ordre des octets (BOM) au début d'un fichier est gardée aussi.

`Shapes::config` et `Shapes::yaml` créent les shapes sans perte derrière `shape name = config` et `shape name = yaml`. `Shapes::regex` et `Shapes::json` créent ceux derrière `shape name = re"..."` et `shape name = json`.

Un texte `config` contient un `key = value` par ligne :

- Le premier `=` sépare la ligne. L'espace autour est libre, et une ligne vide est ignorée.
- Une ligne qui commence par `#` est un commentaire. Il n'y a pas de commentaire après une valeur : `host = a.com  # main` lit `host` comme `"a.com  # main"`.
- Les espaces aux extrémités d'une valeur sont retirés. Les guillemets doubles les gardent : `name = "  padded  "`. À l'intérieur, seuls `\"` et `\\` sont des échappements, donc `\n` reste deux caractères.
- `print` ne met un texte entre guillemets que s'il a des espaces aux extrémités ou commence par `"`.
- Une valeur entre guillemets sans `"` final, ou avec un `"` seul à l'intérieur, est un `Defect`.

<!-- en: 20c2177991 -->
### JSON structuré et JSON Schema

Un composant d'un shape json peut être :

- un scalaire, un enum, une valeur de `java.time`, `BigDecimal`, `BigInteger`, `UUID` ou `URI`
- un enregistrement qui déclare un shape json
- une `List[T]` ou une `Map[String, T]` de ceux-ci
- un `T?` de n'importe lequel d'entre eux : la clé peut manquer ou valoir `null`

Un défaut à l'intérieur porte son chemin, comme `actions[2].owner`.

`jsonSchema()` donne le JSON Schema d'un shape json sous forme de texte. Il convient à la sortie structurée d'un LLM : les objets sont fermés, et `required` liste chaque composant qui n'est pas `T?` et n'a pas de valeur par défaut.

```onion
val schema = Json::parse(summaryShape.jsonSchema())   // embed in a request body
```

- `hasJsonSchema()` ne vaut true que pour les shapes json. Sur tout autre, `jsonSchema()` lève `UnsupportedOperationException`.
- `shape.describe("owner", "Who does it")` ajoute au schéma la description d'un composant. Un nom que le shape n'a pas est une `IllegalArgumentException`.
- `Shapes::ofClass(type)` donne le shape qu'une classe déclare, ou celui intégré d'un enum, d'une date et autres.
- `Shapes::json(names, tags, nested, build, explode)` construit un shape sans enregistrement. Le compilateur l'utilise.

<!-- en: 5e3c5fd15e -->
### Combinateurs

| Appel | Donne |
|---|---|
| `shape.eachLine(text)` | Un `Outcome[T]` par ligne, bonne ou mauvaise. `Outcome::values` et `Outcome::defects` les séparent |
| `shape.lines()` | Un `Shape[List[T]]` avec une valeur par ligne ; une mauvaise ligne le fait échouer |
| `shape.sepBy(separator)` | Un `Shape[List[T]]` de valeurs entre séparateurs ; une mauvaise valeur le fait échouer |
| `shape.list()` | Un `Shape[List[T]]` d'un tableau JSON, pour les shapes json seulement |
| `shape.xmap(forward, backward)` | Un shape d'un autre type, par une fonction dans chaque sens |
| `shape.orElse(other)` | Lit avec `other` quand celui-ci échoue, et écrit avec celui-ci |

<!-- en: adffaadfc7 -->
## Module Scalars

Lit strictement les nombres et les booléens (`onion.Scalars`). Les analyseurs qu'Onion dérive pour `from re"..."` et `shape` l'utilisent.

<!-- en: 84b77bd3ee -->
### Pourquoi pas `Boolean::parseBoolean` ?

`Boolean::parseBoolean` transforme en `false` tout ce qui n'est pas `"true"`, y compris `"yes"` et `"1"`. `Scalars::toBoolean` lève plutôt une exception :

```onion
Scalars::toBoolean("TRUE")     // true
Scalars::toBoolean("false")    // false
Scalars::toBoolean("yes")      // throws IllegalArgumentException
Scalars::isBoolean("yes")      // false -- check before you call toBoolean
```

<!-- en: 4fe91e5b29 -->
### Scalars::read

Lit un texte comme le type qu'une étiquette nomme : `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short` ou `Byte`. Un mauvais texte donne un `Defect`, pas une exception :

```onion
import { onion.Scalars; onion.Outcome; }

val port: Outcome[Object] = Scalars::read("Int", "8080", null, "port")
println(port.get())                                    // 8080

val bad: Outcome[Object] = Scalars::read("Int", "http", null, "port")
println(bad.defects().get(0).describe())                // port: expected Int, found http
```

Le troisième argument est l'`Origin` du texte, ou `null`. Le quatrième est le chemin que le défaut nomme.

<!-- en: 276dbd6898 -->
### Scalars::coerce

La même chose pour une valeur déjà lue, comme une valeur de `Json` ou `Yaml`. Une valeur d'une autre sorte est un défaut :

```onion
Scalars::coerce("Int", 8080, null, "port")        // Outcome::ok(8080)
Scalars::coerce("Int", "8080", null, "port")      // Outcome::ok(8080) -- numeric string still parses
Scalars::coerce("Int", [1, 2], null, "port")      // a defect: expected Int, found an array
```

<!-- en: fb4e7c0cc6 -->
### Scalars::isStrictDecimal et Scalars::integral

Les deux vérifications sur lesquelles reposent `read` et `coerce`.

```onion
Scalars::isStrictDecimal("1.5e3")   // true: sign, digits, fraction, exponent
Scalars::isStrictDecimal("NaN")     // false, like "Infinity", "1.5f" and "0x1p3"
Scalars::integral(42, 0L, 255L)     // 42
Scalars::integral(42.5, 0L, 255L)   // null: not a whole number
Scalars::integral(300, 0L, 255L)    // null: outside the range
```

- `isStrictDecimal(text)` : true pour un nombre décimal simple ou en notation scientifique. `null` donne false.
- `integral(n, min, max)` : `n` en `Long` quand c'est un nombre entier dans `[min, max]`, sinon `null`. Un nombre n'en devient jamais un autre par dépassement ou troncature.

<!-- en: 799dd66e80 -->
## Interfaces de fonction

Types de fonction intégrés pour les lambdas et les fermetures. Ils s'écrivent avec des flèches : `Int -> Int`, `(Int, Int) -> Int`, `() -> Int`, et `(Int -> Int)?` pour un type nullable. Java les voit comme les interfaces `onion.Function0` à `Function10`. Vous pouvez appeler une valeur par `f(args)`, forme courte de `f.call(args)`.

<!-- en: 4f105d636d -->
### Function0

Fonction sans paramètre :

```onion
val func: () -> Int = () -> { return 42; }
val result: Int = func()
```

<!-- en: c262a3065c -->
### Function1

Fonction à un paramètre :

```onion
val double: Int -> Int = (x: Int) -> { return x * 2; }
val result: Int = double(5)
```

<!-- en: cfe8a39d0b -->
### Function2

Fonction à deux paramètres :

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val result: Int = add(3, 7)
```

<!-- en: ca6227d2c9 -->
### De Function3 à Function10

Les fonctions de 3 à 10 paramètres suivent le même modèle.

<!-- en: 774910e20e -->
## Classes enveloppes

Les classes de Java pour les types primitifs, sous des noms qui commencent par `J`.

<!-- en: 59ee7071bd -->
### JInteger

Opérations sur Integer :

```onion
val i: Int = JInteger::parseInt("42")
val s: String = JInteger::toString(42)
val max: Int = JInteger::MAX_VALUE
val min: Int = JInteger::MIN_VALUE
```

<!-- en: 2b119dbffa -->
### JLong

Opérations sur Long :

```onion
val l: Long = JLong::parseLong("1234567890")
val s: String = JLong::toString(1234567890L)
```

<!-- en: 0ac454b1e9 -->
### JDouble

Opérations sur Double :

```onion
val d: Double = JDouble::parseDouble("3.14")
val s: String = JDouble::toString(3.14)
```

<!-- en: 99c111638e -->
### JBoolean

Opérations sur Boolean :

```onion
val b: Boolean = JBoolean::parseBoolean("true")
val s: String = JBoolean::toString(true)
```

<!-- en: 019b45d330 -->
## Classes Java courantes

Classes de la bibliothèque standard de Java souvent utilisées.

<!-- en: cd55abbab6 -->
### String

Opérations sur les chaînes (disponibles sans import) :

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

Construire des chaînes efficacement :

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

Tableaux dynamiques :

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

Maps de clés vers des valeurs :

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

Opérations sur les fichiers :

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

Lire du texte :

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

Écrire du texte :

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

Le type derrière les littéraux d'intervalle `a..b` (fin comprise) et `a..<b` (fin exclue), `onion.Range`. C'est un `Iterable[Int]` : il s'utilise donc directement dans `foreach` et avec les [méthodes d'`Iterable`](#iterable-methods). Il a aussi quelques membres propres :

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
### Intervalles d'autres valeurs

Des bornes qui ne sont pas toutes deux des `Int` donnent une classe de `onion.Interval` :

| Écriture | Type | Dans `foreach` |
|---|---|---|
| `1L..n` (un `Int` à côté d'un `Long` est élargi) | `Interval.Longs` | oui |
| `'a'..'z'` | `Interval.Chars` | oui |
| `from..to`, deux `LocalDate` | `Interval.Days` | oui, un jour à la fois |
| `0.0..<1.0` | `Interval.Doubles` | non |
| deux valeurs de tout autre `Comparable` | `Interval[T]` | non |

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 01-31, 02-01
(from..<from.plusDays(15)).step(7)      // once a week: a List of 01-30, 02-06, 02-13
(from..<from.plusDays(15)).size         // 15
0.5 in 0.0..<1.0                        // true
"m" in "a".."n"                         // true: any Comparable
```

- Tous ont `start()`, `end()`, `isInclusive()`, `isEmpty()` et `contains(x)`, qu'appelle `in`.
- Ceux que `foreach` accepte ont aussi `size`, `step(n)` et les méthodes ci-dessous.
- Des bornes sans ordre entre elles, comme `1.."x"`, donnent E0000.
- Le compilateur appelle pour eux `Interval::longs`, `Interval::doubles`, `Interval::chars`, `Interval::days` et `Interval::of`. `Interval::of(a, b, true)` est `a..b`, et `false` exclut la fin.

<!-- en: a485820ff8 -->
## Lazy

`xs.lazy` donne les valeurs de n'importe quel `Iterable` une par une, quand quelque chose demande la suivante (`onion.Lazy`). Utilisez-le quand une étape est lente, quand les valeurs sont nombreuses ou quand elles n'ont pas de fin :

```onion
val hit = (1..1000).lazy.map { id -> id * id }.find { n -> n > 50 }   // 64, after 8 steps
Lazy::iterate(1) { n -> n * 2 }.takeWhile { n -> n < 100 }.toList     // [1, 2, 4, 8, 16, 32, 64]
val fib = Lazy::iterate(new Pair(0, 1)) { (a, b) -> new Pair(b, a + b) }.map { (a, _) -> a }
fib.take(6).toList                                                    // [0, 1, 1, 2, 3, 5]

var page = 0
val rows = Lazy::generate { page++; if page > 3 { null } else { [page, page * 10] } }.flatMap { p -> p }
rows.toList                                                           // [1, 10, 2, 20, 3, 30]
```

- Étapes qui donnent un autre `Lazy` et ne font encore aucun travail : `map`, `filter`, `filterNot`, `mapNotNull`, `flatMap`, `take`, `drop`, `takeWhile`, `dropWhile`, `distinct`, `chunked`, `zip`, `onEach`.
- `foreach` et toutes les autres méthodes d'un `Iterable` font le travail, chaque fois depuis le début. `toList` conserve le résultat.
- `Lazy::iterate(first) { x -> next }` n'a pas de fin. `Lazy::generate { ... }` s'arrête au premier `null`. `Lazy::of(xs)` est `xs.lazy`.
- Sur un Lazy sans fin, ne demandez que ce qui a une réponse : `take(n)`, `find`, `first`, `any`. `toList` ou `sum` ne reviendraient jamais.

<!-- en: cd2c65da63 -->
## Méthodes d'Iterable

Les méthodes de tout `Iterable` : un intervalle, un `Deque`, `m.values()`, une `List`, un `Set`. Elles sont écrites en Onion, dans le prélude, et ne demandent aucun import. Le receveur ne doit pas être `null`. Elles ont remplacé la classe `onion.Iterables` : voir [Migrer vers la 1.0](../migration/pre-1.0.md).

```onion
val r = 1..5
r.toList()                                  // [1, 2, 3, 4, 5]; a new mutable List
r.map((x: Int) -> x * 2)                    // [2, 4, 6, 8, 10]; a new mutable List
r.filter((x: Int) -> x % 2 == 0)            // [2, 4]; a new mutable List
r.foldl(0, (acc: Int, x: Int) -> acc + x)   // 15; the start value when there are no elements
r.exists((x: Int) -> x > 4)                 // true if at least one element is accepted
r.forAll((x: Int) -> x > 0)                 // true if every element is accepted (true when empty)
```

- `foldl` va de gauche à droite : `f(f(f(init, x1), x2), x3)`.
- `exists` et `forAll` s'arrêtent au premier élément qui décide de la réponse.
- Un prédicat qui renvoie `null` compte comme `false` dans `filter`, `exists` et `forAll`.
- Une lambda finale convient aussi : `r.map { x -> x * 2 }`, `r.foldl(0) { acc, x -> acc + x }`.

<!-- en: 02b1369ce9 -->
### Regrouper, trier et le reste

Elles font la même chose que la méthode de `List` du même nom. Le receveur ne change pas.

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

`maxBy`, `minBy`, `find`, `first`, `last` et `reduce` renvoient ici `T?` : null quand cet élément n'existe pas. `take`, `takeWhile` et `first` ne lisent pas plus que nécessaire.

Les éléments qui ont un ordre naturel peuvent être triés, et les nombres ont une moyenne. Sans élément, `min` et `max` lèvent `NoSuchElementException` et `average` vaut `0.0` :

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

Des éléments qui peuvent être null, et les lignes d'un tableau :

```onion
val found: List[Int?] = [1, null, 3]
val known: List[Int] = found.filterNotNull()    // [1, 3]
[[1, 2], [3, 4]].transpose()                    // [[1, 3], [2, 4]]; rows of different lengths throw
```

<!-- en: 649832d2be -->
### `map`, `filter` et `toList` sur une List ou un Set

`List` et `Set` ont leur propre `map`, `filter` ou `toList`. La méthode atteinte dépend du type déclaré du receveur :

| Type déclaré | `map`, `filter` | `toList` |
|---------------|-----------------|----------|
| `Set`, `HashSet`, `TreeSet` ou une autre classe Set | un nouveau `Set` | une nouvelle `List` |
| Tout le reste : `List`, `ArrayList`, `Range`, `ArrayDeque`, `Iterable`, ... | une nouvelle `List` | une nouvelle `List` |

<!-- en: e20263a5ab -->
### Une méthode de collection renvoie une nouvelle collection modifiable

C'est vrai de toute méthode de collection appelée sur une valeur : `xs.take(2)`, `m.keys()`, `s.union(t)`. Le receveur ne change jamais. Les résultats imbriqués (`groupBy`, `partition`, `zip`, `chunked`) sont nouveaux et modifiables eux aussi.

```onion
val xs: List[Int] = [1, 2, 3]
val ys = xs.map { x -> x * 2 }
ys.add(8)                           // ys is [2, 4, 6, 8]; xs is unchanged
```

- **Les fabriques immuables de Java font exception.** Ce qu'elles renvoient ne peut pas être modifié.
- **Pour un résultat en lecture seule,** enveloppez-le : `java.util.Collections::unmodifiableList(xs.take(2))`.

`exists`, `forAll` et `foldl` sont les mêmes pour tous les receveurs.

<!-- en: d371f72d27 -->
### `fold`, `reduce` et `foldl` partent de votre valeur

Le résultat de `xs.fold(init, f)`, `xs.reduce(init, f)` et `foldl` est la valeur de départ ou une valeur renvoyée par `f`. Quand la valeur de départ est un primitif non nul et que la lambda ne renvoie que des primitifs, le résultat n'est pas null, et l'affecter à un `Int` ne donne pas `[W0015]` :

```onion
val total: Int = xs.fold(0) { a, b -> a + b }        // no warning
val t: Int = keys.fold(0) { a, k -> m.get(k) }      // [W0015]: Map.get can return null
```

Une lambda qui renvoie `null` reçoit toujours `[W0012]`, et une valeur initiale nullable (`Int?`) reste `E0070`. `[W0015]` demeure pour une lambda qui renvoie une valeur Java comme `m.get(k)`, pour une valeur de fonction qui n'est pas une lambda, et pour d'autres méthodes statiques génériques comme `Objects::requireNonNullElse`.

<!-- en: d9ec230867 -->
### Trier une List

```onion
val xs: List[Int] = [3, 1, 2]
xs.sort()                             // [1, 2, 3]; a new mutable List, xs is unchanged
xs.sort((a, b) -> b - a)              // xs is now [3, 2, 1]: java.util.List's own method, in place
val ys = xs.sort((a, b) -> a - b)     // [E0000]: that method returns void
```

- `xs.sort()` utilise l'ordre naturel des éléments. Ils doivent être `Comparable` : `[new Object()].sort()` est une erreur de compilation.
- Pour une copie triée selon une clé, utilisez `xs.sortedBy { x -> key }`.

<!-- en: 6106aa0628 -->
## Module Option

Fourni par `onion.Option`.

- `Option::some(value)` / `Option::none()` / `Option::of(value)`
- `opt.isDefined()` / `opt.isEmpty()` / `opt.get()` : `get()` lève `NoSuchElementException` sur `None`
- `opt.getOrElse(defaultValue)` / `opt.orElseGet(() -> default)` / `opt.orNull()`
- `opt.orElseThrow()` / `opt.orElseThrow(() -> customException)`
- `opt.orElse(otherOption)`
- `opt.map(f)` / `opt.flatMap(f)` / `opt.filter(predicate)` / `opt.forEach(action)`
- `opt.contains(value)` / `opt.exists(predicate)`
- `opt.fold(() -> ifEmpty, v -> ifPresent)` : ramène à une seule valeur
- `opt.toList()` : liste de zéro ou un élément

<!-- en: 49fd21b570 -->
## Module Result

Fourni par `onion.Result`.

- `Result::ok(value)` / `Result::err(error)`
- `Result::ofNullable(value, errorIfNull)` / `Result::trying(operation)`
- `Result::all(results)` : un `Ok` avec toutes les valeurs dans l'ordre, ou le premier `Err` : `Result::all(lines.map(parse))`
- `res.isOk()` / `res.isErr()` / `res.get()` / `res.getError()` : `get()` lève une exception sur `Err`, `getError()` sur `Ok`
- `res.map(f)` / `res.mapError(f)` / `res.flatMap(f)` / `res.toOption()`
- `res.getOrElse(default)` / `res.orElseGet(() -> default)` / `res.orNull()`
- `res.getOrThrow()` / `res.getOrThrow(e -> customException)` : lève l'erreur (enveloppée si ce n'est pas un `Throwable`) ou l'exception donnée par la fonction
- `res.forEach(action)` / `res.forEachError(action)`
- `res.fold(e -> ifErr, v -> ifOk)` : ramène à une seule valeur
- `res.recover(e -> value)` / `res.recoverWith(e -> otherResult)` : récupère d'un `Err`
- `res.exists(predicate)` / `res.toList()`
- Filtrage par cas : `case o: Result.Ok` / `case e: Result.Err`, puis `o.value()` / `e.error()`, avec les arguments de type de la valeur examinée ; un `match` avec les deux cas est exhaustif (voir [les types Java imbriqués](../guide/control-flow.md#matching-nested-java-types)). `Option.Some`/`Option.None` et `Outcome.Ok`/`Outcome.Bad` se filtrent de la même façon.

<!-- en: fd906bcfc4 -->
## Module Future

Fourni par `onion.Future`. Représente des calculs asynchrones.

<!-- en: 53885aa99e -->
### Créer des Futures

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

Un délai nul ou négatif se termine aussitôt : `Future::delay(deadline - Timing::millis())` est donc sûr même une fois l'échéance passée.

**Sur Java 21 ou plus récent, chaque tâche de `Future::async` a un thread virtuel.** Des dizaines de milliers de tâches peuvent attendre en même temps, et une tâche peut faire `await` sur d'autres qu'elle a lancées.

- Avant Java 21, les tâches se partagent un thread par cœur. Dans ce cas, limitez le nombre de tâches qui s'attendent entre elles, ou utilisez un `Concurrent::pool`.
- `ONION_JAVA_OPTS=-Donion.future.virtualThreads=false` revient aux threads partagés.
- `Future::delay` n'occupe aucun thread pendant l'attente, quelle que soit la version.

<!-- en: b949229f49 -->
### Méthodes de transformation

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
### Gestion des erreurs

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
### Fonctions de rappel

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
### Opérations bloquantes

```onion
val f: Future[Int] = Future::successful(42)

f.await()              // Block and get result (throws on failure)
f.awaitTimeout(5000L)  // Block with timeout in ms
f.getOrElse(0)         // Get result or default on failure
```

<!-- en: 8dcb41015d -->
### Une limite de temps

`f.timeout(limit)` est un Future qui échoue avec une `TimeoutException` quand `f` n'a pas de résultat à temps. Contrairement à `awaitTimeout`, il ne bloque rien ; la réponse peut donc se donner dans la chaîne :

```onion
val price: Future[Int] = Future::async { askShop() }
  .timeout(duration"2s")          // or timeout(2000L), in milliseconds
  .recover { e -> 0 }
```

La tâche elle-même n'est pas arrêtée. On cesse seulement d'attendre son résultat.

<!-- en: aa8c88ab94 -->
### Interroger l'état

```onion
f.isCompleted()  // true if done (success or failure)
f.isSuccess()    // true if completed successfully
f.isFailure()    // true if completed with error
```

Elles sont **non bloquantes** : elles donnent l'état *actuel* du future. Un future encore en cours donne donc `false` pour `isSuccess()` comme pour `isFailure()`. Pour attendre le résultat, utilisez `await()`/`getOrElse()` (ou `onSuccess`/`onFailure`/`recover`) au lieu d'interroger `isFailure()` en boucle.

<!-- en: 0c0dba28b0 -->
### Combiner des Futures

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
### Conversions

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
### Prise en charge de la notation do

Future s'utilise avec la notation do pour enchaîner des opérations asynchrones :

```onion
val result: Future[Int] = do[Future] {
  x <- Future::async { fetchA() }
  y <- Future::async { fetchB(x) }
  yield x + y
}
```

<!-- en: 9a0e5bb037 -->
## Module Rand

Utilitaires de génération de nombres aléatoires, dans `onion.Rand`.

<!-- en: fd0b8e8a06 -->
### Rand::nextInt / nextLong / nextDouble / nextBoolean

Produit des nombres aléatoires :

```onion
val randomInt: Int = Rand::nextInt()            // Random Int
val randomLong: Long = Rand::nextLong()         // Random Long
val randomDouble: Double = Rand::nextDouble()   // 0.0 to 1.0
val randomBool: Boolean = Rand::nextBoolean()   // Random Boolean
```

<!-- en: 260ca54a1c -->
### Rand::nextInt (avec bornes)

Produit un entier aléatoire dans un intervalle :

```onion
val dice: Int = Rand::nextInt(6) + 1      // 1 to 6
val percent: Int = Rand::nextInt(100)     // 0 to 99
val d20: Int = Rand::nextInt(1, 21)       // 1 to 20 (min, exclusive max)
```

`max` est exclu, comme dans `a..<b`, dans `ThreadLocalRandom` de Java et dans `Random.nextInt(from, until)` de Kotlin. `Rand::nextInt(0, xs.size)` est donc un indice valide de `xs`. Le `randomInt` d'`OnionMath`, dont le `max` était inclus, a été supprimé (voir `docs/migration/pre-1.0.md`).

<!-- en: 5ccd910845 -->
### Rand::nextLong (avec bornes)

Produit un Long aléatoire dans un intervalle :

```onion
val bigId: Long = Rand::nextLong(1000000L)   // 0 to 999999
```

<!-- en: 5ef452e222 -->
### Rand::nextDouble (avec bornes)

```onion
val small: Double = Rand::nextDouble(10.0)         // 0.0 to 10.0
val ranged: Double = Rand::nextDouble(1.0, 2.0)    // 1.0 to 2.0
```

<!-- en: d933328eb5 -->
### Rand::choice

Choisit au hasard un élément d'une liste :

```onion
val colors: List[String] = ["red", "green", "blue"]
val picked: String = Rand::choice(colors)
```

<!-- en: ad08dd44ae -->
### Rand::shuffle

Donne une copie mélangée d'une liste :

```onion
val cards: List[String] = ["A", "B", "C", "D"]
val shuffled: List[String] = Rand::shuffle(cards)
```

<!-- en: 9f6d727c0c -->
### Rand::sample

Choisit au hasard `n` éléments distincts d'une liste, sans remise :

```onion
val deck: List[String] = ["A", "B", "C", "D", "E"]
val hand: List[String] = Rand::sample(deck, 3)   // 3 distinct cards
```

`choice`, `shuffle` et `sample` acceptent un `java.util.Random` en dernier argument. Avec la même graine, ils font les mêmes choix à chaque exécution :

```onion
val random = new java.util.Random(42L)
val order = Rand::shuffle(["A", "B", "C"], random)
```

<!-- en: 125e1f55e5 -->
### Rand::uuid

Produit une chaîne UUID aléatoire :

```onion
val id: String = Rand::uuid()   // e.g. "3fa85f64-5717-4562-b3fc-2c963f66afa6"
```

<!-- en: 439935e02b -->
### Rand::token

Crée un secret que personne ne peut deviner, pour un lien de réinitialisation ou une clé d'API :

```onion
val token: String = Rand::token()      // 43 characters, safe in a URL; 256 random bits
val short: String = Rand::token(16)    // from 16 random bytes, the least it accepts
```

<!-- en: a84aa96b84 -->
## Module Assert

Assertions pour les tests, dans `onion.Assert`. Lève `AssertionError` en cas d'échec.

<!-- en: 281ddcbb66 -->
### Assertions de base

```onion
Assert::isTrue(x > 0)
Assert::isFalse(list.isEmpty())
Assert::equals(expected, actual)
Assert::notEquals(a, b)
```

Chacune a aussi une surcharge qui prend un message d'échec personnalisé en dernier argument :

```onion
Assert::isTrue(x > 0, "x must be positive")
Assert::isFalse(hasErrors, "must not have errors")
Assert::equals(expected, actual, "expected and actual should match")
Assert::notEquals(a, b, "a and b should differ")
```

`Assert::equals` sur des textes de plusieurs lignes montre les lignes qui diffèrent :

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
### Assertions sur null

```onion
Assert::notNull(result)
Assert::isNull(errorMessage)
```

Elles acceptent aussi un message d'échec personnalisé :

```onion
Assert::notNull(result, "result must not be null")
Assert::isNull(errorMessage, "errorMessage should be null")
```

<!-- en: 444763b0ee -->
### Échec explicite

```onion
if invalidState {
  Assert::fail("Should not reach here")
}
```

<!-- en: 88e3f657bb -->
## Module Timing

Utilitaires de mesure du temps, dans `onion.Timing`.

<!-- en: a906f44dcf -->
### Obtenir l'heure actuelle

```onion
val startNanos: Long = Timing::nanos()     // High-precision (System.nanoTime)
val startMillis: Long = Timing::millis()   // Wall clock (System.currentTimeMillis)
```

<!-- en: 1c33f4b282 -->
### Mesurer le temps écoulé

```onion
val start: Long = Timing::nanos()
// ... some operation ...
val elapsedNs: Long = Timing::elapsedNanos(start)      // Elapsed in nanoseconds
val elapsedMs: Double = Timing::elapsedMs(start)       // Elapsed in milliseconds (double, sub-ms precision)
val elapsedMillis: Long = Timing::elapsedMillis(start) // Elapsed in milliseconds since a Timing::millis() start
```

<!-- en: 8e9a6bc8b7 -->
### Mettre le temps en forme

```onion
val nanos: Long = 1234567890L
val formatted: String = Timing::formatNanos(nanos)   // "1.23s"
// Output formats: "123ns", "45.67us", "12.34ms", "1.23s"

val millis: Long = 125000L
val formattedMs: String = Timing::formatMillis(millis)  // "2m5s"
// Output formats: "500ms", "1.23s", "2m30s"
```

<!-- en: 209b21562f -->
### Pause

```onion
Timing::sleep(1000L)        // Sleep for 1000 milliseconds
Timing::sleepNanos(500000L) // Sleep for 500,000 nanoseconds
```

Une durée nulle ou négative rend la main aussitôt : `Timing::sleep(deadline - Timing::millis())` est donc sûr même une fois l'échéance passée.

<!-- en: 21faf9bec4 -->
### Mesurer l'exécution d'une fonction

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
## Module Log

Lignes de journal sur la sortie d'erreur, chacune avec son heure et son niveau (`onion.Log`).

```onion
Log::info("listening", ["port": 8080])
Log::warn("slow answer", ["ms": 1240, "path": path])
Log::error("could not save " + id, e)      // the stack trace follows
Log::debug("cache: " + cache)              // hidden unless asked for
```

```text
2026-12-22T09:25:23.120+09:00 INFO  listening port=8080
```

Chaque niveau prend un message, ou un message et un `Map` de champs. `warn` et `error` prennent aussi une exception ; `error` accepte à la fois des champs et une exception.

L'environnement décide de ce qui s'affiche ; le programme n'a pas à changer :

| Variable | Valeurs | Par défaut |
|---|---|---|
| `ONION_LOG` | `debug`, `info`, `warn`, `error`, `off` | `info` |
| `ONION_LOG_FORMAT` | `text`, `json` (un objet par ligne) | `text` |

- `Log::setLevel("debug")` et `Log::setFormat("json")` font la même chose depuis le programme, et l'emportent.
- `Log::isEnabled("debug")` dit si une ligne serait affichée. Servez-vous-en pour éviter un travail coûteux.
- Un saut de ligne dans un message ou un champ s'écrit `\n` : un texte venu de l'extérieur ne peut donc pas falsifier une ligne.
- En JSON, les clés propres à la ligne sont `time`, `level`, `message` et `error`. Un champ qui porte l'un de ces noms s'écrit `field.<name>`.

<!-- en: ba6138c321 -->
## Module Strings

Utilitaires pour les chaînes (`onion.Strings`, importé automatiquement) :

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

Casse et vérifications :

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

Quatre méthodes d'un texte acceptent un littéral d'expression régulière :

```onion
Strings::matches("a1", re"\w+")                       // true: the whole text; also "a1".matches(re"\w+")
Strings::findAll("a1b22", re"\d+")                    // ["1", "22"]
Strings::replaceAll("a1b22", re"\d+", "#")            // "a#b#"; `$1` is the first group
Strings::replaceAll("a1b22", re"\d+", (m) -> "<" + m[0] + ">")   // "a<1>b<22>"
```

Les caractères ont leurs propres vérifications : `c.isDigit()`, `c.isLetter()`, `c.isLetterOrDigit()`, `c.isWhitespace()`, `c.isUpperCase()`, `c.isLowerCase()`, `c.toUpperCase()`, `c.toLowerCase()`, et `c.digit()`, qui donne la valeur de `'7'` comme `Int` (-1 si ce n'est pas un chiffre). `'a'.code()` vaut 97.

Mise en forme et décomposition :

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

Conversion qui lève `NumberFormatException` (`"not an integer: \"abc\""`) pour une saisie invalide, avec les mêmes règles que les formes sans risque de null ci-dessous ; s'écrit aussi `"42".toInt()` :

```onion
Strings::toInt("42")
Strings::toLong("100")
Strings::toDouble("3.14")
```

Conversion sans risque de null (renvoie `null` ou une valeur de repli au lieu de lever une exception) :

```onion
Strings::toIntOrNull("42")               // 42, or null if not an int
Strings::toLongOrNull("100")
Strings::toDoubleOrNull("3.14")
Strings::toIntOr("nope", 0)              // 0
```

`toDoubleOrNull` n'accepte qu'un nombre décimal ordinaire ou en notation scientifique (`3.14`, `-2.5e10`) ; les formes littérales de Java comme `1d`, `0x1p3`, `NaN` et `Infinity` donnent `null`.

La plupart sont aussi des méthodes d'une chaîne : `s.capitalize()`, `s.padLeft(8, '0')`. Le `String` de Java a quelques méthodes du même nom. Un appel sur la valeur exécute celle de Java :

| Appel sur une valeur | Ce qu'il fait | La forme `Strings::` |
|---|---|---|
| `s.split(",")` | prend une expression régulière, donne un `String[]`, supprime les champs vides de la fin | prend un texte ordinaire, donne une `List`, les conserve |
| `s.substring(10)` au-delà de la fin | lève une exception | donne `""` |
| `s.lines()`, `s.chars()` | donnent un flux Java | donnent une `List` |
| `s.repeat(-1)` | lève une exception | donne `""` |
| `s.isBlank()` | compte comme blanc toute espace Unicode, comme U+2003 | ne compte que ce que `trim()` enlève |
| `s.isEmpty()`, `s.trim()`, `s.contains(x)`, `s.startsWith(x)`, `s.endsWith(x)`, `s.indexOf(x)`, `s.lastIndexOf(x)`, `s.replace(a, b)`, `s.equalsIgnoreCase(x)` | lèvent `NullPointerException` quand `s` vient de Java et vaut `null` | traitent `null` comme un texte vide ou absent |

`parts.join("-")` écrit un élément `null` sous la forme `null`. `Strings::join(parts, "-")` lève alors `NullPointerException`.

<!-- en: ca51fe9223 -->
## Module Files

Lecture et écriture de fichiers (`onion.Files`). Le texte est lu et écrit en UTF-8 sur tous les JDK et toutes les plateformes ; pour un autre encodage, `Files::readText(path, charset)` et `Files::writeText(path, content, charset)` prennent un `java.nio.charset.Charset` :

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

Fonctions sur les chemins : noms de fichier, répertoire parent, assemblage et extensions :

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
### Surveiller des fichiers

`Files::watch(path)` dit quels fichiers changent, dans un répertoire avec tout ce qu'il contient, ou un seul fichier :

```onion
Files::watch("src") { changes ->       // runs for each group of changes, and does not return
  println("changed: " + changes)       // changed: [main.on, util/text.on]
}
```

Sans action, il donne un `FileWatcher`, qui attend quand vous le demandez :

```onion
try (val watcher = Files::watch("src")) {
  val changes = watcher.next()         // waits; the changed files, sorted
  val more = watcher.next(1000L)       // an empty list when nothing changes in a second
}
```

- Une liste contient les fichiers ajoutés, modifiés ou supprimés, nommés comme `Files::walk` les nomme.
- Les fichiers enregistrés ensemble arrivent dans une seule liste.
- Ce qui commence par un point est omis : `.git`, les fichiers d'échange d'un éditeur.
- `watcher.close()` met fin au `next()` d'un autre thread, avec une liste vide.
- Cela fonctionne sur un lecteur réseau et dans le répertoire monté d'un conteneur. Les fichiers sont examinés environ dix fois par seconde, et moins souvent quand ils sont nombreux.

<!-- en: 477fe20f4b -->
## Module Resources

Les fonctions derrière les littéraux de chaîne à préfixe d'Onion (`onion.Resources`). Elles figurent dans les imports statiques par défaut : elles s'appellent donc toutes sans qualification, exactement comme le littéral correspondant :

```onion
Resources::file(path)                  // same as file"path" / file(path), a FileResource
Resources::http(url)                   // same as http"url" / http(url), an HttpResource
Resources::re(pattern)                 // same as re"pattern" / re(pattern), a compiled Pattern
Resources::duration(text)              // same as duration"text" / duration(text), a java.time.Duration
```

`file"x"` devient l'appel non qualifié `file("x")` ; pour un chemin dynamique, utilisez directement la fonction (`file(pathVariable)`). Le littéral et la fonction sont strictement équivalents. Il en va de même pour `http"…"` / `http(url)` et `re"…"` / `re(pattern)`.

`duration"1h30m"` est une durée, écrite avec les unités `w`, `d`, `h`, `m`, `s` et `ms`. Un littéral qui n'en est pas une est une erreur de compilation (E0131). Un texte venu de l'extérieur passe par `Format::parseDuration`, qui donne `null` au lieu de lever une exception. Ces appels acceptent une durée :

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

L'objet derrière le littéral `file"…"` (forme dynamique : `file(path)`), renvoyé par `onion.Resources::file`. Il réunit un chemin et les opérations de lecture et d'écriture de ce fichier ; la méthode appelée décide de l'interprétation du contenu :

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

Les méthodes ci-dessus ne lisent un fichier que sous quelques formes fixes. `read(shape)` ouvre cette liste : l'interprétation vient du `Shape[T]` que vous passez, et un échec de lecture porte le chemin de ce fichier dans le `Defect` obtenu (il dit donc *quel fichier*) :

```onion
val o: Outcome[Config] = file"app.json".read(shape)     // Outcome[T], not an exception
```

`readLossless(shape)` est la version sans perte, la moitié « lecture » d'une lentille de configuration. Avec `Lossless::edit`/`render`, elle réécrit une valeur sur place et conserve les commentaires, les espaces et l'ordre des clés :

```onion
val lossless: Outcome[Lossless[Config]] = file"app.conf".readLossless(shape)
```

`eachLine(shape)` lit une valeur par ligne et garde à la fois les lignes lues et les `Defect` des autres, chacun avec sa ligne dans le fichier :

```onion
val results: List[Outcome[Row]] = file"data.log".eachLine(shape)
```

<!-- en: 3c6d2b71f4 -->
## Module Json

Lecture et écriture de JSON (`onion.Json`). La représentation intermédiaire est faite de `Map`/`List`/scalaires Java ordinaires (`String`/`Long`/`Double`/`Boolean`/`null`) :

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

`getString`/`getInt`/`getLong`/`getDouble`/`getFloat`/`getBoolean`/`getShort`/`getByte` renvoient une valeur encapsulée (boxed), `null` quand la clé manque ou que le type ne convient pas ; l'affecter directement à un primitif non nul lève `NullPointerException`. `getStringOr`/`getIntOr`/`getLongOr`/`getDoubleOr`/`getFloatOr`/`getBooleanOr(obj, key, default)` renvoient un primitif avec une valeur de repli explicite :

```onion
val obj = Json::parse("{}")
Json::getIntOr(obj, "missing", 42)     // 42, no NPE
Json::getStringOr(obj, "name", "anon") // "anon"
```

Avec l'enveloppe de `Json::value`, une clé absente ou un indice hors limites donne un `Value` contenant null, pas une exception. Une chaîne comme `v["users"][99]["name"]` reste donc sûre jusqu'à la conversion : à la fin, `asString()`/`asInt()`/etc. renvoient `null`/`0`/`false`. `asInt()`/`asLong()` donnent aussi `0` pour un nombre à décimales (`3.7`) ou hors des limites du type, jamais une valeur tronquée ou débordée. `Value` a également `isNull()` (la valeur interne était-elle `null` ?), `size()` (nombre d'éléments d'un tableau ou d'un objet, `0` sinon) et `raw()` (le `Map`/`List`/scalaire/`null` interne).

`Json::parseOrNull(json)` fait comme `Json::parse(json)`, mais renvoie `null` pour une entrée mal formée au lieu de lever `Json.JsonParseException`. C'est utile quand un échec de lecture n'est qu'un cas d'absence de valeur parmi d'autres :

```onion
val obj = Json::parseOrNull("not json")   // null, no exception
```

L'imbrication est limitée à 512 niveaux. Une entrée plus profonde est une `Json.JsonParseException` ("Nesting too deep") ; `parseOrNull` renvoie donc `null`.

Quand vous voulez traiter une entrée mal formée, `Json.JsonParseException` fournit `getPosition()`, la position du caractère où la lecture s'est arrêtée, en plus du `message()` habituel :

```onion
try {
  Json::parse("{bad json")
} catch e: Json.JsonParseException {
  IO::println(e.message() + " at offset " + e.getPosition())
}
```

`Json::asObject(obj)` et `Json::asArray(obj)` sont des conversions sûres sur la représentation ordinaire en `Map`/`List` : elles renvoient l'argument en `Map`/`List` si le type à l'exécution correspond, sinon `null`. Elles sont pratiques quand `Json::get`, `Json::parse` ou `Json::parseOrNull` renvoient `Object` et que vous voulez le parcourir comme Map ou List :

```onion
val obj = Json::parse("{\"tags\": [\"a\", \"b\"]}")
val tags = Json::asArray(Json::get(obj, "tags"))   // List, or null if "tags" wasn't an array
```

<!-- en: 0e54a302f9 -->
## Module Yaml

Lit et écrit YAML 1.2 tel que les fichiers de configuration l'utilisent (`onion.Yaml`). Les valeurs sont celles de `Json` : un mapping est une `LinkedHashMap`, une séquence une `ArrayList`, et les scalaires correspondent aux mêmes types Java. Un entier au-delà de `Long` est un `BigInteger`.

| Lit | Exemple |
|---|---|
| Mappings et séquences imbriqués | `services:` avec `web:` en dessous, `- name: a` |
| Collections entre crochets ou accolades, aussi sur plusieurs lignes | `[a, b]`, `{x: 1}`, et donc JSON |
| Textes en bloc | `run: \|` garde les sauts de ligne, `>` joint les lignes ; `-` et `+` à leur suite fonctionnent |
| Ancres, alias et fusions | `&base`, `*base`, `<<: *base` |
| Plusieurs documents dans un même flux | `Yaml::parseAll` |

Ce qu'il ne lit pas est une erreur avec sa ligne, jamais des données perdues : une étiquette (`!!str 5`, `!Ref x`), une ancre sur une clé, un mapping ou une séquence comme clé, une clé écrite deux fois, et un document qui n'est qu'un scalaire.

<!-- en: 263ecad1bc -->
### Yaml::parse

```onion
val data = Yaml::parse("name: Alice\nage: 30\ntags: [admin, dev]\n") as Map[String, Object]
println(data["age"])                     // 30, a Long
println(data["tags"])                    // [admin, dev], an ArrayList
val text = Yaml::parse(Files::readText("compose.yaml"))
val same = file"compose.yaml".yaml()     // the same, shorter
```

`Yaml::parse` lit un document ; un second est une erreur. Un texte vide donne une map vide. `Yaml::parseAll(text)` les lit tous dans une `List` et omet les documents sans contenu :

```onion
val manifests = Yaml::parseAll("kind: Service\n---\nkind: Deployment\n")   // two maps
```

| Valeur | Type |
|---|---|
| rien, `null`, `~` | `null` |
| `true`, `false` | `Boolean` |
| `42`, `-7` | `Long` |
| `3.14`, `1e3` | `Double` |
| `"..."` | `String`, avec des échappements comme `\n` et `\u00e9` |
| `'...'` | `String`, telle quelle ; `''` est un `'` |
| tout le reste | `String` |

- Un `#` après un espace commence un commentaire, mais pas entre guillemets : `a: 1 # note` est le nombre 1, et `b: 'q # no'` est le texte `q # no`.
- Une clé peut être mise entre guillemets des mêmes façons : `'a: b': 1` a la clé `a: b`.
- Un texte qui n'est pas du YAML lève `Yaml.YamlParseException` ; `getLine()` est la ligne, à partir de 1. `Yaml::parseOrNull(text)` donne plutôt `null`.

```onion
try {
  Yaml::parse("no colon here")
} catch e: Yaml.YamlParseException {
  IO::println(e.message() + " at line " + e.getLine())
}
```

<!-- en: 395609b69d -->
### Yaml::stringify

Écrit une `Map` ou une `List`. Ce qui est imbriqué est décalé de deux colonnes, et ce qui est vide est `{}` ou `[]` :

```onion
val service: Map[String, Object] = ["image": "nginx", "ports": ["80:80"], "env": ["DEBUG": true]]
println(Yaml::stringify(service))
// image: nginx
// ports:
//   - "80:80"
// env:
//   DEBUG: true
```

Une clé ou un texte qui serait relu comme autre chose est mis entre guillemets : avec un `:` ou un `#`, ressemblant à un nombre ou à un booléen, ou commençant par un indicateur comme `[` ou `*`. Un scalaire au niveau supérieur, `null`, un NaN ou un infini lève `IllegalArgumentException`.

<!-- en: 658cbd029b -->
### Garantie d'aller-retour

`Yaml::parse(Yaml::stringify(m))` est égal à `m` pour toute `Map` ou `List` que `Yaml::parse` a donnée. Pour un enregistrement avec `derive!(Yaml)`, `fromYaml(toYaml(v)) == v`.

<!-- en: 420b91fc2a -->
### Utilisation avec `derive!(Yaml)`

`derive!(Yaml)` donne à un enregistrement plat `toYaml` et `fromYaml`, qui vaut `null` pour un texte qui ne convient pas. Voir [Enregistrements — derive!](specification.md#derive-record-serde-derivation).

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val cfg = new ServerConfig("localhost", 8080, false)
val yaml = cfg.toYaml()
// "host: localhost\nport: 8080\ndebug: false\n"

val cfg2 = ServerConfig::fromYaml(yaml)   // ServerConfig? — null on parse/convert failure
```

- `fromYamlList(text)` lit une liste d'enregistrements. Il saute les éléments qui ne conviennent pas.
- `derive!(Json, Yaml)` donne les deux formats :

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

val u = new User("ko", 3)
val viaJson = User::fromJson(u.toJson())   // == u
val viaYaml = User::fromYaml(u.toYaml())  // == u
```

<!-- en: b30db183f3 -->
## Module Toml

Lit et écrit TOML 1.0, le format de `onion.toml`, `Cargo.toml` et `pyproject.toml` (`onion.Toml`). Ce que TOML 1.1 ajoute est lu aussi, comme une table en ligne sur plusieurs lignes.

| TOML | Onion |
|---|---|
| table, table en ligne | `LinkedHashMap[String, Object]` |
| liste, `[[tables]]` | `ArrayList[Object]` |
| texte, entier, flottant, booléen | `String`, `Long`, `Double`, `Boolean` |
| date, heure, les deux, les deux avec un décalage horaire | `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime` |

```onion
val data = Toml::parse("title = \"x\"\n[server]\nport = 8080\n")
val server = data["server"] as Map[String, Object]
println(server["port"])                     // 8080, a Long
val project = file"onion.toml".toml()       // reads a file
```

- Un texte qui n'est pas du TOML lève `Toml.TomlParseException` ; `getLine()` est la ligne. `Toml::parseOrNull(text)` donne plutôt `null`.
- Pour lire un fichier dans des enregistrements, avec toutes les erreurs signalées, utilisez [`shape doc = toml`](../guide/shapes.md).

`Toml::stringify(table)` écrit une `Map`. Les maps imbriquées deviennent des `[tables]`, et les listes de maps des `[[tables]]` :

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

TOML n'a pas de null. Une entrée dont la valeur est `null` est omise, et un `null` dans une liste lève `IllegalArgumentException`.

<!-- en: dc1c197032 -->
## Module Xml

Lit et écrit du XML (`onion.Xml`), comme un flux, une facture ou un `pom.xml`.

```onion
val feed = Xml::parse("<feed><item id=\"1\"><title>First</title></item></feed>")
foreach item in feed.all("item") {
  println("" + item.attribute("id") + ": " + item.textOf("title"))     // 1: First
}
val pom = file"pom.xml".xml()                   // reads a file, in the encoding it names
```

`Xml::parse` donne la racine, un `Xml.Element` :

| Méthode | Ce qu'il donne |
|---|---|
| `e.name()` | Le nom, avec son préfixe, comme dans `svg:rect` |
| `e.attribute(name)`, `e.attributes()` | Un attribut (ou `null`), ou une `Map` de tous |
| `e.child(name)` | Le premier élément directement à l'intérieur qui porte ce nom, ou `null` |
| `e.children()`, `e.children(name)` | Les éléments directement à l'intérieur, tous ou ceux qui portent ce nom |
| `e.all(name)` | Tous les éléments de ce nom à l'intérieur, à toute profondeur |
| `e.text()` | Tout le texte à l'intérieur |
| `e.textOf(name)` | Le texte de `child(name)`, ou `null` |
| `e.nodes()` | Les éléments et les textes directement à l'intérieur, dans l'ordre |

Pour écrire du XML, construisez des éléments. Un attribut ou un nœud peut être une valeur quelconque ; `&` et `<` sont échappés :

```onion
val order = new Xml.Element("order", ["id": 7], [new Xml.Element("note", ["fast & safe"])])
println(Xml::stringify(order))      // <order id="7"><note>fast &amp; safe</note></order>
println(Xml::pretty(order))         // the same over several lines
```

- Le XML d'un inconnu peut être lu sans danger. `Xml::parse` n'ouvre jamais un fichier ou une adresse que le texte nomme, et refuse les entités que le texte définit.
- Un texte qui n'est pas du XML lève `Xml.XmlParseException` ; `getLine()` est la ligne. `Xml::parseOrNull(text)` donne plutôt `null`.
- `Xml::parseBytes(bytes)` lit des octets dans l'encodage que le document nomme, comme Shift_JIS.
- `Xml::escape(text)` échappe un texte pour du XML qu'un programme assemble lui-même.
- Les commentaires et les instructions de traitement sont laissés de côté.

<!-- en: 522157c278 -->
## Module Config

Lit des réglages en JSON par des chemins à points, que des variables d'environnement peuvent remplacer (`onion.Config`). Pour YAML ou TOML, utilisez [`Yaml`](#yaml-module) ou [`Toml`](#toml-module) :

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

Un chemin traverse les objets et les listes. Un nombre y est un indice de liste :

```onion
val config = Config::parseJson("{\"users\": [{\"name\": \"Alice\"}, {\"name\": \"Bob\"}]}")
Config::getString(config, "users.0.name", "unknown")   // "Alice"
```

La configuration peut être n'importe quels `Map` et `List`, pas seulement du JSON lu. Une map créée avec un littéral ou un `HashMap` Java fonctionne de la même façon.

Une clé absente, un indice hors limites et une valeur d'un autre type donnent tous la valeur par défaut. Les méthodes numériques lisent aussi un nombre écrit comme du texte. `hasPath` dit si un chemin existe :

```onion
Config::hasPath(config, "database.host")   // true / false
```

`getEnv` lit une variable d'environnement. `getWithEnvOverride` lit un chemin, mais la variable l'emporte quand elle est définie :

```onion
Config::getEnv("PORT", "3000")
Config::getWithEnvOverride(config, "database.host", "DB_HOST", "localhost")
```

`Config::env` lit plusieurs variables dans un enregistrement, d'après son shape JSON :

```onion
record Settings(databaseUrl: String, workers: Int = 4) { shape doc = json }

val settings = Config::env(Settings::doc())   // DATABASE_URL and WORKERS
```

- Un champ est un scalaire, une date, un enum ou un `BigDecimal`, pas une liste ni un enregistrement. Seul un champ `T?` ou avec une valeur par défaut peut manquer, et une variable vide compte comme non définie.
- Une `IllegalStateException` nomme toutes les variables qui manquent ou ne conviennent pas.
- `Config::env(shape, variables)` lit plutôt une map, pour un test.

<!-- en: 3779ad846f -->
## Module Csv

Lecture et écriture de CSV selon la RFC 4180, sans dépendance (`onion.Csv`, importé automatiquement). Les champs entre guillemets, les virgules et sauts de ligne dans un champ et les guillemets doublés sont pris en charge. Un champ entre guillemets non fermé lève `IllegalArgumentException` avec la ligne où le guillemet a été ouvert, au lieu d'avaler le reste de l'entrée.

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
## Module Hash

Empreintes cryptographiques et sommes de contrôle (`onion.Hash`). Chaque fonction traite les octets UTF-8 d'une chaîne et renvoie une empreinte hexadécimale en minuscules.

```onion
Hash::sha256("password")   // 64-char hex
Hash::sha512(text)         // 128-char hex
Hash::md5(text) / Hash::sha1(text)   // checksums / interop (not collision-safe)
Hash::crc32("123456789")   // "cbf43926", the checksum in a ZIP; it finds accidents, not forgeries
```

Pour traiter des octets tels quels, comme ceux d'un fichier, utilisez les variantes `...Bytes`. L'empreinte est celle de `sha256sum`, même pour un fichier qui n'est pas du texte UTF-8 :

```onion
Hash::sha256Bytes(Files::readBytes("photo.jpg"))   // 64-char hex
Hash::crc32Bytes(Files::readBytes("photo.jpg"))    // 8 hex digits
Hash::md5Bytes(bytes) / Hash::sha1Bytes(bytes) / Hash::sha512Bytes(bytes)
```

Pour un mot de passe, utilisez plutôt ces deux fonctions. Elles sont lentes à dessein et ajoutent un sel à chaque mot de passe :

```onion
val stored = Hash::password("open sesame")       // the text to keep
Hash::checkPassword("open sesame", stored)       // true; false when stored is null
```

Pour signer un message avec une clé partagée, comme le font les webhooks, utilisez `Hash::hmacSha256(key, text)`. Comparez les signatures avec `Hash::same`, qui prend le même temps où que les deux textes diffèrent :

```onion
def isFromPartner(body: String, signature: String, key: String): Boolean =
  Hash::same(Hash::hmacSha256(key, body), signature)
```

`Hash::hmacSha256Bytes(key, bytes)` signe des octets avec une clé en octets.

Chaque empreinte est aussi une méthode d'extension intégrée de `String` ; elle peut donc s'enchaîner au lieu d'être appelée de façon statique :

```onion
"password".sha256()        // same as Hash::sha256("password")
"x".base64Encode().sha256().substring(0, 8)   // chains with Codec below
```

`Hash::sha256(text)` et les autres empreintes traitent un texte `null` comme un texte vide.

<!-- en: f990c6bc26 -->
## Module Codec

Encodage et décodage de texte (`onion.Codec`) : Base64, hexadécimal et forme URL (avec pourcentages).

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

Pour des octets, comme ceux d'une image, chaque forme a une paire de fonctions qui se terminent par `Bytes` :

| Octets vers texte | Texte vers octets |
|---|---|
| `Codec::base64EncodeBytes(bytes)` | `Codec::base64DecodeBytes(text)` |
| `Codec::base64UrlEncodeBytes(bytes)` | `Codec::base64UrlDecodeBytes(text)` |
| `Codec::hexEncodeBytes(bytes)` | `Codec::hexDecodeBytes(text)` |

- `base64Decode` ignore les blancs : le saut de ligne final d'un fichier ou les lignes de 76 colonnes de `base64` se décodent donc tels quels. Une marque d'ordre des octets au début (un fichier enregistré en « UTF-8 avec BOM ») est ignorée aussi.
- Une entrée invalide lève `IllegalArgumentException` et nomme le problème, par exemple `invalid Base64 character '!' at index 10` (un caractère invisible ou non ASCII s'affiche comme `U+00A0`) ou `invalid % escape at index 3 in "100%zz"`.

Ce sont aussi des méthodes d'extension intégrées de `String` :

```onion
"Hello".base64Encode().base64Decode()   // "Hello"
"Hi".hexEncode()
"4869".hexDecode()
"a b&c".urlEncode()
s.urlDecode()
```

<!-- en: 532ef96087 -->
## Module Url

Une adresse web décomposée, et recomposée sans coller de textes (`onion.Url`).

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

| Appel | Résultat |
|---|---|
| `Url::parse(text)` | L'adresse, ou `null` si le texte n'en est pas une avec un schéma et un hôte |
| `Url::of(text)` | Pareil, mais lève `IllegalArgumentException` |
| `u.scheme()`, `u.path()`, `u.fragment()` | Les autres parties. `path` garde ses échappements |
| `u.query()`, `u.queryAll(name)` | La requête sous forme de `Map` ; toutes les valeurs d'un nom répété |
| `u.child(name)` | Un niveau plus bas, sans la requête. Un `/` dans le nom est échappé ; `..` est refusé |
| `u.withPath(path)`, `u.withFragment(text)` | Un autre chemin ou fragment |
| `u.withQuery(name, value)`, `u.addQuery(name, value)`, `u.withoutQuery(name)` | Remplace, ajoute ou retire une valeur de la requête |
| `u.resolve(link)` | Où mène un lien de cette page |

Une `Url` ne change jamais : chacune de ces méthodes en donne une autre. Passez-la à `Http` sous forme de texte : `Http::get(u.toString())`.

<!-- en: b5a6d5288a -->
## Module Crypt

Chiffre un texte ou des octets avec une clé que les deux côtés possèdent (`onion.Crypt`, AES-256-GCM).

```onion
val key = Crypt::newKey()                       // make it once, keep it in the environment
val hidden = Crypt::encrypt(key, "4111-1111")   // "v1.l40MPCTK..."
Crypt::decrypt(key, hidden)                     // "4111-1111"
```

- `Crypt::decrypt` donne `null` quand la clé est une autre, ou quand un seul caractère du texte a changé.
- Chaque appel de `Crypt::encrypt` donne un autre texte : deux secrets égaux ne se ressemblent donc pas.
- Le résultat ne contient que des lettres, des chiffres, `.`, `-` et `_`. Il tient dans un cookie, une URL ou une colonne.
- Pour des octets, utilisez `Crypt::encryptBytes(key, bytes)` et `Crypt::decryptBytes(key, hidden)`.
- Un texte qui n'est pas une clé lève `IllegalArgumentException`.
- Pour le mot de passe avec lequel une personne se connecte, utilisez `Hash::password`. L'opération est irréversible.

<!-- en: 9c08332662 -->
## Module Stats

Calculs sur une liste de nombres (`onion.Stats`). `sum` est exacte pour le type des éléments ; les autres calculs acceptent `List[Int]`, `List[Long]` ou `List[Double]` et se font en double précision.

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

`sum` fonctionne sur les listes de `Int`, `Long`, `Double`, `Float`, `BigInteger` et `BigDecimal` (par `onion.typeclass.Numeric`). `Int` et `Long` lèvent `ArithmeticException` en cas de débordement, `BigDecimal` est exact, et un élément `null` est ignoré. Une liste d'un autre type d'élément (`Short`, `Number`) est E0119 ; écrivez `xs.sumBy { x -> x.doubleValue() }`. Pour obtenir en `Double` le total d'une liste d'`Int`, écrivez `(xs.sum() as Double)`.

`xs.min()` et `xs.max()` sont d'autres méthodes, celles de la liste elle-même. Elles donnent le type des éléments et lèvent `NoSuchElementException` pour une liste vide. `Stats::min` et `Stats::max` donnent un `Double`, et `0.0` pour une liste vide :

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.min()             // 10   (Int — the list's own min, not onion.Stats::min)
Stats::min(xs)       // 10.0 (Double, and 0.0 rather than a throw for [])
```

<!-- en: 09e6753e9f -->
## Module Format

Mise en forme lisible et indépendante des paramètres régionaux (`onion.Format`) : séparateurs de milliers, décimales, tailles et durées. Pour séparer les milliers d'un nombre entier, utilisez `Format::integer` ; `Format::number` sépare ceux d'un `Double` et l'arrondit à un nombre fixe de décimales.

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

Dans une chaîne, écrivez le format après un deux-points. C'est celui de `printf`, sans le `%` :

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

| Lettre | Pour |
|---|---|
| `f`, `e`, `%` | n'importe quel nombre ; `%` multiplie par 100 |
| `d`, `x`, `X`, `o` | les nombres entiers ; tout autre nombre lève `IllegalArgumentException` |

`Format::number(price, ",.2f")` fait la même chose avec un format contenu dans une variable. Le séparateur décimal est toujours `.`, quels que soient les paramètres régionaux.

Chaque fonction est aussi une méthode d'extension intégrée de son type numérique (`Long` pour `integer`/`bytes`/`duration`/`ordinal`, `Double` pour `number`/`fixed`/`percent`) :

```onion
(1536L).bytes()                   // "1.5 KB"
(3661L).duration()                // "1h 1m 1s"
(21L).ordinal()                   // "21st"
(0.756).percent(1)                // "75.6%"
(3.14159).fixed(2)                // "3.14"
```

<!-- en: 9afda27306 -->
## Module Text

Mise en page de texte pour la console (`onion.Text`) : retour à la ligne, retrait et tableaux alignés.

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

`wrap` et `table` mesurent la largeur en colonnes du terminal : un caractère pleine chasse (japonais, chinois, coréen) en compte deux. `wrap` coupe aux espaces, et aussi entre les caractères pleine chasse ; un texte sans espaces est donc coupé lui aussi :

```onion
Text::wrap("吾輩は猫である。名前はまだ無い。", 10)
// ["吾輩は猫で", "ある。名前", "はまだ無", "い。"]
```

Une ponctuation fermante (`。`, `」`) ne commence jamais une ligne, et un crochet ouvrant (`「`) n'en termine jamais une. Le coréen sépare les mots par des espaces, donc un mot coréen n'est jamais coupé : `Text::wrap("나는 학교에 갑니다", 10)` donne `["나는", "학교에", "갑니다"]`.

Chaque fonction est aussi une méthode d'extension intégrée de son receveur (`String` pour `wrap`/`indent`/`dedent`, `List` pour `table`) :

```onion
"a long sentence ...".wrap(40)    // List of wrapped lines
"a\nb".indent("> ")                // "> a\n> b"
[["Name", "Dept"], ["Alice", "Eng"]].table()
```

<!-- en: 0033bf8ce0 -->
## Module Proc

Exécution de processus depuis un script (`onion.Proc`) :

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

Chaque commande s'exécute directement, sans shell : une chaîne qui contient des tubes, une redirection ou `&&` parvient telle quelle au système, sans être interprétée. Pour la syntaxe du shell, lancez-en un explicitement : `Proc::capture("sh", "-c", "ls | wc -l")`.

`Proc::command` construit une commande qui demande plus que ses arguments :

```onion
val sorted = Proc::command("sort", "-r")
  .input("b\na\n")              // its standard input; without it, the input is empty
  .env("LC_ALL", "C")           // on top of the inherited variables; null removes one
  .dir("/tmp")                  // working directory
  .timeoutSeconds(5)            // or timeoutMillis(n)
  .run()                        // or capture() or exec(), as above
```

- Chaque étape renvoie une nouvelle commande ; on peut donc en garder une et l'exécuter à nouveau.
- Une commande qui dépasse sa limite de temps est arrêtée, avec les processus qu'elle a lancés. `run()` et `exec()` lèvent alors une exception, et `capture()` renvoie un résultat dont `timedOut()` vaut true.

Deux autres façons de l'exécuter n'attendent pas la fin :

```onion
val status = Proc::command("make", "test").eachLine { line -> println("> " + line) }

try (val api = Proc::command("node", "api.js").start()) {
  println(Http::get("http://localhost:3000/health"))
}                                       // stopped here
```

- `eachLine` exécute le bloc sur chaque ligne de la sortie standard à mesure qu'elle arrive, et renvoie le code de sortie. Une exception levée par le bloc arrête la commande.
- `start()` renvoie un `Proc.Running` : `isRunning()`, `pid()`, `await()` (le code de sortie), `stop()` et `timedOut()`. `stop()` termine aussi les processus que la commande a lancés, et tue après cinq secondes ceux qui restent.
- `start { line -> ... }` exécute en plus le bloc sur chaque ligne de la sortie standard, dans un autre thread : attendez-y le "listening" d'un serveur.
- La sortie d'erreur va à la console, tout comme la sortie standard de `start()`.

<!-- en: a8fa4fa521 -->
## Module Args

Lecture des arguments de la ligne de commande (`onion.Args`) :

```onion
val parsed = Args::parse(args)
parsed.flag("verbose")                  // --verbose
parsed.option("out", "a.out")           // --out path (with default)
parsed.option("out")                    // --out path, or null if absent
parsed.intOption("level", 3)              // default only when absent; "--level x" throws
parsed.positional()                     // List of non-option arguments
```

Appelez `flag`/`option` avant `positional()` : `--name value` est soit une option, soit un indicateur suivi d'un argument positionnel, et cela se décide au moment de la demande. Il manque cette valeur à un `positional()` lu plus tôt.

<!-- en: 15efa2a1fc -->
## Module Cli

Ce qu'un `def main(...)` de premier niveau et une `tool` utilisent pour lire leurs arguments (`onion.Cli` ; voir [Tools et capacités](../guide/tools.md)). Pour lire des arguments vous-même, utilisez `Args`, ci-dessus. `Cli` s'adresse à un script qui veut les mêmes règles que le code généré :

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

Une entrée d'indicateur correspond à son propre nom et à sa forme kebab-case : `"makeSample?"` accepte donc `--make-sample` et `--makeSample`.

`Cli::tryParse(args, specString)` renvoie un `Outcome[String[]]`. Il n'affiche rien et ne termine pas le programme.

<!-- en: 33da8b06c7 -->
## Méthodes des collections

Une liste, un ensemble, une map et un tableau ont ces méthodes sans aucun import :

```onion
xs.map { x -> x * 2 }.filter { x -> x > 0 }
people.sortedBy { p -> p.age() }        // a new List, youngest first
people.sortedBy { p -> [-p.age(), p.name()] }   // oldest first, then by name
```

Une List ou un `Pair` servant de clé se compare élément par élément. Une clé null vient en premier.

Un tableau rend une `List`, y compris un `Int[]` ou un `Byte[]` : `bytes.map { b -> b & 0xff }` est une `List[Int]`.

<!-- en: c6b033e6dc -->
### Créer une collection

| Pour créer | Écrivez |
|---|---|
| une liste | `[1, 2, 3]`, ou `[]` avec un type déclaré |
| une map | `["a": 1]`, ou `[:]` avec un type déclaré |
| un ensemble | `[1, 2].toSet`, ou `new HashSet[Int]()` |
| des entiers consécutifs | `0..<5` (`(0..<5).toList` pour une liste) |
| des entiers avec un pas | `(0..<10).step(2)`, soit `[0, 2, 4, 6, 8]` |
| une entrée de map | `new AbstractMap.SimpleEntry[String, String]("name", "Alice")` |
| une liste à partir d'un tableau | `args.toList` |
| une liste qui ne peut pas être modifiée | `Collections::unmodifiableList(xs)` |

Il n'y a pas de classe `Colls::` à appeler. `Colls::map(xs, f)` est E0003 : écrivez `xs.map(f)`.

<!-- en: e802a289f3 -->
### Utilitaires pour listes, ensembles et maps

Tous s'enchaînent :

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

`contains`, `isEmpty`, `size`, `get`, `containsKey` et `forEach` sont les méthodes Java de la collection elle-même. Quand une liste vient de Java et peut être `null`, écrivez `xs?.forEach(action)`.

<!-- en: d7d4f5d98b -->
### Lots, fenêtres et calculs avec un sélecteur

Elles s'enchaînent aussi :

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

Utilitaires de client HTTP (avec le HttpClient de Java 11+).

<!-- en: badaf40bdc -->
### Requêtes GET

```
Http::get(url): String
Http::get(url, headers): String    // headers: ["Name1", "Value1", ...]
```

<!-- en: 65b7cc1e2b -->
### Requêtes POST

```
Http::post(url, body): String
Http::postJson(url, jsonBody): String    // Sets Content-Type: application/json
Http::post(url, body, headers): String   // headers: as for get
```

<!-- en: 3cc72fd353 -->
### L'objet Response

```
Http::getResponse(url): Response                  // status/body/headers, instead of just the body
Http::getResponse(url, headers): Response         // headers: as for get
Http::postResponse(url, body): Response
Http::postResponse(url, body, headers): Response
```

`Response` a les accesseurs `status(): Int`, `body(): String` et `headers(): List` (`r.status` sans parenthèses appelle la même méthode), ainsi que `isOk(): Boolean` (2xx), `isError(): Boolean` (4xx/5xx) et `header(name): String?` (la première valeur de cet en-tête, sans tenir compte de la casse). Utilisez-les quand le code de statut ou les en-têtes comptent, pas seulement le corps.

<!-- en: 77893e94cb -->
### Construire une requête

Pour une méthode quelconque, vos propres en-têtes, un corps et un délai maximal, construisez la requête puis envoyez-la avec `send()`. `send()` renvoie un `Result[Http.Response, Http.HttpFailure]` (voir le module Result ci-dessus), qui sépare deux issues :

- **`Ok(response)`** : le serveur a répondu, *quel que soit le statut*. Un 404 ou un 500 est aussi un `Ok` ; vérifiez `status`, `isOk()` ou `isError()` sur le `Response`.
- **`Err(failure)`** : aucune réponse n'est arrivée. Le `Http.HttpFailure` dit pourquoi.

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

Les deux issues se filtrent aussi par cas. Les types viennent des arguments de type du `Result` : `ok.value()` est donc un `Http.Response` et `no.error()` un `Http.HttpFailure`, et le `match` n'a pas besoin de `case _` :

```
Http::request("GET", url).send() match {
  case ok: Result.Ok => IO::println("HTTP #{ok.value().status}")
  case no: Result.Err => IO::println("no response (#{no.error().kind()})")
}
```

Les combinateurs habituels de `Result` s'appliquent. `fold` ramène les deux issues à une valeur, `map` agit sur la réponse, et `do[Result]` enchaîne des requêtes et s'arrête à la première restée sans réponse :

```
val line = r.fold((f) -> "no response: #{f.kind()}", (res) -> "HTTP #{res.status}")
val body = r.map { res -> res.body }.getOrElse("")
val both = do[Result] {
  a <- Http::request("GET", urlA).send()
  b <- Http::request("GET", urlB).send()
  yield a.status + b.status
}
```

Pour un script qui doit simplement s'arrêter faute de réponse, utilisez `sendOrThrow()`. Il renvoie le `Response` et relance l'exception d'origine : `java.net.http.HttpTimeoutException` ou une autre `java.io.IOException`. `send().getOrThrow()`, lui, envelopperait le texte de l'échec dans une `RuntimeException`.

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

- `kind` vaut l'une de ces valeurs :
  - `"timeout"` : le délai maximal de la requête est écoulé.
  - `"connect"` : aucune connexion n'a été établie. Cela couvre un refus, un hôte inconnu ou injoignable, la limite de 30 secondes pour se connecter et un échec de la négociation TLS.
  - `"io"` : la connexion s'est rompue pendant l'envoi ou la réception.
- La connexion est limitée à 30 secondes, avec ou sans délai maximal pour la requête.
- Une `Request` est immuable : chaque étape en renvoie une nouvelle ; une requête de base avec des en-têtes d'authentification peut donc être partagée et complétée.
- Les erreurs de programmation ne sont pas des issues ; elles lèvent `IllegalArgumentException` à l'étape qui les contient, pas à `send()`. Il s'agit de :
  - une URL ou une méthode mal formée
  - un nom ou une valeur d'en-tête null
  - un en-tête que le client du JDK gère lui-même (`Host`, `Content-Length`, ...)
  - un délai maximal qui n'est pas positif
- Une URL venue de l'extérieur du programme, comme une saisie d'utilisateur, n'est pas une erreur de programmation. Vérifiez-la d'abord : `if !Http::isUrl(text) { ... }`. Seul le texte est examiné ; l'hôte peut donc encore se trouver dans votre propre réseau.
- Effets : construire est pur. `send()`/`sendOrThrow()` sont `net`, et `download` est `net` et `write`. `--plan` remonte les étapes jusqu'à une URL littérale et montre son hôte (`net api.example.com`).

<!-- en: 8762da3d53 -->
### Corps binaires et téléchargements

```
Http::getBytes(url): byte[]
Http::download(url, path): Long          // streams to disk; returns the size in bytes
response.bytes(): byte[]                 // on any Http.Response
```

- `getBytes` et `download` lèvent `IOException` pour un statut autre que 2xx. Une page d'erreur n'est jamais enregistrée à la place du fichier.
- `download` ne garde jamais tout le corps en mémoire. Le fichier n'apparaît qu'une fois entièrement arrivé ; une connexion perdue laisse donc l'ancien fichier intact.
- Pour un téléchargement qui demande un en-tête, construisez la requête : `Http::request("GET", url).header("Authorization", "Bearer t").download("report.pdf")`.
- `response.body()` décode avec le jeu de caractères indiqué par le serveur, et en UTF-8 s'il n'en indique aucun.

<!-- en: 304bc77c80 -->
### Autres méthodes

```
Http::put(url, body): String
Http::delete(url): String
```

<!-- en: 4e94fc105a -->
### Client WebSocket

`Http::webSocket(url)` ouvre une connexion sur laquelle les deux côtés envoient quand ils veulent :

```onion
import { onion.Http }

try (val socket = Http::webSocket("wss://example.com/feed", ["Authorization", "Bearer t"])) {
  socket.send("subscribe")
  socket.eachText { text -> println(text) }
}
```

| Méthode | Effet |
|---|---|
| `send(text)`, `send(bytes)` | envoie un message |
| `receive()` | attend le message suivant, sous forme de texte ; null une fois la connexion fermée |
| `receive(millis)` | abandonne après ce délai, avec null ; `isOpen()` distingue les deux cas |
| `receiveBytes()` | le message suivant en octets |
| `eachText { text -> }` | s'exécute pour chaque message jusqu'à la fermeture de la connexion |
| `close()`, `isOpen()`, `closeStatus()` | y met fin ; si elle est ouverte ; le statut avec lequel l'autre côté l'a fermée |

- Les en-têtes sont facultatifs : noms et valeurs en alternance.
- Une connexion impossible est une `IOException`, avec le statut quand le serveur refuse (`the server answered 404`).
- Une connexion qui se rompt fait lever une `IOException` à `receive()`. Une fin normale donne null.
- Les messages attendent dans l'ordre jusqu'à ce que vous les preniez. À partir de 1000 messages en attente, l'expéditeur doit attendre aussi.

<!-- en: c27a663dfd -->
### Utilitaires pour les URL

```
Http::isUrl(str): Boolean                // an absolute http or https URL
Http::encodeUrl(str): String
Http::decodeUrl(str): String            // same as Codec::urlDecode
Http::buildQuery(params): String        // params: alternating keys and values
Http::buildUrl(baseUrl, params): String // appends "?"/"&" + buildQuery(params)
```

<!-- en: 696d5ce6dd -->
### Exemple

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

L'objet derrière le littéral `http"…"` (forme dynamique : `http(url)`), renvoyé par `onion.Resources::http`. Il réunit une URL et les méthodes de requête pour ce point d'accès ; récupérer et interpréter tient donc en une expression :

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

`read(shape)` envoie un GET et lit le corps avec le `Shape[T]` que vous passez. Un échec, de transport ou de lecture, porte cette URL dans le `Defect` obtenu (il dit donc *quel point d'accès*) :

```onion
val o: Outcome[Config] = http"https://api.example.com/config".read(shape)   // Outcome[T], not an exception
```

`eachLine(shape)` envoie un GET et lit une valeur par ligne du corps. Il garde à la fois les lignes lues et les `Defect` des autres, chacun avec sa ligne dans la réponse. Un échec de transport est un seul défaut, pas une exception :

```onion
val results: List[Outcome[Row]] = http"https://api.example.com/feed".eachLine(shape)
```

`request(method)` donne la construction complète de `Http::request`, déjà pourvue de l'URL de cette ressource, pour ce que les méthodes ci-dessus ne couvrent pas : un en-tête, un délai maximal, un corps avec n'importe quelle méthode, ou le statut de la réponse :

```onion
val res = http"https://api.example.com/x".request("GET")
  .header("Authorization", "Bearer t")
  .timeoutSeconds(5)
  .send()                                // Result[Http.Response, Http.HttpFailure]
```

---

<!-- en: 6d1a0c8fca -->
## DateTime

Utilitaires de date et d'heure en millisecondes depuis l'époque Unix.

<!-- en: 0a1db92965 -->
### Heure actuelle

```
DateTime::now(): Long              // Current epoch milliseconds
DateTime::nowString(): String      // ISO format (local timezone)
DateTime::nowString(pattern): String
```

<!-- en: b7a8ecfb8a -->
### Lecture

```
DateTime::parse(isoString): Long
DateTime::parse(dateTime, pattern): Long
```

`parse(isoString)` accepte `2026-11-11`, `2026-11-11T10:00[:00]` (fuseau local) et une valeur avec `Z` ou un décalage (`2026-11-11T10:00:00+09:00`), qui est un instant exact.

<!-- en: 86885d20b2 -->
### Mise en forme

```
DateTime::format(epochMillis): String
DateTime::format(epochMillis, pattern): String
```

<!-- en: 2e46e64276 -->
### Composants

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
### Calculs

```
DateTime::addDays(epochMillis, days): Long
DateTime::addHours(epochMillis, hours): Long
DateTime::addMinutes(epochMillis, minutes): Long
DateTime::addSeconds(epochMillis, seconds): Long
DateTime::addMonths(epochMillis, months): Long
DateTime::addYears(epochMillis, years): Long
```

`addDays`, `addMonths` et `addYears` déplacent la date du calendrier et gardent l'heure locale, même au passage à l'heure d'été ou d'hiver. `addHours`, `addMinutes` et `addSeconds` ajoutent du temps écoulé.

<!-- en: 453bd32ab3 -->
### Comparaison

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
### Création

```
DateTime::of(year, month, day): Long
DateTime::of(year, month, day, hour, minute, second): Long
DateTime::today(): Long                 // = startOfDay(now())
DateTime::startOfDay(epochMillis): Long
DateTime::endOfDay(epochMillis): Long
```

<!-- en: d7fed8272b -->
### Exemple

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

Sockets TCP. `Http` envoie des requêtes ; ce module parle n'importe quel protocole et accepte des connexions.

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

`Net::connect(host, port, timeoutMillis)` abandonne après ce délai, au lieu d'attendre celui du système, qui peut dépasser une minute quand un paquet est perdu.

Une connexion lit avec `readLine()` (null à la fin du flux), `readAll()` (UTF-8, jusqu'à la fermeture par l'autre côté) et `readBytes()` ; elle écrit avec `write(text)`, `writeLine(text)` (ajoute CRLF, ce qu'attendent les protocoles par lignes) et `writeBytes(bytes)`. Chaque écriture part aussitôt : rien ne reste dans un tampon. `timeout(millis)` limite l'attente d'une lecture, `closeWrite()` ferme seulement l'écriture pour signaler la fin tout en continuant à lire, `close()` peut être appelé plusieurs fois, et `conn.isClosed()` dit si elle est déjà fermée.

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

Le port 0 demande un port libre au système, et `port()` donne celui qu'il a choisi ; on peut ainsi tester un serveur sans deviner un numéro. Avec `"localhost"`, il reste hors du réseau ; avec `null` comme hôte, il écoute sur toutes les adresses locales. Pour libérer un thread bloqué dans `accept()`, fermez le listener ; `listener.isClosed()` dit si c'est fait.

`Net::listen(port)` est la forme courte de ce dernier cas : il écoute sur toutes les adresses locales avec une file de 50 connexions, comme `Net::listen(null, port, 50)`.

Un échec porte l'adresse en cause : un `catch` en Onion nomme donc l'hôte au lieu de dire seulement « connection refused ».

---

<!-- en: 1568392534 -->
## Server

Un serveur HTTP/1.1 et WebSocket, écrit en Onion, sans dépendance.

<!-- en: 1151ded1ef -->
### Server::start

```onion
val server = Server::start("localhost", 8080)
server.get("/hello/:name") { req -> Server::text("hi " + req.param("name")) }
server.await()
```

`Server::start(port)` écoute sur toutes les adresses locales ; `Server::start(host, port)`, sur une seule. Le port 0 en demande un libre au système, et `port()` dit ensuite lequel. `await()` attend la fin du processus. `stop()` arrête le serveur ; voir [Arrêt](#stopping).

<!-- en: 728911f4e7 -->
### Routage

Une route est une méthode et un chemin. Un segment écrit `:name` correspond à n'importe quel segment, et `req.param("name")` le renvoie décodé :

```onion
server
  .get("/todos/:id") { req -> Server::text("todo " + req.param("id")) }
  .post("/todos") { req -> Server::text(req.body()).withStatus(201) }
  .delete("/todos/:id") { req -> Server::status(204, "") }
```

| Méthode | Traite |
|---|---|
| `get`, `post`, `put`, `delete`, `patch` | cette méthode HTTP ; `get` répond aussi à HEAD |
| `route(method, path, handler)` | toute autre méthode, comme `"OPTIONS"` |
| `handle(path, handler)` | toutes les méthodes |
| `files(prefix, directory)` | les fichiers d'un répertoire (voir plus bas) |
| `spa(directory)` | une application monopage : ses fichiers, et `index.html` pour les adresses qu'elle gère elle-même |
| `handleAll(handler)` | ce qui n'a correspondu à rien d'autre |

- **La route la plus littérale l'emporte.** `/todos/new` est choisie avant `/todos/:id`, quel que soit l'ordre des ajouts.
- **Sans `handleAll`**, un chemin connu avec une autre méthode est un 405 avec un en-tête `Allow`, et un chemin inconnu est un 404.
- **Un gestionnaire qui lève une exception** est un 500. Le serveur continue de tourner.

`handleAll` permet aussi de choisir avec `match`, quand les chemins demandent un motif :

```onion
server.handleAll((req) -> req.path() match {
  case re"/users/(\d+)" (id) => Server::json("{\"id\":" + id + "}")
  case "/health" => Server::text("ok")
  case _ => Server::notFound()
})
```

<!-- en: 30ab5ba745 -->
### Fichiers statiques

```onion
server.files("/assets", "public")      // GET /assets/app.css is public/app.css
```

- Le type de contenu vient de l'extension.
- Un répertoire répond avec son `index.html`.
- Les fichiers sont envoyés depuis le disque ; un gros fichier ne remplit donc pas la mémoire.
- Rien n'est servi en dehors du répertoire : ni par `..`, ni par un lien symbolique.
- Un nom qui commence par un point, comme `.env`, est un 404. `.well-known` fait exception.

`files`, `spa` et `Server::file` n'envoient pas plus que ce dont le client a besoin :

| Le client | Reçoit |
|---|---|
| a déjà le fichier (`If-None-Match`, `If-Modified-Since`) | un 304 sans le contenu |
| demande une partie (`Range`), comme un lecteur vidéo ou `curl -C -` | un 206 avec cette partie, ou un 416 si elle n'existe pas |
| demande plusieurs parties à la fois | le fichier entier |

- Un fichier porte un `ETag` et un `Last-Modified`, tirés de sa date et de sa taille.
- Il est envoyé avec `Cache-Control: no-cache` : le navigateur le garde, mais demande chaque fois s'il a changé.
- Un fichier daté d'avant 1981 n'a rien de tout cela. Les builds reproductibles donnent une telle date à tous les fichiers ; elle ne dit donc rien de la version.

Pour des fichiers dont le nom change avec le contenu, comme dans un build Vite, épargnez même la question :

```onion
server.use { req, next ->
  val answer = next.handle(req)
  if req.path().startsWith("/assets/") && answer.status() == 200 {
    answer.withHeader("Cache-Control", "public, max-age=31536000, immutable")
  } else { answer }
}
```

<!-- en: 12063746ae -->
### Compression

Le texte, le JSON, les scripts, le SVG et le WebAssembly partent en gzip vers les clients qui l'acceptent. C'est vrai pour les fichiers, les gestionnaires et un `WebApi`. Les réponses de moins de 1 Kio partent telles quelles.

- `server.compress(false)` la désactive.
- `withHeader("Cache-Control", "no-transform")` laisse une réponse telle quelle. Faites-le quand une même réponse contient un secret et un texte qu'un inconnu peut choisir : sa longueur compressée en dit un peu sur le secret.
- Un gestionnaire qui pose `ETag` ou `Last-Modified` sur un 200 obtient aussi le 304.

<!-- en: 08b380d1cc -->
### Requête

| Méthode | Renvoie |
|---|---|
| `method()`, `path()` | le chemin est donné sans la chaîne de requête |
| `param(name)` | ce que `:name` a trouvé ; une erreur si la route n'a pas ce nom |
| `longParam(name)` | la même chose en `Long` ; tout ce qui n'est pas un entier est un 404 |
| `params(shape)` | les paramètres de requête en enregistrement, d'après son shape `json` ; ce qui ne convient pas est un 422 |
| `params()`, `query()` | les paramètres de requête en `Map` ; la chaîne de requête brute, `""` si elle est absente |
| `body()`, `bytes()` | le corps en texte UTF-8, ou tel qu'il a été envoyé |
| `header(name)`, `headers()` | un en-tête ou null ; tous sous forme de `Map` |
| `cookie(name)`, `cookies()` | un cookie ou null ; tous sous forme de `Map` |

Le corps est lu en entier avant l'exécution du gestionnaire. Un corps de plus de 10 Mio est un 413 et n'atteint aucun gestionnaire. `server.maxBodySize(bytes)` change la limite, et `server.maxBodySize("/videos", bytes)` celle d'un seul chemin.

<!-- en: 9b7ca06022 -->
### Formulaires et envois de fichiers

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

| Méthode | Renvoie |
|---|---|
| `form.value(name)`, `form.values(name)`, `form.names()` | le premier texte d'un champ ou null ; tous ; les noms des champs |
| `form.file(name)`, `form.files(name)` | le premier fichier d'un champ ou null ; tous |
| `upload.saveTo(path)` | rien ; écrit un nouveau fichier |
| `upload.open()`, `upload.bytes()`, `upload.size()` | le contenu en flux ou en mémoire ; sa longueur |
| `upload.fileName()`, `upload.contentType()` | ce que dit le client. Ne vous fiez ni à l'un ni à l'autre |

- `req.form()` lit `multipart/form-data` et `application/x-www-form-urlencoded`. Tout le reste est un 415.
- **Un corps long ne remplit pas la mémoire.** Au-delà de 1 Mio, il attend dans un fichier temporaire, supprimé dès que la requête a sa réponse. Les fichiers de toutes les requêtes occupent au plus la moitié de l'espace disque libre.
- `req.open()` lit n'importe quel corps en flux, et `req.size()` est sa longueur.
- Enregistrez un fichier reçu sous un nom que vous avez choisi. Celui du client peut être n'importe quoi.

<!-- en: 311acb82b8 -->
### Réponses longues

`Server::stream` écrit le corps petit à petit ; il n'a donc jamais à tenir en mémoire :

```onion
server.get("/numbers.csv") { req ->
  Server::stream("text/csv") { out ->
    foreach i in 1..1000000 { out.write((i + "\n").getBytes("UTF-8")) }
  }
}
```

- Il est écrit après le retour du gestionnaire ; un client lent n'occupe donc le tour d'aucun gestionnaire.
- S'il lève une exception, la connexion est coupée. Le client sait ainsi que le corps est incomplet.
- `out.flush()` envoie ce qu'il y a jusque-là.

<!-- en: e9a6bab46e -->
### Arrêt

`stop()` n'accepte plus de connexions, attend les requêtes en cours, puis ferme le reste. Les flux d'événements et les WebSockets sont fermés en premier.

- Il attend au plus 5 secondes ; `server.graceSeconds(n)` change cela. Ce qui n'est pas terminé à ce moment est coupé.
- Un serveur dans `await()` s'arrête de la même façon quand le processus reçoit SIGTERM ou Ctrl-C.
- `server.onStop { db.close() }` s'exécute une fois tout cela fait. Plusieurs actions s'exécutent dans l'ordre des ajouts ; celle qui lève une exception est journalisée et ne retient pas les autres.
- Restez sous le délai que le système accorde avant de tuer le processus : 10 secondes avec Docker, 30 avec Kubernetes.

<!-- en: 4ce277ea2e -->
### HTTPS

```onion
val server = Server::startHttps(443, Server::certificate("fullchain.pem", "privkey.pem"))
server.redirectHttp(80)          // sends plain HTTP to HTTPS
server.strictTransport(300L)     // tells browsers to use HTTPS only
```

- Les fichiers sont au format PEM, comme les écrivent certbot, acme.sh et mkcert. Une clé protégée par une phrase secrète est refusée.
- **Un certificat renouvelé ne demande pas de redémarrage.** Les fichiers sont examinés chaque minute. Tant que les nouveaux sont illisibles, l'ancien certificat reste, et le journal dit pourquoi.
- Il parle TLS 1.3, et TLS 1.2 avec des chiffrements à confidentialité persistante.
- **Les navigateurs utilisent HTTP/2 d'eux-mêmes**, et rien ne change pour vos gestionnaires. Une connexion porte jusqu'à 100 requêtes à la fois. `server.http2(false)` le désactive. Les WebSockets et le HTTP simple restent en HTTP/1.1.
- `redirectHttp` renvoie le listener de l'autre port, qui s'arrête avec le serveur.
- `strictTransport(seconds)` ne peut pas être annulé avant la fin de la durée. Commencez par une durée courte.
- `req.isSecure()` dit si le client a utilisé HTTPS ; `Sessions` marque alors son cookie `Secure`.
- `metrics()` contient `tls_certificate_expires_timestamp_seconds`, pour être prévenu avant l'expiration.
- Plusieurs noms : `Server::certificate(...) + Server::certificate(...)`. Chaque client reçoit le certificat du nom qu'il demande, et le premier s'il n'y en a pas.

<!-- en: b4bbf416fb -->
### Certificats de Let's Encrypt

```onion
val server = Server::startHttps(443, Server::letsEncrypt("you@example.com", ["example.com"], "certificates"))
server.redirectHttp(80)          // needed: Let's Encrypt looks here for the proof
```

Le serveur obtient lui-même le certificat, et le renouvelle quand il lui reste un tiers de sa durée.

- Les noms doivent déjà mener à cette machine, et le port 80 doit être ouvert à Internet.
- Jusqu'à l'arrivée du premier certificat, quelques secondes en général, les connexions HTTPS sont refusées.
- **Conservez le répertoire**, ici `certificates`, d'un déploiement à l'autre. Il contient la clé du compte et le certificat, et Let's Encrypt limite le nombre qu'il délivre pour les mêmes noms en une semaine.
- En cas d'échec, le journal dit pourquoi. Il réessaie après 15 minutes, puis de moins en moins souvent.
- Un nom avec une étoile (`*.example.com`) est refusé : le port 80 ne peut pas le prouver.
- Appeler cette fonction vaut acceptation des conditions de Let's Encrypt.
- `Server::acme(directoryUrl, email, names, directory)` utilise une autre autorité. Essayez d'abord avec celle de test de Let's Encrypt, `https://acme-staging-v02.api.letsencrypt.org/directory`.
- Avec plusieurs serveurs derrière un même nom, obtenez le certificat ailleurs et utilisez `Server::certificate`.

<!-- en: 025b4bf048 -->
### Journal des accès

`server.accessLog()` écrit une ligne avec [`Log`](#log-module) pour chaque requête, une fois la réponse donnée :

```text
2026-12-22T09:25:23.120+09:00 INFO  request id=5f0c2a91b3d4e687 method=GET path=/todos/7 status=200 ms=3 bytes=41 client=127.0.0.1
```

- `ONION_LOG_FORMAT=json` fait de chaque ligne un objet JSON, pour un collecteur de journaux.
- Un statut de 500 ou plus est un avertissement ; `ONION_LOG=warn` ne montre donc que ceux-là.
- Une exception d'un gestionnaire est une ligne d'erreur avec sa trace d'appels et le même `id`.
- `req.id()` donne cet `id`, à mettre sur vos propres lignes : `Log::info("paid", ["id": req.id()])`. Après `server.behindProxy(true)`, c'est le `X-Request-Id` du proxy, s'il y en a un.
- `cut=true` signifie que le client est parti avant la fin de la réponse. Une ligne `refused` est une connexion qui n'a envoyé aucune requête valide.
- La requête d'URL, les en-têtes et les cookies sont omis, car ils peuvent contenir des secrets.

<!-- en: ef024d7ddd -->
### Métriques

`server.metrics()` renvoie des compteurs et des durées dans le texte que lit Prometheus. Servez-le là où seule votre supervision peut l'atteindre, comme un second serveur sur `localhost` :

```onion
Server::start("localhost", 9100).get("/metrics") { req -> Server::text(server.metrics()) }
```

| Métrique | Indique |
|---|---|
| `http_requests_total` | les réponses, par `method`, `route` et `status` |
| `http_request_duration_seconds` | un histogramme de leur durée, par `method` et `route` |
| `http_requests_refused_total`, `http_requests_cut_total` | les requêtes mal formées ou lentes ; les clients partis trop tôt |
| `http_requests_in_flight`, `http_requests_waiting` | les requêtes en cours ; celles qui attendent `maxConcurrent` |
| `http_connections_open`, `http_websockets_open` | les connexions en cours |
| `jvm_heap_used_bytes`, `jvm_heap_max_bytes` | la mémoire |

`route` est le motif de la route, comme `/todos/:id` ; il n'y a donc jamais plus de séries que de routes. Les fichiers sont `(file)`, les pages de `spa` `(app)`, `handleAll` `(other)`, et tout le reste `(none)`.

<!-- en: f7dd44497a -->
### Limites

| Limite | Ce qui se passe au-delà |
|---|---|
| 64 gestionnaires à la fois ; `server.maxConcurrent(n)` change cela | les autres requêtes attendent leur tour |
| 10 000 connexions ouvertes | la nouvelle est fermée |
| 2500 d'entre elles pour un même client ; `server.maxConnectionsPerClient(n)` change cela | la nouvelle est fermée |
| aucune limite sur les requêtes ; `server.limitRequests(600, 60L)` en accorde 600 par minute à un client | 429 avec `Retry-After` |
| 64 Kio de ligne de requête et d'en-têtes | 431 |
| 10 s pour la négociation TLS | la connexion est fermée |
| 30 s pour les en-têtes, et entre deux requêtes d'une même connexion | 408, ou la connexion est fermée |
| un corps qui arrive à moins de 1000 octets par seconde, passé une minute de tolérance | 408 |
| des corps en cours de réception qui remplissent un quart du tas | 503 |
| un client qui prend moins de 64 Kio d'une réponse plus longue en une minute | la connexion est fermée |

- Augmentez `maxConcurrent` quand les gestionnaires attendent surtout une base de données ou un autre service.
- Un client lent occupe une connexion, mais jamais le tour d'un gestionnaire.
- **Avec Java 24 ou plus récent, des milliers de connexions à la fois coûtent peu :** elles ont des threads virtuels.
  - Les gestionnaires courts s'y exécutent aussi. Un processeur au moins reste toujours libre de gestionnaires ; un long calcul ne retient donc personne.
  - Quand des calculs ailleurs, comme dans `Future::async`, occupent tous les processeurs, le serveur ajoute des threads en une demi-seconde environ.
  - `ONION_JAVA_OPTS=-Donion.server.virtualThreads=false` les désactive. Avec Java 21 à 23, `=true` les active, mais les calculs dans `Future::async` peuvent alors retenir le serveur.
- Un client est une adresse IPv4 ou un réseau IPv6 /64. Un bureau ou un réseau mobile peut partager une adresse ; laissez donc de la marge.
- Après `server.behindProxy(true)`, les connexions ne sont pas comptées par client, et `limitRequests` se fonde sur `X-Forwarded-For`.
- La limite de connexions épargne cette machine elle-même, sauf si vous la fixez.

<!-- en: 5a48f7bf29 -->
### Réponse

| Fonction | Réponse |
|---|---|
| `Server::text`, `Server::json`, `Server::html` | 200 avec un texte de ce type |
| `Server::bytes(content, contentType)` | 200 avec des octets |
| `Server::file(path)` | 200 avec un fichier, envoyé depuis le disque |
| `Server::notFound()` | 404 |
| `Server::status(code, body)` | tout le reste |
| `throw Server::failure(code, message)` | une erreur, d'aussi profond qu'on soit dans un gestionnaire, en problem JSON |

`Server::file` sert exactement le chemin donné. Pour laisser le client choisir le fichier, utilisez `files`.

Les réponses sont immuables ; `withStatus`, `withHeader` et `withCookie` en rendent donc une nouvelle :

```onion
val r = Server::json("{\"a\":1}").withStatus(201).withHeader("X-Test", "yes")
```

Construire une réponse ne touche aucun socket ; un gestionnaire peut donc être testé seul : relisez la réponse avec `status()`, `body()`, `bytes()` et `header(name)`.

<!-- en: fbaa30d251 -->
### Cookies

```onion
val signedIn = Server::text("hi").withCookie("sid", token)
val forAnHour = Server::text("hi").withCookie(Server::cookie("sid", token).maxAgeSeconds(3600).secure(true))
val signedOut = Server::text("bye").withoutCookie("sid")
```

- Par défaut, un cookie dure jusqu'à la fermeture du navigateur, vaut pour tous les chemins, et est `HttpOnly` et `SameSite=Lax`.
- `Server::cookie` renvoie un `Server.Cookie`. Ses étapes sont `maxAgeSeconds`, `path`, `domain`, `secure`, `httpOnly` et `sameSite`.
- `req.setCookie(cookie)` en pose un depuis un gestionnaire qui ne renvoie pas de `Response`.
- La valeur peut être n'importe quel texte. Ce qu'un cookie ne peut contenir est encodé en pourcentage, et `req.cookie` le décode.

<!-- en: f1042f4b6c -->
### WebSocket

`server.webSocket(path) { socket -> ... }` route une connexion où les deux côtés envoient quand ils veulent :

```onion
server.webSocket("/rooms/:id") { socket ->
  if !rooms.contains(socket.param("id")) { throw Server::failure(404, "no such room") }
  socket.send("welcome")
  socket.onText { text -> socket.send("you said " + text) }
  socket.onClose { println("gone") }
}
```

| Méthode | Effet |
|---|---|
| `send(text)`, `send(bytes)` | envoie un message et rend la main aussitôt ; un client trop lent pour suivre est déconnecté |
| `onText { text -> }`, `onBytes { bytes -> }` | s'exécute pour chaque message, l'un après l'autre |
| `onClose { }` | s'exécute une fois, quelle que soit la fin de la connexion |
| `close()`, `isOpen()` | y met fin ; dit si elle accepte encore des messages |
| `request()`, `param(name)` | la requête qui l'a ouverte |

- Le gestionnaire s'exécute avant l'ouverture de la connexion, et peut la refuser en levant `Server::failure`.
- Une page d'une autre origine est refusée avec 403, car son navigateur enverrait aussi les cookies de l'utilisateur.
- Un message a au plus la longueur que permet `maxBodySize`.
- Pour envoyer des valeurs typées à une page, utilisez `events` de `WebApi`, qui fait tout cela pour vous.

<!-- en: ce1baec548 -->
### Filtres

`server.use { req, next -> ... next.handle(req) ... }` s'exécute autour de chaque requête. Le premier ajouté est le plus extérieur. Un filtre peut répondre lui-même, ou modifier la réponse de `next`.

<!-- en: f798451c45 -->
### WebApi

`server.api("/api")` renvoie un `WebApi`, une API JSON dont les gestionnaires manipulent des enregistrements :

```onion
val api = server.api("/api")
api.get("/todos").returns(Todo::doc().list()) { req -> store.all() }
api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> store.add(draft) }
api.delete("/todos/:id").runs { req -> store.remove(req.longParam("id")) }
```

| Méthode | Effet |
|---|---|
| `get`, `post`, `put`, `patch`, `delete` | commence une route ; `takes`, `returns` et `runs` la terminent |
| `query(shape)` | après `get(path)` et les autres : remet au gestionnaire les paramètres de requête en enregistrement |
| `events(path, shape)` | un flux d'événements ; `send(value)` envoie à toutes les pages à l'écoute, `listeners()` les compte. Un `{ req -> ... }` final peut refuser un auditeur en levant une exception |
| `events(path, shape, query)` | la même chose, pour des pages qui envoient des paramètres de requête typés ; la vérification est `{ req, query -> ... }` |
| `feed.send(value) { page -> ... }` | n'envoie qu'aux pages que la condition choisit, par exemple selon `page.param("id")` |
| `feed.onOpen { page -> ... }`, `feed.onClose { page -> ... }` | s'exécute quand une page se met à l'écoute, et une fois qu'elle est partie ; `page.send(value)` n'envoie qu'à cette page, `page.request()` est sa requête |
| `typescript()`, `javascript()` | le client pour le navigateur, avec et sans types |
| `allowOrigin(origin)` | permet à une application servie depuis une autre origine d'appeler l'API |

Le client est aussi servi sous le nom `client.js` sous le préfixe. Le guide est [Applications web](../guide/web-apps.md).

<!-- en: 9937bd624b -->
### Sessions

`Sessions[T]` retient qui est connecté, par un cookie. `T` est ce que contient une session, comme l'identifiant d'un utilisateur :

```onion
val logins = new Sessions[String]()
logins.start(req, "ali")                 // signs in, and sets the cookie
val name: String? = logins.find(req)     // null when nobody is signed in
val sure: String = logins.require(req)   // or answers 401
logins.end(req)                          // signs out
```

| Méthode | Fixe |
|---|---|
| `lifetimeSeconds(n)` | la durée d'une session inutilisée ; deux semaines par défaut |
| `cookieName(name)` | le nom du cookie ; `sid` par défaut |
| `secure(true)` | `Secure` toujours sur le cookie, pas seulement derrière HTTPS |

Les sessions sont gardées en mémoire, sauf si un stockage est donné :

- `new Sessions[String](Sessions::database(db))` les garde dans une base de données ; elles survivent donc à un redémarrage.
- `Sessions::database(db, shape)` garde un enregistrement ; un troisième argument nomme la table.
- Un `Sessions.Store` de votre main les garde n'importe où ailleurs.

<!-- en: 45b6797439 -->
### RateLimit

`new RateLimit(times, seconds)` limite la fréquence à laquelle on peut tenter quelque chose, comptée pour chaque clé :

| Méthode | Effet |
|---|---|
| `take(key)` | compte un essai ; un de trop est un 429 avec `Retry-After` |
| `tryTake(key)` | la même chose, mais renvoie `false` |
| `clear(key)` | remet la clé à zéro |

`req.clientAddress()` fait une bonne clé. Après `server.behindProxy(true)`, c'est l'adresse que signale le proxy, pas la sienne.

---

<!-- en: b4431a7a99 -->
## Archive

Zip et gzip (`onion.Archive`). Il n'y a pas de tar.

```onion
Archive::zip("out.zip", ["a.txt", "b.txt"])
Archive::zipDir("site.zip", "site")          // keeps paths relative to "site"
val names = Archive::entries("out.zip")      // without extracting
val written = Archive::unzip("out.zip", "extracted")

Archive::gzipFile("big.log", "big.log.gz")   // streams, rather than reading it all in
Archive::gunzipFile("big.log.gz", "big.log") // and the reverse
val bytes = Archive::gunzip(Archive::gzip(text.getBytes()))
```

- **`unzip` n'écrit rien en dehors du répertoire cible.** Une entrée nommée `../../.ssh/authorized_keys` (l'attaque « zip slip ») lève une exception dont le message nomme l'entrée.
- `unzip` renvoie des chemins absolus, même pour un `targetDir` relatif.
- L'heure des entrées est fixe : les mêmes fichiers donnent donc toujours les mêmes octets. On peut calculer la somme de contrôle de l'archive et la mettre en cache.

---

<!-- en: c0aaf2d667 -->
## Concurrent

Des threads, et ce qu'il leur faut pour se partager du travail en toute sécurité (`onion.Concurrent`).

Un pool a un nombre fixe de threads ordinaires : servez-vous-en pour limiter ce qui s'exécute à la fois. Pour de nombreuses tâches qui attendent la plupart du temps, utilisez [`Future::async`](#future-module).

<!-- en: 711b488ebb -->
### Plusieurs éléments à la fois

`parallelMap` est un `map` qui traite plusieurs éléments en même temps :

```onion
val thumbs = files.parallelMap { f -> resize(f) }          // one for each processor
val pages = urls.parallelMap(16) { u -> Http::get(u) }     // at most 16; good for work that waits
```

- Les résultats suivent l'ordre de la liste.
- Quand la fonction lève une exception, aucun autre élément n'est commencé, et cette exception parvient à l'appelant.

<!-- en: defc5db665 -->
### Pool

```onion
val pool = Concurrent::pool(4)                     // or Concurrent::pool() for one per CPU
val bodies = pool.mapAll(urls, (u) -> Http::get(u))
pool.close()
```

- `mapAll` donne les résultats **dans l'ordre de l'entrée**, peu importe lequel finit en premier. Quand un élément échoue, il attend les autres, puis lève l'exception.
- Fermez un pool quand vous avez terminé. Un pool oublié ne maintient pas le programme en vie.

API complète :

- `Concurrent::cpus()` : processeurs disponibles sur cette machine (la taille que prend `Concurrent::pool()` sans argument)
- `pool.size()` : nombre de threads de ce pool
- `pool.submit(f)` : exécute `f` sur un thread du pool et renvoie un `Future`
- `pool.mapAll(items, f)` : voir ci-dessus
- `pool.close()` : n'accepte plus de travail et interrompt celui en cours
- `pool.awaitClose(timeoutMillis)` : n'accepte plus de travail et attend celui en cours ; dit si tout s'est terminé dans le délai

<!-- en: 93c890d766 -->
### Travail répété

```onion
val cleanup = Concurrent::every(60000L) { store.purge() }   // now, then a minute after each run ends
cleanup.close()                                             // waits for the run in progress
```

- Les exécutions ont lieu sur un seul thread : deux ne se chevauchent donc jamais.
- Une exécution qui lève une exception est journalisée comme erreur, et la suivante a lieu quand même.
- `close()` n'interrompt jamais une exécution. `awaitClose(timeoutMillis)` n'attend pas au-delà du délai, et dit si le travail est terminé.
- Le bloc peut appeler `close()` lui-même : cette exécution est alors la dernière.
- `isClosed()` dit s'il a été fermé. Le thread est un démon et ne maintient pas le programme en vie.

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

- Préférez `withLock` à `acquire` et `release`. Quand le code entre les deux lève une exception, le verrou reste pris et les autres threads attendent indéfiniment.
- Un canal a toujours une limite : un émetteur rapide ne peut donc pas remplir la mémoire. Il refuse `null`, qui signifie « rien n'est arrivé ».

API complète :

- `Concurrent::counter()` / `Concurrent::counter(initial)`
- `counter.get()` / `counter.increment()` / `counter.decrement()` / `counter.add(delta)` / `counter.set(next)`
- `counter.compareAndSet(expected, next)` : change la valeur seulement si elle est encore égale à `expected`
- `Concurrent::lock()`
- `lock.withLock(body)` : voir ci-dessus
- `lock.acquire()` / `lock.release()` : prend et rend le verrou à la main
- `lock.tryAcquire()` : prend le verrou seulement s'il est libre ; dit s'il a été pris
- `lock.isHeld()` : dit si le verrou est pris en ce moment
- `Concurrent::channel(capacity)` : un `Channel[T]` ; indiquez `T` par le type déclaré (`val c: Concurrent.Channel[String] = ...`) ou par `Concurrent::channel[String](capacity)`. Sans cela, le canal accepte toute valeur et `receive()` donne un `Object`
- `chan.send(item)` / `chan.trySend(item)` : si le canal est plein, le premier attend, le second renvoie false
- `chan.receive()` / `chan.receiveTimeout(timeoutMillis)` : le premier attend une arrivée (null quand le canal est fermé et vidé) ; le second renvoie null après le délai
- `chan.size()` / `chan.isEmpty()`
- `chan.close()` / `chan.isClosed()` : refuse les envois suivants, y compris celui qui attend une place ; ce qui est déjà dans la file peut encore être reçu, puis `receive()` renvoie null
- `chan.drain()` : tout ce qui est dans la file à cet instant ; laisse le canal vide

---

<!-- en: 6094fc3998 -->
## Retry

Réessaie ce qui échoue de temps en temps, comme un appel par le réseau (`onion.Retry`).

```onion
val page = new Retry(3).run { download(url) }        // three tries at most
```

- Quand le dernier essai échoue, son exception est levée.
- Il attend 200 ms avant le deuxième essai, puis deux fois plus à chaque fois, mais jamais plus de 30 secondes.
- Chaque attente est raccourcie au hasard, de moitié au plus ; de nombreux programmes ne reviennent donc pas au même instant.
- `new Retry(5, 100L)` commence à 100 ms. `new Retry(5, 100L, 2000L)` attend deux secondes au plus.

`onlyIf` dit quelles exceptions méritent un autre essai. Toute autre est levée aussitôt :

```onion
val text = new Retry(3).onlyIf((e) -> e is java.io.IOException).run { download(url) }
```

`runUntil` sert pour un appel qui renvoie son échec. Après le dernier essai, il donne ce qui est revenu :

```onion
val reply = new Retry(3).runUntil(() -> Http::request("GET", url).send()) { r -> r.isOk() }
```

Ne réessayez que ce qui peut s'exécuter deux fois sans danger. Une commande peut être arrivée même si sa réponse ne l'est pas.

<!-- en: 83ca616e75 -->
## Cache

Conserve des résultats longs à obtenir (`onion.Cache`), jusqu'à un certain nombre d'entrées et pour une durée limitée.

```onion
val users = new Cache[Long, String](1000, 60000L)    // 1000 entries, each for a minute
val name = users.get(42L) { loadName(42L) }          // loads it only when it is not there
```

- Plusieurs threads peuvent partager un cache. Quand plusieurs demandent en même temps une clé absente, l'un la charge et les autres attendent son résultat.
- Quand il est plein, l'entrée inutilisée depuis le plus longtemps s'en va.
- `new Cache[K, V](1000)`, sans durée, garde une entrée jusqu'à ce qu'une autre la chasse.
- Un chargement qui lève une exception n'est pas conservé ; le prochain `get` réessaie donc.

| Méthode | Ce qu'il fait |
|---|---|
| `cache.get(key) { ... }` | La valeur, chargée si elle manque ou si elle est trop ancienne |
| `cache.find(key)` | La valeur, ou `null` si elle manque |
| `cache.put(key, value)` | Conserve une valeur |
| `cache.remove(key)`, `cache.clear()` | Oublie une clé, ou toutes |
| `cache.size` | Nombre d'entrées qu'il contient |

<!-- en: 01a17a5ecd -->
## Db

SQL par JDBC. Le pilote n'est pas fourni : c'est celui que le projet déclare :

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

`Db::connect(url)` existe aussi sans identifiants, à un argument, pour les bases qui n'en demandent pas (SQLite, H2) : `Db::connect("jdbc:sqlite:local.db")` équivaut à `Db::connect(url, null, null)`.

Les valeurs sont toujours **liées**, jamais collées dans le SQL ; `WHERE name = ?` est donc sûr avec n'importe quel nom, et on ne peut pas composer la chaîne par mégarde.

- Une List remplit `in (?)` : `db.query("... WHERE id IN (?)", ids)` devient `IN (?, ?, ?)`. Une List vide ne correspond à aucune ligne. Une List vide pour `not in (?)`, ou une List à tout autre endroit, est une erreur.
- Une constante d'enum est écrite par son nom, tel que `queryAs` la relit.

Une transaction est validée quand le bloc se termine, et annulée quand il lève une exception, qui est relancée. Elle renvoie ce que renvoie le bloc : `val id = db.transaction { t -> t.insert("...") }`. Un bloc qui renvoie un `Result.Err` est annulé lui aussi, et l'appel renvoie cet `Err`. Il n'y a pas de paire `begin`/`commit` à oublier : si le code entre les deux lève une exception, la connexion garde une transaction ouverte, et l'instruction suivante, sans aucun rapport, s'y joint.

Une ligne est un `Map` du libellé de colonne vers la valeur, dans l'ordre de la sélection. C'est le libellé : `SELECT x AS y` donne donc `y`. Deux colonnes de même libellé sont une erreur, plutôt que d'en perdre une en silence ; donnez un alias à l'une avec `AS`. Une colonne se trouve sans tenir compte de la casse : H2 indique `ID` pour `select id`, et `row["id"]` la lit quand même.

<!-- en: dfe5e761c4 -->
### Des lignes en enregistrements

`queryAs` lit chaque ligne dans un enregistrement, et `queryOneAs` lit la première ou renvoie null :

```onion
record User(id: Long, name: String, age: Int?, createdAt: java.time.LocalDate)

val users: List[User] = db.queryAs(User::class, "SELECT * FROM users")
val one: User?        = db.queryOneAs(User::class, "SELECT * FROM users WHERE id = ?", 7)
```

- Un composant lit la colonne du même nom, sans tenir compte de la casse ni de `_` : `createdAt` lit `created_at`. Les autres colonnes sont ignorées.
- Un composant sans colonne prend sa valeur par défaut : `tags: List[String] = []`.
- Voici des erreurs qui nomment la colonne et le composant : une colonne inexistante sans valeur par défaut, un NULL pour un composant qui n'est pas `T?`, et une valeur qui ne tient pas dans le type (3000000000 pour un `Int`).
- Un composant peut être un nombre, `String`, `Boolean` (0 et 1 comptent, pour SQLite), une énumération lue par son nom, `LocalDate`, `LocalDateTime`, `Instant`, ou le type propre au pilote.

<!-- en: 406eb23575 -->
### Pools de connexions

Un `Conn` appartient à un seul thread. Pour un serveur, ou tout code sur plusieurs threads, utilisez un pool :

```onion
val db = Db::pool("jdbc:postgresql://localhost/app", "user", "secret", 20)   // at most 20 connections

db.query("SELECT * FROM users")                    // borrows a connection for this call
db.transaction { conn -> conn.update("...") }      // one connection for the whole body
val n = db.withConnection { conn -> conn.queryValue("SELECT 1") }
db.close()
```

- Dans un bloc `transaction` ou `withConnection`, utilisez la connexion qui vous est donnée. Un appel au pool y prendrait une seconde connexion, hors de la transaction.
- Quand toutes les connexions restent occupées pendant 30 secondes, l'appel échoue.
- Sans taille, `Db::pool(url)` et `Db::pool(url, user, password)` en contiennent 10 au plus.

<!-- en: 87d5b6dded -->
### Migrations du schéma

Une migration est une classe qui étend `Migration`. Un projet en garde une dans chaque fichier de `db/migrate`, et [`onion db:migrate`](../tools/project-cli.md#onion-generate-migration-onion-db) les exécute. Le [guide des bases de données](../guide/database.md#change-the-schema) part du début.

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

`createTable` ajoute lui-même la colonne clé `id`. `createTableWithoutId` ne le fait pas.

| Dans le bloc de `createTable` | Colonne |
|---|---|
| `string` (`limit`, 255 par défaut), `text` | texte |
| `integer`, `bigint`, `float`, `decimal` (`precision`, `scale`) | nombres |
| `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` | le type propre à la base de données pour cela |
| `column(name, "tsvector")` | un type écrit comme la base de données l'écrit |
| `references("user")` | `user_id` et un index dessus ; `foreignKey = true` vérifie que l'utilisateur existe |
| `timestamps()` | `created_at` et `updated_at`, remplies à l'insertion de la ligne |
| `index(["a", "b"])` | un index, pas une colonne |
| `foreignKey("boss_id", "users")` | une clé étrangère d'une colonne ci-dessus |
| `primaryKey(["a", "b"])` | la clé d'une table créée avec `createTableWithoutId` |

- Toute colonne accepte `nullable = false`. La plupart acceptent `default = ...` ; `sql("...")` comme valeur par défaut est du SQL.
- `string`, `integer`, `bigint`, `uuid` et `column` acceptent `unique = true`.

| Dans `change` | Un retour en arrière |
|---|---|
| `createTable`, `createTableWithoutId` | supprime la table |
| `renameTable`, `renameColumn` | rend l'ancien nom |
| `addColumn(table, name, type, ...)`, `addTimestamps(table)` | retire la colonne |
| `addIndex(table, columns)`, `addReference(table, name)`, `addForeignKey(table, toTable)` | le retire |
| `removeIndex`, `removeReference`, `removeForeignKey` | l'ajoute à nouveau, avec les options données |
| `removeColumn(table, name, type, ...)`, `dropTable(table) { t -> ... }` | la recrée, sans ses données |
| `changeColumnNull(table, name, nullable)`, `changeColumnDefault(table, name, from, to)` | remet l'ancienne |
| `reversible { dir -> dir.up { ... }; dir.down { ... } }` | exécute `down` |
| `removeColumn(table, name)`, `dropTable(table)`, `changeColumn`, `execute(sql)`, `db()` | est une erreur, avant tout changement |

Pour la dernière ligne, écrivez `up` et `down` à la place de `change`, ou utilisez `reversible`. `db()` est la connexion, pour lire ou modifier des lignes.

- **Chaque migration est une transaction.** En cas d'échec, PostgreSQL et SQLite annulent le tout. MySQL, MariaDB et H2 ne peuvent pas annuler un changement de schéma : n'y mettez qu'un changement par migration.
- **Une instruction qui refuse les transactions**, comme `CREATE INDEX CONCURRENTLY` de PostgreSQL, va dans sa propre migration avec `override def transactional(): Boolean = false`.
- **La table `schema_migrations`** contient les versions exécutées. Une migration plus ancienne que la dernière, arrivée avec une branche fusionnée, s'exécute quand même.
- **SQLite ne peut pas modifier une colonne** ni ajouter une clé étrangère à une table existante. `changeColumn`, `changeColumnNull`, `changeColumnDefault` et `addForeignKey` y sont des erreurs. MySQL n'a pas `changeColumnNull` : utilisez `changeColumn`.

Un programme exécute les migrations avec lesquelles il a été compilé, ou celles qu'il contient lui-même :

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
### Schéma et données initiales

`db/schema.on` contient la classe `DbSchema`, qui étend `Schema`. `onion db:migrate`, `db:rollback` et `db:migrate:redo` l'écrivent à partir des tables de la base. `db/seeds.on` contient votre classe `DbSeeds`, qui étend `Seeds`.

```onion
db.loadSchema()                            // the tables of db/schema.on, on a Conn or a Pool
db.migrate()                               // only what is newer than the schema
db.seed()                                  // db/seeds.on

new Migrations(conn).schema()              // the source of db/schema.on, from the tables now
```

- **`loadSchema` exige une base de données vide.** Il ne supprime jamais de table.
- **Les données initiales forment une seule transaction.** Dans `run`, `db()` est la connexion, et `insertOnce(table, key, others)` ajoute une ligne, sauf s'il en existe une avec les colonnes de `key`.
- **Ce que contient le schéma :** les tables, colonnes, clés, clés étrangères et index, y compris ceux qui ont une condition ou une expression. Il omet les vues, les déclencheurs, les contraintes de vérification, les colonnes calculées, ainsi que les énumérations et extensions de PostgreSQL. Un projet qui en a besoin exécute plutôt ses migrations : `onion db:migrate --no-dump`.
- **Chargez-le dans le même type de base de données que celui d'origine.** Un type pour lequel Onion n'a pas de nom est écrit comme cette base l'écrit.

<!-- en: d4f8d0d53b -->
### Un type pour les deux

`Db.Session` est l'interface commune de `Conn` et de `Pool` : prenez un `Db.Session` dans une classe qui ne fait qu'exécuter des instructions, et un test pourra lui passer une seule connexion.

---

<!-- en: 089c53ed06 -->
## Regex

Utilitaires pour les expressions régulières.

<!-- en: 7d6132c571 -->
### Correspondance

```
Regex::matches(input, pattern): Boolean   // Entire string matches
Regex::find(input, pattern): Boolean      // Pattern found anywhere
```

<!-- en: f854518a7e -->
### Extraction

```
Regex::findAll(input, pattern): List[String]
Regex::findFirst(input, pattern): String
Regex::groups(input, pattern): List[String]   // First match groups
Regex::groupsAll(input, pattern): List[List[String]]  // All matches groups
```

<!-- en: c784f67561 -->
### Remplacement

```
Regex::replace(input, pattern, replacement): String
Regex::replaceFirst(input, pattern, replacement): String
```

`replacement` suit la syntaxe de remplacement de `java.util.regex.Matcher`, ce n'est pas un texte ordinaire : `$1`, `$2`, ... insèrent les groupes capturés, et un `$` littéral doit parvenir à Java sous la forme `\$`. Dans un littéral de chaîne Onion, cette barre oblique inverse doit elle-même être échappée ; écrivez donc `\\$`. (Un simple `"\$"` est une erreur de compilation : l'échappement `\$` n'existe pas.)

```
Regex::replace("2024-05", "(\\d+)-(\\d+)", "$2/$1")   // "05/2024"
Regex::replace("a.b", ".", "\\$")                      // "$$$"  -- literal dollar signs
```

Une fonction calcule chaque remplacement. Elle reçoit les groupes de la correspondance, l'indice 0 étant la correspondance entière, et son résultat est inséré tel quel :

```
Regex::replace("a1b22", re"\d+") { g -> "<" + g[0].length() + ">" }        // "a<1>b<2>"
Regex::replace("x **b** y", re"\*\*(.+?)\*\*") { g -> "<b>" + g[1] + "</b>" }   // "x <b>b</b> y"
```

<!-- en: 202d2c88b3 -->
### Découpage

```
Regex::split(input, pattern): List[String]   // trailing empty fields are kept: ("x;y;;", ";") is 4 fields
Regex::split(input, pattern, limit): List[String]
```

<!-- en: d4c4cdd840 -->
### Utilitaires

```
Regex::quote(literal): String    // Escape special characters
Regex::isValid(pattern): Boolean
```

<!-- en: 6ace1c672b -->
### Appels sur une chaîne

`Regex` n'ajoute pas de méthodes aux chaînes : écrivez `Regex::findAll(s, p)`, pas `s.findAll(p)`. Le `String` de Java a quatre méthodes du même nom que des fonctions d'ici, et elles se comportent autrement :

| Appel sur une valeur | Ce qu'il fait | La forme `Regex::` |
|---|---|---|
| `s.replace(a, b)` | prend `a` comme un texte ordinaire | prend `a` comme une expression régulière |
| `s.split(p)` | donne un `String[]`, supprime les champs vides de la fin | donne une `List`, les conserve |
| `s.matches(p)`, `s.replaceFirst(p, r)` | lèvent `NullPointerException` quand `s` vient de Java et vaut `null` | donnent `false` et `""` |

```
"a1b22c333".replace("\\d+", "-")          // "a1b22c333": there is no text \d+ in it
Regex::replace("a1b22c333", "\\d+", "-")  // "a-b-c-"
```

<!-- en: 46cc5f0e26 -->
### Correspondance complète

```
Regex::matchGroups(input, pattern): List[String]
```

Les groupes quand **tout** `input` correspond, sinon `null`. L'indice 0 est le groupe 1, et un groupe qui n'a pas participé vaut `""`. Le motif `case re"..." (a, b) =>` s'en sert.

```
Regex::captureGroup(input, pattern, group): String?
```

Le texte d'un seul groupe, ou `null`. Le premier porte le numéro 1. C'est `null` quand l'entrée ne correspond pas, et aussi quand cette partie du motif est absente : absent se distingue donc de vide. Un composant `T?` de `record ... from re"..."` s'en sert.

<!-- en: d0e52ee92d -->
### Surcharges pour les littéraux Pattern

Un littéral `re"..."` est un `java.util.regex.Pattern`. Toutes les méthodes ci-dessus l'acceptent à la place du texte :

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
### Exemple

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
## Méthodes de Map

Les méthodes d'un `Map` en plus de celles de `java.util.Map`, et les deux méthodes de `List` qui construisent une map. Elles sont écrites en Onion, dans le prélude, et ne demandent aucun import. Le receveur ne doit pas être `null`. Elles ont remplacé la classe `onion.Maps` : voir [Migrer vers la 1.0](../migration/pre-1.0.md).

<!-- en: 325e0125f8 -->
### Construction

```onion
val m: Map[String, Int] = ["a": 1, "b": 2]   // a LinkedHashMap: insertion order, mutable
val empty: Map[String, Int] = [:]            // empty, mutable
```

<!-- en: 0877de1944 -->
### Accès

| Appel | Résultat |
|------|--------|
| `m.getOrElse("x") { compute() }` | la valeur de la clé ; le bloc ne s'exécute que si la clé est absente |
| `m.getOrPut("x") { make() }` | la valeur de la clé ; s'il n'y en a pas, le bloc s'exécute et son résultat est enregistré. Le bloc peut utiliser la map elle-même, comme le fait une mémoïsation récursive |
| `m.keys()` | les clés dans une `List`, dans l'ordre ; une copie détachée de la map |
| `m.toList()` | les entrées dans une `List[Map.Entry[K, V]]`, dans l'ordre |
| `m.getOrDefault("x", 0)` | méthode propre à `java.util.Map` |
| `m.values()` | méthode propre à `java.util.Map` : une vue vivante de la map, pas une copie |

<!-- en: 0dba842083 -->
### Transformation

La map obtenue garde l'ordre de parcours du receveur.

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

Une lambda finale n'a pas besoin de types de paramètres : `m.map { k, v -> k + "=" + v }`.

<!-- en: dd34263ba5 -->
### Interrogation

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
### Construire à partir de listes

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

Les clés apparaissent dans l'ordre où elles sont vues la première fois. Les deux méthodes marchent aussi sur un tableau.

<!-- en: 52e528e4fd -->
### Combinaison

Chacune renvoie une nouvelle map modifiable et laisse le receveur inchangé.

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

`m.merge(key, value, f)` avec trois arguments est la méthode propre à `java.util.Map`, qui modifie `m`.

---

<!-- en: a59d3c15c1 -->
## Méthodes de Set

Les méthodes d'un `Set` en plus de celles de `java.util.Set`. Elles sont écrites en Onion, dans le prélude, et ne demandent aucun import. Le receveur ne doit pas être `null`. Elles ont remplacé la classe `onion.Sets` : voir [Migrer vers la 1.0](../migration/pre-1.0.md).

<!-- en: 6b62b8521f -->
### Construction

```onion
val a = Set::of(1, 2, 3)               // unmodifiable (java.util.Set)
val b = new HashSet[Int]()             // empty, mutable
val c = [1, 1, 2, 3].toSet()           // distinct, first-seen order, mutable
a.toList()                             // back to a List: mutable, iteration order
```

<!-- en: e01a39acf5 -->
### Algèbre des ensembles

L'ensemble obtenu garde l'ordre de parcours du receveur.

| Appel | Résultat |
|------|--------|
| `a.union(b)`, `a + b`, `a.plus(b)` | tous les éléments de l'un ou de l'autre ; modifiable |
| `a.intersection(b)` | les éléments présents dans les deux ; modifiable |
| `a.difference(b)`, `a - b`, `a.minus(b)` | les éléments de `a` qui ne sont pas dans `b` ; modifiable |
| `a.symmetricDifference(b)` | les éléments présents dans un seul des deux ; modifiable |
| `a.isSubsetOf(b)` | `true` si tous les éléments de `a` sont dans `b` |
| `a.isSupersetOf(b)` | `true` si tous les éléments de `b` sont dans `a` |
| `a.isDisjoint(b)` | `true` si les deux n'ont aucun élément commun |
| `a.containsAll(b)` | méthode propre à `java.util.Set` ; lève `NullPointerException` pour un argument `null` |

<!-- en: ba79cbbc59 -->
### Opérations fonctionnelles

```onion
a.map((x: Int) -> x * 2)               // Set of the distinct results; mutable
a.filter((x: Int) -> x > 1)            // Set of the accepted elements; mutable
a.count((x: Int) -> x > 1)             // how many elements are accepted
a.any((x: Int) -> x > 2)               // true if at least one is accepted
a.all((x: Int) -> x > 0)               // true if every one is accepted (true when empty)
a.find((x: Int) -> x > 2)              // the first accepted element, or null
a.forEach((x: Int) -> println(x))      // java.lang.Iterable's own method
```

`map` et `filter` recueillent le résultat dans un `LinkedHashSet` : il garde donc l'ordre dans lequel chaque élément a été produit la première fois.

---

<!-- en: 24a9b9c84c -->
## Étapes suivantes

- [Spécification du langage](specification.md) : la spécification formelle
- [Architecture du compilateur](compiler-architecture.md) : l'intérieur du compilateur
- [Interopérabilité avec Java](../guide/java-interop.md) : utiliser des bibliothèques Java
