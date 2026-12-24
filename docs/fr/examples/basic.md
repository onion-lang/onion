<!-- en: 3a3e7f0a17 -->
# Programmes de base

Des programmes simples qui illustrent les fonctionnalités fondamentales d'Onion.

<!-- en: d1de0fb871 -->
## Hello World

Le programme Onion le plus simple :

**Fichier : `Hello.on`**
```onion
println("Hello")
```

**Exécution :**
```bash
onion Hello.on
```

**Sortie :**
```
Hello
```

<!-- en: 20461a0072 -->
## Tableaux

Travailler avec des tableaux :

**Fichier : `Array.on`**
```onion
val array: String[] = new String[3]
array[0] = "A"
array[1] = "B"
array[2] = "C"

for var i: Int = 0; i < array.length; i = i + 1 {
  println(array[i])
}
```

**Sujets :**
- Déclaration et initialisation de tableaux
- Accès par indice
- Boucle for avec la propriété `.length`

<!-- en: 436053cd7a -->
## Concaténation de chaînes

Opérations sur les chaînes et parcours de listes :

**Fichier : `StringCat.on`**
```onion
val list: List[String] = ["a", "b", "c", "d", "e", "f", "g"];
for var i: Int = 0; i < list.size; i = i + 1 {
  System::out.println("list[" + i + "] = " + list[i]);
}
```

**Sujets :**
- Littéraux de liste
- Concaténation de chaînes avec `+`
- Propriété `.size`
- Sortie système

<!-- en: 0fd0550852 -->
## Saisie utilisateur

Lire une saisie de l'utilisateur :

**Fichier : `ReadLine.on`**
```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

**Exécution :**
```bash
onion ReadLine.on
```

**Interaction :**
```
What's your name? Alice
Hello, Alice!
```

**Sujets :**
- `IO::readln()` pour la saisie
- Concaténation de chaînes
- Programmes interactifs

<!-- en: cc568ae6f7 -->
## Listes dynamiques

Agrandir une liste avec l'opérateur d'ajout `<<` :

**Fichier : `List.on`**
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

**Sujets :**
- Créer une liste vide
- Opérateur d'ajout `<<`
- Accès par indice aux collections

<!-- en: 332264cb72 -->
## Boucle foreach

Boucle for améliorée pour les collections :

**Fichier : `Foreach.on`**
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

**Sortie :**
```
hello
world
onion
```

**Sujets :**
- Syntaxe de la boucle `foreach`
- Annotations de type dans les boucles
- Appels de méthodes sur la variable de boucle

<!-- en: 32e2905421 -->
## Filtrage par motif

Utiliser l'instruction `match` :

**Fichier : `Match.on`**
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

**Sujets :**
- Instruction `match`
- Plusieurs valeurs par cas
- `case _` pour tout le reste
- Conversion avec `as`
- Fonction `Math::random()`

<!-- en: cb6e8c3d41 -->
## Exemple complet : traitement de tableaux

Combiner plusieurs notions :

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

**Sortie :**
```
Even numbers:
10
20
30
40
50
```

<!-- en: b2c63dae61 -->
## Exemple complet : calculatrice simple

```onion
val x: Int = 10
val y: Int = 3

println("Addition: " + (x + y))
println("Subtraction: " + (x - y))
println("Multiplication: " + (x * y))
println("Division: " + (x / y))
println("Modulo: " + (x % y))
```

**Sortie :**
```
Addition: 13
Subtraction: 7
Multiplication: 30
Division: 3
Modulo: 1
```

<!-- en: b404a9b81b -->
## Traitement de CSV

Analyser des données CSV et calculer un agrégat simple :

**Fichier : `CsvProcessor.on`**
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

**Sujets :**
- Analyse de CSV avec `Csv::parseWithHeader`
- Parcourir une `List[Map[String, String]]`
- Convertir des chaînes en entiers avec `JInt::parseInt`
- Accès aux champs sans risque de null

<!-- en: 8917a0c3e9 -->
## Analyse de journaux avec des expressions régulières

Extraire des valeurs numériques d'un texte avec des expressions régulières :

**Fichier : `RegexLogParser.on`**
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

**Sujets :**
- `Regex::findFirst` pour la recherche de motifs
- Découpage de chaînes avec `substring`
- Agréger les valeurs d'une liste

<!-- en: 200774d257 -->
## Étapes suivantes

- [Exemples orientés objet](oop.md) - Programmes orientés objet
- [Programmation fonctionnelle](functional.md) - Lambdas et fonctions d'ordre supérieur
- [Guide du langage](../guide/overview.md) - Les fonctionnalités en profondeur
