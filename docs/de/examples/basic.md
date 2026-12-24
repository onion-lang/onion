<!-- en: 3a3e7f0a17 -->
# Einfache Programme

Einfache Programme, die die grundlegenden Merkmale von Onion zeigen.

<!-- en: d1de0fb871 -->
## Hello World

Das einfachste Onion-Programm:

**Datei: `Hello.on`**
```onion
println("Hello")
```

**Ausführen:**
```bash
onion Hello.on
```

**Ausgabe:**
```
Hello
```

<!-- en: 20461a0072 -->
## Arrays

Mit Arrays arbeiten:

**Datei: `Array.on`**
```onion
val array: String[] = new String[3]
array[0] = "A"
array[1] = "B"
array[2] = "C"

for var i: Int = 0; i < array.length; i = i + 1 {
  println(array[i])
}
```

**Themen:**
- Arrays deklarieren und initialisieren
- Zugriff über den Index
- for-Schleife mit der Eigenschaft `.length`

<!-- en: 436053cd7a -->
## Zeichenketten verketten

Zeichenkettenoperationen und Iteration über Listen:

**Datei: `StringCat.on`**
```onion
val list: List[String] = ["a", "b", "c", "d", "e", "f", "g"];
for var i: Int = 0; i < list.size; i = i + 1 {
  System::out.println("list[" + i + "] = " + list[i]);
}
```

**Themen:**
- Listenliterale
- Zeichenketten mit `+` verketten
- Eigenschaft `.size`
- Systemausgabe

<!-- en: 0fd0550852 -->
## Benutzereingabe

Eingaben des Benutzers lesen:

**Datei: `ReadLine.on`**
```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

**Ausführen:**
```bash
onion ReadLine.on
```

**Dialog:**
```
What's your name? Alice
Hello, Alice!
```

**Themen:**
- `IO::readln()` für Eingaben
- Zeichenketten verketten
- Interaktive Programme

<!-- en: cc568ae6f7 -->
## Dynamische Listen

Eine Liste mit dem Anhängeoperator `<<` wachsen lassen:

**Datei: `List.on`**
```onion
val list: List[String] = [];

list << "a";
list << "b";
list << "c";
list << "d";

for var i: Int = 0; i < list.size; i = i + 1 {
  System::out.println(list[i]);
}
```

**Themen:**
- Eine leere Liste anlegen
- Anhängeoperator `<<`
- Zugriff auf Collections über den Index

<!-- en: 332264cb72 -->
## foreach-Schleife

Erweiterte for-Schleife für Collections:

**Datei: `Foreach.on`**
```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]
list << "HELLO";
list << "WORLD";
list << "ONION";

foreach object: String in list {
  println(object.toLowerCase())
}
```

**Ausgabe:**
```
hello
world
onion
```

**Themen:**
- Syntax der `foreach`-Schleife
- Typangaben in Schleifen
- Methodenaufrufe auf der Schleifenvariablen

<!-- en: 32e2905421 -->
## Musterabgleich

Die `match`-Anweisung verwenden:

**Datei: `Match.on`**
```onion
val value: Int = (Math::random() * 10) as Int

value match {
  case 0 | 1 | 2 | 3 =>
    println("Low: " + value)
  case 4 | 5 | 6 =>
    println("Medium: " + value)
  case 7 | 8 | 9 =>
    println("High: " + value)
  case _ =>
    println("Out of range: " + value)
}
```

**Themen:**
- `match`-Anweisung
- Mehrere Werte pro Fall
- `case _` für alles Übrige
- Typumwandlung mit `as`
- Funktion `Math::random()`

<!-- en: cb6e8c3d41 -->
## Vollständiges Beispiel: Array-Verarbeitung

Mehrere Konzepte kombinieren:

```onion
import { java.util.ArrayList; }

// Create numbers list
val numbers: java.util.List[Int] = [10, 20, 30, 40, 50]

// Filter even numbers
val evens: ArrayList[Integer] = new ArrayList[Integer]
foreach num: Int in numbers {
  if num % 2 == 0 {
    evens << num
  }
}

// Print results
println("Even numbers:")
foreach even: Object in evens {
  println((even as Int))
}
```

**Ausgabe:**
```
Even numbers:
10
20
30
40
50
```

<!-- en: b2c63dae61 -->
## Vollständiges Beispiel: einfacher Taschenrechner

```onion
val x: Int = 10
val y: Int = 3

println("Addition: " + (x + y))
println("Subtraction: " + (x - y))
println("Multiplication: " + (x * y))
println("Division: " + (x / y))
println("Modulo: " + (x % y))
```

**Ausgabe:**
```
Addition: 13
Subtraction: 7
Multiplication: 30
Division: 3
Modulo: 1
```

<!-- en: b404a9b81b -->
## CSV-Verarbeitung

CSV-Daten lesen und einen einfachen Gesamtwert berechnen:

**Datei: `CsvProcessor.on`**
```onion
import {
  java.lang.Integer as JInt;
}

class CsvProcessor {
public:
  static def main(args: String[]): String {
    val input = "name,score\nAlice,85\nBob,92\nCharlie,78\nDiana,95\n"
    val rows = Csv::parseWithHeader(input)

    var total: Int = 0
    var count: Int = 0
    for var i: Int = 0; i < rows.size(); i = i + 1 {
      val row = rows.get(i)
      val scoreText = row.get("score")
      if (scoreText != null) {
        total = total + JInt::parseInt(scoreText)
        count = count + 1
      }
    }

    var average: Int = 0
    if (count > 0) {
      average = total / count
    }
    return "Processed " + count.toString() + " rows, average score = " + average.toString()
  }
}
```

**Themen:**
- CSV lesen mit `Csv::parseWithHeader`
- Über eine `List[Map[String, String]]` iterieren
- Zeichenketten mit `JInt::parseInt` in Ganzzahlen umwandeln
- Null-sicherer Zugriff auf Felder

<!-- en: 8917a0c3e9 -->
## Logs mit regulären Ausdrücken auswerten

Zahlenwerte mit regulären Ausdrücken aus Text ziehen:

**Datei: `RegexLogParser.on`**
```onion
import {
  java.lang.Integer as JInt;
}

class RegexLogParser {
public:
  static def main(args: String[]): String {
    val logs = [
      "[INFO] request took 45ms",
      "[WARN] request took 120ms",
      "[INFO] request took 30ms"
    ]

    val pattern = "\\d+ms"
    var total: Int = 0
    var count: Int = 0

    for var i: Int = 0; i < logs.size(); i = i + 1 {
      val line = logs.get(i)
      val match = Regex::findFirst(line, pattern)
      if (match.length() > 0) {
        val msText = match.substring(0, match.length() - 2)
        total = total + JInt::parseInt(msText)
        count = count + 1
      }
    }

    var average: Int = 0
    if (count > 0) {
      average = total / count
    }
    return "Average response time: " + average.toString() + "ms"
  }
}
```

**Themen:**
- `Regex::findFirst` für die Mustersuche
- Zeichenketten zuschneiden mit `substring`
- Werte einer Liste zusammenfassen

<!-- en: 200774d257 -->
## Nächste Schritte

- [Objektorientierte Beispiele](oop.md) - Objektorientierte Programme
- [Funktionale Programmierung](functional.md) - Lambdas und Funktionen höherer Ordnung
- [Sprachführer](../guide/overview.md) - Die Merkmale im Detail
