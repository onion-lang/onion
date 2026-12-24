<!-- en: cb639ffce9 -->
# Lanceur de scripts (onion)

La commande `onion` compile et exécute des fichiers source Onion directement en mémoire, sans créer de fichiers `.class`.

<!-- en: 8129b272ec -->
## Utilisation

```bash
onion [options] source_file [program arguments]
```

<!-- en: d3ad6f781e -->
## Options

<!-- en: 6825b00600 -->
### `-classpath <classpath>`

Définit le classpath de compilation et d'exécution.

```bash
onion -classpath lib/mylib.jar MyScript.on
```

<!-- en: e6054f2b3f -->
### `-encoding <encoding>`

Indique l'encodage des fichiers source. UTF-8 par défaut.

```bash
onion -encoding UTF-8 MyScript.on
```

<!-- en: 44d2ab6d1c -->
### `-maxErrorReport <count>`

Limite le nombre d'erreurs de compilation affichées.

```bash
onion -maxErrorReport 10 MyScript.on
```

<!-- en: af606d3650 -->
### `-super <super class>`

Indique la classe étendue par la classe synthétisée d'un script de premier niveau. N'a de sens que si le fichier ne déclare aucune classe.

```bash
onion -super java.lang.Object MyScript.on
```

<!-- en: a4fef9621a -->
### `--verbose`

Affiche la durée de chaque phase de la compilation (analyse, réécriture, vérification des types, génération de code) avant l'exécution du script.

```bash
onion --verbose MyScript.on
```

<!-- en: 54431641ab -->
### `--dump-ast`

Écrit l'AST analysé sur stderr avant d'exécuter le script.

```bash
onion --dump-ast MyScript.on
```

<!-- en: a28a04f91c -->
### `--dump-typed-ast`

Écrit sur stderr un résumé de l'AST typé (classes, champs, méthodes) avant d'exécuter le script.

```bash
onion --dump-typed-ast MyScript.on
```

<!-- en: 91664f11f1 -->
### `--profile-compile`

Produit un profil de compilation avant l'exécution du script.

```bash
onion --profile-compile MyScript.on
```

<!-- en: fba10e21f5 -->
### `--profile-format <text|json>`

Choisit un profil en texte ou en JSON.

```bash
onion --profile-compile --profile-format json MyScript.on
```

<!-- en: 059a245730 -->
### `--profile-output <target>`

Écrit le profil de compilation sur `stderr`, sur `stdout` ou dans un fichier.

```bash
onion --profile-compile --profile-format json \
      --profile-output target/script-profile.json \
      MyScript.on
```

<!-- en: 64fc08097a -->
### `--warn <off|on|error>`

Règle les avertissements. `error` les traite comme des erreurs de compilation.

```bash
onion --warn error MyScript.on
```

<!-- en: 5c09e574d1 -->
### `--Wno <codes>`

Désactive certaines catégories d'avertissements, par code ou par nom.

```bash
onion --Wno W0001,unused-parameter MyScript.on
```

<!-- en: 54583c1024 -->
### `--contract-seed <n>` / `--contract-samples <n>`

Règle l'échantillonnage d'un prédicat avec paramètres (une `static def` qui énonce `ensures result`). Un échantillon en échec indique les réglages qui l'ont produit, l'exécution peut donc être répétée à l'identique ; augmenter le nombre d'échantillons élargit la recherche.

```bash
onion --contract-samples 500 MyScript.on
```

<!-- en: 6b57343456 -->
### `--contracts <off|check|runtime>`

Accepte les clauses de contrat (`requires` et `ensures` sur une méthode, `invariant` et `history` dans une classe) et les vérifie statiquement. C'est une fonctionnalité en préversion (RFC #2557). La valeur par défaut est `check`. Avec `--contracts off`, une clause est une erreur qui nomme cette option : un contrat n'est donc jamais ignoré en silence.

`check` vérifie les types des clauses et exécute les contrôles statiques. **Rien n'est imposé quand le programme s'exécute.** `runtime` fait de même et conserve en plus une garde pour chaque clause `requires` : si l'une est fausse, la méthode lève `onion.ContractViolation` (une `AssertionError`) avant d'exécuter son corps, avec la clause et la méthode dans le message. Les gardes pour `ensures`, `invariant` et `history` n'existent pas encore. `verify` (preuves) est un nom réservé : la ligne de commande le refuse tant qu'il ne vérifie rien.

```bash
onion --contracts check MyScript.on
```

<!-- en: 11520ca541 -->
### `--effects`

Écrit sur stderr l'ensemble d'effets inféré de chaque méthode compilée (`read write net exec env clock rand console unknown` ; vide signifie pur).

```bash
onion --effects MyScript.on
```

<!-- en: 97bd1080ae -->
### `--stacktrace`

Affiche la trace brute de la JVM pour une erreur d'exécution non interceptée, au lieu du rapport de diagnostic.

```bash
onion --stacktrace MyScript.on
```

<!-- en: b66d7dacbc -->
### `--watch`

Exécute le script, puis le relance automatiquement chaque fois que son fichier change. Les erreurs de compilation et les exceptions sont affichées sans arrêter la surveillance ; appuyez sur Ctrl-C pour arrêter.

```bash
onion --watch MyScript.on
```

<!-- en: f8f8c53976 -->
## Dépendances (`//> using dep`)

Un script déclare dans son propre en-tête les bibliothèques Maven dont il a besoin, avec la syntaxe de scala-cli, au lieu de les recevoir par `-classpath` :

```onion
//> using dep "org.apache.poi:poi-ooxml:5.5.1"

import { org.apache.poi.xssf.usermodel.XSSFWorkbook }

tool book(dst: String): Int requires { write(dst), unknown } {
  val wb = new XSSFWorkbook()
  wb.createSheet("report").createRow(0).createCell(0).setCellValue("hello")
  val bytes = new java.io.ByteArrayOutputStream()
  wb.write(bytes)
  wb.close()
  Files::writeBytes(dst, bytes.toByteArray())   // the `write(dst)` the tool declares
  return 0
}
```

```bash
onion book.on report.xlsx --plan
```

Une bibliothèque absente de Maven Central a aussi besoin de son dépôt :

```onion
//> using repository "https://nexus.example.com/repository/maven-public"   // optional
//> using dep "com.example.internal:ledger:2.3.0"
```

- `using dep` prend une ou plusieurs coordonnées `"group:artifact:version"`, et `using repository` une ou plusieurs URL absolues `http`, `https` ou `file`. Les valeurs peuvent être entre guillemets ou non, et un `// comment` final est permis. Les pluriels `deps` et `repositories` sont acceptés.
- Les dépôts sont consultés **avant** Maven Central, dans l'ordre d'écriture, exactement comme les `[[repositories]]` d'un projet. La résolution utilise le même Apache Ivy qu'un projet.
- Les jars obtenus, dépendances transitives comprises, sont dans le classpath à la compilation et à l'exécution, y compris avec `--effects`, `--plan`/`--help` d'un tool, `--watch` et `ONION_DAEMON=1` (le processus résident compile avec les mêmes jars).
- Les directives ne sont lues que dans le **bloc de commentaires initial** : une ligne `#!` facultative, puis des lignes vides et des commentaires, avant tout code. Une ligne `//>` à cet endroit doit être une directive bien formée, et une ligne `//> using` après du code est une erreur, pas un commentaire ignoré. Une directive mal formée indique le script, la ligne et la colonne, et arrête l'exécution avant la compilation.
- Les versions doivent être exactes : un intervalle (`[1.0,2.0)`), `latest.*`, `LATEST`, `RELEASE` ou `1.+` est refusé, de même que le même module en deux versions. C'est la règle qu'applique `[dependencies]` dans `onion.toml`, avec le même code : un script accepte donc les coordonnées qu'un projet accepte. La forme `group::artifact` de Scala n'est pas prise en charge ; écrivez le nom complet de l'artefact.
- La progression des téléchargements est affichée sur stderr.
- `onionc` lit les mêmes directives dans les fichiers qu'il compile, avec le même analyseur et le même cache (voir [le compilateur](compiler.md)), et `onionc --print-classpath` affiche le classpath obtenu.
- Le serveur de langage les lit aussi : un script autonome est validé avec les jars auxquels aboutissent ses directives (voir [le serveur de langage](language-server.md)).

**Un script n'a pas de fichier de verrouillage.** Les directives fixent chaque dépendance directe, mais les versions transitives sont celles que choisit la résolution à ce moment-là : deux machines peuvent donc exécuter le même script avec des jars transitifs différents. Si cela compte, faites-en un [projet](project-cli.md) : `[dependencies]` dans `onion.toml` et un `onion.lock` versionné.

Pour ne pas répéter la résolution des dépendances, Onion garde le classpath de chaque ensemble de directives (un hachage des dépendances triées et des dépôts dans leur ordre) dans `script-deps/`, sous le répertoire de cache d'Onion, et le réutilise tant que tous les jars qu'il liste existent. Le répertoire de cache est `$ONION_CACHE_DIR` (ou `-Donion.cache.dir`) s'il est défini, sinon `%LOCALAPPDATA%\onion\cache` sous Windows, `~/Library/Caches/onion` sous macOS et `$XDG_CACHE_HOME/onion` (`~/.cache/onion`) ailleurs. Le supprimer est toujours sans danger ; l'exécution suivante refait la résolution.

<!-- en: 634634929b -->
## Arguments du programme

Les arguments placés après le fichier source sont transmis à votre programme :

```bash
onion MyScript.on arg1 arg2 arg3
```

Accédez-y dans votre code :

```onion
class MyScript {
  public:
    static def main(args: String[]): void {
      foreach arg: String in args {
        println("Argument: " + arg)
      }
    }
}
```

<!-- en: a6d93a28d8 -->
## Point d'entrée

Le lanceur de scripts détermine le point d'entrée automatiquement :

<!-- en: 0fee08590f -->
### 1. Méthode main explicite

Si une classe a une méthode `main`, c'est le point d'entrée :

```onion
class MyProgram {
  public:
    static def main(args: String[]): void {
      println("Hello from main method")
    }
}
```

<!-- en: b2b4fb5fbc -->
### 2. Première classe avec main

Si plusieurs classes ont une méthode `main`, la première est utilisée :

```onion
class First {
  public:
    static def main(args: String[]): void {
      println("This will run")
    }
}

class Second {
  public:
    static def main(args: String[]): void {
      println("This won't run")
    }
}
```

<!-- en: 22b76fffc3 -->
### 3. Déclarations et expressions de premier niveau

Sans méthode `main` explicite, le point d'entrée est la première déclaration ou expression de premier niveau :

```onion
println("Hello, World!")

val x: Int = 10
println("x = " + x)

// These block elements execute immediately
```

<!-- en: 0d19ab4631 -->
## Exemples

<!-- en: 7625fa73c2 -->
### Script simple

**hello.on :**
```onion
println("Hello, World!")
```

Exécuter :
```bash
$ onion hello.on
Hello, World!
```

<!-- en: a9d9a864ee -->
### Avec des arguments

**greet.on :**
```onion
class Greeter {
  public:
    static def main(args: String[]): void {
      if args.length > 0 {
        println("Hello, " + args[0] + "!")
      } else {
        println("Hello, stranger!")
      }
    }
}
```

Exécuter :
```bash
$ onion greet.on Alice
Hello, Alice!

$ onion greet.on
Hello, stranger!
```

<!-- en: 76b5802a43 -->
### Calculs rapides

**calc.on :**
```onion
val a: Int = 10
val b: Int = 20
println("Sum: " + (a + b))
println("Product: " + (a * b))
```

Exécuter :
```bash
$ onion calc.on
Sum: 30
Product: 200
```

<!-- en: dbf454e581 -->
### Traitement de fichiers

**count_lines.on :**
```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

class LineCounter {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        println("Usage: onion count_lines.on <filename>")
        return
      }

      val filename: String = args[0]
      val reader: BufferedReader = new BufferedReader(
        new FileReader(filename)
      )

      var count: Int = 0
      var line: String? = null
      while (line = reader.readLine()) != null {
        count = count + 1
      }

      reader.close()
      println("Lines: " + count)
    }
}
```

Exécuter :
```bash
$ onion count_lines.on data.txt
Lines: 42
```

<!-- en: 1a2005bf4e -->
## Compilation en mémoire

La commande `onion` :

1. Compile les fichiers source en bytecode
2. Charge les classes en mémoire
3. Exécute le point d'entrée
4. Ne crée aucun fichier `.class`

C'est idéal pour :
- Des scripts rapides
- Essayer des extraits de code
- Des tâches d'automatisation
- Des programmes à usage unique

<!-- en: 18d4e59b02 -->
### La deuxième exécution ne compile pas

`onion` garde les classes compilées d'un script dans `scripts/`, sous le [répertoire de cache d'Onion](#dependencies-using-dep). Un script inchangé démarre à partir d'elles, en deux fois moins de temps environ.

- Le script est recompilé quand changent son texte, ses options, Onion, le JDK, ou un jar ou fichier de classe qu'il utilise.
- Les avertissements s'affichent à chaque exécution, avec ou sans compilation.
- Un contrat, comme une `static def` qui énonce `ensures result`, est vérifié à la compilation du script, donc pas lors d'une exécution qui réutilise les classes.
- `--verbose` et les options qui affichent quelque chose sur la compilation compilent toujours.
- `ONION_SCRIPT_CACHE=off` désactive ce mécanisme. Supprimer le répertoire est toujours sans danger.

<!-- en: 607dcb0e59 -->
## Plusieurs fichiers source

`onion` exécute un seul fichier ; ce qui suit est transmis au programme. Compilez d'abord les autres fichiers et placez leurs classes dans le classpath :

```bash
onionc -d classes Utils.on Helper.on
onion -classpath classes Main.on
```

Au-delà de quelques fichiers, créez un [projet](project-cli.md) : `onion run` les compile ensemble.

<!-- en: 660ef21289 -->
## Gestion des erreurs

<!-- en: 1e391359c0 -->
### Erreurs de compilation

```text
$ onion bad_syntax.on
bad_syntax.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "a"
    |              ~~~
1 error to fix.
```

<!-- en: fde959d9ec -->
### Erreurs d'exécution

```text
$ onion runtime_error.on
runtime_error.on:1: error: division by zero
  1 | def f(n: Int): Int = 10 / n
  (run with --stacktrace for the full JVM trace)
```

[`onion debug`](../guide/debugging.md) exécute le script et montre les variables à l'endroit de l'échec.

<!-- en: 7ef9265f9f -->
## Déboguer avec des points d'arrêt

Un éditeur peut le faire pour vous : voir [Débogage](language-server.md#debugging). Cette section utilise `jdb`.

Tout débogueur de JVM peut arrêter un script, avancer pas à pas et montrer ses variables. Démarrez le script de sorte qu'il attende un débogueur sur le port 5005 :

```bash
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005" \
  onion script.on
```

Connectez-vous ensuite depuis un autre terminal. `jdb` est fourni avec le JDK :

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at scriptMain:5
main[1] run
Breakpoint hit: "thread=main", scriptMain.total(), line=5 bci=56
main[1] locals
xs = instance of java.util.ArrayList(id=1438)
sum = 0.0
part = 1.5
main[1] next
```

- La classe est le nom du fichier suivi de `Main` : `script.on` devient `scriptMain`.
- Le code d'une lambda est dans sa propre classe, comme `scriptMain$Closure1`.
- Ne définissez pas `ONION_DAEMON` pendant le débogage.

<!-- en: 8887b6ee99 -->
## Comparaison avec onionc

| Fonction | onion | onionc |
|---------|-------|--------|
| Crée des fichiers .class | Non | Oui |
| Exécution | Immédiate | Nécessite la commande `java` |
| Usage | Scripts, tests | Production, bibliothèques |
| Vitesse | Rapide pour les petits programmes | La même après la première exécution |
| Distribution | Nécessite les sources | Peut distribuer des .class/.jar |

<!-- en: f36216fd38 -->
## Bonnes pratiques pour les scripts

<!-- en: 10122aff01 -->
### Ligne shebang (systèmes de type Unix)

Rendez les scripts exécutables :

**hello.on :**
```onion
#!/usr/bin/env onion
println("Hello from script!")
```

Donner le droit d'exécution :
```bash
chmod +x hello.on
./hello.on
```

<!-- en: 10c1c14871 -->
### Messages d'erreur

Fournissez des messages d'erreur utiles :

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length < 2 {
        println("Error: Missing arguments")
        println("Usage: onion script.on <input> <output>")
        return
      }

      // Process arguments...
    }
}
```

<!-- en: cb32a268aa -->
### Codes de sortie

Renvoyez des codes de sortie adaptés :

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        System::exit(1)  // Error
      }

      // Success
      System::exit(0)
    }
}
```

<!-- en: 53810067c8 -->
## Étapes suivantes

- [Compilateur (onionc)](compiler.md) - Compiler en fichiers de classe
- [REPL](repl.md) - Programmation interactive
- [Exemples](../examples/basic.md) - Scripts d'exemple
