<!-- en: 5688e59e83 -->
# Aus dem Quellcode bauen

Sie brauchen Git und ein JDK ab Version 17. Sonst muss nichts installiert werden.

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
./build.on build
target/standalone/dist/bin/onion run/Hello.on
```

Der Build ist `build.on`, ein Onion-Skript. Ausgeführt wird es vom Seed-Compiler, der als `bootstrap/seed/onion-seed.jar` im Repository liegt.

Unter Windows starten Sie ihn über Java:

```powershell
java -jar bootstrap/seed/onion-seed.jar build.on build
target\standalone\dist\bin\onion.bat run\Hello.on
```

<!-- en: bd7e1c7cac -->
## Aufgaben

Führen Sie `./build.on <task>` im Wurzelverzeichnis des Repositorys aus.

| Aufgabe | Was sie tut | Ergebnis in `target/standalone/` |
|---|---|---|
| `build` | Baut den Compiler, die Bibliothek und die Werkzeuge | `dist/onion.jar`, `dist/lib/`, `dist/bin/` |
| `test` | Führt `test-onion`, `test-llm` und `test-scripts` aus | `onion-tests.xml`, `llm-tests.xml` |
| `test-onion` | Testet den Compiler, die Bibliothek und die Werkzeuge | `onion-tests.xml` |
| `test-bootstrap` | Prüft nur, ob der Compiler sich selbst Byte für Byte reproduziert. In `test-onion` enthalten |  |
| `test-llm` | Baut und testet die [LLM-Batterie](../batteries/llm.md) | `onion-llm.jar`, `llm-tests.xml` |
| `test-scripts` | Testet die Skripte des Repositorys und baut diese Website |  |
| `assembly` | Packt den Compiler und seine Abhängigkeiten in ein einziges JAR | `onion-assembly.jar` |
| `dist` | Packt die Distribution | `onion-dist.zip` |
| `maven` | Stellt zusammen, was ein Release auf Maven Central veröffentlicht | `maven/` |
| `release` | Führt `test`, `assembly` und `dist` zusammen aus | alles Obige außer `maven/` |
| `update-seed` | Ersetzt den Seed durch den gerade gebauten Compiler | `bootstrap/seed/onion-seed.jar` |

Ein Build dauert etwa 15 Sekunden. Alle Tests dauern auf 4 Kernen etwa 8 Minuten.

| Option | Bedeutung |
|---|---|
| `--language en` oder `--language ja` | Die Spracheinstellung, mit der die Tests laufen. Standard ist die des Rechners |
| `--offline` | Bricht ab, statt eine fehlende Abhängigkeit herunterzuladen |
| `--with-maven` | Erledigt zusammen mit `test` auch, was `maven` tut |
| `--version X.Y.Z` | Die Version, die `maven` schreibt, standardmäßig `0.0.0-local` |

Der erste Build lädt die Abhängigkeiten von Maven Central herunter. `project/dependencies.lock` legt jede davon per Prüfsumme fest.

Jeder Build beginnt beim Quellcode, es gibt also nichts aufzuräumen. Löschen Sie `target`, um alle Ergebnisse samt den heruntergeladenen Abhängigkeiten zu entfernen.

<!-- en: c7fed0a915 -->
## So funktioniert der Build

1. Der Seed kompiliert `src/main/onion`.
2. Der Seed kompiliert `src/main/onion-late` gegen diese Klassen.
3. Der neue Compiler kompiliert beide Quellbäume noch einmal. Das Ergebnis enthält nur diese Klassen.

Beide Onion-Quellbäume dürfen nur Syntax verwenden, die der Seed versteht. [`src/main/onion/README.md`](https://github.com/onion-lang/onion/blob/main/src/main/onion/README.md) erklärt die Reihenfolge.

<!-- en: df42b71eff -->
## Das Ergebnis verwenden

`target/standalone/dist` ist eine vollständige Installation:

```bash
export PATH="$PWD/target/standalone/dist/bin:$PATH"
onion run/Hello.on           # run a script
onionc -d /tmp run/Hello.on  # compile to class files
onion repl                   # start the REPL
```

`onion-assembly.jar` läuft für sich allein. `java -jar` startet den Compiler `onionc`. Um ein Skript auszuführen, geben Sie den Einstiegspunkt an:

```bash
./build.on assembly
java -jar target/standalone/onion-assembly.jar -d /tmp run/Hello.on
java -cp target/standalone/onion-assembly.jar onion.tools.OnionCli run/Hello.on
```

<!-- en: fc4b6fa5ef -->
## Eine einzelne Testsuite ausführen {#one-suite}

Bauen Sie zuerst. Kompilieren Sie dann einmal die gemeinsamen Testhilfen und führen Sie eine beliebige Testdatei als Skript aus:

```bash
./build.on build
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/HelloWorld_test.on
```

- Führen Sie sie in `src/test/onion` aus; von dort aus finden die Tests das Repository.
- Führen Sie nach einer Änderung am Compiler im Wurzelverzeichnis erneut `./build.on build` aus.
- Für die japanische Spracheinstellung setzen Sie `ONION_JAVA_OPTS=-Duser.language=ja`.
- `Db_test.on` braucht außerdem den Treiber der H2-Datenbank. Setzen Sie `CLASSPATH` auf die Datei `h2-*.jar` in `target/standalone/dependencies`, die `./build.on test-onion` herunterlädt.

<!-- en: 6e1d173384 -->
## Benchmarks

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner
```

Der Bericht landet in `target/readiness/benchmark-v3.json`. Um nur schnell zu prüfen, ob der Benchmark läuft, verwenden Sie die kleinsten Einstellungen:

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner --warmups 0 --iterations 1
```

Gemessen werden:

- das Kompilieren von `run/Hello.on`, `run/TodoManager.on` und `run/StatsApp.on` in einer warmgelaufenen JVM;
- ein frischer Prozess `onion run/Hello.on` samt Start und Ende der JVM;
- Eingaben in eine REPL-Sitzung, die immer weiter wächst;
- das gemeinsame Kompilieren der 20 Dateien unter `benchmarks/fixtures/automation-project/`.

Jede Messung läuft 25-mal mit einem Zeitlimit von 30 Sekunden. Der frische Prozess hat 3 Aufwärmläufe, die anderen haben 8; `--warmups N` ändert alle. Der Bericht enthält die Rohzeiten, den Median und p95 sowie die Einstellungen und den Rechner der Messung.

Diese Grenzwerte sind der erste praktische Meilenstein:

| Messung | Median | p95 |
|---|---:|---:|
| Frischer Prozess `onion Hello.on` | 1.5 s | 2.5 s |
| `Hello.on` kompilieren, warm | 150 ms | 300 ms |
| `StatsApp.on` kompilieren, warm | 750 ms | 1.2 s |
| Nächste REPL-Eingabe | 100 ms | 250 ms |
| Projekt mit 20 Dateien und etwa 2.000 Zeilen | 2.0 s | 3.0 s |

Sie gelten nur auf dem Referenzrechner: Ubuntu 24.04 x86-64, Eclipse Adoptium Temurin JDK 21, zwei Prozessoren, 4 GiB Speicher, höchstens 2 GiB Heap und G1. Dort lässt ein Ergebnis über einem Grenzwert den Benchmark scheitern. Anderswo steht im Bericht `informational`.

Um zu sehen, wofür eine Kompilierung ihre Zeit braucht, verwenden Sie `--profile-compile`:

```bash
target/standalone/dist/bin/onionc -d /tmp --profile-compile run/Hello.on
```

`benchmarks/runtime/Idioms.on` misst dagegen den erzeugten Code. Es vergleicht die natürliche Schreibweise mit einer handgeschriebenen Schleife; ein Verhältnis nahe 1 bedeutet, dass die natürliche Schreibweise nichts kostet:

```bash
target/standalone/dist/bin/onion benchmarks/runtime/Idioms.on
```

Der Webserver hat eigene Skripte, für den Vergleich seiner Geschwindigkeit mit nginx und für stundenlange Last: siehe [benchmarks/server](https://github.com/onion-lang/onion/blob/main/benchmarks/server/README.md).

[benchmarks/languages](https://github.com/onion-lang/onion/blob/main/benchmarks/languages/README.md) vergleicht kleine Programme mit den gleichen in Go und Rust.

<!-- en: b0d46fb087 -->
## Fehlerbehebung

| Meldung | Was zu tun ist |
|---|---|
| `run this from the root of the checkout` | Wechseln Sie mit `cd` in das Verzeichnis, in dem `build.on` liegt |
| `Missing offline dependency` | Führen Sie den Befehl einmal ohne `--offline` aus |
| `HTTP 429 fetching ...` | Maven Central begrenzt Ihre Adresse; versuchen Sie es später noch einmal |
| `Unexpected contents: ...` | Löschen Sie die genannte Datei und bauen Sie erneut |
| `UnsupportedClassVersionError` | `java -version` zeigt ein JDK vor Version 17; unter macOS hilft `export JAVA_HOME=$(/usr/libexec/java_home -v 17)` |

<!-- en: ec0a5212cc -->
## Nächste Schritte

- [Entwicklungsleitfaden](development.md) - Zu Onion beitragen
- [Aufbau des Compilers](../reference/compiler-architecture.md) - Das Innere
- [Testen](development.md#testing-strategy) - Tests schreiben
