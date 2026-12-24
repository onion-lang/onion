<!-- en: 4e04d60125 -->
# CLI de projet

La commande `onion` crée, construit, exécute, teste et partage des projets. Un projet est un répertoire avec un `onion.toml`, ses sources dans `src/` et ses tests dans `tests/`. Il n'y a rien d'autre à configurer.

Un fichier seul n'a pas besoin de projet : `onion file.on` [l'exécute](script-runner.md).

<!-- en: 3513672f8c -->
## Démarrage rapide

```bash
onion new hello
cd hello
onion run
onion test
```

`onion new hello` crée :

```text
hello/
├── onion.toml
├── src/
│   └── main.on
└── tests/
    └── main_test.on
```

Ce qui est généré se trouve dans `hello/target/`, que `onion clean` supprime. Aucun dépôt Git n'est initialisé et un chemin existant n'est jamais écrasé.

Le manifeste généré :

```toml
[package]
name = "hello"
version = "0.1.0"
```

Le programme généré :

```onion
def main(): void {
  println("Hello, hello!")
}
```

Le test généré :

```onion
import { onion.test.FunSuite }

class MainSuite extends FunSuite {
public:
  def this {
    test("addition") {
      assertEquals(2 + 2, 4)
    }
  }
}

new MainSuite().run()
```

<!-- en: a7ddca3b26 -->
## Commandes

```text
onion help [<command>]
onion new [--web] <name>
onion init [--web] [<name>]
onion build [--verbose]
onion run [--verbose] [-- <arguments...>]
onion test [--verbose] [--coverage] [--report-xml <path>] [<name>...]
onion check [--format text|json|github] [--deny-warnings] [<path>...]
onion debug [--at <place>] [--trace <function>] [...] <source.on> | run | test
onion explain <code>
onion mcp [--read-only]
onion search [<word>...]
onion add [--test] <group:artifact[:version]>
onion add --path <dir>
onion add --git <url> [--tag <tag> | --rev <commit>]
onion remove <name>...
onion outdated
onion update [--major] [<name>...]
onion generate migration <Name> [<column>:<type>...]
onion generate seeds
onion db:migrate [--to <version>] [--no-dump] [--database <url>]
onion db:rollback [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:redo [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:status [--database <url>]
onion db:schema:load [--database <url>]
onion db:schema:dump [--database <url>]
onion db:seed [--database <url>]
onion db:setup [--database <url>]
onion package [--native] [-o <file>]
onion publish [--dry-run | --release]
onion clean
onion doc [-d <dir>] [<source.on>...]
onion fmt [--check] [<path>...]
onion migrate [--check] [-classpath <path>] <path>...
```

<!-- en: 2653884428 -->
### `onion help`

`onion help` liste toutes les commandes, avec une ligne pour chacune. `onion help <command>`, ou `onion <command> --help`, montre comment elle s'écrit et ce que signifient ses options :

```text
$ onion help package
Write one jar that runs with java -jar, or one native program.

Usage:
  onion package [--native] [-o <file>]

Options:
  --native             Write a program that needs no Java and starts in milliseconds (needs GraalVM)
  -o <file>            Where to write it
```

Une commande mal tapée reçoit une suggestion et se termine avec `2` :

```text
$ onion buidl
error: `buidl` is neither an onion command nor a file.
Did you mean `onion build`?
`onion help` lists the commands.
```

Ce qui suit `--` appartient au programme : `onion run -- --help` affiche l'aide du programme lui-même.

<!-- en: 1f5f4633be -->
### `onion init`

Fait du répertoire courant un projet :

```text
$ cd notes
$ onion init
Created /home/me/notes/src/main.on
Created /home/me/notes/tests/main_test.on
Created /home/me/notes/onion.toml
```

- **Le nom** est celui du répertoire, les autres caractères devenant `-`. `onion init <name>` le fixe.
- **Rien de ce qui existe n'est modifié.** `src/main.on` n'est écrit que si `src/` n'a aucun fichier `.on`, et `tests/main_test.on` que si `tests/` n'a aucun test.
- **Les fichiers `.on` hors de `src/`** sont listés, pas déplacés. Déplacez ceux qui font partie du projet.

<!-- en: 787cf7ca44 -->
### `onion new --web`

Crée à la place une application web : une API JSON typée, une page qui l'utilise et un test. Voir [Applications web](../guide/web-apps.md).

- `onion init --web` la crée dans le répertoire courant.
- La commande refuse, sans rien écrire, si `src/`, `tests/` ou `web/` existe.

<!-- en: 9b0bc14b4d -->
### Quand `onion run` échoue

Une exception que personne n'a interceptée est signalée avec son fichier, sa ligne et les appels qui y ont mené. Le code de sortie est `1` :

```text
$ onion run
src/ink.on:2: error: IllegalArgumentException: negative count: ink
  2 |   if n < 0 { throw new IllegalArgumentException("negative count: " + name) }
  called from src/main.on:2 (main)
  (onion run --verbose shows the full JVM trace)
```

`--verbose` ajoute la trace de pile de Java.

<!-- en: 60fca02759 -->
### `onion test <name>...`

N'exécute que les tests dont le nom contient l'un des textes donnés :

```text
$ onion test "adds two"
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
```

- **La recherche** porte sur le nom qu'affiche `onion test` : `<file> / <suite> / <test>`. Majuscules et minuscules sont distinctes.
- **Le chemin d'un fichier** exécute tout le fichier : `onion test math_test`.
- **Les fichiers sans suite** ne s'exécutent que si leur chemin correspond.
- **L'absence de correspondance est une erreur**, avec le code de sortie `1` : un nom mal écrit ne ressemble donc pas à un succès.
- Tous les fichiers de test sont quand même compilés. Celui qui ne se compile pas est seulement signalé, sauf si son chemin correspond.
- Un fichier qui déclare une suite est démarré pour trouver ses tests : son propre code de premier niveau s'exécute donc.

<!-- en: 3e48279e8b -->
### `onion test --report-xml`

Écrit les résultats au format JUnit XML, pour que la CI puisse montrer quels tests ont échoué :

```bash
onion test --report-xml target/test-reports/junit.xml
```

Le résumé et le code de sortie ne changent pas. Un rapport impossible à écrire est une erreur en soi.

<!-- en: d5878a8ef2 -->
### `onion test --coverage`

Montre quelles lignes de `src/` les tests ont exécutées :

```text
$ onion test --coverage
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
Line coverage: 83.3% (35 of 42 lines)
Wrote /home/me/calc/target/coverage/index.html and /home/me/calc/target/coverage/cobertura.xml
```

| Fichier | Pour |
|---|---|
| `target/coverage/index.html` | Les personnes : la part de chaque fichier, et sa source avec les lignes exécutées et celles qui ne l'ont pas été |
| `target/coverage/cobertura.xml` | La CI : le format Cobertura, que lisent GitLab, Jenkins, Azure DevOps et Codecov |

- **Seules comptent les lignes avec du code.** Une ligne vide, un commentaire ou une accolade fermante ne comptent pas.
- **Une ligne compte comme exécutée dès qu'une partie de son code l'a été.** `if a { b() } else { c() }` sur une ligne ne dit pas quelle branche s'est exécutée.
- **Avec des noms de tests,** le rapport ne couvre que ces tests. Chaque exécution remplace le rapport.
- **Non mesurés :** les tests eux-mêmes, les dépendances, les initialiseurs de champs et les programmes qu'un test lance dans un autre processus.
- Le code de sortie indique toujours seulement si les tests ont réussi.

<!-- en: 44bb7890e0 -->
### `onion check`

Trouve les erreurs et les avertissements sans rien exécuter :

```text
$ onion check
src/main.on:3:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  3 | val x: Int = "s"
    |              ~~~
Checked 12 file(s): 1 error(s), 0 warning(s)
```

- **Dans un projet,** tous les fichiers de `src/` et de `tests/` sont vérifiés. `onion build` ne compile pas les tests.
- **Avec des chemins,** ces scripts et répertoires sont vérifiés. Un fichier de projet est vérifié avec tout son projet, un script seul.
- **Votre code ne s'exécute pas,** et rien n'est écrit dans le projet. Les prédicats de contrat qu'évalue une construction ne le sont pas non plus : `onion build` peut encore signaler `E0113`. Les autres projets Onion dont celui-ci dépend par chemin ou par git font exception : ils sont construits d'abord, comme lors d'une construction.
- **Le code de sortie** est `1` en cas d'erreur. Avec `--deny-warnings`, il est aussi `1` pour un avertissement.
- **`--hook`** est destiné à un agent de programmation, après une modification : [Agents d'IA et Onion](ai-agents.md#checking-from-another-agent).

| `--format` | Pour |
|---|---|
| `text` | Les personnes. C'est la valeur par défaut |
| `json` | Les programmes : `diagnostics` contient le fichier, la position, la gravité, le code et le message de chacun |
| `github` | GitHub Actions, qui affiche chaque message sur sa ligne dans la pull request |

<!-- en: bc6826affa -->
### `onion debug`

Exécute le projet (`onion debug run`), ses tests (`onion debug test <name>`) ou un script, et indique les variables aux exceptions, aux lignes et aux fonctions. Voir [Débogage](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: 16ffc11f1b -->
### `onion explain`

Dit ce que signifie un code d'erreur ou d'avertissement, d'après la documentation de la version installée :

```text
$ onion explain E0066
`E0066` — Raw generic type not allowed

A generic type was used without type arguments. ...
```

Aucun réseau n'est nécessaire. Avec des paramètres régionaux japonais, le texte est en japonais.

<!-- en: 600cb420d4 -->
### `onion mcp`

Démarre un serveur Model Context Protocol, pour qu'un agent d'IA puisse vérifier et exécuter du code Onion et consulter des informations. Voir [Agents d'IA et Onion](ai-agents.md).

<!-- en: 996cf12e09 -->
### `onion search`

Trouve des bibliothèques Onion dans une liste publique et affiche la commande qui ajoute chacune :

```text
$ onion search claude
onion-llm - Calls Claude and reads the answer back as a typed record
  https://github.com/onion-lang/onion
  onion add org.onion-lang:onion-llm
```

- **Chaque mot doit correspondre** au nom, à la description ou à l'adresse. Majuscules et minuscules sont équivalentes. Sans mot, toute la liste est affichée.
- **Seules les bibliothèques Onion sont listées.** Pour celles de Java, cherchez sur [central.sonatype.com](https://central.sonatype.com).
- **Pour ajouter votre bibliothèque**, ouvrez une pull request qui ajoute quelques lignes à [libraries.toml](https://github.com/onion-lang/onion/blob/main/libraries.toml). Elle doit être sur Maven Central, ou dans un dépôt git avec une étiquette de version. Figurer dans la liste ne veut pas dire que le code a été relu.

<!-- en: 43cd83827d -->
### `onion add`

Ajoute une dépendance à `onion.toml` :

```text
$ onion add com.google.code.gson:gson
Resolving com.google.code.gson:gson:2.15.0
Added "com.google.code.gson:gson" = "2.15.0"
$ onion add --path ../greeter
Added greeter = { path = "../greeter" }
```

- **Sans version,** la commande prend la plus récente qui ne soit pas une préversion, dans les dépôts du projet puis sur Maven Central. `group:artifact:version` en indique une.
- **Elle vérifie d'abord.** Une bibliothèque impossible à résoudre ne change rien.
- **Une bibliothèque déjà présente** reçoit la nouvelle version, au même endroit.
- **`--test`** l'ajoute [pour les tests seulement](#test-dependencies).
- **`--path <dir>`** ajoute [un autre projet Onion](#another-project-by-path) sous son propre nom.
- **`--git <url>`** ajoute [un projet Onion d'un dépôt git](#a-project-from-git) sous son propre nom. L'étiquette de version la plus récente est prise, comme `v1.2.0` ; `--tag` et `--rev` en indiquent une.
- **Le reste du fichier ne change pas**, commentaires compris.

`onion.lock` est mis à jour par le prochain `build`, `run` ou `test`.

<!-- en: 3205442b29 -->
### `onion outdated`, `onion update`

`outdated` liste les dépendances qui ont une version plus récente. `update` prend celles qui ne devraient pas casser votre code :

```text
$ onion outdated
Library                    Now       Compatible  Newest
com.google.code.gson:gson  2.10.1    2.15.0      2.15.0
com.google.guava:guava     31.1-jre  -           33.8.0-jre
$ onion update
Changed com.google.code.gson:gson from 2.10.1 to 2.15.0
com.google.guava:guava 33.8.0-jre may break your code. To take it: onion update --major com.google.guava:guava
```

- **Compatible** signifie le même premier nombre : de 2.10 à 2.15. Avant 1.0, cela signifie les deux mêmes premiers : de 0.4.1 à 0.4.9. C'est une convention ; une bibliothèque peut ne pas la respecter, lancez donc vos tests.
- **`--major`** prend la version la plus récente, quel que soit son numéro.
- **Des noms** limitent la mise à jour : `onion update gson`. Écrivez `group:artifact` quand deux bibliothèques ont le même nom court.
- **Tout ou rien.** Si les nouvelles versions ne peuvent pas être résolues ensemble, `onion.toml` reste tel quel.
- **Une dépendance git** passe à une étiquette de version plus récente. Celles qui ont `rev` ou `path` ne sont pas touchées.
- **Les préversions sont ignorées**, sauf si vous en utilisez déjà une. Une variante reste la même : `-jre` ne devient jamais `-android`.

<!-- en: 2a9c845e1d -->
### `onion remove`

Retire des dépendances d'`onion.toml` :

```text
$ onion remove gson
Removed "com.google.code.gson:gson" = "2.15.0"
```

<!-- en: 74f9f7421d -->
### `onion generate migration`, `onion db:`

Modifient les tables d'une base de données étape par étape. Le [guide des bases de données](../guide/database.md#change-the-schema) montre comment s'en servir, et la [référence](../reference/stdlib.md#schema-migrations) ce qu'une migration peut dire.

```text
$ onion generate migration AddEmailToUsers email:string:uniq
Created db/migrate/20261223093000_add_email_to_users.on
$ onion db:migrate --database jdbc:sqlite:app.db
```

- **Le nom dit quoi écrire.** `Create<Table>`, `Add<What>To<Table>` et `Remove<What>From<Table>` utilisent les colonnes. Tout autre nom donne un `change` vide.
- **Une colonne** s'écrit `<name>:<type>`. `!` après le type interdit NULL. `:index` ou `:uniq` à la fin ajoute un index. Les types sont `string`, `text`, `integer`, `bigint`, `float`, `decimal`, `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` et `references`.
- **Le nom du fichier** est l'heure en UTC suivie du nom de la classe. La construction échoue si la classe a un autre nom.
- **La base de données** est `--database <url>`, ou à défaut `DATABASE_URL`. Les deux acceptent une adresse JDBC, `postgres://user:password@host/name`, `mysql://...`, `mariadb://...` ou `sqlite:<file>`. Son pilote doit être dans `[dependencies]`.
- `db:migrate --to <version>` avance ou recule jusqu'à une version. `--to 0` annule tout.
- `db:rollback` et `db:migrate:redo` acceptent `--steps <n>`.
- **`db/schema.on`** est écrit après chacune de ces trois commandes quand les tables ont changé. `--no-dump` n'y touche pas, pour un serveur qui n'a pas les sources. `db:schema:dump` l'écrit à tout moment.
- `db:schema:load` crée les tables de `db/schema.on` dans une base vide. `db:seed` exécute `db/seeds.on`, que crée `onion generate seeds`. `db:setup` fait les deux.
- `--verbose` ajoute à une erreur la trace de pile de Java.

<!-- en: 6ad80e04ef -->
### `onion package`

Écrit le projet sous forme d'un seul jar qui s'exécute avec Java seul, version 17 ou plus récente. Onion n'a pas besoin d'y être installé :

```text
$ onion package
Packaged /home/me/hello/target/hello-0.1.0.jar
$ java -jar target/hello-0.1.0.jar
Hello, hello!
```

- **Le fichier** est `target/<name>-<version>.jar`. `-o <file.jar>` l'écrit ailleurs, par rapport au répertoire courant.
- **Le jar contient** les classes du projet, ses dépendances résolues et la bibliothèque d'exécution d'Onion. Le compilateur n'y est pas.
- **Il démarre ce que démarre `onion run`**, le projet doit donc avoir exactement un [point d'entrée](#entrypoint-convention). Les arguments vont directement au programme : `java -jar app.jar --help`.
- **Le code de sortie** est `1` quand `main` renvoie un nombre non nul ou lève une exception. Une exception non interceptée affiche la trace de pile de Java.
- **Les mêmes entrées donnent les mêmes octets.** Les éléments du jar ont une heure et un ordre fixes.

Les jars des dépendances sont fusionnés en ce seul jar :

| Dans plusieurs jars | Ce qui se passe |
|---|---|
| `META-INF/services/*` | Les listes de fournisseurs sont réunies |
| Tout autre fichier | Le premier l'emporte, dans l'ordre du classpath |
| La signature, le manifeste ou le `module-info.class` d'un jar | Omis |

<!-- en: bfd8c085e9 -->
#### Un programme natif

`onion package --native` écrit un fichier exécutable qui n'a pas besoin de Java et démarre en quelques millisecondes :

```text
$ onion package --native
Building hello with native-image. This takes a minute or two.
Packaged /home/me/hello/target/hello
$ ./target/hello
Hello, hello!
```

Il lui faut `native-image` de [GraalVM](https://www.graalvm.org/downloads/) pour JDK 21 ou plus récent. Onion le cherche dans `GRAALVM_HOME`, puis dans `JAVA_HOME`, puis dans le `PATH`.

|  | `onion package` | `onion package --native` |
|---|---|---|
| S'exécute sur | Tout système avec Java 17 | Le système et le processeur sur lesquels il a été construit |
| Démarrage | Environ 0,1 seconde ou plus | Quelques millisecondes |
| Longs calculs | Plus rapide : la JVM optimise pendant l'exécution | Souvent plus lent |
| Convient à | Serveurs, traitements de données | Outils en ligne de commande, petits conteneurs |

**Une bibliothèque qui cherche des classes par leur nom peut échouer à l'exécution.** Beaucoup de bibliothèques apportent les listes dont `native-image` a besoin. Pour celles qui ne le font pas, voir [son guide](https://www.graalvm.org/latest/reference-manual/native-image/metadata/). La bibliothèque d'Onion, les enregistrements et JSON n'ont besoin de rien.

<!-- en: f17562d822 -->
### `onion publish`

Place une bibliothèque sur Maven Central, où chacun peut l'ajouter avec `onion add group:name`. Pour en partager une sans compte, [un dépôt git](#a-project-from-git) suffit.

**Une seule fois :**

1. Connectez-vous à [central.sonatype.com](https://central.sonatype.com) et vérifiez un espace de noms. Une connexion avec GitHub vous donne `io.github.<user>`.
2. Créez un jeton d'utilisateur sur [central.sonatype.com/usertoken](https://central.sonatype.com/usertoken). Définissez `CENTRAL_USERNAME` et `CENTRAL_PASSWORD` avec ses deux moitiés.
3. Créez une clé GPG avec `gpg --gen-key` et envoyez sa partie publique à un serveur de clés : `gpg --keyserver keyserver.ubuntu.com --send-keys <key id>`. `gpg` demande la phrase secrète ; définissez `PGP_PASSPHRASE` là où il ne le peut pas, comme en CI.
4. Dites ce qu'est la bibliothèque, dans `onion.toml`. Toutes les clés sont obligatoires :

```toml
[publish]
group = "io.github.someone"
description = "Greets people"
license = "MIT"                      # an SPDX name; "MIT OR Apache-2.0" for a choice
repository = "https://github.com/someone/greeter"
developer = "Some One"
```

**Pour chaque version :**

```text
$ onion publish --dry-run
Checked io.github.someone:greeter:1.0.0. Nothing was signed or uploaded:
  target/publish/io/github/someone/greeter/1.0.0/greeter-1.0.0.jar
  ...
$ onion publish
Uploaded io.github.someone:greeter:1.0.0 as deployment 2f6c...
Maven Central accepted io.github.someone:greeter:1.0.0. Press Publish to release it, for good: https://central.sonatype.com/publishing/deployments
```

- **Une publication est définitive.** Elle ne peut être ni modifiée ni supprimée. `onion publish` s'arrête donc avant la dernière étape, et vous appuyez sur Publish dans la page. `--release` fait aussi cette étape.
- **`--dry-run`** ne demande ni compte ni clé. `target/publish` est alors un dépôt Maven : indiquez son URL `file:` dans les [`[[repositories]]`](#repositories) d'un autre projet pour essayer la bibliothèque.
- **Ce qui est publié :** les classes, un POM avec les dépendances, les sources et les pages que crée `onion doc`. Les utilisateurs peuvent appeler par leur nom les fonctions de premier niveau de la bibliothèque.
- **Chaque fichier a besoin d'un `module`.** Sans lui, une classe pourrait entrer en conflit avec celle d'une autre bibliothèque.
- **Le programme du projet lui-même est laissé de côté :** le fichier que démarre `onion run`. La bibliothèque ne doit pas l'utiliser.
- **Les dépendances doivent être publiées aussi.** Les dépendances `path` et `git` et les versions snapshot sont refusées.

<!-- en: db99ae7e8c -->
### `onion fmt`

Range les espaces. Dans un projet, tout ce qui est dans `src/` et `tests/` est formaté :

```bash
onion fmt
```

Avec des chemins, ces fichiers et répertoires sont formatés, y compris hors d'un projet :

```bash
onion fmt scripts/
```

`--check` n'écrit rien, liste les fichiers qui changeraient et se termine avec `1` s'il y en a. Utilisez-le en CI :

```bash
onion fmt --check
```

| Ce qui change | Avant | Après |
|---|---|---|
| Une espace avant une virgule ou un point | `f(a , b)` | `f(a, b)` |
| Une espace après un signe moins | `f(- 1)` | `f(-1)` |
| Un saut de ligne manquant à la fin du fichier |  | ajouté |

Tout le reste est conservé à l'octet près :

- **L'indentation.** Une ligne peut continuer la précédente sans aucune parenthèse : les accolades ne suffisent donc pas à trouver la bonne indentation.
- **Les sauts de ligne.** Un saut de ligne peut terminer une instruction : le déplacer pourrait changer le programme.
- **Les espaces autour des parenthèses et des crochets.** Elles servent souvent à aligner des colonnes.

Avant d'écrire un fichier, la commande vérifie que le nouveau texte a les mêmes jetons et commentaires que l'ancien. Sinon, le fichier reste tel quel et un bogue est signalé.

<!-- en: c649cc5f66 -->
### `onion migrate`

Réécrit du code qu'acceptait un Onion plus ancien pour qu'il se compile aujourd'hui. Les fichiers sont modifiés sur place et chaque changement est affiché :

```bash
onion migrate scripts/
```

```text
scripts/old.on:5:3: ret -> yield
Migrated 1 of 4 file(s)
```

| Quoi | Avant | Après |
|---|---|---|
| Filtrage par motif | `select n { case 1, 2: a() else: b() }` | `n match { case 1 \| 2 => a() case _ => b() }` |
| L'objet lui-même | `self` | `this` |
| Un type fonction | `Function1[Int, Int]` | `Int -> Int` |
| La valeur finale d'un bloc `do` | `ret a + b` | `yield a + b` |
| Un entier aléatoire | `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)` |
| Le `law` d'un enregistrement | `law rt(p: Pt) { e }` | `public: static def rt(p: Pt): Boolean ensures result = e` |
| Un `example` | `example { e }` | `static def example1(): Boolean ensures result = e` |

- **Nommez ensemble les fichiers d'un même programme :** `onion migrate src/ tests/`. Migrez un par un les scripts sans rapport entre eux. Dans un répertoire, les fichiers `.on` sont recherchés.
- **`--check`** n'écrit rien, affiche ce qui changerait et se termine avec `1` si quelque chose changeait.
- **Seul le code change.** Les chaînes, les commentaires et les espaces restent tels quels. Le code dans le `#{...}` d'une chaîne est modifié aussi.
- **C'est le compilateur qui décide.** Quand un ancien mot comme `ret` ou `self` peut être un nom à vous, le fichier n'est modifié que s'il ne se compile pas tel quel et se compile ensuite.
- **Rien n'est deviné.** Ce qui ne peut être décidé est affiché avec sa ligne et l'erreur du compilateur, et le fichier reste tel quel. Le code de sortie est alors `1`. Corrigez cette erreur, ou modifiez la ligne à la main.
- **`-classpath <path>`** nomme les classes venues d'ailleurs, comme le jar d'une bibliothèque.

[Migrer vers 1.0](../migration/pre-1.0.md) explique tous les changements, y compris ceux qui n'ont pas de réécriture automatique.

<!-- en: 535f6fe38b -->
### `onion doc`

Écrit la documentation de l'API en HTML. Dans un projet, `src/` est documenté dans `target/doc` :

```bash
onion doc
```

`-d <dir>` l'écrit ailleurs. Avec des fichiers source, la commande marche aussi hors d'un projet :

```bash
onion doc -d api src/main.on src/util.on
```

Les pages montrent les commentaires `/** … */` des classes, interfaces, enregistrements, énumérations et méthodes.

<!-- en: 41bb212611 -->
### Où marchent les commandes, et codes de sortie

Les commandes de projet cherchent `onion.toml` dans le répertoire courant, puis dans chacun de ceux qui sont au-dessus. Elles marchent donc aussi depuis `src/` ou tout autre répertoire du projet.

| Code de sortie | Signification |
|---|---|
| `0` | Tout s'est bien passé |
| `1` | Le projet, le manifeste, la construction, un test ou le programme a échoué |
| `2` | La ligne de commande est incorrecte |

<!-- en: 7cea14741c -->
## Manifeste

`onion.toml` a besoin de `[package]` avec deux clés :

- `name` : une lettre, puis des lettres, des chiffres, `_` et `-`.
- `version` : une version [SemVer 2.0](https://semver.org/spec/v2.0.0.html), comme `0.1.0`.

Une clé ou une table qu'Onion ne connaît pas est une erreur : une faute de frappe ne passe donc pas inaperçue.

<!-- en: 08007a2308 -->
### `[dependencies]`

Des bibliothèques Maven, une par ligne, sous la forme `"group:artifact" = "version"` :

```toml
[package]
name = "report"
version = "0.1.0"

[dependencies]
"org.postgresql:postgresql" = "42.7.3"
"com.fasterxml.jackson.core:jackson-databind" = "2.17.0"
```

- **Mettez le nom entre guillemets,** car il contient un deux-points.
- **Les versions sont exactes.** Un intervalle (`[1.0,2.0)`), `1.+`, `LATEST`, `RELEASE` et `latest.*` sont des erreurs. Une version `-SNAPSHOT` est acceptée.
- **Les bibliothèques dont une bibliothèque a besoin** viennent avec elle, à la compilation et à l'exécution.
- **Une bibliothèque introuvable** fait échouer la construction, avec un message qui la nomme.

Un script seul écrit à la place `//> using dep "group:artifact:version"` en tête : voir [Lanceur de scripts](script-runner.md).

<!-- en: 8ac4858a26 -->
### `[test-dependencies]`

Des bibliothèques que seuls les tests utilisent, écrites comme dans `[dependencies]` :

```toml
[test-dependencies]
"com.h2database:h2" = "2.3.232"
```

`onion add --test com.h2database:h2` écrit l'entrée pour vous.

- **`onion test` et `onion check`** les utilisent pour les fichiers de `tests/`, et l'éditeur aussi.
- **`build`, `run`, `package` et `publish`** les ignorent. Elles ne sont ni téléchargées, ni placées dans le jar, ni demandées aux utilisateurs de votre bibliothèque.
- **Les versions du programme l'emportent.** Quand les deux ont besoin d'une bibliothèque, les tests s'exécutent avec la version qu'utilise le programme. La première exécution le signale quand ce n'est pas celle que vous avez écrite.
- **`onion.lock` les fixe** dans une partie à part, `[test]`. Une modification de `[dependencies]` supprime cette partie : lancez donc `onion test` avant de valider le fichier.
- Une bibliothèque dans les deux tables est une erreur. Un projet par chemin ou par git aussi : écrivez-le dans `[dependencies]`.

<!-- en: bc5451d4ac -->
### Un autre projet par son chemin

`[dependencies]` peut aussi nommer un autre projet Onion par son répertoire :

```toml
[dependencies]
greeter = { path = "../greeter" }
```

La clé est le `name` de l'`onion.toml` de ce projet. Le chemin est relatif à l'`onion.toml` du présent projet.

```onion
// greeter/src/greet.on
def shout(s: String): String = s.toUpperCase()

// app/src/main.on
println(shout("hello"))
```

- **Ce que vous pouvez utiliser :** ses classes et, par leur nom, ses fonctions de premier niveau. Les fonctions de son propre programme (le fichier que démarrerait `onion run`) sont exclues.
- **Quand il est construit :** `build`, `run`, `test` et `package` le construisent d'abord, comme le ferait `onion build` dans son répertoire. Un changement là-bas reconstruit aussi ce projet.
- **Ses propres dépendances viennent avec lui**, chemins et coordonnées Maven. L'`onion.lock` de ce projet enregistre celles de Maven. Quand deux projets demandent des versions différentes d'une bibliothèque, la plus récente est utilisée.
- **Les noms de classe doivent différer.** Une classe présente dans les deux projets est une erreur qui la nomme. Le code de premier niveau d'un fichier compte comme une classe : `util.on` dans les deux projets entre en conflit sous le nom `utilMain`. Renommez-en un, ou commencez-le par `module <name>`. Deux programmes `src/main.on` ne posent pas de problème, tant que rien d'autre n'utilise celui de la bibliothèque.
- Des projets qui dépendent les uns des autres en cercle sont une erreur.

<!-- en: 78750e408d -->
### Un projet depuis git

Un projet Onion dans un dépôt git est aussi une dépendance. Personne n'a besoin de le publier où que ce soit :

```toml
[dependencies]
greeter = { git = "https://github.com/someone/greeter", tag = "v1.0.0" }
```

```text
$ onion run
Fetching https://github.com/someone/greeter v1.0.0
Hello, app
```

Il s'utilise comme [un projet désigné par son chemin](#another-project-by-path). Pour partager ainsi une bibliothèque, poussez-la avec son `onion.toml` à la racine du dépôt et étiquetez le commit.

- **`tag` ou `rev` :** donnez l'un des deux. `rev` est un commit complet, 40 chiffres hexadécimaux. Une branche n'est pas acceptée, car elle bouge.
- **L'URL** est `https://`, `ssh://`, `git@host:path` ou `file://`. Les dépôts privés marchent avec vos propres clés ssh et votre assistant d'identification git. Un mot de passe dans l'URL est refusé.
- **`onion.lock` enregistre le commit** de chaque étiquette. Si l'étiquette est déplacée plus tard, rien ne change tant que vous ne supprimez pas `onion.lock`.
- **La commande `git` doit être installée.** Elle n'est appelée que pour un commit que cette machine n'a pas encore. Les fichiers sont conservés dans le répertoire de cache d'Onion : ils ne sont donc pas récupérés à nouveau après `onion clean`.
- **Deux bibliothèques qui demandent des versions différentes** d'une troisième sont une erreur. Ajoutez celle à utiliser à vos propres `[dependencies]` ; votre entrée l'emporte. Ce peut aussi être un `path`, pour essayer une modification à vous.
- Une bibliothèque ne peut nommer d'autres projets par leur chemin qu'à l'intérieur de son propre dépôt. Les sous-modules git ne sont pas récupérés et les liens symboliques ne sont pas suivis.

<!-- en: 60f921ed58 -->
### `[[repositories]]`

D'autres dépôts Maven. Ils sont consultés dans l'ordre d'écriture, **avant** Maven Central :

```toml
[[repositories]]
url = "https://nexus.example.com/repository/maven-public"
```

L'URL est absolue et commence par `http`, `https` ou `file`. Écrivez un `[[repositories]]` pour chacun.

<!-- en: 8794df4ab6 -->
### Où les bibliothèques sont conservées

Les bibliothèques téléchargées sont conservées dans `ivy/`, sous le répertoire de cache d'Onion, et tous les projets les utilisent. `ONION_CACHE_DIR` déplace ce répertoire. Une bibliothèque d'un dépôt `file` est utilisée là où elle se trouve.

<!-- en: 59a8163c6b -->
### `onion.lock`

Une construction écrit `onion.lock` à côté d'`onion.toml`. **Versionnez-le**, et tout le monde construira avec les mêmes bibliothèques.

- **Il enregistre** la version et le SHA-256 de chaque bibliothèque, y compris celles dont vos bibliothèques ont besoin.
- **Il est réécrit** quand vous changez une version dans `[dependencies]` ou un dépôt. Changer l'ordre des lignes ne compte pas.
- **Pour une [dépendance git](#a-project-from-git),** il contient le commit que désignait l'étiquette.
- **`onion clean` n'y touche pas.**
- **Le réseau n'est plus nécessaire** une fois qu'une construction a trouvé les bibliothèques, jusqu'à ce qu'`onion.lock` change, que le fichier d'une bibliothèque manque ou que vous lanciez `onion clean`.

La construction s'arrête quand le contenu d'un fichier n'est pas celui qu'indique `onion.lock` :

```text
error: Resolved dependencies do not match onion.lock:
different bytes for the same file:
  postgresql-42.7.3.jar
    locked 8f3a...
    found  1c90...
A published version's bytes should never change. Check the repository, or delete onion.lock
to accept what it is serving now.
```

Elle s'arrête aussi quand les versions diffèrent :

```text
error: Resolved dependencies do not match onion.lock:
not in the lock: lib-2.0.0.jar
missing: lib-1.0.0.jar
resolved versions differ from the lock:
  com.example:lib  locked 1.0.0  resolved 2.0.0
The artifacts resolved differently from the ones the lock records; no file's bytes changed.
Delete onion.lock to resolve again and record the new answer.
```

<!-- en: a698bd8575 -->
## Organisation des sources

| Fichiers | Rôle |
|---|---|
| `src/**/*.on` | Le programme. Il en faut au moins un |
| `db/migrate/`, `db/schema.on`, `db/seeds.on` | Fait aussi partie du programme : [la base de données](../guide/database.md) |
| `tests/**/*_test.on` | Les tests. Il peut n'y en avoir aucun |

Les liens symboliques ne sont pas suivis.

<!-- en: d647ebb9d6 -->
## Cache de construction

`onion build` compile le projet une fois et garde le résultat dans `target/`. `run` et `test` l'utilisent aussi :

```text
$ onion build
Built hello (1 classes)
$ onion build
Built hello (cached)
```

- **Tout est recompilé** quand une source, `onion.toml`, une bibliothèque, la version de Java ou Onion lui-même change. Vous n'avez jamais besoin d'`onion clean` pour cela.
- **Une construction qui échoue** garde les classes de la dernière qui a réussi.

<!-- en: 11ca4b4626 -->
## Convention du point d'entrée

`onion run` démarre l'unique fichier de `src/` qui est un programme :

1. `src/main.on`, quand il a une instruction au premier niveau, comme `println("hi")` ou `val n = 1`.
2. Un fichier qui déclare une fonction de premier niveau `main`.
3. Un fichier qui déclare un `tool` de premier niveau et n'a ni `main` ni instruction au premier niveau.

S'il n'y a aucun fichier de ce genre, ou plusieurs, la commande s'arrête et dit ce qu'elle a trouvé.

Les arguments après `--` vont au programme. Un [outil](../guide/tools.md) répond alors comme dans un script :

```text
$ onion run -- --help
usage: meeting-summary <notes> <out>
  ...
$ onion run -- samples/notes.md out.json --plan
plan: `summarize` would
  read    derived from notes = samples/notes.md
  write   derived from out = out.json
  ...
```

La ligne d'utilisation affiche le nom du projet.

<!-- en: 58c0e45301 -->
## Tests

<!-- en: 4448331518 -->
### Des tests nommés en Onion

Enregistrez ceci sous `tests/math_test.on` et lancez `onion test`. La bibliothèque standard contient `onion.test.FunSuite`. Aucun framework de test externe n'est nécessaire.

```onion
import { onion.test.FunSuite }

class MathSuite extends FunSuite {
public:
  def this {
    test("adds two integers") {
      assertEquals(2 + 3, 5)
    }

    test("rejects invalid input") {
      val error = intercept(IllegalArgumentException::class) {
        throw new IllegalArgumentException("negative size")
      }
      assertEquals(error.getMessage(), "negative size")
    }
  }
}

new MathSuite().run()
```

Le constructeur enregistre les cas. `run()` les exécute dans l'ordre de déclaration. Une assertion en échec n'empêche pas le cas suivant de s'exécuter. Chaque cas a son propre résultat dans le terminal et dans `--report-xml`. Le fichier partage une seule capture de la sortie, affichée une fois en cas d'échec ou avec `--verbose`.

- `assert(condition)` accepte un message facultatif. `fail(message)` échoue immédiatement.
- `assertEquals(actual, expected)` et `assertNotEquals(actual, expected)` comparent des valeurs, y compris des tableaux.
- `intercept(ExceptionType::class) { ... }` renvoie l'exception correspondante. Une autre exception, ou aucune, fait échouer le test.
- Redéfinissez `beforeAll()`, `beforeEach()`, `afterEach()` ou `afterAll()` pour la préparation et le nettoyage. Le nettoyage s'exécute même en cas d'échec.
- `evaluate()` renvoie les résultats individuels sans rien afficher. Utilisez `run()` en ligne de commande.
- Exécutez un fichier seul avec `onion tests/math_test.on`. Le premier échec est levé après l'exécution de tous les cas.
- Un échec affiche son message et la ligne de votre source. Passez `--stacktrace` à `onion` pour la trace complète de la JVM.

<!-- en: 893f229005 -->
### Tests par fichier

Un fichier de test n'a pas besoin de suite. Il réussit s'il s'exécute jusqu'au bout :

```onion
// src/main.on
def twice(n: Int): Int = n * 2

// tests/main_test.on
Assert::equals(42, twice(21))
```

Un test appelle par leur nom les classes et les fonctions de premier niveau du projet :

- Une fonction déclarée par le fichier de test l'emporte sur celle du projet.
- Quand deux fichiers du projet déclarent une fonction qui convient, l'appel est E0005.
- Les instructions de premier niveau du projet ne s'exécutent pas dans un test. Une fonction appelée qui lit un `var` de premier niveau trouve donc `0`, `false` ou `null`. Il en va de même pour un `val`, sauf si sa valeur est une constante comme `val limit = 10`.
- Un test ne voit pas les fonctions d'un autre fichier de test.

Les fichiers s'exécutent l'un après l'autre, dans l'ordre de leurs noms. L'échec de l'un n'arrête pas les autres. Ce qu'affiche un test est montré quand il échoue, ou avec `--verbose`. Un échec indique la ligne :

```text
$ onion test
test tests/summary_test.on ... FAILED

1 tests, 0 passed, 1 failed
error: tests/summary_test.on:4: AssertionError: Expected true but was false
  4 | Assert::isTrue(words.size == 4)
```

<!-- en: 47585c308f -->
## Nettoyage

`onion clean` supprime le répertoire `target/` du projet et rien d'autre :

```text
$ onion clean
Cleaned target
```

La commande refuse quand `target` est un lien symbolique.

<!-- en: de49c232a8 -->
## Compatibilité avec les scripts et le REPL

Le nom d'une commande ne compte que comme premier argument, écrit exactement. `onion build.on` exécute le script `build.on`, et `onion repl` démarre le [REPL](repl.md).

<!-- en: 281edc49a2 -->
## Pas encore disponible

Un projet ne peut pas encore faire ceci :

- plusieurs modules ou un espace de travail dans un projet ; utilisez plutôt [un chemin](#another-project-by-path)
- d'autres répertoires que `src/` et `tests/`
- ne compiler que les fichiers modifiés
- se relancer chaque fois qu'un fichier change ; un script le peut, avec `onion --watch`
- des scripts ou des hooks dans `onion.toml`

<!-- en: 1c65830e39 -->
## Étapes suivantes

- [Lanceur de scripts (onion)](script-runner.md) - Exécuter directement un seul fichier Onion
- [Compilateur (onionc)](compiler.md) - Compiler en fichiers de classe
- [REPL](repl.md) - Programmation interactive
