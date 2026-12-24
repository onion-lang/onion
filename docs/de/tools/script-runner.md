<!-- en: cb639ffce9 -->
# Skriptstarter (onion)

Der Befehl `onion` übersetzt Onion-Quelldateien direkt im Speicher und führt sie aus, ohne `.class`-Dateien anzulegen.

<!-- en: 8129b272ec -->
## Verwendung

```bash
onion [options] source_file [program arguments]
```

<!-- en: d3ad6f781e -->
## Optionen

<!-- en: 6825b00600 -->
### `-classpath <classpath>`

Legt den Klassenpfad für Übersetzung und Ausführung fest.

```bash
onion -classpath lib/mylib.jar MyScript.on
```

<!-- en: e6054f2b3f -->
### `-encoding <encoding>`

Gibt die Zeichenkodierung der Quelldateien an. Standard ist UTF-8.

```bash
onion -encoding UTF-8 MyScript.on
```

<!-- en: 44d2ab6d1c -->
### `-maxErrorReport <count>`

Begrenzt die Zahl der angezeigten Übersetzungsfehler.

```bash
onion -maxErrorReport 10 MyScript.on
```

<!-- en: af606d3650 -->
### `-super <super class>`

Nennt die Klasse, die die erzeugte Klasse eines Skripts mit Code auf oberster Ebene erweitert. Nur sinnvoll, wenn die Datei keine Klasse deklariert.

```bash
onion -super java.lang.Object MyScript.on
```

<!-- en: a4fef9621a -->
### `--verbose`

Zeigt die Dauer jeder Übersetzungsphase (Parsen, Umschreiben, Typprüfung, Codeerzeugung) an, bevor das Skript läuft.

```bash
onion --verbose MyScript.on
```

<!-- en: 54431641ab -->
### `--dump-ast`

Schreibt den geparsten AST nach stderr, bevor das Skript läuft.

```bash
onion --dump-ast MyScript.on
```

<!-- en: a28a04f91c -->
### `--dump-typed-ast`

Schreibt eine Zusammenfassung des typisierten AST (Klassen, Felder, Methoden) nach stderr, bevor das Skript läuft.

```bash
onion --dump-typed-ast MyScript.on
```

<!-- en: 91664f11f1 -->
### `--profile-compile`

Gibt ein Übersetzungsprofil aus, bevor das Skript läuft.

```bash
onion --profile-compile MyScript.on
```

<!-- en: fba10e21f5 -->
### `--profile-format <text|json>`

Wählt Text oder JSON als Format des Profils.

```bash
onion --profile-compile --profile-format json MyScript.on
```

<!-- en: 059a245730 -->
### `--profile-output <target>`

Schreibt das Übersetzungsprofil nach `stderr`, nach `stdout` oder in eine Datei.

```bash
onion --profile-compile --profile-format json \
      --profile-output target/script-profile.json \
      MyScript.on
```

<!-- en: 64fc08097a -->
### `--warn <off|on|error>`

Steuert Warnungen. `error` behandelt Warnungen als Übersetzungsfehler.

```bash
onion --warn error MyScript.on
```

<!-- en: 5c09e574d1 -->
### `--Wno <codes>`

Schaltet bestimmte Arten von Warnungen nach Code oder Name ab.

```bash
onion --Wno W0001,unused-parameter MyScript.on
```

<!-- en: 54583c1024 -->
### `--contract-seed <n>` / `--contract-samples <n>`

Steuert, wie für ein Prädikat mit Parametern (ein `static def`, das `ensures result` angibt) Stichproben erzeugt werden. Eine fehlgeschlagene Stichprobe nennt die Einstellungen, die sie erzeugt haben, der Lauf lässt sich also genau wiederholen; mehr Stichproben erweitern die Suche.

```bash
onion --contract-samples 500 MyScript.on
```

<!-- en: 6b57343456 -->
### `--contracts <off|check|runtime>`

Nimmt Vertragsklauseln an (`requires` und `ensures` an einer Methode, `invariant` und `history` in einer Klasse) und prüft sie statisch. Das ist eine Vorschaufunktion (RFC #2557). Standard ist `check`. Mit `--contracts off` ist eine Klausel ein Fehler, der diese Option nennt, ein Vertrag wird also nie stillschweigend ignoriert.

`check` prüft die Typen der Klauseln und führt die statischen Prüfungen aus. **Beim Lauf des Programms wird nichts durchgesetzt.** `runtime` tut dasselbe und behält zusätzlich für jede `requires`-Klausel eine Wache: Ist eine falsch, wirft die Methode vor ihrem Rumpf `onion.ContractViolation` (ein `AssertionError`) mit Klausel und Methode in der Meldung. Wachen für `ensures`, `invariant` und `history` gibt es noch nicht. `verify` (Beweise) ist ein reservierter Name: Die Befehlszeile lehnt ihn ab, bis er etwas prüft.

```bash
onion --contracts check MyScript.on
```

<!-- en: 11520ca541 -->
### `--effects`

Schreibt für jede übersetzte Methode die abgeleitete Effektmenge nach stderr (`read write net exec env clock rand console unknown`; leer heißt rein).

```bash
onion --effects MyScript.on
```

<!-- en: 97bd1080ae -->
### `--stacktrace`

Gibt bei einem nicht abgefangenen Laufzeitfehler den rohen JVM-Stacktrace statt des Diagnoseberichts aus.

```bash
onion --stacktrace MyScript.on
```

<!-- en: b66d7dacbc -->
### `--watch`

Führt das Skript aus und danach automatisch erneut, sobald sich seine Datei ändert. Übersetzungsfehler und Ausnahmen werden ausgegeben, ohne die Beobachtung zu beenden; Ctrl-C beendet sie.

```bash
onion --watch MyScript.on
```

<!-- en: f8f8c53976 -->
## Abhängigkeiten (`//> using dep`)

Ein Skript deklariert die benötigten Maven-Bibliotheken in seinem eigenen Kopf, in der Syntax von scala-cli, statt sie über `-classpath` zu bekommen:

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

Eine Bibliothek, die nicht auf Maven Central liegt, braucht auch ihr Repository:

```onion
//> using repository "https://nexus.example.com/repository/maven-public"   // optional
//> using dep "com.example.internal:ledger:2.3.0"
```

- `using dep` nimmt eine oder mehrere Koordinaten `"group:artifact:version"`, `using repository` eine oder mehrere absolute URLs mit `http`, `https` oder `file`. Werte dürfen mit oder ohne Anführungszeichen stehen, ein `// comment` am Ende ist erlaubt. Auch die Pluralformen `deps` und `repositories` werden angenommen.
- Repositorys werden **vor** Maven Central befragt, in der geschriebenen Reihenfolge, genau wie die `[[repositories]]` eines Projekts. Die Auflösung verwendet dasselbe Apache Ivy wie ein Projekt.
- Die aufgelösten Jars samt transitiven stehen beim Übersetzen und beim Ausführen im Klassenpfad, auch mit `--effects`, `--plan`/`--help` eines tool, `--watch` und `ONION_DAEMON=1` (der Hintergrundprozess übersetzt mit denselben Jars).
- Direktiven werden nur aus dem **einleitenden Kommentarblock** gelesen: einer optionalen `#!`-Zeile, danach Leerzeilen und Kommentaren, vor jeglichem Code. Eine `//>`-Zeile dort muss eine wohlgeformte Direktive sein, und eine `//> using`-Zeile nach Code ist ein Fehler und kein ignorierter Kommentar. Eine fehlerhafte Direktive nennt Skript, Zeile und Spalte und stoppt den Lauf vor dem Übersetzen.
- Versionen müssen exakt sein: Ein Bereich (`[1.0,2.0)`), `latest.*`, `LATEST`, `RELEASE` oder `1.+` wird abgelehnt, ebenso dasselbe Modul in zwei Versionen. Das ist die Regel, die `[dependencies]` in `onion.toml` durchsetzt, mit demselben Code, ein Skript nimmt also die Koordinaten an, die ein Projekt annimmt. Scalas Form `group::artifact` wird nicht unterstützt; schreiben Sie den vollen Artefaktnamen.
- Der Downloadfortschritt wird nach stderr geschrieben.
- `onionc` liest dieselben Direktiven aus den Dateien, die es übersetzt, mit demselben Parser und demselben Cache (siehe [den Compiler](compiler.md)), und `onionc --print-classpath` gibt den resultierenden Klassenpfad aus.
- Der Language Server liest sie ebenfalls: Ein eigenständiges Skript wird gegen die Jars geprüft, zu denen seine Direktiven aufgelöst werden (siehe [den Language Server](language-server.md)).

**Ein Skript hat keine Lock-Datei.** Die Direktiven legen jede direkte Abhängigkeit fest, die transitiven Versionen wählt aber die Auflösung im jeweiligen Moment, zwei Rechner können dasselbe Skript also mit verschiedenen transitiven Jars ausführen. Wenn das eine Rolle spielt, machen Sie ein [Projekt](project-cli.md) daraus: `[dependencies]` in `onion.toml` und eine `onion.lock` in der Versionsverwaltung.

Damit Abhängigkeiten nicht wiederholt aufgelöst werden, speichert Onion den Klassenpfad je Direktivensatz (ein Hash der sortierten Abhängigkeiten und der Repositorys in ihrer Reihenfolge) in `script-deps/` unter dem Cache-Verzeichnis von Onion und verwendet ihn wieder, solange jedes aufgeführte Jar noch existiert. Das Cache-Verzeichnis ist `$ONION_CACHE_DIR` (oder `-Donion.cache.dir`), falls gesetzt, sonst `%LOCALAPPDATA%\onion\cache` unter Windows, `~/Library/Caches/onion` unter macOS und `$XDG_CACHE_HOME/onion` (`~/.cache/onion`) anderswo. Sie können es jederzeit gefahrlos löschen; der nächste Lauf löst neu auf.

<!-- en: 634634929b -->
## Programmargumente

Argumente nach der Quelldatei werden an Ihr Programm übergeben:

```bash
onion MyScript.on arg1 arg2 arg3
```

So greifen Sie im Code darauf zu:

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
## Einstiegspunkt

Der Skriptstarter bestimmt den Einstiegspunkt automatisch:

<!-- en: 0fee08590f -->
### 1. Explizite main-Methode

Hat eine Klasse eine `main`-Methode, ist sie der Einstiegspunkt:

```onion
class MyProgram {
  public:
    static def main(args: String[]): void {
      println("Hello from main method")
    }
}
```

<!-- en: b2b4fb5fbc -->
### 2. Erste Klasse mit main

Haben mehrere Klassen eine `main`-Methode, wird die erste verwendet:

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
### 3. Deklarationen und Ausdrücke auf oberster Ebene

Ohne explizite `main`-Methode ist die erste Deklaration oder der erste Ausdruck auf oberster Ebene der Einstiegspunkt:

```onion
println("Hello, World!")

val x: Int = 10
println("x = " + x)

// These block elements execute immediately
```

<!-- en: 0d19ab4631 -->
## Beispiele

<!-- en: 7625fa73c2 -->
### Einfaches Skript

**hello.on:**
```onion
println("Hello, World!")
```

Ausführen:
```bash
$ onion hello.on
Hello, World!
```

<!-- en: a9d9a864ee -->
### Mit Argumenten

**greet.on:**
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

Ausführen:
```bash
$ onion greet.on Alice
Hello, Alice!

$ onion greet.on
Hello, stranger!
```

<!-- en: 76b5802a43 -->
### Schnelle Berechnungen

**calc.on:**
```onion
val a: Int = 10
val b: Int = 20
println("Sum: " + (a + b))
println("Product: " + (a * b))
```

Ausführen:
```bash
$ onion calc.on
Sum: 30
Product: 200
```

<!-- en: dbf454e581 -->
### Dateien verarbeiten

**count_lines.on:**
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

Ausführen:
```bash
$ onion count_lines.on data.txt
Lines: 42
```

<!-- en: 1a2005bf4e -->
## Übersetzung im Speicher

Der Befehl `onion`:

1. Übersetzt Quelldateien in Bytecode
2. Lädt Klassen in den Speicher
3. Führt den Einstiegspunkt aus
4. Legt keine `.class`-Dateien an

Das eignet sich ideal für:
- Schnelle Skripte
- Das Ausprobieren von Codeschnipseln
- Automatisierungsaufgaben
- Einmalprogramme

<!-- en: 18d4e59b02 -->
### Der zweite Lauf übersetzt nicht

`onion` behält die übersetzten Klassen eines Skripts in `scripts/` unter dem [Cache-Verzeichnis von Onion](#dependencies-using-dep). Ein unverändertes Skript startet von dort, in etwa der halben Zeit.

- Das Skript wird neu übersetzt, wenn sich sein Text, seine Optionen, Onion, das JDK oder ein verwendetes Jar oder eine verwendete Klassendatei ändert.
- Warnungen erscheinen bei jedem Lauf, ob übersetzt wird oder nicht.
- Ein Vertrag, etwa ein `static def`, das `ensures result` angibt, wird beim Übersetzen des Skripts geprüft, also nicht bei einem Lauf, der die Klassen wiederverwendet.
- `--verbose` und die Optionen, die etwas über die Übersetzung ausgeben, übersetzen immer.
- `ONION_SCRIPT_CACHE=off` schaltet das ab. Das Verzeichnis können Sie jederzeit gefahrlos löschen.

<!-- en: 607dcb0e59 -->
## Mehrere Quelldateien

`onion` führt eine einzige Datei aus; was danach steht, geht an das Programm. Übersetzen Sie die anderen Dateien vorher und nehmen Sie ihre Klassen in den Klassenpfad auf:

```bash
onionc -d classes Utils.on Helper.on
onion -classpath classes Main.on
```

Bei mehr als ein paar Dateien legen Sie ein [Projekt](project-cli.md) an: `onion run` übersetzt sie zusammen.

<!-- en: 660ef21289 -->
## Umgang mit Fehlern

<!-- en: 1e391359c0 -->
### Übersetzungsfehler

```text
$ onion bad_syntax.on
bad_syntax.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "a"
    |              ~~~
1 error to fix.
```

<!-- en: fde959d9ec -->
### Laufzeitfehler

```text
$ onion runtime_error.on
runtime_error.on:1: error: division by zero
  1 | def f(n: Int): Int = 10 / n
  (run with --stacktrace for the full JVM trace)
```

[`onion debug`](../guide/debugging.md) führt das Skript aus und zeigt die Variablen an der Stelle des Fehlers.

<!-- en: 7ef9265f9f -->
## Mit Haltepunkten debuggen

Ein Editor kann das für Sie übernehmen: siehe [Debuggen](language-server.md#debugging). Dieser Abschnitt verwendet `jdb`.

Jeder JVM-Debugger kann ein Skript anhalten, schrittweise durchgehen und seine Variablen zeigen. Starten Sie das Skript so, dass es auf Port 5005 auf einen Debugger wartet:

```bash
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005" \
  onion script.on
```

Verbinden Sie sich dann aus einem anderen Terminal. `jdb` gehört zum JDK:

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

- Die Klasse ist der Dateiname plus `Main`: Aus `script.on` wird `scriptMain`.
- Der Code einer Lambda steht in einer eigenen Klasse, etwa `scriptMain$Closure1`.
- Setzen Sie `ONION_DAEMON` beim Debuggen nicht.

<!-- en: 8887b6ee99 -->
## Vergleich mit onionc

| Funktion | onion | onionc |
|---------|-------|--------|
| Legt .class-Dateien an | Nein | Ja |
| Ausführung | Sofort | Braucht den Befehl `java` |
| Einsatz | Skripte, Ausprobieren | Produktion, Bibliotheken |
| Geschwindigkeit | Schnell bei kleinen Programmen | Nach dem ersten Lauf gleich |
| Weitergabe | Braucht den Quellcode | Kann .class/.jar weitergeben |

<!-- en: f36216fd38 -->
## Empfehlungen für Skripte

<!-- en: 10122aff01 -->
### Shebang-Zeile (Unix-artige Systeme)

Machen Sie Skripte ausführbar:

**hello.on:**
```onion
#!/usr/bin/env onion
println("Hello from script!")
```

Ausführungsrecht setzen:
```bash
chmod +x hello.on
./hello.on
```

<!-- en: 10c1c14871 -->
### Fehlermeldungen

Geben Sie hilfreiche Fehlermeldungen aus:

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
### Exit-Codes

Geben Sie passende Exit-Codes zurück:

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
## Nächste Schritte

- [Compiler (onionc)](compiler.md) - In Klassendateien übersetzen
- [REPL](repl.md) - Interaktiv programmieren
- [Beispiele](../examples/basic.md) - Beispielskripte
