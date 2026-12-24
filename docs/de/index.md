<!-- en: 1466db9c49 -->
# Die Programmiersprache Onion

![Build Status](https://github.com/onion-lang/onion/actions/workflows/build.yml/badge.svg?branch=main)

**Skripte, die zu Programmen heranwachsen.** Onion ist eine statisch typisierte Sprache, die auf der JVM läuft und Java direkt aufruft.

- **Beginnen Sie mit einer Datei.** `onion hello.on` prüft die Typen und führt sie aus. Ein typisiertes `main` ist bereits ein Kommandozeilenprogramm mit `--help`.
- **Machen Sie ein Projekt daraus.** `onion init` ergänzt ein Manifest und Tests, `onion add` holt Maven-Bibliotheken dazu. Die Sprache bleibt dieselbe.
- **Geben Sie es weiter.** [`onion package`](tools/project-cli.md#onion-package) schreibt ein einziges Jar, das nur Java braucht.

<!-- en: 31c2a15e2b -->
## Wichtige Merkmale

- **Statisch typisiert** - Fehler fallen beim Kompilieren auf, mit lokaler Typinferenz
- **Null-Sicherheit** - Nullbare Typen (`T?`), sichere Aufrufe (`?.`) und sicherer Indexzugriff (`?[]`), Elvis (`?:`), Nicht-null-Zusicherung (`!!`), Smart Casts und Generics, die nullbare Typen unterscheiden
- **Datentypen** - Records (generisch, destrukturierbar), Enums mit Daten und Pattern Matching, das bei versiegelten Hierarchien auf Vollständigkeit geprüft wird
- **Records in beide Richtungen** - Eine einzige Deklaration `record ... from re"..." derive!(Json, Yaml)` liefert Lesen und Schreiben, auch für JSON und YAML, in *beide* Richtungen
- **Spezifikationen zur Kompilierzeit** - Der Compiler führt Prädikate mit `ensures result` beim Bauen aus. Invarianten wie `parse∘format == id` prüft also die Maschine
- **Knappe Klassen** - Primärkonstruktoren: `class Point(val x: Int, val y: Int)`
- **Typklassen** - `trait` / `instance` mit Dictionary-Übergabe für eingeschränkte Generics (`sum[T: Numeric]`)
- **Objektorientiert** - Klassen, Vererbung, Interfaces und überladene Methoden
- **Funktionale Elemente** - Lambda-Ausdrücke, Closures und Funktionen als Werte
- **Monadische Komposition** - Do-Notation für die Typen Option, Result und Future
- **Asynchrone Programmierung** - Eingebauter Typ Future mit funktionalen Kombinatoren
- **Zusammenspiel mit Java** - Direkter Zugriff auf Java-Bibliotheken und -Frameworks
- **Ziel JVM** - Kompiliert zu effizientem JVM-Bytecode
- **Knappe Syntax** - Klarer, lesbarer Code mit nachgestellten Lambdas

<!-- en: a82f5f74c7 -->
## Kurzes Beispiel

```onion
// Hello World
println("Hello, World!")

// Class definition with inheritance
class Calculator extends JFrame conforms ActionListener {
  var result: Long

  public:
    def this {
      // Constructor logic
      this.result = 0L;
    }

    def calculate(x: Long, y: Long): Long {
      return x + y;
    }
}

// Lambda expressions
val filter: String -> Boolean = (line: String) -> {
  return line.startsWith("ERROR");
}

// Pattern matching with match
val value = 3
value match {
  case 0 | 1 | 2 =>
    println("Low")
  case 3 | 4 | 5 =>
    println("Medium")
  case _ =>
    println("High")
}

// Do notation for monadic composition
val result: Option[Int] = do[Option] {
  x <- parseNumber("42")
  y <- parseNumber("10")
  yield x + y
}

// Async programming with Future
val future: Future[String] = Future::async { fetchData() }
future.map { data -> processData(data) }
      .onSuccess { result -> println(result) }

// Null safety with safe call operator
val name: String? = getUserName()  // Nullable type
val upper: Object? = name?.toUpperCase()  // Safe call - returns null if name is null
val display: String = name ?: "unknown"  // Elvis operator for default value
```

<!-- en: 8db648a689 -->
## Erste Schritte

- [Installationsanleitung](getting-started/installation.md) - Onion auf Ihrem System einrichten
- [Tutorial Hallo Welt](getting-started/hello-world.md) - Ihr erstes Onion-Programm
- [Schnellstart](getting-started/quick-start.md) - Das Wesentliche der Sprache
- Umstieg von [Java](guide/from-java.md), [Kotlin](guide/from-kotlin.md) oder [Python](guide/from-python.md) - Was man anders schreibt

<!-- en: 19d98fe2b1 -->
## Sprachführer

- [Überblick](guide/overview.md) - Philosophie und Entwurf der Sprache
- [Grundlegende Syntax](guide/basic-syntax.md) - Variablen, Operatoren und Ausdrücke
- [Variablen und Typen](guide/variables-and-types.md) - Typsystem und Typangaben
- [Null-Sicherheit](guide/null-safety.md) - Nullbare Typen (`T?`) und der Operator für sichere Aufrufe (`?.`)
- [Kontrollfluss](guide/control-flow.md) - if, while, for, foreach, match und Do-Notation
- [Funktionen](guide/functions.md) - Funktionsdefinitionen und Lambda-Ausdrücke
- [Lambda-Ausdrücke](guide/lambda-expressions.md) - Closures und nachgestellte Lambdas
- [Klassen und Objekte](guide/classes-and-objects.md) - Objektorientierte Programmierung
- [Vererbung](guide/inheritance.md) - Unterklassen und das Implementieren von Interfaces
- [Collections](guide/collections.md) - Listen, Maps und eingebaute Verarbeitungsketten
- [Typklassen](guide/type-classes.md) - `trait`, `instance` und eingeschränkte Generics
- [Zusammenspiel mit Java](guide/java-interop.md) - Java-Bibliotheken verwenden
- [Shapes](guide/shapes.md) - Benannte Grenzen: lesen, schreiben und jeden Grund für einen Lesefehler erfahren
- [Skripte](guide/scripting.md) - Literale re""/file"", derive!, Prüfungen beim Bauen, Pipelines und automatische Kommandozeile

<!-- en: 88af174a84 -->
## Arbeiten mit Onion

- [Testen](guide/testing.md) - Tests, Attrappen, Server und Regeln, die beim Bauen geprüft werden
- [Debuggen](guide/debugging.md) - Fehlerberichte, Haltepunkte und Programme, die hängen bleiben
- [Datenbanken](guide/database.md) - Records aus SQL, Transaktionen, Pools und Tests
- [Im Produktivbetrieb](guide/production.md) - Docker, Einstellungen, Logs, Metriken, Health Checks und sauberes Beenden
- [Stilrichtlinien](guide/style.md) - Namen, Layout und welche Schreibweise man wählt

<!-- en: 43798aeac5 -->
## Beispiele

- [Überblick](examples/overview.md) - Sammlung von Beispielprogrammen
- [Einfache Programme](examples/basic.md) - Hallo Welt, Arrays, Schleifen, Ein- und Ausgabe
- [Objektorientierte Beispiele](examples/oop.md) - Klassen, Vererbung, Interfaces, Delegation
- [Funktionale Programmierung](examples/functional.md) - Lambdas, Closures, Rekursion, Do-Notation, Future
- [Skripte und Kommandozeile](examples/scripting.md) - Argumente, Prozesse starten, Dateien
- [JSON und HTTP](examples/json-http.md) - JSON/YAML lesen, Grundlagen des HTTP-Clients
- [Asynchronität und Nebenläufigkeit](examples/async.md) - Futures, asynchrone Komposition, Do-Notation
- [Fehlerbehandlung](examples/error-handling.md) - Option, Result und Muster für Validierung

<!-- en: e584aa913b -->
## Werkzeuge

- [Compiler (onionc)](tools/compiler.md) - Kompiliert Onion-Quelldateien zu .class-Dateien
- [Skriptstarter (onion)](tools/script-runner.md) - Führt Onion-Skripte direkt aus (kompilieren und ausführen)
- [Projekt-CLI (onion new/build/run/test/clean)](tools/project-cli.md) - Projekte mit mehreren Dateien, Konvention vor Konfiguration
- [REPL](tools/repl.md) - Interaktive Umgebung zum Ausprobieren
- [Continuous Integration](tools/github-actions.md) - Onion in GitHub Actions installieren und jeden Push prüfen

<!-- en: 7fb9521d8b -->
## Referenz

- [Sprachspezifikation](reference/specification.md) - Vollständige Spezifikation von Onion
- [Standardbibliothek](reference/stdlib.md) - IO, Option, Result, Future und mehr
- [Aufbau des Compilers](reference/compiler-architecture.md) - Wie der Compiler arbeitet
- [Fehlercodes](reference/error-codes.md) - Häufige Kompilierfehler und ihre Behebung
- [Effekte](reference/effects.md) - Das Vokabular der Effekte, die Effekttabelle und `--effects`
- [Im Inneren des Compilers](compiler/tail-call-optimization.md) - Optimierung von Endaufrufen

<!-- en: f6a55f6c84 -->
## Mitwirken

- [Entwicklungsleitfaden](contributing/development.md) - Wie Sie zu Onion beitragen
- [Aus dem Quellcode bauen](contributing/building.md) - Den Compiler aus dem Quellcode bauen
- [Veröffentlichen](RELEASING.md) - Ablauf einer Veröffentlichung

<!-- en: bc9b663c75 -->
## Designnotizen

- [Typklassen](design/type-classes.md) - `trait`/`instance`, Kohärenz und Dictionary-Übergabe
- [Entwurf der Generics](GENERICS_DESIGN.md) - Generics auf Basis von Type Erasure
- [Qualitätsmaßstab](quality-bar.md) - Messbare Kennzahlen für praktische Qualität

<!-- en: 8aff2b2923 -->
## Geschichte des Projekts

Onion begann 2005 in Java. Heute sind Compiler, Werkzeuge, Tests und Build in Onion geschrieben, und der Compiler übersetzt seinen eigenen Quellcode. Auch die Laufzeitbibliothek ist Onion.

1. **Parsen** - Der handgeschriebene Onion-Parser erzeugt einen untypisierten AST.
2. **Umschreiben** - Normalisierung und Umformung des AST
3. **Typprüfung** - Typinferenz, Auflösung von Namen und Überladungen, Aufbau des typisierten AST
4. **Optimierung von Endaufrufen** - Macht aus direkter Rekursion Schleifen
5. **Optimierung wechselseitiger Rekursion** - Macht aus `@TailRecursive`-Gruppen Zustandsautomaten
6. **Codeerzeugung** - Erzeugt Bytecode über ASM direkt aus dem typisierten AST
7. **Vertragsprüfung** - Führt Prüfungen wie Prädikate mit Stichproben an den erzeugten Klassen aus

<!-- en: dbec3506a8 -->
## Community

- [GitHub-Repository](https://github.com/onion-lang/onion)
- [Issue-Tracker](https://github.com/onion-lang/onion/issues)
- [Leitfaden zum Mitwirken](contributing/development.md)

<!-- en: 37b54a9e16 -->
## Lizenz

Onion ist Open-Source-Software. Einzelheiten stehen in [LICENSE](https://github.com/onion-lang/onion/blob/main/LICENSE).

Diese Software enthält Software, die von der [Apache Software Foundation](http://www.apache.org/) entwickelt wurde.
