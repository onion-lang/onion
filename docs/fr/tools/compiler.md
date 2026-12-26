<!-- en: 2c45f0b593 -->
# Compilateur (onionc)

La commande `onionc` compile des fichiers source Onion en fichiers de classe pour la JVM.

<!-- en: 27f0dd6101 -->
## Utilisation

```bash
onionc [options] source files...
```

<!-- en: d3ad6f781e -->
## Options

<!-- en: 9c709abea3 -->
### `-classpath <classpath>`

Définit le classpath de compilation. À utiliser quand votre code fait référence à des bibliothèques Java externes ou à d'autres classes Onion déjà compilées.

```bash
onionc -classpath lib/mylib.jar:lib/other.jar MyProgram.on
```

<!-- en: fd3f230e4a -->
### `-encoding <encoding>`

Indique l'encodage des fichiers source. UTF-8 par défaut sur toutes les plateformes et tous les JDK (y compris JDK 17, dont l'encodage par défaut est MS932 sur un Windows en japonais).

```bash
onionc -encoding UTF-8 MyProgram.on
```

<!-- en: 807e35d023 -->
### `-d <output directory>`

Définit le répertoire de sortie des fichiers de classe. Sans cette option, les classes sont écrites dans le répertoire courant.

```bash
onionc -d build/classes MyProgram.on
```

Les fichiers de classe sont organisés par nom de module :
- Type Unix : `org/onion_lang/MyClass.class`
- Windows : `org\onion_lang\MyClass.class`

<!-- en: d78d211caf -->
### `-maxErrorReport <count>`

Limite le nombre d'erreurs de compilation affichées. Utile pour les grands projets avec beaucoup d'erreurs.

```bash
onionc -maxErrorReport 10 MyProgram.on
```

<!-- en: f3aebf03d5 -->
### `-super <super class>`

Indique la classe étendue par la classe synthétisée d'un script de premier niveau. N'a de sens que si le fichier ne déclare aucune classe.

```bash
onionc -super java.lang.Object MyScript.on
```

<!-- en: 5c30ebce3c -->
### `--verbose`

Affiche la durée de chaque phase de la compilation (analyse, réécriture, vérification des types, génération de code) au fil de l'exécution.

```bash
onionc --verbose MyProgram.on
```

<!-- en: 90b350455c -->
### `--dump-ast`

Écrit l'AST analysé sur stderr. Utile pour déboguer la syntaxe et l'analyse.

```bash
onionc --dump-ast MyProgram.on
```

<!-- en: c919c4df01 -->
### `--dump-typed-ast`

Écrit sur stderr un résumé de l'AST typé (classes, champs, méthodes).

```bash
onionc --dump-typed-ast MyProgram.on
```

<!-- en: 42853dd708 -->
### `--profile-compile`

Produit un profil de compilation avec la durée par phase, le nombre de fichiers source, la taille du classpath et le nombre de classes générées.

```bash
onionc --profile-compile MyProgram.on
```

<!-- en: 4640442a00 -->
### `--profile-format <text|json>`

Choisit le format du profil de compilation.

```bash
onionc --profile-compile --profile-format json MyProgram.on
```

<!-- en: 3bc02f59e2 -->
### `--profile-output <target>`

Écrit le profil de compilation sur `stderr`, sur `stdout` ou dans un fichier.

```bash
onionc --profile-compile --profile-format json \
       --profile-output target/profile.json \
       MyProgram.on
```

<!-- en: 80d3dabfcc -->
### `--warn <off|on|error>`

Règle les avertissements. `error` les traite comme des erreurs de compilation.

```bash
onionc --warn error MyProgram.on
```

<!-- en: 5cc26906b7 -->
### `--Wno <codes>`

Désactive certaines catégories d'avertissements, par code ou par nom.

```bash
onionc --Wno W0001,unused-parameter MyProgram.on
```

Chaque code s'écrit sous sa forme `W####` ou avec le nom pour `--Wno` indiqué ci-dessous. Une description marquée **(réservé)** désigne un code que le compilateur accepte ici mais n'émet jamais : aucune passe ne le détecte encore, le désactiver n'a donc aucun effet.

| Code | Nom | Description |
|------|------|--------------|
| `W0001` | `unused-variable` | Variable inutilisée |
| `W0002` | `unused-import` | Importation inutilisée (réservé) |
| `W0003` | `unreachable-code` | Code inaccessible |
| `W0004` | `deprecated`, `deprecated-feature` | Fonctionnalité obsolète (réservé) |
| `W0005` | `shadowed-variable` | Variable masquée par une autre |
| `W0006` | `unused-parameter` | Paramètre inutilisé |
| `W0007` | `empty-block` | Bloc vide (réservé) |
| `W0008` | `redundant-cast` | Conversion redondante (réservé) |
| `W0009` | `possible-null-deref`, `null-deref` | Déréférencement possible de null (réservé) |
| `W0010` | `unnecessary-conversion` | Conversion de type inutile (réservé) |
| `W0011` | `unchecked-cast` | Conversion non vérifiée : le contrôle à l'exécution ne peut pas tester ses arguments de type |
| `W0012` | `null-to-non-nullable` | null affecté à un type non nullable |
| `W0013` | `suspicious-interpolation` | Syntaxe d'interpolation de chaîne suspecte |
| `W0014` | `discarded-toplevel` | Instructions de premier niveau ignorées parce qu'un main est défini |
| `W0015` | `platform-unboxing` | Valeur emballée de la plateforme déballée implicitement en un primitif non nul |
| `W0016` | `ineffective-tail-recursive` | Annotation `@TailRecursive` présente, mais la méthode ou son groupe de récursivité mutuelle n'a pas pu être optimisé |
| `W0017` | `malformed-effect-table` | La table des effets du jar d'une bibliothèque est mal formée et a été ignorée |
| `W0018` | `foreign-effect-entry` | La table des effets du jar d'une bibliothèque nomme des classes extérieures au jar ; ces entrées ont été ignorées |
| `W0019` | `discarded-builder-result` | Le résultat d'une méthode de construction immuable, ou une copie modifiée comme `xs.sort()` ou `s.trim()`, est ignoré : l'appel n'a aucun effet |
| `W0020` | `extension-method-shadowed` | Le nom et le nombre de paramètres d'une méthode d'extension correspondent exactement à un membre existant, l'extension n'est donc jamais appelée |
| `W0021` | `history-not-proved` | Une méthode peut enfreindre une history ; le solveur a trouvé un contre-exemple |
| `W0022` | `shape-not-sampled` | Le contrat d'un Shape n'a pas été vérifié : son type de valeur ne peut pas être échantillonné |
| `W0023` | `predicate-not-run` | La compilation n'a pas exécuté un prédicat de contrat ou le contrôle aller-retour d'un Shape : il touche au monde extérieur, ou n'a pas fini à temps |
| `W0024` | `history-not-checked` | Une méthode écrit dans un champ nommé par une history, et aucun contrôle n'a établi si la history tient toujours |
| `W0025` | `override-breaks-contract` | Une redéfinition peut enfreindre le contrat dont elle hérite ; le solveur a trouvé un contre-exemple |
| `W0026` | `contract-not-enforced` | Une clause de contrat n'est pas imposée à l'exécution par `--contracts runtime` |
| `W0028` | `ensures-not-proved` | Une méthode peut enfreindre son `ensures` ; le solveur a trouvé un contre-exemple |
| `W0030` | `unmarked-nullable-overload` | Une méthode sans `override` ne diffère d'une méthode héritée que par `?` ou par l'emballage : c'est une surcharge, pas une redéfinition |
| `W0031` | `unknown-import-package` | Une importation générique nomme un paquet qui ne contient aucune classe |
| `W0032` | `top-level-val-other-entry` | N'est plus émis : une classe qui lit un `val` de premier niveau le trouve initialisé |
| `W0033` | `function-type-spelling` | Un type fonction est écrit `Function1[A, B]` ; écrivez `A -> B` (`onion migrate` le réécrit) |
| `W0034` | `split-by-pattern` | `split(".")` lit `.` comme une expression régulière ; écrivez `split(re"\.")` |
| `W0027` | `contract-trusted` | Un contrat est utilisé sans être vérifié (`@Trusted`) |

<!-- en: e6b545160f -->
### `--contract-seed <n>` / `--contract-samples <n>`

Règle l'échantillonnage d'un prédicat avec paramètres (une `static def` qui énonce `ensures result`). Un échantillon en échec indique les réglages qui l'ont produit, l'exécution peut donc être répétée à l'identique ; augmenter le nombre d'échantillons élargit la recherche.

```bash
onionc --contract-samples 500 MyProgram.on
onionc --contract-seed 7 MyProgram.on
```

<!-- en: a118d76069 -->
### `--contracts <off|check|runtime>`

Accepte les clauses de contrat (`requires` et `ensures` sur une méthode, `invariant` et `history` dans une classe) et les vérifie statiquement. C'est une fonctionnalité en préversion (RFC #2557). La valeur par défaut est `check`. Avec `--contracts off`, une clause est une erreur qui nomme cette option : un contrat n'est donc jamais ignoré en silence.

`check` vérifie les types des clauses et exécute les contrôles statiques. **Rien n'est imposé quand le programme s'exécute.** `runtime` fait de même et conserve en plus une garde pour chaque clause `requires` : si l'une est fausse, la méthode lève `onion.ContractViolation` (une `AssertionError`) avant d'exécuter son corps, avec la clause et la méthode dans le message. Les gardes pour `ensures`, `invariant` et `history` n'existent pas encore. `verify` (preuves) est un nom réservé : la ligne de commande le refuse tant qu'il ne vérifie rien.

```bash
onionc --contracts check MyProgram.on
```

<!-- en: f1e7ca0739 -->
### `--effects`

Écrit sur stderr l'ensemble d'effets inféré de chaque méthode compilée (`read write net exec env clock rand console unknown` ; vide signifie pur).

```bash
onionc --effects MyProgram.on
```

<!-- en: 773f227052 -->
### `-g:none`

Omet les noms des variables locales dans les fichiers de classe, pour les rendre plus petits. Un débogueur peut toujours avancer pas à pas dans le code, mais n'affiche aucune variable.

```bash
onionc -g:none MyProgram.on
```

<!-- en: ce5269c1b7 -->
### `--print-classpath`

Affiche le classpath avec lequel exécuter les classes compilées, puis s'arrête sans rien compiler. La ligne va sur stdout, avec le séparateur de chemins de la plateforme (`:`, ou `;` sous Windows), et contient, dans cet ordre et une seule fois chacune :

1. le répertoire de sortie : la valeur de `-d`, ou `.` s'il n'y en a pas, puisque c'est là que `onionc` écrit les classes ;
2. les entrées de `-classpath`, s'il est donné ;
3. les jars auxquels aboutissent les directives `//> using dep` des fichiers donnés, dépendances transitives comprises (voir Dépendances plus bas).

Les directives sont résolues exactement comme lors d'une compilation, avec le même cache : la question ne coûte donc rien de plus ensuite. La progression des téléchargements et les erreurs vont sur stderr ; une directive mal formée ou un fichier illisible termine avec un code non nul, sans afficher de classpath.

```bash
onionc -d out Main.on
java -cp "$(onionc --print-classpath -d out Main.on)" Main
```

<!-- en: 214334d3e4 -->
## Dépendances (`//> using dep`)

`onionc` lit les directives `//> using dep` et `//> using repository` des fichiers qu'il compile, exactement comme le [lanceur de scripts](script-runner.md) : le même analyseur, la même règle de version exacte, la même résolution et le même cache de classpath. Les jars obtenus, dépendances transitives comprises, s'ajoutent au classpath de compilation après les entrées de `-classpath`.

```onion
//> using dep "com.google.code.gson:gson:2.11.0"

import { com.google.gson.Gson }

class ToJson {
public:
  static def of(value: Object): String { return new Gson().toJson(value) }
}
```

```bash
onionc -d out ToJson.on
```

Quand plusieurs fichiers sont compilés ensemble, leurs directives sont **réunies** : une bibliothèque déclarée par l'un d'eux est dans le classpath de tous, et les dépôts sont consultés dans l'ordre où les fichiers et leurs lignes les nomment. Le même module en deux versions est une erreur, que les deux déclarations soient dans un fichier ou dans deux, et l'erreur nomme les deux fichiers. Une erreur de directive arrête `onionc` avant toute compilation.

`onionc` ne fait que compiler : pour exécuter les classes, les mêmes jars doivent être dans le classpath de `java`. [`--print-classpath`](#--print-classpath) affiche ce classpath ; un [projet](project-cli.md) (`onion run`) ou le lanceur de scripts s'en charge pour vous.

<!-- en: 0d19ab4631 -->
## Exemples

<!-- en: 05cbdf832f -->
### Compilation simple

Compiler un seul fichier :

```bash
onionc Hello.on
```

Le fichier de classe est écrit dans le répertoire courant. Un fichier qui déclare `class Hello` donne `Hello.class`. Un fichier avec ses propres instructions donne `HelloMain.class`.

<!-- en: e97095ba33 -->
### Plusieurs fichiers

Compiler plusieurs fichiers source :

```bash
onionc Person.on Employee.on Manager.on
```

<!-- en: 9d0fb69d31 -->
### Avec un répertoire de sortie

Organiser la sortie :

```bash
onionc -d out/classes src/Main.on src/Utils.on
```

Les fichiers de classe apparaissent dans `out/classes/`.

<!-- en: d481e44220 -->
### Avec un classpath

Faire référence à des bibliothèques externes :

```bash
onionc -classpath lib/gson-2.8.jar:lib/commons-lang.jar \
       src/JsonParser.on
```

<!-- en: 769828c3cc -->
### Exemple complet

```bash
onionc \
  -d build/classes \
  -classpath lib/external.jar \
  -encoding UTF-8 \
  -maxErrorReport 20 \
  src/*.on
```

<!-- en: 32e8559e3a -->
## Exécuter les programmes compilés

Après la compilation, exécutez avec Java. Le programme a besoin d'`onion.jar`, qui se trouve dans le répertoire où Onion est installé. Sous Windows, écrivez `;` au lieu de `:`.

```bash
# Compile
onionc -d build Main.on

# Run with Java
java -cp "/path/to/onion.jar:build" Main
```

Pour distribuer un seul JAR qui s'exécute avec `java -jar`, créez un [projet](project-cli.md) et utilisez `onion package`. Il place dans le JAR les bibliothèques et l'environnement d'exécution d'Onion.

<!-- en: b44dc46271 -->
## Organisation en modules

Onion utilise des noms de module (paquets) semblables à ceux de Java :

**MyClass.on :**
```onion
module com.example.myapp

class MyClass {
  public:
    static def main(args: String[]): void {
      println("Hello")
    }
}
```

Compiler :
```bash
onionc -d build MyClass.on
```

Sortie :
```
build/com/example/myapp/MyClass.class
```

Exécuter :
```bash
java -cp "/path/to/onion.jar:build" com.example.myapp.MyClass
```

<!-- en: 83f09968e4 -->
## Erreurs de compilation

Chaque erreur indique le fichier, la ligne et la colonne, son code et la ligne du programme. Il y a souvent une piste :

```text
$ onionc BadProgram.on
BadProgram.on:5:18: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  5 |     val n: Int = "a"
    |                  ~~~
BadProgram.on:6:13: [E0002] local variable count is not found.
  hint: `count` is a function. Call it with its arguments, or use it where a function type is written: `val f: A -> B = count`, `xs.map(count)`.
  6 |     println(count)
    |             ~~~~~
BadProgram.on:7:13: [E0005] a method applicable for P.getValue() is not found. Check spelling and argument types.
  7 |     new P().getValue()
    |             ~~~~~~~~~~
3 errors. Start with the first one.
```

`onion explain E0000` explique un code avec un exemple. Voir aussi les [codes d'erreur](../reference/error-codes.md).

<!-- en: 6ee4e3b64f -->
## Compilation incrémentale

`onionc` compile chaque fois tous les fichiers indiqués. Pour un grand projet, vous pouvez :

1. En faire un [projet](project-cli.md) : `onion build` trouve lui-même les sources et les bibliothèques
2. Compiler les parties séparément, comme [décrit plus bas](#separate-compilation-and-linking)

<!-- en: 872cba92fc -->
## Intégration aux outils de build

<!-- en: 3d5bf82102 -->
### Exemple de Makefile

```makefile
SRC_DIR = src
OUT_DIR = build/classes
SOURCES = $(wildcard $(SRC_DIR)/*.on)

all: compile

compile:
	mkdir -p $(OUT_DIR)
	onionc -d $(OUT_DIR) $(SOURCES)

clean:
	rm -rf $(OUT_DIR)

run: compile
	java -cp "/path/to/onion.jar:$(OUT_DIR)" Main
```

<!-- en: de0889b17a -->
### Exemple de script shell

```bash
#!/bin/bash

SRC_DIR="src"
OUT_DIR="build/classes"
LIBRARY="lib/gson-2.11.0.jar"
ONION_JAR="/path/to/onion.jar"

mkdir -p "$OUT_DIR"

echo "Compiling Onion sources..."
onionc -d "$OUT_DIR" -classpath "$LIBRARY" "$SRC_DIR"/*.on

if [ $? -eq 0 ]; then
    echo "Compilation successful"
    echo "Running program..."
    java -cp "$ONION_JAR:$OUT_DIR:$LIBRARY" Main
else
    echo "Compilation failed"
    exit 1
fi
```

<!-- en: fded8ae9ad -->
## Sortie du compilateur

<!-- en: 90080937b7 -->
### Compilation réussie

L'absence de sortie signifie en général que tout s'est bien passé :

```bash
$ onionc Hello.on
$ ls
HelloMain.class  Hello.on
```

<!-- en: def7f6bd54 -->
### Erreurs de compilation

Les erreurs et les avertissements sont écrits sur l'erreur standard, et le code de sortie n'est pas 0. En cas d'erreur, aucun fichier de classe n'est écrit.

<!-- en: c7a3b6f9d1 -->
## Compilation séparée et édition de liens

Les unités Onion peuvent être compilées indépendamment et liées au chargement par le classpath : il n'est pas nécessaire de donner toutes les sources en un seul appel à `onionc`. Compilez une bibliothèque, puis ses clients à partir des fichiers `.class` produits.

Compilez d'abord la bibliothèque :

```onion
// greeter/Greeter.on
class Greeter {
public:
  def this {}
  def greet(name: String): String = "Hello, " + name
}
```

```bash
onionc -d out/lib greeter/Greeter.on
```

Compilez ensuite un client en plaçant la sortie de la bibliothèque dans le classpath :

```onion
// app/Main.on
class Main {
public:
  static def main(args: String[]): void {
    IO::println((new Greeter()).greet("Onion"))
  }
}
```

```bash
onionc -d out/app -classpath out/lib app/Main.on
```

La liaison est le travail de la JVM : exécutez avec tous les répertoires de sortie (et `onion.jar` pour l'environnement d'exécution) dans le classpath :

```bash
java -cp onion.jar:out/lib:out/app Main   # prints: Hello, Onion
```

Classes, interfaces, enregistrements, énumérations, héritage, membres statiques **et types génériques** franchissent tous les limites entre unités. Un type générique garde ses paramètres de type, car `onionc` écrit les signatures génériques de la JVM dans le fichier `.class` :

```bash
onionc -d out/lib Container.on            # class Container[T]
onionc -d out/app -classpath out/lib App.on   # new Container[String](x) resolves
```

Compilez les unités dans l'ordre des dépendances (une unité se compile après celles qu'elle mentionne). Il n'y a pas de cache de compilation incrémentale : recompilez les unités dépendantes quand l'API publique d'une unité change.

<!-- en: 5ad690b57d -->
## Étapes suivantes

- [Lanceur de scripts](script-runner.md) - Exécuter directement des scripts Onion
- [REPL](repl.md) - Programmation interactive
- [Compiler depuis les sources](../contributing/building.md) - Construire le compilateur
