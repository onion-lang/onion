<!-- en: 5688e59e83 -->
# Compiler depuis les sources

Il vous faut Git et un JDK, version 17 ou ultérieure. Rien d'autre n'est à installer.

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
./build.on build
target/standalone/dist/bin/onion run/Hello.on
```

La construction est `build.on`, un script Onion. Il est exécuté par le compilateur d'amorçage inclus dans le dépôt, `bootstrap/seed/onion-seed.jar`.

Sous Windows, lancez-le avec Java :

```powershell
java -jar bootstrap/seed/onion-seed.jar build.on build
target\standalone\dist\bin\onion.bat run\Hello.on
```

<!-- en: bd7e1c7cac -->
## Tâches

Exécutez `./build.on <task>` depuis la racine de votre copie du dépôt.

| Tâche | Ce qu'elle fait | Résultat dans `target/standalone/` |
|---|---|---|
| `build` | Construit le compilateur, la bibliothèque et les outils | `dist/onion.jar`, `dist/lib/`, `dist/bin/` |
| `test` | Exécute `test-onion`, `test-llm` et `test-scripts` | `onion-tests.xml`, `llm-tests.xml` |
| `test-onion` | Teste le compilateur, la bibliothèque et les outils | `onion-tests.xml` |
| `test-bootstrap` | Vérifie seulement que le compilateur se reproduit lui-même octet pour octet. `test-onion` inclut cette vérification |  |
| `test-llm` | Construit et teste la [batterie LLM](../batteries/llm.md) | `onion-llm.jar`, `llm-tests.xml` |
| `test-scripts` | Teste les scripts du dépôt et construit ce site |  |
| `assembly` | Réunit le compilateur et ses dépendances dans un seul JAR | `onion-assembly.jar` |
| `dist` | Assemble la distribution | `onion-dist.zip` |
| `maven` | Prépare ce qu'une version publie sur Maven Central | `maven/` |
| `release` | Exécute ensemble `test`, `assembly` et `dist` | tout ce qui précède, sauf `maven/` |
| `update-seed` | Remplace le compilateur d'amorçage par celui qui vient d'être construit | `bootstrap/seed/onion-seed.jar` |

Une construction prend environ 15 secondes. La suite de tests complète prend environ 8 minutes sur 4 cœurs.

| Option | Signification |
|---|---|
| `--language en` ou `--language ja` | Les paramètres régionaux utilisés pour les tests. Par défaut, ceux de la machine |
| `--offline` | Échoue au lieu de télécharger une dépendance manquante |
| `--with-maven` | Avec `test`, fait aussi ce que fait `maven` |
| `--version X.Y.Z` | La version qu'écrit `maven`, `0.0.0-local` par défaut |

La première construction télécharge les dépendances depuis Maven Central. `project/dependencies.lock` fixe chacune d'elles par sa somme de contrôle.

Chaque construction part des sources : il n'y a donc rien à nettoyer. Supprimez `target` pour effacer tous les résultats, y compris les dépendances téléchargées.

<!-- en: c7fed0a915 -->
## Comment fonctionne la construction

1. Le compilateur d'amorçage compile `src/main/onion`.
2. Il compile ensuite `src/main/onion-late` à l'aide de ces classes.
3. Le nouveau compilateur recompile les deux arborescences. Le résultat ne contient que ces classes.

Les deux arborescences Onion ne doivent utiliser que la syntaxe comprise par le compilateur d'amorçage. [`src/main/onion/README.md`](https://github.com/onion-lang/onion/blob/main/src/main/onion/README.md) explique cet ordre.

<!-- en: df42b71eff -->
## Utiliser le résultat

`target/standalone/dist` est une installation complète :

```bash
export PATH="$PWD/target/standalone/dist/bin:$PATH"
onion run/Hello.on           # run a script
onionc -d /tmp run/Hello.on  # compile to class files
onion repl                   # start the REPL
```

`onion-assembly.jar` fonctionne seul. `java -jar` lance le compilateur, `onionc`. Pour exécuter un script, indiquez le point d'entrée :

```bash
./build.on assembly
java -jar target/standalone/onion-assembly.jar -d /tmp run/Hello.on
java -cp target/standalone/onion-assembly.jar onion.tools.OnionCli run/Hello.on
```

<!-- en: fc4b6fa5ef -->
## Exécuter une seule suite de tests {#one-suite}

Construisez d'abord. Compilez ensuite une fois les classes auxiliaires communes, puis exécutez n'importe quel fichier de test comme un script :

```bash
./build.on build
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/HelloWorld_test.on
```

- Lancez-le depuis `src/test/onion` ; les tests repèrent le dépôt à partir de là.
- Après une modification du compilateur, relancez `./build.on build` depuis la racine.
- Pour les paramètres régionaux japonais, définissez `ONION_JAVA_OPTS=-Duser.language=ja`.
- `Db_test.on` a aussi besoin du pilote de la base de données H2. Affectez à `CLASSPATH` le fichier `h2-*.jar` de `target/standalone/dependencies`, que télécharge `./build.on test-onion`.

<!-- en: 6e1d173384 -->
## Mesures de performances

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner
```

Le rapport est écrit dans `target/readiness/benchmark-v3.json`. Pour vérifier rapidement que la mesure fonctionne, utilisez les réglages les plus petits :

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner --warmups 0 --iterations 1
```

On mesure :

- la compilation de `run/Hello.on`, `run/TodoManager.on` et `run/StatsApp.on` dans une JVM déjà chaude ;
- un nouveau processus `onion run/Hello.on`, démarrage et arrêt de la JVM compris ;
- les saisies dans une session REPL qui ne cesse de grandir ;
- la compilation conjointe des 20 fichiers de `benchmarks/fixtures/automation-project/`.

Chaque mesure est faite 25 fois, avec un délai maximal de 30 secondes. Le nouveau processus a 3 tours de chauffe et les autres 8 ; `--warmups N` les change tous. Le rapport conserve les temps bruts, la médiane et le p95, ainsi que les réglages et la machine utilisés.

Ces limites constituent le premier jalon pratique :

| Mesure | Médiane | p95 |
|---|---:|---:|
| Nouveau processus `onion Hello.on` | 1.5 s | 2.5 s |
| Compiler `Hello.on`, à chaud | 150 ms | 300 ms |
| Compiler `StatsApp.on`, à chaud | 750 ms | 1.2 s |
| Saisie suivante dans le REPL | 100 ms | 250 ms |
| Projet de 20 fichiers et d'environ 2 000 lignes | 2.0 s | 3.0 s |

Elles ne sont imposées que sur la machine de référence : Ubuntu 24.04 x86-64, Eclipse Adoptium Temurin JDK 21, deux processeurs, 4 Gio de mémoire, un tas maximal de 2 Gio et G1. Là, un résultat au-dessus d'une limite fait échouer la mesure. Ailleurs, le rapport indique `informational`.

Pour voir où une compilation passe son temps, utilisez `--profile-compile` :

```bash
target/standalone/dist/bin/onionc -d /tmp --profile-compile run/Hello.on
```

`benchmarks/runtime/Idioms.on` mesure quant à lui le code généré. Il compare la façon naturelle d'écrire quelque chose à une boucle écrite à la main ; un rapport proche de 1 signifie que la façon naturelle ne coûte rien :

```bash
target/standalone/dist/bin/onion benchmarks/runtime/Idioms.on
```

Le serveur web a ses propres scripts, pour comparer sa vitesse à celle de nginx et pour le tester des heures sous charge : voir [benchmarks/server](https://github.com/onion-lang/onion/blob/main/benchmarks/server/README.md).

[benchmarks/languages](https://github.com/onion-lang/onion/blob/main/benchmarks/languages/README.md) compare de petits programmes aux mêmes programmes en Go et en Rust.

<!-- en: b0d46fb087 -->
## Dépannage

| Message | Que faire |
|---|---|
| `run this from the root of the checkout` | Placez-vous avec `cd` dans le répertoire qui contient `build.on` |
| `Missing offline dependency` | Lancez une fois sans `--offline` |
| `HTTP 429 fetching ...` | Maven Central limite votre adresse ; réessayez plus tard |
| `Unexpected contents: ...` | Supprimez le fichier indiqué et relancez la construction |
| `UnsupportedClassVersionError` | `java -version` affiche un JDK antérieur au 17 ; sous macOS, `export JAVA_HOME=$(/usr/libexec/java_home -v 17)` |

<!-- en: ec0a5212cc -->
## Étapes suivantes

- [Guide de développement](development.md) - Contribuer à Onion
- [Architecture du compilateur](../reference/compiler-architecture.md) - Fonctionnement interne
- [Tests](development.md#testing-strategy) - Écrire des tests
