<!-- en: cc47cf2bc1 -->
# Überblick über die Sprache

**Skripte, die zu Programmen heranwachsen.** Onion ist eine statisch typisierte Sprache, die auf der JVM läuft und Java direkt aufruft.

Wer schon Java, Kotlin oder Scala geschrieben hat, wird das meiste auf dieser Seite wiedererkennen: Klassen, Interfaces, Generics und Lambdas funktionieren wie erwartet. Diese Seite geht das zügig durch, damit Sie schnell zu dem kommen, was anders ist.

<!-- en: a4292f086d -->
## Wofür Onion gedacht ist

Onion ist für Programme gedacht, die klein anfangen und vielleicht nicht klein bleiben. Die Sprache ist in jeder Größe dieselbe:

| Stufe | Was Sie tun | Was Sie haben |
|---|---|---|
| Skript | `onion report.on` | Eine typgeprüfte Datei; ein typisiertes `main` gibt ihr Optionen und `--help` |
| Projekt | `onion init`, `onion test`, `onion add` | Mehrere Dateien, Tests, Maven-Bibliotheken |
| Veröffentlichung | `onion package` | Ein jar, das allein mit Java läuft |

Zur ersten Stufe siehe [Skripte](scripting.md), zu den beiden anderen die [Projekt-CLI](../tools/project-cli.md).

<!-- en: 161115a6e2 -->
## Externe Daten lesen

Skripte wie Dienste lesen Text von außen. Die meisten Sprachen geben Ihnen an der Grenze einen `String` (eine Logzeile, einen JSON-Body, ein Kommandozeilenargument) und überlassen Ihnen den Rest. Bei Onion beschreiben Sie diese Grenze einmal. Aus dieser einen Beschreibung entstehen das Lesen, das Schreiben, die Fehlermeldungen und die CLI.

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

val each = file"access.log".eachLine(Access::common())
val rows = Outcome::values(each)      // the lines that read
val bad  = Outcome::defects(each)     // the ones that didn't, with line numbers
```

Ein Log mit tausend Zeilen, von denen fünf beschädigt sind, liefert Ihnen 995 Datensätze **und** die fünf, die sich nicht lesen ließen. Die meisten Werkzeuge liefern Ihnen 995 Datensätze und keinen Hinweis darauf, dass es die anderen fünf gab.

Diese Idee wird unter [Shapes](shapes.md) erklärt. Alles Folgende ist die gewöhnliche Sprache.

<!-- en: acae06ca32 -->
## Entwurfsziele

1. **Eine Sprache für jede Größe** - aus einem Skript wird ein Projekt, ohne es neu zu schreiben
2. **Statische Typsicherheit** - Fehler fallen beim Kompilieren auf, und der Code bleibt knapp
3. **Ehrliche Grenzen** - schlägt das Lesen externer Daten fehl, ist das ein Wert, der sagt, wo und warum
4. **Zusammenspiel mit Java** - jede Java-Bibliothek ohne Wrapper verwenden
5. **Beim Bauen geprüft** - mit `ensures result` markierte Prädikate laufen während der Kompilierung
6. **JVM-Leistung** - eine ausgereifte Laufzeitumgebung, keine eigene VM zu installieren

<!-- en: 151398199e -->
## Merkmale der Sprache

<!-- en: aafcba754a -->
### Statisch typisiert

Jede Variable und jeder Ausdruck hat einen Typ, der beim Kompilieren bekannt ist:

```onion
val name = "Alice"          // inferred as String
val age: Int = 30
val scores = [95, 87, 91]   // inferred as List[Int]
```

Zum Typsystem gehören:
- Primitive Typen: `Int`, `Long`, `Double`, `Float`, `Boolean`, `Byte`, `Short`, `Char`
- Referenztypen: Klassen und Interfaces
- Array-Typen: `Type[]`
- Null-Typ: besondere Behandlung von `null`-Werten
- Bottom-Typ: `Nothing` für Ausdrücke, die nie zurückkehren

<!-- en: 1c93b55d80 -->
### Objektorientiert

Onion unterstützt objektorientierte Programmierung vollständig:

```onion
class Animal {
  val name: String

  public:
    def this(n: String) {
      this.name = n
    }

    def speak: String {
      return "Some sound"
    }
}

class Dog(n: String) extends Animal(n) {
  public:
    def speak: String {
      return "Woof!"
    }
}
```

Merkmale:
- **Klassen** - Kapselung von Daten und Verhalten
- **Vererbung** - Einfachvererbung bei Klassen, mehrere Interfaces implementierbar
- **Polymorphie** - Überschreiben und Überladen von Methoden
- **Zugriffskontrolle** - Öffentliche und private Sichtbarkeit
- **Interfaces** - Abstrakte Verträge

<!-- en: 9a23d6d805 -->
### Funktionale Elemente

Onion ist in erster Linie objektorientiert, bietet aber auch Merkmale der funktionalen Programmierung:

```onion
// Lambda expressions
val filter: (Int) -> Boolean = (x: Int) -> { return x > 10; }

// Closures
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1;
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
```

Merkmale:
- **Lambda-Ausdrücke** - Anonyme Funktionen mit der Syntax `(params) -> { body }`
- **Closures** - Funktionen, die Variablen aus dem umgebenden Gültigkeitsbereich einfangen
- **Funktionen als Werte** - Funktionen sind Werte, über die Interfaces `Function0` bis `Function10`

<!-- en: cfb1f49d72 -->
### Die JVM als Ziel

Onion kompiliert direkt zu JVM-Bytecode:

- Kompilierte `.class`-Dateien sind gewöhnliche JVM-Klassen
- Sie lassen sich zusammen mit Java-Klassen in JARs packen
- Sie erben die Leistungsmerkmale der JVM
- Das gesamte Java-Ökosystem steht offen

<!-- en: fe13ae686a -->
### Zusammenspiel mit Java

Direkter, nahtloser Zugriff auf Java:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  javax.swing.JFrame;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val window: JFrame = new JFrame("Title")
```

Das Wichtigste:
- Java-Klassen mit `import { }` importieren
- Java-Objekte mit `new` erzeugen
- Java-Methoden ganz normal aufrufen
- Java-Interfaces implementieren
- Java-Klassen erweitern
- Statische Methoden mit `::` ansprechen

<!-- en: 497e26b67d -->
## Kompilierungsmodell

Der Onion-Compiler arbeitet in mehreren Phasen:

```
Source Code (.on)
    ↓
[Parsing] - Tokens and grammar → Untyped AST
    ↓
[Rewriting] - Normalization → Transformed AST
    ↓
[Type Checking] - Type inference & validation → Typed AST
    ↓
[Code Generation] - ASM bytecode generation → .class files
```

<!-- en: 85c0c2ea0f -->
### Arten der Kompilierung

1. **Dateien kompilieren** (`onionc`) - Erzeugt `.class`-Dateien
2. **Skripte ausführen** (`onion`) - Kompiliert in den Speicher und führt sofort aus
3. **Interaktive REPL** (`onion repl`) - Wertet Ausdrücke interaktiv aus

<!-- en: 05a2f2643c -->
## Die Syntax in Kürze

<!-- en: 9ef152a93b -->
### Felder mit `val` / `var`

Deklarieren Sie Felder mit `val` (unveränderlich) oder `var` (veränderlich) und greifen Sie mit `this.field` darauf zu:

```onion
class Counter {
  var count: Int

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 70c2006c7e -->
### Typangaben mit `:`

Typen stehen nach einem Doppelpunkt. Bei lokalen Deklarationen mit Anfangswert kann der Typ entfallen:

```onion
val variable: Type = value
val inferred = value
def method(param: Type): ReturnType { }
```

<!-- en: a903e9c544 -->
### Statischer Zugriff mit `::`

Statische Methoden und Felder verwenden `::`:

```onion
println("Hello")
Math::random()
System::out.println("Java style")
```

Durch die voreingestellten statischen Importe sind manche Klassenmitglieder ohne `::` verfügbar (zum Beispiel `println("Hello")` aus `onion.IO`). Diese Auswahl ist bewusst klein: reine Hilfsfunktionen und `onion.IO` als einzige Ausnahme für die Konsole. So sieht man einer Zeile mit Nebenwirkungen diese auch an: `Files::readText`, `Http::get`, `DateTime::now` und `System::exit` müssen mit ihrer Klasse geschrieben oder ausdrücklich importiert werden, mit `import { onion.Files::* }` (eine ganze Klasse) oder `import { java.lang.System::exit }` (ein einzelnes Mitglied). Die Liste steht in `src/main/resources/onion/default-static-imports.txt`.

<!-- en: 96a9e816ba -->
### Typumwandlung mit `as`

Typumwandlungen verwenden den Operator `as`:

```onion
val x: Double = 3.14
val y: Int = (x as Int)  // Cast to Int

val obj: Object = "string"
val str: String = (obj as String)  // Cast to String
```

<!-- en: 21722a4357 -->
### Pattern Matching mit `match`

Pattern Matching im Stil von switch:

```onion
value match {
  case 1 | 2 | 3 =>
    println("Small")
  case 4 | 5 | 6 =>
    println("Medium")
  case _ =>
    println("Large")
}
```

<!-- en: 52ac9e56ee -->
## Was ist anders als in Java?

| Merkmal | Java | Onion |
|---------|------|-------|
| Felddeklaration | `Type field` | `val/var field: Type` |
| Variablendeklaration | `Type variable` | `val/var variable[: Type] = value` |
| Statischer Zugriff | `Class.method()` | `Class::method()` |
| Typumwandlung | `(Type) value` | `value as Type` |
| Lambda-Syntax | `(x) -> x + 1` | `x -> x + 1` |
| Pattern Matching | `switch` (Java 14+) | `match` |
| An eine Liste anhängen | `list.add(x)` | `list << x` |

<!-- en: f479f095ff -->
## Aktuelle Einschränkungen

1. **Robustheit** - Der Compiler soll weder abstürzen noch falsch übersetzen. Dafür sorgen ein Mutations-Fuzzer, eine Sammlung nachgestellter Abstürze und Tests zur Korrektheit der Codeerzeugung. Falls Sie doch auf einen Absturz oder eine falsche Übersetzung stoßen, melden Sie bitte ein minimales Beispiel
2. **Generics mit Type Erasure** - Keine Typinformationen zur Laufzeit; Typargumente sind invariant (keine Varianz, keine Wildcards)
3. **Optimierung von Endaufrufen** - Deckt direkte und wechselseitige Selbstrekursion ab, nicht den allgemeinen Continuation-Passing-Stil
4. **Fehlermeldungen** - Manche Fehler werden in einer späteren Phase gemeldet als ideal

Die Beispiele im Verzeichnis `run/` sind geprüft: Sie lassen sich kompilieren und laufen korrekt.

<!-- en: 09b2a7b422 -->
## Nächste Schritte

- [Grundlegende Syntax](basic-syntax.md) - Die Grundlagen lernen
- [Klassen und Objekte](classes-and-objects.md) - Objektorientierte Programmierung
- [Zusammenspiel mit Java](java-interop.md) - Mit Java-Bibliotheken arbeiten
