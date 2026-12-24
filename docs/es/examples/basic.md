<!-- en: 3a3e7f0a17 -->
# Programas básicos

Programas sencillos que muestran las características fundamentales de Onion.

<!-- en: d1de0fb871 -->
## Hello World

El programa más sencillo de Onion:

**Archivo: `Hello.on`**
```onion
println("Hello")
```

**Ejecución:**
```bash
onion Hello.on
```

**Salida:**
```
Hello
```

<!-- en: 20461a0072 -->
## Arrays

Trabajar con arrays:

**Archivo: `Array.on`**
```onion
val array: String[] = new String[3]
array[0] = "A"
array[1] = "B"
array[2] = "C"

for var i: Int = 0; i < array.length; i = i + 1 {
  println(array[i])
}
```

**Temas:**
- Declaración e inicialización de arrays
- Acceso por índice
- Bucle for con la propiedad `.length`

<!-- en: 436053cd7a -->
## Concatenación de cadenas

Operaciones con cadenas e iteración de listas:

**Archivo: `StringCat.on`**
```onion
val list: List[String] = ["a", "b", "c", "d", "e", "f", "g"];
for var i: Int = 0; i < list.size; i = i + 1 {
  System::out.println("list[" + i + "] = " + list[i]);
}
```

**Temas:**
- Literales de lista
- Concatenación de cadenas con `+`
- Propiedad `.size`
- Salida del sistema

<!-- en: 0fd0550852 -->
## Entrada del usuario

Leer la entrada del usuario:

**Archivo: `ReadLine.on`**
```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

**Ejecución:**
```bash
onion ReadLine.on
```

**Interacción:**
```
What's your name? Alice
Hello, Alice!
```

**Temas:**
- `IO::readln()` para leer la entrada
- Concatenación de cadenas
- Programas interactivos

<!-- en: cc568ae6f7 -->
## Listas dinámicas

Ampliar una lista con el operador de adición `<<`:

**Archivo: `List.on`**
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

**Temas:**
- Crear una lista vacía
- Operador de adición `<<`
- Acceso por índice en colecciones

<!-- en: 332264cb72 -->
## Bucle foreach

Bucle for mejorado para colecciones:

**Archivo: `Foreach.on`**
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

**Salida:**
```
hello
world
onion
```

**Temas:**
- Sintaxis del bucle `foreach`
- Anotaciones de tipo en bucles
- Llamadas a métodos de la variable del bucle

<!-- en: 32e2905421 -->
## Coincidencia de patrones

Usar la sentencia `match`:

**Archivo: `Match.on`**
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

**Temas:**
- Sentencia `match`
- Varios valores por caso
- `case _` para todo lo demás
- Conversión con `as`
- Función `Math::random()`

<!-- en: cb6e8c3d41 -->
## Ejemplo completo: procesamiento de arrays

Combinar varios conceptos:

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

**Salida:**
```
Even numbers:
10
20
30
40
50
```

<!-- en: b2c63dae61 -->
## Ejemplo completo: calculadora sencilla

```onion
val x: Int = 10
val y: Int = 3

println("Addition: " + (x + y))
println("Subtraction: " + (x - y))
println("Multiplication: " + (x * y))
println("Division: " + (x / y))
println("Modulo: " + (x % y))
```

**Salida:**
```
Addition: 13
Subtraction: 7
Multiplication: 30
Division: 3
Modulo: 1
```

<!-- en: b404a9b81b -->
## Procesamiento de CSV

Analizar datos CSV y calcular un agregado sencillo:

**Archivo: `CsvProcessor.on`**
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

**Temas:**
- Análisis de CSV con `Csv::parseWithHeader`
- Iterar sobre un `List[Map[String, String]]`
- Convertir cadenas en enteros con `JInt::parseInt`
- Acceso a campos seguro ante null

<!-- en: 8917a0c3e9 -->
## Análisis de logs con expresiones regulares

Extraer valores numéricos de un texto con expresiones regulares:

**Archivo: `RegexLogParser.on`**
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

**Temas:**
- `Regex::findFirst` para buscar patrones
- Recorte de cadenas con `substring`
- Agregar valores de una lista

<!-- en: 200774d257 -->
## Próximos pasos

- [Ejemplos orientados a objetos](oop.md) - Programas orientados a objetos
- [Programación funcional](functional.md) - Lambdas y funciones de orden superior
- [Guía del lenguaje](../guide/overview.md) - Las características a fondo
