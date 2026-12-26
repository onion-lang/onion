<!-- en: 3a3e7f0a17 -->
# Esempi di base

Programmi semplici che mostrano le funzionalità fondamentali di Onion.

<!-- en: d1de0fb871 -->
## Hello World

Il programma Onion più semplice:

**File: `Hello.on`**
```onion
println("Hello")
```

**Esegui:**
```bash
onion Hello.on
```

**Output:**
```
Hello
```

<!-- en: 20461a0072 -->
## Array

Lavorare con gli array:

**File: `Array.on`**
```onion
val array: String[] = new String[3]
array[0] = "A"
array[1] = "B"
array[2] = "C"

for var i: Int = 0; i < array.length; i = i + 1 {
  println(array[i])
}
```

**Argomenti:**
- Dichiarazione e inizializzazione di array
- Accesso tramite indice
- Ciclo for con la proprietà `.length`

<!-- en: 436053cd7a -->
## Concatenazione di stringhe

Operazioni sulle stringhe e iterazione di liste:

**File: `StringCat.on`**
```onion
val list: List[String] = ["a", "b", "c", "d", "e", "f", "g"];
for var i: Int = 0; i < list.size; i = i + 1 {
  System::out.println("list[" + i + "] = " + list[i]);
}
```

**Argomenti:**
- Letterali di lista
- Concatenazione di stringhe con `+`
- Proprietà `.size`
- Output di sistema

<!-- en: 0fd0550852 -->
## Input dell'utente

Leggere l'input dell'utente:

**File: `ReadLine.on`**
```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

**Esegui:**
```bash
onion ReadLine.on
```

**Interazione:**
```
What's your name? Alice
Hello, Alice!
```

**Argomenti:**
- `IO::readln()` per leggere l'input
- Concatenazione di stringhe
- Programmi interattivi

<!-- en: cc568ae6f7 -->
## Liste dinamiche

Far crescere una lista con l'operatore di aggiunta `<<`:

**File: `List.on`**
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

**Argomenti:**
- Creare una lista vuota
- Operatore di aggiunta `<<`
- Accesso alle collezioni tramite indice

<!-- en: 332264cb72 -->
## Ciclo foreach

Ciclo for avanzato con le collezioni:

**File: `Foreach.on`**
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

**Output:**
```
hello
world
onion
```

**Argomenti:**
- Sintassi del ciclo `foreach`
- Annotazioni di tipo nei cicli
- Chiamate di metodi sulle variabili del ciclo

<!-- en: 32e2905421 -->
## Pattern matching

Usare l'istruzione `match`:

**File: `Match.on`**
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

**Argomenti:**
- Istruzione `match`
- Più valori per ogni case
- `case _` per tutto il resto
- Conversione con `as`
- Funzione `Math::random()`

<!-- en: cb6e8c3d41 -->
## Esempio completo: elaborare un array

Combinare più concetti:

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

**Output:**
```
Even numbers:
10
20
30
40
50
```

<!-- en: b2c63dae61 -->
## Esempio completo: una semplice calcolatrice

```onion
val x: Int = 10
val y: Int = 3

println("Addition: " + (x + y))
println("Subtraction: " + (x - y))
println("Multiplication: " + (x * y))
println("Division: " + (x / y))
println("Modulo: " + (x % y))
```

**Output:**
```
Addition: 13
Subtraction: 7
Multiplication: 30
Division: 3
Modulo: 1
```

<!-- en: b404a9b81b -->
## Elaborare CSV

Leggere dati CSV e calcolare una semplice aggregazione:

**File: `CsvProcessor.on`**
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

**Argomenti:**
- Lettura di CSV con `Csv::parseWithHeader`
- Iterare su una `List[Map[String, String]]`
- Convertire stringhe in interi con `JInt::parseInt`
- Accesso ai campi sicuro rispetto a null

<!-- en: 8917a0c3e9 -->
## Leggere log con le espressioni regolari

Estrarre valori numerici da un testo con le espressioni regolari:

**File: `RegexLogParser.on`**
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

**Argomenti:**
- `Regex::findFirst` per cercare corrispondenze
- Estrarre parti di stringa con `substring`
- Aggregare i valori di una lista

<!-- en: 200774d257 -->
## Prossimi passi

- [Esempi OOP](oop.md) - Programmi orientati agli oggetti
- [Esempi funzionali](functional.md) - Lambda e funzioni di ordine superiore
- [Guida al linguaggio](../guide/overview.md) - Le funzionalità in profondità
