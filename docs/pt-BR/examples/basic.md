<!-- en: 3a3e7f0a17 -->
# Programas básicos

Programas simples que mostram os recursos fundamentais do Onion.

<!-- en: d1de0fb871 -->
## Hello World

O programa Onion mais simples:

**Arquivo: `Hello.on`**
```onion
println("Hello")
```

**Execução:**
```bash
onion Hello.on
```

**Saída:**
```
Hello
```

<!-- en: 20461a0072 -->
## Arrays

Trabalhar com arrays:

**Arquivo: `Array.on`**
```onion
val array: String[] = new String[3]
array[0] = "A"
array[1] = "B"
array[2] = "C"

for var i: Int = 0; i < array.length; i = i + 1 {
  println(array[i])
}
```

**Assuntos:**
- Declaração e inicialização de arrays
- Acesso por índice
- Laço for com a propriedade `.length`

<!-- en: 436053cd7a -->
## Concatenação de strings

Operações com strings e iteração de listas:

**Arquivo: `StringCat.on`**
```onion
val list: List[String] = ["a", "b", "c", "d", "e", "f", "g"];
for var i: Int = 0; i < list.size; i = i + 1 {
  System::out.println("list[" + i + "] = " + list[i]);
}
```

**Assuntos:**
- Literais de lista
- Concatenação de strings com `+`
- Propriedade `.size`
- Saída do sistema

<!-- en: 0fd0550852 -->
## Entrada do usuário

Ler a entrada do usuário:

**Arquivo: `ReadLine.on`**
```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

**Execução:**
```bash
onion ReadLine.on
```

**Interação:**
```
What's your name? Alice
Hello, Alice!
```

**Assuntos:**
- `IO::readln()` para ler a entrada
- Concatenação de strings
- Programas interativos

<!-- en: cc568ae6f7 -->
## Listas dinâmicas

Aumentar uma lista com o operador de acréscimo `<<`:

**Arquivo: `List.on`**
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

**Assuntos:**
- Criar uma lista vazia
- Operador de acréscimo `<<`
- Acesso por índice em coleções

<!-- en: 332264cb72 -->
## Laço foreach

Laço for aprimorado para coleções:

**Arquivo: `Foreach.on`**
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

**Saída:**
```
hello
world
onion
```

**Assuntos:**
- Sintaxe do laço `foreach`
- Anotações de tipo em laços
- Chamadas de métodos na variável do laço

<!-- en: 32e2905421 -->
## Casamento de padrões

Usar o comando `match`:

**Arquivo: `Match.on`**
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

**Assuntos:**
- Comando `match`
- Vários valores por caso
- `case _` para todo o resto
- Conversão com `as`
- Função `Math::random()`

<!-- en: cb6e8c3d41 -->
## Exemplo completo: processamento de arrays

Combinar vários conceitos:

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

**Saída:**
```
Even numbers:
10
20
30
40
50
```

<!-- en: b2c63dae61 -->
## Exemplo completo: calculadora simples

```onion
val x: Int = 10
val y: Int = 3

println("Addition: " + (x + y))
println("Subtraction: " + (x - y))
println("Multiplication: " + (x * y))
println("Division: " + (x / y))
println("Modulo: " + (x % y))
```

**Saída:**
```
Addition: 13
Subtraction: 7
Multiplication: 30
Division: 3
Modulo: 1
```

<!-- en: b404a9b81b -->
## Processamento de CSV

Ler dados CSV e calcular um agregado simples:

**Arquivo: `CsvProcessor.on`**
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

**Assuntos:**
- Leitura de CSV com `Csv::parseWithHeader`
- Iterar sobre um `List[Map[String, String]]`
- Converter strings em inteiros com `JInt::parseInt`
- Acesso a campos seguro contra null

<!-- en: 8917a0c3e9 -->
## Leitura de logs com expressões regulares

Extrair valores numéricos de um texto com expressões regulares:

**Arquivo: `RegexLogParser.on`**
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

**Assuntos:**
- `Regex::findFirst` para procurar padrões
- Recorte de strings com `substring`
- Agregar valores de uma lista

<!-- en: 200774d257 -->
## Próximos passos

- [Exemplos orientados a objetos](oop.md) - Programas orientados a objetos
- [Programação funcional](functional.md) - Lambdas e funções de ordem superior
- [Guia da linguagem](../guide/overview.md) - Os recursos em profundidade
