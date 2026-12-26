<!-- en: 2c45f0b593 -->
# Compiler (onionc)

Der Befehl `onionc` übersetzt Onion-Quelldateien in JVM-Klassendateien.

<!-- en: 27f0dd6101 -->
## Verwendung

```bash
onionc [options] source files...
```

<!-- en: d3ad6f781e -->
## Optionen

<!-- en: 9c709abea3 -->
### `-classpath <classpath>`

Legt den Klassenpfad für die Übersetzung fest. Nötig, wenn Ihr Code externe Java-Bibliotheken oder andere übersetzte Onion-Klassen verwendet.

```bash
onionc -classpath lib/mylib.jar:lib/other.jar MyProgram.on
```

<!-- en: fd3f230e4a -->
### `-encoding <encoding>`

Gibt die Zeichenkodierung der Quelldateien an. Standard ist UTF-8 auf jeder Plattform und jedem JDK (auch auf JDK 17, dessen eigene Standardkodierung auf einem japanischen Windows MS932 ist).

```bash
onionc -encoding UTF-8 MyProgram.on
```

<!-- en: 807e35d023 -->
### `-d <output directory>`

Legt das Ausgabeverzeichnis für Klassendateien fest. Ohne diese Angabe landen die Klassen im aktuellen Verzeichnis.

```bash
onionc -d build/classes MyProgram.on
```

Klassendateien werden nach dem Modulnamen geordnet:
- Unix-artig: `org/onion_lang/MyClass.class`
- Windows: `org\onion_lang\MyClass.class`

<!-- en: d78d211caf -->
### `-maxErrorReport <count>`

Begrenzt die Zahl der angezeigten Übersetzungsfehler. Nützlich bei großen Projekten mit vielen Fehlern.

```bash
onionc -maxErrorReport 10 MyProgram.on
```

<!-- en: f3aebf03d5 -->
### `-super <super class>`

Nennt die Klasse, die die erzeugte Klasse eines Skripts mit Code auf oberster Ebene erweitert. Nur sinnvoll, wenn die Datei keine Klasse deklariert.

```bash
onionc -super java.lang.Object MyScript.on
```

<!-- en: 5c30ebce3c -->
### `--verbose`

Zeigt die Dauer jeder Übersetzungsphase (Parsen, Umschreiben, Typprüfung, Codeerzeugung) während des Laufs an.

```bash
onionc --verbose MyProgram.on
```

<!-- en: 90b350455c -->
### `--dump-ast`

Schreibt den geparsten AST nach stderr. Nützlich, um Syntax und Parser zu untersuchen.

```bash
onionc --dump-ast MyProgram.on
```

<!-- en: c919c4df01 -->
### `--dump-typed-ast`

Schreibt eine Zusammenfassung des typisierten AST (Klassen, Felder, Methoden) nach stderr.

```bash
onionc --dump-typed-ast MyProgram.on
```

<!-- en: 42853dd708 -->
### `--profile-compile`

Gibt ein Übersetzungsprofil mit Dauer je Phase, Zahl der Quelldateien, Größe des Klassenpfads und Zahl der erzeugten Klassen aus.

```bash
onionc --profile-compile MyProgram.on
```

<!-- en: 4640442a00 -->
### `--profile-format <text|json>`

Wählt das Format des Übersetzungsprofils.

```bash
onionc --profile-compile --profile-format json MyProgram.on
```

<!-- en: 3bc02f59e2 -->
### `--profile-output <target>`

Schreibt das Übersetzungsprofil nach `stderr`, nach `stdout` oder in eine Datei.

```bash
onionc --profile-compile --profile-format json \
       --profile-output target/profile.json \
       MyProgram.on
```

<!-- en: 80d3dabfcc -->
### `--warn <off|on|error>`

Steuert Warnungen. `error` behandelt Warnungen als Übersetzungsfehler.

```bash
onionc --warn error MyProgram.on
```

<!-- en: 5cc26906b7 -->
### `--Wno <codes>`

Schaltet bestimmte Arten von Warnungen nach Code oder Name ab.

```bash
onionc --Wno W0001,unused-parameter MyProgram.on
```

Jeder Code lässt sich als `W####` oder mit dem unten gezeigten Namen für `--Wno` angeben. Eine mit **(reserviert)** markierte Beschreibung gehört zu einem Code, den der Compiler hier annimmt, aber nie ausgibt: Noch erkennt ihn kein Durchlauf, das Abschalten hat also keine Wirkung.

| Code | Name | Beschreibung |
|------|------|--------------|
| `W0001` | `unused-variable` | Unbenutzte Variable |
| `W0002` | `unused-import` | Unbenutzter Import (reserviert) |
| `W0003` | `unreachable-code` | Unerreichbarer Code |
| `W0004` | `deprecated`, `deprecated-feature` | Veraltetes Sprachmittel (reserviert) |
| `W0005` | `shadowed-variable` | Verdeckte Variable |
| `W0006` | `unused-parameter` | Unbenutzter Parameter |
| `W0007` | `empty-block` | Leerer Block (reserviert) |
| `W0008` | `redundant-cast` | Überflüssige Typumwandlung (reserviert) |
| `W0009` | `possible-null-deref`, `null-deref` | Möglicher Zugriff auf null (reserviert) |
| `W0010` | `unnecessary-conversion` | Unnötige Konvertierung (reserviert) |
| `W0011` | `unchecked-cast` | Ungeprüfte Typumwandlung: Die Prüfung zur Laufzeit kann die Typargumente nicht testen |
| `W0012` | `null-to-non-nullable` | null an einen Typ zugewiesen, der null nicht zulässt |
| `W0013` | `suspicious-interpolation` | Verdächtige Syntax bei der String-Interpolation |
| `W0014` | `discarded-toplevel` | Anweisungen auf oberster Ebene ignoriert, weil ein main definiert ist |
| `W0015` | `platform-unboxing` | Geboxter Plattformwert implizit in einen primitiven Nicht-null-Wert entpackt |
| `W0016` | `ineffective-tail-recursive` | `@TailRecursive` steht da, aber die Methode oder ihre Gruppe gegenseitiger Rekursion ließ sich nicht optimieren |
| `W0017` | `malformed-effect-table` | Die Effekttabelle im Jar einer Bibliothek ist fehlerhaft und wurde ignoriert |
| `W0018` | `foreign-effect-entry` | Die Effekttabelle im Jar einer Bibliothek nennt Klassen außerhalb des Jars; diese Einträge wurden ignoriert |
| `W0019` | `discarded-builder-result` | Das Ergebnis einer Methode eines unveränderlichen Builders oder eine geänderte Kopie wie `xs.sort()` oder `s.trim()` wird verworfen, der Aufruf hat also keine Wirkung |
| `W0020` | `extension-method-shadowed` | Name und Parameterzahl einer Erweiterungsmethode stimmen genau mit einem vorhandenen Member überein, die Erweiterung wird also nie aufgerufen |
| `W0021` | `history-not-proved` | Eine Methode kann eine history verletzen; der Solver hat ein Gegenbeispiel gefunden |
| `W0022` | `shape-not-sampled` | Der Vertrag eines Shape wurde nicht geprüft: Für seinen Werttyp lassen sich keine Stichproben erzeugen |
| `W0023` | `predicate-not-run` | Ein Vertragsprädikat oder die Hin-und-zurück-Prüfung eines Shape wurde vom Build nicht ausgeführt: Es greift auf die Außenwelt zu oder wurde nicht rechtzeitig fertig |
| `W0024` | `history-not-checked` | Eine Methode schreibt in ein Feld, das eine history nennt, und keine Prüfung hat entschieden, ob die history noch gilt |
| `W0025` | `override-breaks-contract` | Eine Überschreibung kann den geerbten Vertrag verletzen; der Solver hat ein Gegenbeispiel gefunden |
| `W0026` | `contract-not-enforced` | Eine Vertragsklausel wird von `--contracts runtime` zur Laufzeit nicht durchgesetzt |
| `W0028` | `ensures-not-proved` | Eine Methode kann ihr `ensures` verletzen; der Solver hat ein Gegenbeispiel gefunden |
| `W0030` | `unmarked-nullable-overload` | Eine Methode ohne `override` unterscheidet sich von einer geerbten nur durch `?` oder Boxing, ist also eine Überladung und keine Überschreibung |
| `W0031` | `unknown-import-package` | Ein Import mit Platzhalter nennt ein Paket, das keine Klasse enthält |
| `W0032` | `top-level-val-other-entry` | Wird nicht mehr ausgegeben: Eine Klasse, die ein `val` der obersten Ebene liest, findet es initialisiert vor |
| `W0033` | `function-type-spelling` | Ein Funktionstyp ist als `Function1[A, B]` geschrieben; schreiben Sie `A -> B` (`onion migrate` schreibt ihn um) |
| `W0034` | `split-by-pattern` | `split(".")` liest `.` als regulären Ausdruck; schreiben Sie `split(re"\.")` |
| `W0027` | `contract-trusted` | Einem Vertrag wird ungeprüft vertraut (`@Trusted`) |

<!-- en: e6b545160f -->
### `--contract-seed <n>` / `--contract-samples <n>`

Steuert, wie für ein Prädikat mit Parametern (ein `static def`, das `ensures result` angibt) Stichproben erzeugt werden. Eine fehlgeschlagene Stichprobe nennt die Einstellungen, die sie erzeugt haben, der Lauf lässt sich also genau wiederholen; mehr Stichproben erweitern die Suche.

```bash
onionc --contract-samples 500 MyProgram.on
onionc --contract-seed 7 MyProgram.on
```

<!-- en: a118d76069 -->
### `--contracts <off|check|runtime>`

Nimmt Vertragsklauseln an (`requires` und `ensures` an einer Methode, `invariant` und `history` in einer Klasse) und prüft sie statisch. Das ist eine Vorschaufunktion (RFC #2557). Standard ist `check`. Mit `--contracts off` ist eine Klausel ein Fehler, der diese Option nennt, ein Vertrag wird also nie stillschweigend ignoriert.

`check` prüft die Typen der Klauseln und führt die statischen Prüfungen aus. **Beim Lauf des Programms wird nichts durchgesetzt.** `runtime` tut dasselbe und behält zusätzlich für jede `requires`-Klausel eine Wache: Ist eine falsch, wirft die Methode vor ihrem Rumpf `onion.ContractViolation` (ein `AssertionError`) mit Klausel und Methode in der Meldung. Wachen für `ensures`, `invariant` und `history` gibt es noch nicht. `verify` (Beweise) ist ein reservierter Name: Die Befehlszeile lehnt ihn ab, bis er etwas prüft.

```bash
onionc --contracts check MyProgram.on
```

<!-- en: f1e7ca0739 -->
### `--effects`

Schreibt für jede übersetzte Methode die abgeleitete Effektmenge nach stderr (`read write net exec env clock rand console unknown`; leer heißt rein).

```bash
onionc --effects MyProgram.on
```

<!-- en: 773f227052 -->
### `-g:none`

Lässt die Namen lokaler Variablen in den Klassendateien weg, damit sie kleiner werden. Ein Debugger kann weiterhin schrittweise durch den Code gehen, zeigt aber keine Variablen an.

```bash
onionc -g:none MyProgram.on
```

<!-- en: ce5269c1b7 -->
### `--print-classpath`

Gibt den Klassenpfad aus, mit dem die übersetzten Klassen laufen, und endet, ohne etwas zu übersetzen. Die Zeile geht nach stdout, getrennt mit dem Pfadtrennzeichen der Plattform (`:`, unter Windows `;`), und enthält in dieser Reihenfolge, jeden Eintrag einmal:

1. das Ausgabeverzeichnis: den Wert von `-d` oder `.`, wenn keiner angegeben ist, denn dorthin schreibt `onionc` die Klassen;
2. die Einträge von `-classpath`, falls angegeben;
3. die Jars, zu denen die `//> using dep`-Direktiven der angegebenen Dateien aufgelöst werden, samt transitiven (siehe Abhängigkeiten unten).

Die Direktiven werden genau wie beim Übersetzen und mit demselben Cache aufgelöst, die Abfrage kostet danach also nichts extra. Downloadfortschritt und Fehler gehen nach stderr; bei einer fehlerhaften Direktive oder einer unlesbaren Datei ist der Exit-Code ungleich null und es wird kein Klassenpfad ausgegeben.

```bash
onionc -d out Main.on
java -cp "$(onionc --print-classpath -d out Main.on)" Main
```

<!-- en: 214334d3e4 -->
## Abhängigkeiten (`//> using dep`)

`onionc` liest die Direktiven `//> using dep` und `//> using repository` in den Dateien, die es übersetzt, genau wie der [Skriptstarter](script-runner.md): derselbe Parser, dieselbe Regel für exakte Versionen, dieselbe Auflösung und derselbe Klassenpfad-Cache. Die aufgelösten Jars samt transitiven kommen hinter den Einträgen von `-classpath` in den Klassenpfad der Übersetzung.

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

Werden mehrere Dateien zusammen übersetzt, werden ihre Direktiven **vereinigt**: Eine Bibliothek, die irgendeine davon deklariert, steht allen im Klassenpfad zur Verfügung, und Repositorys werden in der Reihenfolge befragt, in der die Dateien und ihre Zeilen sie nennen. Dasselbe Modul in zwei Versionen ist ein Fehler, ob die beiden Deklarationen in einer Datei stehen oder in zweien, und der Fehler nennt beide Dateien. Ein Fehler in einer Direktive stoppt `onionc`, bevor etwas übersetzt wird.

`onionc` übersetzt nur: Zum Ausführen müssen dieselben Jars im Klassenpfad von `java` stehen. [`--print-classpath`](#--print-classpath) gibt diesen Klassenpfad aus; ein [Projekt](project-cli.md) (`onion run`) oder der Skriptstarter erledigt das für Sie.

<!-- en: 0d19ab4631 -->
## Beispiele

<!-- en: 05cbdf832f -->
### Einfache Übersetzung

Eine einzelne Datei übersetzen:

```bash
onionc Hello.on
```

Die Klassendatei landet im aktuellen Verzeichnis. Eine Datei, die `class Hello` deklariert, ergibt `Hello.class`. Eine Datei mit eigenen Anweisungen ergibt `HelloMain.class`.

<!-- en: e97095ba33 -->
### Mehrere Dateien

Mehrere Quelldateien übersetzen:

```bash
onionc Person.on Employee.on Manager.on
```

<!-- en: 9d0fb69d31 -->
### Mit Ausgabeverzeichnis

Ausgabe ordnen:

```bash
onionc -d out/classes src/Main.on src/Utils.on
```

Die Klassendateien erscheinen in `out/classes/`.

<!-- en: d481e44220 -->
### Mit Klassenpfad

Externe Bibliotheken verwenden:

```bash
onionc -classpath lib/gson-2.8.jar:lib/commons-lang.jar \
       src/JsonParser.on
```

<!-- en: 769828c3cc -->
### Vollständiges Beispiel

```bash
onionc \
  -d build/classes \
  -classpath lib/external.jar \
  -encoding UTF-8 \
  -maxErrorReport 20 \
  src/*.on
```

<!-- en: 32e8559e3a -->
## Übersetzte Programme ausführen

Führen Sie das Programm nach dem Übersetzen mit Java aus. Es braucht `onion.jar`, das in dem Verzeichnis liegt, in dem Onion installiert ist. Schreiben Sie unter Windows `;` statt `:`.

```bash
# Compile
onionc -d build Main.on

# Run with Java
java -cp "/path/to/onion.jar:build" Main
```

Wenn Sie ein einzelnes JAR ausliefern möchten, das mit `java -jar` läuft, legen Sie ein [Projekt](project-cli.md) an und verwenden `onion package`. Es packt die Bibliotheken und die Onion-Laufzeit in das JAR.

<!-- en: b44dc46271 -->
## Ordnung in Modulen

Onion verwendet Modulnamen (Pakete) ähnlich wie Java:

**MyClass.on:**
```onion
module com.example.myapp

class MyClass {
  public:
    static def main(args: String[]): void {
      println("Hello")
    }
}
```

Übersetzen:
```bash
onionc -d build MyClass.on
```

Ausgabe:
```
build/com/example/myapp/MyClass.class
```

Ausführen:
```bash
java -cp "/path/to/onion.jar:build" com.example.myapp.MyClass
```

<!-- en: 83f09968e4 -->
## Übersetzungsfehler

Jeder Fehler nennt Datei, Zeile und Spalte, seinen Code und die Zeile des Programms. Oft gibt es einen Hinweis:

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

`onion explain E0000` erklärt einen Code mit einem Beispiel. Siehe auch die [Fehlercodes](../reference/error-codes.md).

<!-- en: 6ee4e3b64f -->
## Inkrementelle Übersetzung

`onionc` übersetzt jedes Mal alle angegebenen Dateien. Für große Projekte bieten sich an:

1. Ein [Projekt](project-cli.md) daraus machen: `onion build` findet die Quelldateien und Bibliotheken selbst
2. Teile getrennt übersetzen, wie [unten beschrieben](#separate-compilation-and-linking)

<!-- en: 872cba92fc -->
## Einbindung in Build-Werkzeuge

<!-- en: 3d5bf82102 -->
### Beispiel für ein Makefile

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
### Beispiel für ein Shell-Skript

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
## Ausgabe des Compilers

<!-- en: 90080937b7 -->
### Erfolgreiche Übersetzung

Keine Ausgabe bedeutet in der Regel Erfolg:

```bash
$ onionc Hello.on
$ ls
HelloMain.class  Hello.on
```

<!-- en: def7f6bd54 -->
### Übersetzungsfehler

Fehler und Warnungen gehen auf die Standardfehlerausgabe, und der Exit-Code ist nicht 0. Bei einem Fehler wird keine Klassendatei geschrieben.

<!-- en: c7a3b6f9d1 -->
## Getrennte Übersetzung und Linken

Onion-Einheiten lassen sich unabhängig übersetzen und beim Laden über den Klassenpfad verbinden: Sie müssen nicht alle Quelldateien in einem einzigen `onionc`-Aufruf angeben. Übersetzen Sie eine Bibliothek und danach ihre Clients gegen die erzeugten `.class`-Dateien.

Übersetzen Sie zuerst die Bibliothek:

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

Übersetzen Sie dann einen Client mit der Ausgabe der Bibliothek im Klassenpfad:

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

Das Linken ist Aufgabe der JVM: Führen Sie das Programm mit allen Ausgabeverzeichnissen (und `onion.jar` als Laufzeit) im Klassenpfad aus:

```bash
java -cp onion.jar:out/lib:out/app Main   # prints: Hello, Onion
```

Klassen, Interfaces, Records, Enums, Vererbung, statische Member **und generische Typen** funktionieren über die Grenzen von Einheiten hinweg. Ein generischer Typ behält seine Typparameter, weil `onionc` generische JVM-Signaturen in die `.class`-Datei schreibt:

```bash
onionc -d out/lib Container.on            # class Container[T]
onionc -d out/app -classpath out/lib App.on   # new Container[String](x) resolves
```

Übersetzen Sie die Einheiten in der Reihenfolge ihrer Abhängigkeiten (eine Einheit nach denen, die sie nennt). Es gibt keinen Cache für inkrementelle Übersetzung: Übersetzen Sie abhängige Einheiten neu, wenn sich die öffentliche API einer Einheit ändert.

<!-- en: 5ad690b57d -->
## Nächste Schritte

- [Skriptstarter](script-runner.md) - Onion-Skripte direkt ausführen
- [REPL](repl.md) - Interaktiv programmieren
- [Aus dem Quellcode bauen](../contributing/building.md) - Den Compiler bauen
