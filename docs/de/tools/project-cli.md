<!-- en: 4e04d60125 -->
# Projekt-CLI

Der Befehl `onion` legt Projekte an, baut sie, führt sie aus, testet sie und teilt sie. Ein Projekt ist ein Verzeichnis mit einer `onion.toml`, den Quelldateien in `src/` und den Tests in `tests/`. Mehr gibt es nicht einzurichten.

Eine einzelne Datei braucht kein Projekt: `onion file.on` [führt sie aus](script-runner.md).

<!-- en: 3513672f8c -->
## Schnellstart

```bash
onion new hello
cd hello
onion run
onion test
```

`onion new hello` legt an:

```text
hello/
├── onion.toml
├── src/
│   └── main.on
└── tests/
    └── main_test.on
```

Erzeugtes liegt in `hello/target/`, das `onion clean` entfernt. Es wird kein Git-Repository angelegt, und ein vorhandener Pfad wird nie überschrieben.

Das erzeugte Manifest:

```toml
[package]
name = "hello"
version = "0.1.0"
```

Das erzeugte Programm:

```onion
def main(): void {
  println("Hello, hello!")
}
```

Der erzeugte Test:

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
## Befehle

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

`onion help` listet alle Befehle mit je einer Zeile auf. `onion help <command>` oder `onion <command> --help` zeigt, wie man ihn schreibt und was seine Optionen bedeuten:

```text
$ onion help package
Write one jar that runs with java -jar, or one native program.

Usage:
  onion package [--native] [-o <file>]

Options:
  --native             Write a program that needs no Java and starts in milliseconds (needs GraalVM)
  -o <file>            Where to write it
```

Bei einem vertippten Befehl gibt es einen Vorschlag, und der Exit-Code ist `2`:

```text
$ onion buidl
error: `buidl` is neither an onion command nor a file.
Did you mean `onion build`?
`onion help` lists the commands.
```

Was nach `--` steht, gehört dem Programm: `onion run -- --help` zeigt die Hilfe des Programms selbst.

<!-- en: 1f5f4633be -->
### `onion init`

Macht das aktuelle Verzeichnis zu einem Projekt:

```text
$ cd notes
$ onion init
Created /home/me/notes/src/main.on
Created /home/me/notes/tests/main_test.on
Created /home/me/notes/onion.toml
```

- **Der Name** ist der des Verzeichnisses, andere Zeichen werden zu `-`. `onion init <name>` legt ihn fest.
- **Vorhandenes wird nicht geändert.** `src/main.on` wird nur geschrieben, wenn `src/` keine `.on`-Datei hat, und `tests/main_test.on` nur, wenn `tests/` keinen Test hat.
- **`.on`-Dateien außerhalb von `src/`** werden aufgelistet, nicht verschoben. Verschieben Sie die, die zum Projekt gehören.

<!-- en: 787cf7ca44 -->
### `onion new --web`

Legt stattdessen eine Web-App an: eine typisierte JSON-API, eine Seite, die sie verwendet, und einen Test. Siehe [Web-Apps](../guide/web-apps.md).

- `onion init --web` legt sie im aktuellen Verzeichnis an.
- Der Befehl weigert sich, ohne etwas zu schreiben, wenn `src/`, `tests/` oder `web/` vorhanden ist.

<!-- en: 9b0bc14b4d -->
### Wenn `onion run` fehlschlägt

Eine Ausnahme, die niemand abgefangen hat, wird mit Datei, Zeile und den Aufrufen gemeldet, die dorthin geführt haben. Der Exit-Code ist `1`:

```text
$ onion run
src/ink.on:2: error: IllegalArgumentException: negative count: ink
  2 |   if n < 0 { throw new IllegalArgumentException("negative count: " + name) }
  called from src/main.on:2 (main)
  (onion run --verbose shows the full JVM trace)
```

`--verbose` fügt den Java-Stacktrace hinzu.

<!-- en: 60fca02759 -->
### `onion test <name>...`

Führt nur die Tests aus, deren Name einen der angegebenen Texte enthält:

```text
$ onion test "adds two"
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
```

- **Durchsucht** wird der Name, den `onion test` ausgibt: `<file> / <suite> / <test>`. Groß- und Kleinschreibung zählt.
- **Der Pfad einer Datei** führt die ganze Datei aus: `onion test math_test`.
- **Dateien ohne Suite** laufen nur, wenn ihr Pfad passt.
- **Kein Treffer ist ein Fehler** mit Exit-Code `1`, ein falsch geschriebener Name sieht also nicht nach Erfolg aus.
- Trotzdem wird jede Testdatei übersetzt. Eine, die sich nicht übersetzen lässt, wird nur erwähnt, außer ihr Pfad passt.
- Eine Datei, die eine Suite deklariert, wird gestartet, um ihre Tests zu finden, ihr eigener Code auf oberster Ebene läuft also.

<!-- en: 3e48279e8b -->
### `onion test --report-xml`

Schreibt die Ergebnisse als JUnit-XML, damit die CI zeigen kann, welche Tests fehlgeschlagen sind:

```bash
onion test --report-xml target/test-reports/junit.xml
```

Zusammenfassung und Exit-Code bleiben gleich. Ein Bericht, der sich nicht schreiben lässt, ist ein eigener Fehler.

<!-- en: d5878a8ef2 -->
### `onion test --coverage`

Zeigt, welche Zeilen von `src/` die Tests ausgeführt haben:

```text
$ onion test --coverage
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
Line coverage: 83.3% (35 of 42 lines)
Wrote /home/me/calc/target/coverage/index.html and /home/me/calc/target/coverage/cobertura.xml
```

| Datei | Für |
|---|---|
| `target/coverage/index.html` | Menschen: der Anteil jeder Datei und ihr Quelltext mit den ausgeführten und den nicht ausgeführten Zeilen |
| `target/coverage/cobertura.xml` | CI: das Cobertura-Format, das GitLab, Jenkins, Azure DevOps und Codecov lesen |

- **Nur Zeilen mit Code zählen.** Eine leere Zeile, ein Kommentar oder eine schließende Klammer zählt nicht.
- **Eine Zeile gilt als ausgeführt, sobald irgendein Teil ihres Codes lief.** `if a { b() } else { c() }` in einer Zeile sagt nicht, welcher Zweig lief.
- **Mit Testnamen** umfasst der Bericht nur diese Tests. Jeder Lauf ersetzt den Bericht.
- **Nicht gemessen** werden die Tests selbst, Abhängigkeiten, Feldinitialisierungen und Programme, die ein Test als eigenen Prozess startet.
- Der Exit-Code sagt weiterhin nur, ob die Tests bestanden wurden.

<!-- en: 44bb7890e0 -->
### `onion check`

Findet Fehler und Warnungen, ohne etwas auszuführen:

```text
$ onion check
src/main.on:3:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  3 | val x: Int = "s"
    |              ~~~
Checked 12 file(s): 1 error(s), 0 warning(s)
```

- **In einem Projekt** wird jede Datei in `src/` und `tests/` geprüft. `onion build` übersetzt die Tests nicht.
- **Mit Pfaden** werden diese Skripte und Verzeichnisse geprüft. Eine Datei eines Projekts wird mit dem ganzen Projekt geprüft, ein Skript für sich.
- **Ihr Code läuft nicht,** und in das Projekt wird nichts geschrieben. Auch Vertragsprädikate, die ein Build auswertet, werden nicht ausgewertet: `onion build` kann also noch `E0113` melden. Ausgenommen sind andere Onion-Projekte, von denen es per Pfad oder git abhängt: Sie werden wie bei einem Build zuerst gebaut.
- **Der Exit-Code** ist `1`, wenn es einen Fehler gibt. Mit `--deny-warnings` ist er auch bei einer Warnung `1`.
- **`--hook`** ist für einen Programmieragenten nach einer Änderung gedacht: [KI-Agenten und Onion](ai-agents.md#checking-from-another-agent).

| `--format` | Für |
|---|---|
| `text` | Menschen. Das ist der Standard |
| `json` | Programme: `diagnostics` enthält Datei, Position, Schweregrad, Code und Meldung jedes Eintrags |
| `github` | GitHub Actions, das jede Meldung an ihrer Zeile im Pull Request zeigt |

<!-- en: bc6826affa -->
### `onion debug`

Führt das Projekt (`onion debug run`), seine Tests (`onion debug test <name>`) oder ein Skript aus und meldet die Variablen bei Ausnahmen, an Zeilen und in Funktionen. Siehe [Debuggen](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: 16ffc11f1b -->
### `onion explain`

Sagt, was ein Fehler- oder Warnungscode bedeutet, aus der Dokumentation der installierten Version:

```text
$ onion explain E0066
`E0066` — Raw generic type not allowed

A generic type was used without type arguments. ...
```

Ein Netzwerk ist nicht nötig. Bei japanischer Locale ist der Text japanisch.

<!-- en: 600cb420d4 -->
### `onion mcp`

Startet einen Model-Context-Protocol-Server, damit ein KI-Agent Onion-Code prüfen, ausführen und Informationen nachschlagen kann. Siehe [KI-Agenten und Onion](ai-agents.md).

<!-- en: 996cf12e09 -->
### `onion search`

Findet Onion-Bibliotheken in einer öffentlichen Liste und gibt für jede den Befehl zum Hinzufügen aus:

```text
$ onion search claude
onion-llm - Calls Claude and reads the answer back as a typed record
  https://github.com/onion-lang/onion
  onion add org.onion-lang:onion-llm
```

- **Jedes Wort muss** im Namen, in der Beschreibung oder in der Adresse **vorkommen.** Groß- und Kleinschreibung ist egal. Ohne Wort wird die ganze Liste ausgegeben.
- **Nur Onion-Bibliotheken sind aufgeführt.** Java-Bibliotheken suchen Sie auf [central.sonatype.com](https://central.sonatype.com).
- **Um Ihre Bibliothek aufzunehmen**, öffnen Sie einen Pull Request, der [libraries.toml](https://github.com/onion-lang/onion/blob/main/libraries.toml) um ein paar Zeilen ergänzt. Sie muss auf Maven Central liegen oder in einem git-Repository mit einem Versions-Tag. Ein Eintrag bedeutet nicht, dass der Code geprüft wurde.

<!-- en: 43cd83827d -->
### `onion add`

Fügt `onion.toml` eine Abhängigkeit hinzu:

```text
$ onion add com.google.code.gson:gson
Resolving com.google.code.gson:gson:2.15.0
Added "com.google.code.gson:gson" = "2.15.0"
$ onion add --path ../greeter
Added greeter = { path = "../greeter" }
```

- **Ohne Version** wird die neueste genommen, die keine Vorabversion ist, aus den Repositorys des Projekts und danach aus Maven Central. `group:artifact:version` nennt eine.
- **Zuerst wird geprüft.** Eine Bibliothek, die sich nicht auflösen lässt, ändert nichts.
- **Eine schon vorhandene Bibliothek** bekommt an derselben Stelle die neue Version.
- **`--test`** fügt sie [nur für die Tests](#test-dependencies) hinzu.
- **`--path <dir>`** fügt [ein anderes Onion-Projekt](#another-project-by-path) unter seinem eigenen Namen hinzu.
- **`--git <url>`** fügt [ein Onion-Projekt aus einem git-Repository](#a-project-from-git) unter seinem eigenen Namen hinzu. Genommen wird das neueste Versions-Tag, etwa `v1.2.0`; `--tag` und `--rev` nennen eines.
- **Der Rest der Datei bleibt, wie er ist**, Kommentare eingeschlossen.

`onion.lock` wird beim nächsten `build`, `run` oder `test` aktualisiert.

<!-- en: 3205442b29 -->
### `onion outdated`, `onion update`

`outdated` listet die Abhängigkeiten auf, für die es eine neuere Version gibt. `update` nimmt die, die Ihren Code nicht brechen sollten:

```text
$ onion outdated
Library                    Now       Compatible  Newest
com.google.code.gson:gson  2.10.1    2.15.0      2.15.0
com.google.guava:guava     31.1-jre  -           33.8.0-jre
$ onion update
Changed com.google.code.gson:gson from 2.10.1 to 2.15.0
com.google.guava:guava 33.8.0-jre may break your code. To take it: onion update --major com.google.guava:guava
```

- **Kompatibel (Compatible)** heißt: gleiche erste Zahl, also 2.10 zu 2.15. Vor 1.0 heißt es: gleiche erste zwei Zahlen, also 0.4.1 zu 0.4.9. Das ist eine Konvention, an die sich nicht jede Bibliothek hält; führen Sie also Ihre Tests aus.
- **`--major`** nimmt die neueste Version, egal welche Nummer sie hat.
- **Namen** begrenzen die Aktualisierung: `onion update gson`. Schreiben Sie `group:artifact`, wenn zwei Bibliotheken denselben Kurznamen haben.
- **Alles oder nichts.** Lassen sich die neuen Versionen nicht zusammen auflösen, bleibt `onion.toml`, wie sie war.
- **Eine git-Abhängigkeit** wechselt zu einem neueren Versions-Tag. Eine mit `rev` oder `path` bleibt unberührt.
- **Vorabversionen werden übersprungen**, außer Sie verwenden schon eine. Eine Variante bleibt dieselbe: Aus `-jre` wird nie `-android`.

<!-- en: 2a9c845e1d -->
### `onion remove`

Nimmt Abhängigkeiten aus `onion.toml` heraus:

```text
$ onion remove gson
Removed "com.google.code.gson:gson" = "2.15.0"
```

<!-- en: 74f9f7421d -->
### `onion generate migration`, `onion db:`

Ändern die Tabellen einer Datenbank Schritt für Schritt. Der [Datenbank-Leitfaden](../guide/database.md#change-the-schema) zeigt die Verwendung, die [Referenz](../reference/stdlib.md#schema-migrations), was eine Migration sagen kann.

```text
$ onion generate migration AddEmailToUsers email:string:uniq
Created db/migrate/20261223093000_add_email_to_users.on
$ onion db:migrate --database jdbc:sqlite:app.db
```

- **Der Name sagt, was geschrieben wird.** `Create<Table>`, `Add<What>To<Table>` und `Remove<What>From<Table>` verwenden die Spalten. Jeder andere Name ergibt ein leeres `change`.
- **Eine Spalte** ist `<name>:<type>`. `!` nach dem Typ verbietet NULL. `:index` oder `:uniq` am Ende fügt einen Index hinzu. Die Typen sind `string`, `text`, `integer`, `bigint`, `float`, `decimal`, `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` und `references`.
- **Der Dateiname** besteht aus der Zeit in UTC und dem Namen der Klasse. Ein Build schlägt fehl, wenn die Klasse anders heißt.
- **Die Datenbank** ist `--database <url>`, sonst `DATABASE_URL`. Beide nehmen eine JDBC-Adresse, `postgres://user:password@host/name`, `mysql://...`, `mariadb://...` oder `sqlite:<file>`. Ihr Treiber muss in `[dependencies]` stehen.
- `db:migrate --to <version>` geht vor oder zurück zu einer Version. `--to 0` nimmt alles zurück.
- `db:rollback` und `db:migrate:redo` nehmen `--steps <n>`.
- **`db/schema.on`** wird nach jedem dieser drei Befehle geschrieben, wenn sich die Tabellen geändert haben. `--no-dump` lässt sie in Ruhe, für einen Server ohne Quellverzeichnis. `db:schema:dump` schreibt sie jederzeit.
- `db:schema:load` legt die Tabellen aus `db/schema.on` in einer leeren Datenbank an. `db:seed` führt `db/seeds.on` aus, das `onion generate seeds` anlegt. `db:setup` tut beides.
- `--verbose` fügt einem Fehler den Java-Stacktrace hinzu.

<!-- en: 6ad80e04ef -->
### `onion package`

Schreibt das Projekt als ein einziges Jar, das allein mit Java ab Version 17 läuft. Onion muss dort nicht installiert sein:

```text
$ onion package
Packaged /home/me/hello/target/hello-0.1.0.jar
$ java -jar target/hello-0.1.0.jar
Hello, hello!
```

- **Die Datei** ist `target/<name>-<version>.jar`. `-o <file.jar>` schreibt sie woandershin, relativ zum aktuellen Verzeichnis.
- **Das Jar enthält** die Klassen des Projekts, seine aufgelösten Abhängigkeiten und die Laufzeitbibliothek von Onion. Der Compiler ist nicht dabei.
- **Es startet, was `onion run` startet**, das Projekt braucht also genau einen [Einstiegspunkt](#entrypoint-convention). Argumente gehen direkt an das Programm: `java -jar app.jar --help`.
- **Der Exit-Code** ist `1`, wenn `main` eine Zahl ungleich null zurückgibt oder eine Ausnahme wirft. Eine nicht abgefangene Ausnahme gibt den Java-Stacktrace aus.
- **Gleiche Eingaben ergeben gleiche Bytes.** Die Einträge haben eine feste Zeit und Reihenfolge.

Die Jars der Abhängigkeiten werden zu dem einen Jar zusammengeführt:

| In mehr als einem Jar | Was geschieht |
|---|---|
| `META-INF/services/*` | Die Anbieterlisten werden zusammengefügt |
| Jede andere Datei | Die erste gewinnt, in der Reihenfolge des Klassenpfads |
| Signatur, Manifest oder `module-info.class` eines Jars | Wird weggelassen |

<!-- en: bfd8c085e9 -->
#### Ein natives Programm

`onion package --native` schreibt eine ausführbare Datei, die kein Java braucht und in Millisekunden startet:

```text
$ onion package --native
Building hello with native-image. This takes a minute or two.
Packaged /home/me/hello/target/hello
$ ./target/hello
Hello, hello!
```

Nötig ist `native-image` aus [GraalVM](https://www.graalvm.org/downloads/) für JDK 21 oder neuer. Onion sucht in `GRAALVM_HOME`, dann in `JAVA_HOME`, dann im `PATH`.

|  | `onion package` | `onion package --native` |
|---|---|---|
| Läuft auf | Jedem System mit Java 17 | Dem System und Prozessor, auf dem es gebaut wurde |
| Start | Etwa 0,1 Sekunden oder mehr | Einige Millisekunden |
| Lange Berechnungen | Schneller: Die JVM optimiert während des Laufs | Oft langsamer |
| Gut für | Server, Datenverarbeitung | Befehlszeilenwerkzeuge, kleine Container |

**Eine Bibliothek, die Klassen nach Namen sucht, kann zur Laufzeit scheitern.** Viele Bibliotheken bringen die Listen mit, die `native-image` braucht. Für andere siehe [dessen Anleitung](https://www.graalvm.org/latest/reference-manual/native-image/metadata/). Die Bibliothek von Onion, Records und JSON brauchen nichts.

<!-- en: f17562d822 -->
### `onion publish`

Stellt eine Bibliothek auf Maven Central, wo jeder sie mit `onion add group:name` hinzufügen kann. Um eine ohne Konto zu teilen, genügt [ein git-Repository](#a-project-from-git).

**Einmalig:**

1. Melden Sie sich bei [central.sonatype.com](https://central.sonatype.com) an und verifizieren Sie einen Namespace. Mit einer Anmeldung über GitHub bekommen Sie `io.github.<user>`.
2. Erstellen Sie unter [central.sonatype.com/usertoken](https://central.sonatype.com/usertoken) ein Benutzertoken. Setzen Sie `CENTRAL_USERNAME` und `CENTRAL_PASSWORD` auf seine beiden Hälften.
3. Erzeugen Sie mit `gpg --gen-key` einen GPG-Schlüssel und senden Sie den öffentlichen Teil an einen Schlüsselserver: `gpg --keyserver keyserver.ubuntu.com --send-keys <key id>`. `gpg` fragt nach der Passphrase; setzen Sie `PGP_PASSPHRASE`, wo es das nicht kann, etwa in der CI.
4. Beschreiben Sie die Bibliothek in `onion.toml`. Jeder Schlüssel ist erforderlich:

```toml
[publish]
group = "io.github.someone"
description = "Greets people"
license = "MIT"                      # an SPDX name; "MIT OR Apache-2.0" for a choice
repository = "https://github.com/someone/greeter"
developer = "Some One"
```

**Für jede Version:**

```text
$ onion publish --dry-run
Checked io.github.someone:greeter:1.0.0. Nothing was signed or uploaded:
  target/publish/io/github/someone/greeter/1.0.0/greeter-1.0.0.jar
  ...
$ onion publish
Uploaded io.github.someone:greeter:1.0.0 as deployment 2f6c...
Maven Central accepted io.github.someone:greeter:1.0.0. Press Publish to release it, for good: https://central.sonatype.com/publishing/deployments
```

- **Eine Veröffentlichung ist endgültig.** Sie lässt sich weder ändern noch löschen. Deshalb hält `onion publish` vor dem letzten Schritt an, und Sie drücken auf der Seite Publish. `--release` erledigt auch das.
- **`--dry-run`** braucht weder Konto noch Schlüssel. `target/publish` ist dann ein Maven-Repository: Tragen Sie dessen `file:`-URL in die [`[[repositories]]`](#repositories) eines anderen Projekts ein, um die Bibliothek auszuprobieren.
- **Veröffentlicht werden** die Klassen, ein POM mit den Abhängigkeiten, die Quelldateien und die Seiten, die `onion doc` erzeugt. Anwender können die Funktionen der obersten Ebene der Bibliothek mit ihrem Namen aufrufen.
- **Jede Datei braucht ein `module`.** Ohne es könnte eine Klasse mit der einer anderen Bibliothek kollidieren.
- **Das eigene Programm des Projekts bleibt draußen:** die Datei, die `onion run` startet. Die Bibliothek darf sie nicht verwenden.
- **Auch die Abhängigkeiten müssen veröffentlicht sein.** `path`- und `git`-Abhängigkeiten und Snapshots werden abgelehnt.

<!-- en: db99ae7e8c -->
### `onion fmt`

Räumt Leerraum auf. In einem Projekt wird alles in `src/` und `tests/` formatiert:

```bash
onion fmt
```

Mit Pfaden werden diese Dateien und Verzeichnisse formatiert, auch außerhalb eines Projekts:

```bash
onion fmt scripts/
```

`--check` schreibt nichts, listet die Dateien auf, die sich ändern würden, und endet mit `1`, wenn es welche gibt. Verwenden Sie es in der CI:

```bash
onion fmt --check
```

| Geändert wird | Vorher | Nachher |
|---|---|---|
| Ein Leerzeichen vor einem Komma oder Punkt | `f(a , b)` | `f(a, b)` |
| Ein Leerzeichen nach einem Minuszeichen | `f(- 1)` | `f(-1)` |
| Ein fehlender Zeilenumbruch am Dateiende |  | ergänzt |

Alles andere bleibt Byte für Byte gleich:

- **Einrückung.** Eine Zeile kann die vorige ohne Klammer fortsetzen, die richtige Einrückung lässt sich an den geschweiften Klammern also nicht ablesen.
- **Zeilenumbrüche.** Ein Zeilenumbruch kann eine Anweisung beenden; ihn zu verschieben könnte das Programm ändern.
- **Leerzeichen um Klammern.** Sie richten oft Spalten aus.

Bevor eine Datei geschrieben wird, prüft der Befehl, dass der neue Text dieselben Tokens und Kommentare hat wie der alte. Wenn nicht, bleibt die Datei, wie sie war, und der Befehl meldet einen Bug.

<!-- en: c649cc5f66 -->
### `onion migrate`

Schreibt Code, den ein älteres Onion annahm, so um, dass er sich heute übersetzen lässt. Die Dateien werden direkt geändert, und jede Änderung wird ausgegeben:

```bash
onion migrate scripts/
```

```text
scripts/old.on:5:3: ret -> yield
Migrated 1 of 4 file(s)
```

| Was | Vorher | Nachher |
|---|---|---|
| Musterabgleich | `select n { case 1, 2: a() else: b() }` | `n match { case 1 \| 2 => a() case _ => b() }` |
| Das Objekt selbst | `self` | `this` |
| Ein Funktionstyp | `Function1[Int, Int]` | `Int -> Int` |
| Der letzte Wert eines `do`-Blocks | `ret a + b` | `yield a + b` |
| Eine zufällige Ganzzahl | `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)` |
| Das `law` eines Records | `law rt(p: Pt) { e }` | `public: static def rt(p: Pt): Boolean ensures result = e` |
| Ein `example` | `example { e }` | `static def example1(): Boolean ensures result = e` |

- **Nennen Sie die Dateien eines Programms zusammen:** `onion migrate src/ tests/`. Migrieren Sie Skripte, die nichts miteinander zu tun haben, einzeln. In einem Verzeichnis werden die `.on`-Dateien gesucht.
- **`--check`** schreibt nichts, gibt aus, was sich ändern würde, und endet dann mit `1`.
- **Nur Code ändert sich.** Strings, Kommentare und Leerraum bleiben, wie sie sind. Code im `#{...}` eines Strings wird ebenfalls geändert.
- **Der Compiler entscheidet.** Kann ein altes Wort wie `ret` oder `self` ein Name von Ihnen sein, wird die Datei nur geändert, wenn sie sich so nicht übersetzen lässt, danach aber schon.
- **Es wird nicht geraten.** Was sich nicht entscheiden lässt, wird mit Zeile und Compilerfehler ausgegeben, und die Datei bleibt, wie sie war. Der Exit-Code ist dann `1`. Beheben Sie diesen Fehler, oder ändern Sie die Zeile von Hand.
- **`-classpath <path>`** nennt Klassen, die von anderswo kommen, etwa das Jar einer Bibliothek.

[Umstieg auf 1.0](../migration/pre-1.0.md) erklärt jede Änderung, auch die ohne automatische Umschreibung.

<!-- en: 535f6fe38b -->
### `onion doc`

Schreibt die API-Dokumentation als HTML. In einem Projekt wird `src/` nach `target/doc` dokumentiert:

```bash
onion doc
```

`-d <dir>` schreibt woandershin. Mit Quelldateien geht es auch außerhalb eines Projekts:

```bash
onion doc -d api src/main.on src/util.on
```

Die Seiten zeigen die Kommentare `/** … */` an Klassen, Interfaces, Records, Enums und Methoden.

<!-- en: 41bb212611 -->
### Wo die Befehle funktionieren, und Exit-Codes

Die Projektbefehle suchen `onion.toml` im aktuellen Verzeichnis und dann in jedem darüber. Sie funktionieren also auch aus `src/` oder jedem anderen Verzeichnis des Projekts.

| Exit-Code | Bedeutung |
|---|---|
| `0` | Es hat geklappt |
| `1` | Das Projekt, das Manifest, der Build, ein Test oder das Programm ist fehlgeschlagen |
| `2` | Die Befehlszeile ist falsch |

<!-- en: 7cea14741c -->
## Manifest

`onion.toml` braucht `[package]` mit zwei Schlüsseln:

- `name`: ein Buchstabe, dann Buchstaben, Ziffern, `_` und `-`.
- `version`: eine Version nach [SemVer 2.0](https://semver.org/spec/v2.0.0.html), etwa `0.1.0`.

Ein Schlüssel oder eine Tabelle, die Onion nicht kennt, ist ein Fehler, ein Tippfehler bleibt also nicht unbemerkt.

<!-- en: 08007a2308 -->
### `[dependencies]`

Bibliotheken aus Maven, eine pro Zeile, als `"group:artifact" = "version"`:

```toml
[package]
name = "report"
version = "0.1.0"

[dependencies]
"org.postgresql:postgresql" = "42.7.3"
"com.fasterxml.jackson.core:jackson-databind" = "2.17.0"
```

- **Setzen Sie den Namen in Anführungszeichen,** weil er einen Doppelpunkt enthält.
- **Versionen sind exakt.** Ein Bereich (`[1.0,2.0)`), `1.+`, `LATEST`, `RELEASE` und `latest.*` sind Fehler. Eine `-SNAPSHOT`-Version wird angenommen.
- **Die Bibliotheken, die eine Bibliothek braucht,** kommen mit, beim Übersetzen und beim Ausführen.
- **Eine Bibliothek, die sich nicht finden lässt,** lässt den Build fehlschlagen, mit einer Meldung, die sie nennt.

Ein einzelnes Skript schreibt stattdessen `//> using dep "group:artifact:version"` an den Anfang: siehe [Skriptstarter](script-runner.md).

<!-- en: 8ac4858a26 -->
### `[test-dependencies]`

Bibliotheken, die nur die Tests verwenden, geschrieben wie in `[dependencies]`:

```toml
[test-dependencies]
"com.h2database:h2" = "2.3.232"
```

`onion add --test com.h2database:h2` schreibt den Eintrag für Sie.

- **`onion test` und `onion check`** verwenden sie für die Dateien in `tests/`, der Editor ebenso.
- **`build`, `run`, `package` und `publish`** ignorieren sie. Sie werden nicht heruntergeladen, stehen nicht im gepackten Jar und werden von den Anwendern Ihrer Bibliothek nicht verlangt.
- **Die Versionen des Programms gewinnen.** Brauchen beide eine Bibliothek, laufen die Tests mit der Version, mit der das Programm läuft. Der erste Lauf weist darauf hin, wenn das nicht die ist, die Sie geschrieben haben.
- **`onion.lock` legt sie fest,** in einem eigenen Teil `[test]`. Eine Änderung an `[dependencies]` entfernt diesen Teil; führen Sie also `onion test` aus, bevor Sie die Datei committen.
- Eine Bibliothek in beiden Tabellen ist ein Fehler. Ein Projekt per Pfad oder git ebenfalls: Schreiben Sie es in `[dependencies]`.

<!-- en: bc5451d4ac -->
### Ein anderes Projekt per Pfad

`[dependencies]` kann auch ein anderes Onion-Projekt mit seinem Verzeichnis nennen:

```toml
[dependencies]
greeter = { path = "../greeter" }
```

Der Schlüssel ist der `name` in der `onion.toml` jenes Projekts. Der Pfad ist relativ zur `onion.toml` dieses Projekts.

```onion
// greeter/src/greet.on
def shout(s: String): String = s.toUpperCase()

// app/src/main.on
println(shout("hello"))
```

- **Was Sie verwenden können:** seine Klassen und, mit ihrem Namen, seine Funktionen der obersten Ebene. Die Funktionen seines eigenen Programms (der Datei, die `onion run` starten würde) sind ausgenommen.
- **Wann es gebaut wird:** `build`, `run`, `test` und `package` bauen es zuerst, so wie `onion build` in seinem Verzeichnis. Eine Änderung dort baut auch dieses Projekt neu.
- **Seine eigenen Abhängigkeiten kommen mit**, Pfade wie Maven-Koordinaten. Die `onion.lock` dieses Projekts verzeichnet die aus Maven. Verlangen zwei Projekte verschiedene Versionen einer Bibliothek, wird die neuere verwendet.
- **Klassennamen müssen sich unterscheiden.** Eine Klasse in beiden Projekten ist ein Fehler, der sie nennt. Der Code einer Datei auf oberster Ebene zählt als Klasse: `util.on` in beiden Projekten kollidiert als `utilMain`. Benennen Sie eine um, oder beginnen Sie sie mit `module <name>`. Zwei `src/main.on`-Programme sind in Ordnung, solange nichts anderes das der Bibliothek verwendet.
- Projekte, die im Kreis voneinander abhängen, sind ein Fehler.

<!-- en: 78750e408d -->
### Ein Projekt aus git

Auch ein Onion-Projekt in einem git-Repository ist eine Abhängigkeit. Niemand muss es irgendwo veröffentlichen:

```toml
[dependencies]
greeter = { git = "https://github.com/someone/greeter", tag = "v1.0.0" }
```

```text
$ onion run
Fetching https://github.com/someone/greeter v1.0.0
Hello, app
```

Es wird verwendet wie [ein per Pfad genanntes Projekt](#another-project-by-path). Um eine Bibliothek so zu teilen, pushen Sie sie mit ihrer `onion.toml` in der obersten Ebene des Repositorys und versehen den Commit mit einem Tag.

- **`tag` oder `rev`:** Geben Sie eines an. `rev` ist ein vollständiger Commit, 40 hexadezimale Ziffern. Ein Branch wird nicht angenommen, weil er sich bewegt.
- **Die URL** ist `https://`, `ssh://`, `git@host:path` oder `file://`. Private Repositorys funktionieren mit Ihren eigenen ssh-Schlüsseln und Ihrem git Credential Helper. Ein Passwort in der URL wird abgelehnt.
- **`onion.lock` verzeichnet den Commit** jedes Tags. Wird ein Tag später verschoben, ändert sich nichts, bis Sie `onion.lock` löschen.
- **Der Befehl `git` muss installiert sein.** Er wird nur für einen Commit gebraucht, den dieser Rechner noch nicht hat. Die Dateien bleiben im Cache-Verzeichnis von Onion, werden nach `onion clean` also nicht erneut geholt.
- **Zwei Bibliotheken, die verschiedene Versionen** einer dritten verlangen, sind ein Fehler. Nehmen Sie die gewünschte in Ihre eigenen `[dependencies]` auf; Ihr Eintrag gewinnt. Es kann auch ein `path` sein, um eine eigene Änderung auszuprobieren.
- Eine Bibliothek darf andere Projekte nur innerhalb ihres eigenen Repositorys per Pfad nennen. Git-Submodule werden nicht geholt, und symbolischen Links wird nicht gefolgt.

<!-- en: 60f921ed58 -->
### `[[repositories]]`

Weitere Maven-Repositorys. Sie werden in der geschriebenen Reihenfolge durchsucht, **vor** Maven Central:

```toml
[[repositories]]
url = "https://nexus.example.com/repository/maven-public"
```

Die URL ist absolut und beginnt mit `http`, `https` oder `file`. Schreiben Sie für jedes ein `[[repositories]]`.

<!-- en: 8794df4ab6 -->
### Wo Bibliotheken liegen

Heruntergeladene Bibliotheken liegen in `ivy/` im Cache-Verzeichnis von Onion, und alle Projekte verwenden sie. `ONION_CACHE_DIR` verlegt dieses Verzeichnis. Eine Bibliothek aus einem `file`-Repository wird dort verwendet, wo sie liegt.

<!-- en: 59a8163c6b -->
### `onion.lock`

Ein Build schreibt `onion.lock` neben `onion.toml`. **Committen Sie sie**, dann bauen alle mit denselben Bibliotheken.

- **Sie verzeichnet** Version und SHA-256 jeder Bibliothek, auch derjenigen, die Ihre Bibliotheken brauchen.
- **Sie wird neu geschrieben,** wenn Sie eine Version in `[dependencies]` oder ein Repository ändern. Eine andere Reihenfolge der Zeilen zählt nicht.
- **Für eine [git-Abhängigkeit](#a-project-from-git)** enthält sie den Commit, für den das Tag stand.
- **`onion clean` rührt sie nicht an.**
- **Das Netzwerk wird nicht mehr gebraucht,** sobald ein Build die Bibliotheken gefunden hat, bis sich `onion.lock` ändert, die Datei einer Bibliothek fehlt oder Sie `onion clean` ausführen.

Der Build hält an, wenn der Inhalt einer Datei nicht dem entspricht, was `onion.lock` sagt:

```text
error: Resolved dependencies do not match onion.lock:
different bytes for the same file:
  postgresql-42.7.3.jar
    locked 8f3a...
    found  1c90...
A published version's bytes should never change. Check the repository, or delete onion.lock
to accept what it is serving now.
```

Er hält auch an, wenn die Versionen abweichen:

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
## Anordnung der Quelldateien

| Dateien | Bedeutung |
|---|---|
| `src/**/*.on` | Das Programm. Mindestens eine ist nötig |
| `db/migrate/`, `db/schema.on`, `db/seeds.on` | Auch Teil des Programms: [die Datenbank](../guide/database.md) |
| `tests/**/*_test.on` | Die Tests. Es dürfen auch keine da sein |

Symbolischen Links wird nicht gefolgt.

<!-- en: d647ebb9d6 -->
## Build-Cache

`onion build` übersetzt das Projekt einmal und behält das Ergebnis in `target/`. `run` und `test` verwenden es ebenfalls:

```text
$ onion build
Built hello (1 classes)
$ onion build
Built hello (cached)
```

- **Alles wird neu übersetzt,** wenn sich eine Quelldatei, `onion.toml`, eine Bibliothek, die Java-Version oder Onion selbst ändert. Dafür brauchen Sie nie `onion clean`.
- **Ein fehlgeschlagener Build** behält die Klassen des letzten erfolgreichen.

<!-- en: 11ca4b4626 -->
## Konvention für den Einstiegspunkt

`onion run` startet die eine Datei in `src/`, die ein Programm ist:

1. `src/main.on`, wenn sie eine Anweisung auf oberster Ebene hat, etwa `println("hi")` oder `val n = 1`.
2. Eine Datei, die auf oberster Ebene eine Funktion `main` deklariert.
3. Eine Datei, die auf oberster Ebene ein `tool` deklariert und dort weder ein `main` noch eine Anweisung hat.

Gibt es keine solche Datei oder mehrere, hält der Befehl an und sagt, was er gefunden hat.

Argumente nach `--` gehen an das Programm. Ein [Tool](../guide/tools.md) antwortet dann wie in einem Skript:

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

Die Zeile zur Verwendung zeigt den Namen des Projekts.

<!-- en: 58c0e45301 -->
## Testen

<!-- en: 4448331518 -->
### Benannte Tests in Onion

Speichern Sie dies als `tests/math_test.on` und führen Sie `onion test` aus. Die Standardbibliothek enthält `onion.test.FunSuite`. Ein externes Test-Framework ist nicht nötig.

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

Der Konstruktor meldet die Testfälle an. `run()` führt sie in der Reihenfolge ihrer Deklaration aus. Eine fehlgeschlagene Zusicherung verhindert den nächsten Testfall nicht. Jeder hat sein eigenes Ergebnis im Terminal und in `--report-xml`. Die Ausgabe wird für die ganze Datei gesammelt und einmal gezeigt, bei einem Fehlschlag oder mit `--verbose`.

- `assert(condition)` nimmt wahlweise eine Meldung. `fail(message)` schlägt sofort fehl.
- `assertEquals(actual, expected)` und `assertNotEquals(actual, expected)` vergleichen Werte, auch Arrays.
- `intercept(ExceptionType::class) { ... }` gibt die passende Ausnahme zurück. Bei einer anderen oder keiner Ausnahme schlägt der Test fehl.
- Überschreiben Sie `beforeAll()`, `beforeEach()`, `afterEach()` oder `afterAll()` zum Vorbereiten und Aufräumen. Aufgeräumt wird auch nach einem Fehlschlag.
- `evaluate()` gibt die einzelnen Ergebnisse zurück, ohne etwas auszugeben. Verwenden Sie auf der Befehlszeile `run()`.
- Eine einzelne Datei führen Sie mit `onion tests/math_test.on` aus. Sie wirft den ersten Fehlschlag, nachdem alle Testfälle gelaufen sind.
- Ein Fehlschlag zeigt seine Meldung und die Zeile in Ihrem Quelltext. Mit `--stacktrace` zeigt `onion` den vollständigen JVM-Stacktrace.

<!-- en: 893f229005 -->
### Tests als Dateien

Eine Testdatei braucht keine Suite. Sie besteht, wenn sie bis zum Ende läuft:

```onion
// src/main.on
def twice(n: Int): Int = n * 2

// tests/main_test.on
Assert::equals(42, twice(21))
```

Ein Test ruft die Klassen und Funktionen der obersten Ebene des Projekts mit ihrem Namen auf:

- Eine Funktion, die die Testdatei deklariert, hat Vorrang vor der des Projekts.
- Deklarieren zwei Projektdateien eine passende Funktion, ist der Aufruf E0005.
- Die Anweisungen des Projekts auf oberster Ebene laufen in einem Test nicht. Eine aufgerufene Funktion, die ein `var` der obersten Ebene liest, findet daher `0`, `false` oder `null`. Dasselbe gilt für ein `val`, außer sein Wert ist eine Konstante wie `val limit = 10`.
- Ein Test sieht die Funktionen einer anderen Testdatei nicht.

Die Dateien laufen nacheinander, in der Reihenfolge ihrer Namen. Schlägt eine fehl, laufen die anderen trotzdem. Was ein Test ausgibt, wird bei einem Fehlschlag oder mit `--verbose` gezeigt. Ein Fehlschlag nennt die Zeile:

```text
$ onion test
test tests/summary_test.on ... FAILED

1 tests, 0 passed, 1 failed
error: tests/summary_test.on:4: AssertionError: Expected true but was false
  4 | Assert::isTrue(words.size == 4)
```

<!-- en: 47585c308f -->
## Aufräumen

`onion clean` löscht das Verzeichnis `target/` des Projekts und sonst nichts:

```text
$ onion clean
Cleaned target
```

Der Befehl weigert sich, wenn `target` ein symbolischer Link ist.

<!-- en: de49c232a8 -->
## Verträglichkeit mit Skripten und der REPL

Der Name eines Befehls zählt nur als erstes Argument und genau so geschrieben. `onion build.on` führt das Skript `build.on` aus, und `onion repl` startet die [REPL](repl.md).

<!-- en: 281edc49a2 -->
## Noch nicht möglich

Ein Projekt kann Folgendes noch nicht:

- mehrere Module oder ein Workspace in einem Projekt; verwenden Sie stattdessen [einen Pfad](#another-project-by-path)
- andere Verzeichnisse als `src/` und `tests/`
- nur die geänderten Dateien übersetzen
- bei jeder Änderung einer Datei neu laufen; ein Skript kann das mit `onion --watch`
- Skripte oder Hooks in `onion.toml`

<!-- en: 1c65830e39 -->
## Nächste Schritte

- [Skriptstarter (onion)](script-runner.md) - Eine einzelne Onion-Datei direkt ausführen
- [Compiler (onionc)](compiler.md) - In Klassendateien übersetzen
- [REPL](repl.md) - Interaktiv programmieren
