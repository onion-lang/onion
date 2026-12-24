<!-- en: 69d107ead3 -->
# Überblick über die Beispiele

Dieses Kapitel bietet praktische Beispiele für Onion-Programme, die verschiedene Sprachmerkmale und Programmiermuster zeigen.

<!-- en: 2a2ceffcb7 -->
## Beispielprogramme

Alle Beispiele liegen im Verzeichnis `run/` des Onion-Repositorys.

<!-- en: 19d2911712 -->
### Einfache Programme

- [Hello World](basic.md#hello-world) - Einfache Ausgabe
- [Arrays](basic.md#arrays) - Mit Arrays arbeiten
- [Benutzereingabe](basic.md#user-input) - Eingaben lesen

<!-- en: 08d4ee40f5 -->
### Objektorientierte Beispiele

- [Klassen und Objekte](oop.md#classes-and-objects) - Grundlagen der Objektorientierung
- [Vererbung](oop.md#inheritance) - Klassen erweitern
- [Interfaces](oop.md#interfaces) - Interfaces implementieren

<!-- en: 84f18d4ab0 -->
### Funktionale Programmierung

- [Lambda-Ausdrücke](functional.md#lambda-expressions) - Anonyme Funktionen
- [Closures](functional.md#closures) - Variablen einfangen
- [Rekursion](functional.md#recursion) - Rekursive Algorithmen

<!-- en: 27c761c8b3 -->
### Praktische Anwendungsfälle

- [Skripte und Kommandozeile](scripting.md) - Argumente, Prozesse ausführen, Dateien lesen und schreiben
- [JSON und HTTP](json-http.md) - JSON/YAML lesen, Grundlagen des HTTP-Clients
- [Asynchronität und Nebenläufigkeit](async.md) - Futures, asynchrone Komposition, do-Notation
- [Fehlerbehandlung](error-handling.md) - Option, Result, Validierungsmuster

<!-- en: cc749e2e5d -->
## Beispiele ausführen

<!-- en: 428f5d09ae -->
### Mit dem Skriptstarter

```bash
cd run
onion Hello.on
```

<!-- en: 17daae6b3b -->
### Kompilieren und ausführen

```bash
onionc Hello.on
java -cp "/path/to/onion.jar:." HelloMain
```

Aus den Anweisungen von `Hello.on` wird die Klasse `HelloMain`. `onion.jar` liegt in dem Verzeichnis, in dem Onion installiert ist. Unter Windows schreiben Sie `;` statt `:`.

<!-- en: 1a6edeabfd -->
## Verzeichnis der Beispiele

| Datei | Beschreibung | Behandelte Themen |
|------|-------------|----------------|
| `Hello.on` | Hello World | Einfache Ein- und Ausgabe |
| `Array.on` | Array-Operationen | Arrays, Schleifen |
| `StringCat.on` | Zeichenketten verketten | Zeichenketten, Arrays |
| `ReadLine.on` | Benutzereingabe | Ein- und Ausgabe, Zeichenketten |
| `List.on` | Dynamische Listen | ArrayList, Operator `<<` |
| `Foreach.on` | foreach-Schleife | Iteration, Collections |
| `Match.on` | Musterabgleich | `match`-Ausdruck |
| `LineFilter.on` | Filtern mit Lambdas | Lambdas, Closures |
| `LineCounter.on` | Dateiverarbeitung | Rekursion, Ein- und Ausgabe |
| `Factorial.on` | Rekursion | Rekursive Funktionen |
| `Primes.on` | Sieb des Eratosthenes und Primfaktorzerlegung | Boolesche Arrays, for-/while-Schleifen |
| `Delegation.on` | Delegationsmuster | Interfaces, forward |
| `Calculator.on` | Taschenrechner mit grafischer Oberfläche | Swing, Ereignisbehandlung |
| `Bean.on` | JavaBean-Muster | Serialisierung, Getter/Setter |
| `OrderReport.on` | Größere Datenpipeline | Records, Enums, verkettete Operationen auf Collections |
| `DeptReport.on` | CSV gruppieren und aggregieren | Csv, Records, `groupBy`, Stats |
| `ExprEval.on` | Ausdrucksauswerter | Interfaces, Polymorphie |
| `AdtExpr.on` | Ausdrucksauswerter als ADT-Enum | `case` eines `enum`, `match`, Vollständigkeit |
| `StatsApp.on` | Statistische Verarbeitung | Generics, Erweiterungsmethoden |
| `TodoManager.on` | Aufgabenverwaltung | Records, Enums, Erweiterungsmethoden |
| `ShapeProcessor.on` | Geometrische Formen | Vererbung, Erweiterungsmethoden |
| `TextAnalyzer.on` | Textstatistik | Erweiterungsmethoden für String/List |
| `WordStats.on` | Statistik der Worthäufigkeit | Zeichenketten, `countBy`, Records |
| `LogSummary.on` | Loganalyse, ausgehend von einem Shape | `record ... from re"..."`, `countBy` |
| `ConfigApp.on` | Kommandozeile und Konfigurationsdatei | Args, YAML, `derive!(Yaml)` |
| `JsonApiClient.on` | JSON- und HTTP-Client | Http, Json, Records |
| `AsyncDownloader.on` | Nebenläufige Futures | Future, do-Notation |
| `ShellPipeline.on` | Pipeline aus Shell-Prozessen | Proc, Dateien lesen und schreiben |
| `ResultValidation.on` | Validierung mit Fehlern | Option, Result |
| `StaticImports.on` | Statische Methoden importieren | `import { Class::method }` |
| `UnitConverter.on` | Einheitenumrechner für die Kommandozeile | Erweiterungsmethoden, Args |
| `SetOperations.on` | Mengenalgebra | Methoden von `Set` (Vereinigung, Schnitt, Differenz) |
| `PrimitivePredicate.on` | Filtern mit einem Prädikat über einem primitiven Typ | `java.util.function.Predicate[Int]`, `removeIf` |
| `PrimitiveFunctionalInterfaces.on` | Funktionale Java-Interfaces mit primitiven Typen | `Predicate`, `Supplier`, `Function` mit primitiven Typargumenten |
| `SortWithPrimitiveComparator.on` | Sortieren mit einem Komparator über einem primitiven Typ | `java.util.Comparator[Int]`, Brücke für primitive Lambdas |
| `CollectionUtilities.on` | Hilfsmittel für Maps und Listen | Methoden von `Map` (`mapValues`), eigene Sortierung |
| `FizzBuzz.on` | Das klassische FizzBuzz | Schleifen, Modulo, Bedingungen |
| `Fibonacci.on` | Fibonacci, rekursiv und iterativ | Rekursion, Schleifen, `Timing` |
| `DataClass.on` | Vorführung von `equals`/`hashCode`/`copy` bei Records | Records, `toString`, `copy` |
| `Bidirectional.on` | Ein Record, alle Richtungen | `from re"..."`, `derive!(Json, Yaml)`, `ensures result` |
| `CsvProcessor.on` | CSV-Kopfzeile lesen und aggregieren | `Csv::parseWithHeader` |
| `CliArgsDemo.on` | Argumente von Hand auswerten | `onion.Args` |
| `FileWordCounter.on` | Wörter einer Datei zählen | Dateien lesen, `BufferedReader` |
| `Generics.on` | Generische Klasse Box | Generische Klassen, Typparameter |
| `PairSample.on` | Generische Klasse Pair | Generische Klassen, mehrere Typparameter |
| `Extension.on` | Erweiterungsmethoden für einen eingebauten Typ | `extension`-Blöcke |
| `NullSafety.on` | Nullbare Typen und sichere Navigation | `T?`, Operator `?.` für sichere Aufrufe |
| `ValVarInference.on` | Typinferenz mit `val`/`var` | Lokale Typinferenz, veränderlich und unveränderlich |
| `PrimitivePrint.on` | Primitive Werte ausgeben | `IO::println`/`IO::print` |
| `FunctionTypesSample.on` | Parameter mit Funktionstyp | Funktionstypen, Lambdas |
| `JavaCollectionsSample.on` | Zusammenspiel mit Java-Collections | `java.util.ArrayList`, `Collections` |
| `JavaGenerics.on` | Zusammenspiel mit Java-Generics | `java.util.ArrayList[String]` |
| `GuessNumber.on` | Zahlenratespiel | `BufferedReader`, Kontrollfluss |
| `TodoApp.on` | Interaktive Aufgabenliste im Terminal | `ArrayList`, Ein- und Ausgabe über die Konsole |
| `HttpJsonClient.on` | HTTP- und JSON-Client | `onion.Http` |
| `RegexLogParser.on` | Logzeilen auswerten | `re"..."`-Muster mit regulären Ausdrücken in `match` |
| `RecordLaws.on` | Regeln eines Records, beim Kompilieren geprüft | `ensures result` an einer `static def` |
| `SchemePrefix.on` | Selbst definierte Literale mit Präfix | Rohe Zeichenkettenliterale `prefix"..."` |
| `ShapeFirst.on` | Rundgang durch das Skripten mit Shapes | `re"..."`, Verkettung, do-Notation, automatische Kommandozeile |
| `FixedWidthDemo.on` | Selbst geschriebene `Shape`-Instanz | `onion.Shape`, Outcome/Defect, `printable` |
| `JsonYamlShapeDemo.on` | Benanntes JSON-/YAML-Shape an einem Record | `shape name = json`/`yaml` |
| `ConfigEditDemo.on` | Konfiguration verlustfrei bearbeiten | Lens, `Residue`, Kommentare und Reihenfolge bleiben erhalten |
| `BrokenLogDemo.on` | Loganalyse mit teilweisen Fehlschlägen | `onion.Shape`, `Outcome::values`/`defects` |
| `ToolDemo.on` | Kommandozeilenprogramm, abgeleitet aus einer `tool`-Deklaration | `tool`, Berechtigungen, `--help`/`--contract`/`--plan` |
| `ArchiveDemo.on` | Zip packen und entpacken, gzip hin und zurück | `onion.Archive` |

<!-- en: 64374b13fb -->
## Lernpfad

<!-- en: 352073fab0 -->
### Einstieg

1. Beginnen Sie mit `Hello.on` - Grundlegende Syntax
2. Probieren Sie `Array.on` aus - Datenstrukturen
3. Erkunden Sie `Foreach.on` - Iteration

<!-- en: 339f59edb9 -->
### Fortgeschritten

1. Studieren Sie `Factorial.on` - Rekursion
2. Lernen Sie mit `LineFilter.on` - Lambdas
3. Lesen Sie `Bean.on` - Objektorientierte Muster
4. Probieren Sie `UnitConverter.on` aus - Erweiterungsmethoden und Argumente

<!-- en: 750008ab2d -->
### Für Erfahrene

1. Analysieren Sie `Calculator.on` - Programmierung grafischer Oberflächen
2. Verstehen Sie `Delegation.on` - Entwurfsmuster
3. Untersuchen Sie `LineCounter.on` - Dateiverarbeitung

<!-- en: 5c60492c7e -->
### Praxis

1. `ConfigApp.on` - Einen Konfigurationslader für die Kommandozeile bauen
2. `JsonApiClient.on` - JSON lesen und HTTP-APIs aufrufen
3. `AsyncDownloader.on` - Aufgaben nebenläufig ausführen
4. `ShellPipeline.on` - Shell-Befehle koordinieren
5. `ResultValidation.on` - Fehler funktional behandeln

<!-- en: f428f63719 -->
## Nächste Schritte

- [Einfache Programme](basic.md) - Kleine Programme zum Einstieg
- [Objektorientierte Beispiele](oop.md) - Objektorientierter Code
- [Funktionale Programmierung](functional.md) - Funktionale Programmierung
- [Skripte und Kommandozeile](scripting.md) - Kommandozeile und Prozessautomatisierung
- [JSON und HTTP](json-http.md) - Netzwerk und Datenformate
- [Asynchronität und Nebenläufigkeit](async.md) - Nebenläufige Programmierung
- [Fehlerbehandlung](error-handling.md) - Validierung und Fehler
