<!-- en: 1b80019c20 -->
# Início rápido

Este guia cobre os recursos essenciais do Onion para você ser produtivo logo.

<!-- en: 60cd8713c2 -->
## Variáveis e tipos

Onion tem tipagem estática. Declarações locais `val` / `var` podem incluir uma anotação de tipo, ou omiti-la quando há um valor inicial:

```onion
// Type annotation
val name: String = "Alice"
val age: Int = 30
val price: Double = 19.99

// Type inference (local only)
val count = 42         // Inferred as Int
var greeting = "Hello" // Inferred as String
```

<!-- en: a4f7c290de -->
## Controle de fluxo

<!-- en: f5f0d312b7 -->
### If-Else

```onion
val x: Int = 10

if x > 5 {
  println("x is greater than 5")
} else {
  println("x is 5 or less")
}
```

<!-- en: 5a5f1ae0bd -->
### Laço while

```onion
var i: Int = 0
while i < 5 {
  println(i)
  i = i + 1
}
```

<!-- en: 387dcc6b5a -->
### Laço for

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println("Count: " + i)
}
```

<!-- en: e8f96be3f1 -->
### Laço foreach

```onion
val names: java.util.List[String] = ["Alice", "Bob", "Charlie"]
foreach name: String in names {
  println("Hello, " + name)
}
```

<!-- en: 8ad39685c3 -->
### Match (casamento de padrões)

```onion
val score: Int = 85

score match {
  case 90..100 =>
    println("Grade: A")
  case 80..<90 =>
    println("Grade: B")
  case 70..<80 =>
    println("Grade: C")
  case _ =>
    println("Grade: F")
}
```

<!-- en: 98c1a37df1 -->
## Funções

<!-- en: 5551b8c5bd -->
### Função básica

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("World")
println(message)
```

<!-- en: ef684bfe77 -->
### Expressões lambda

```onion
// Lambda syntax: (params) -> { body }
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val result: Int = add(5, 3)  // 8
println(result)
```

<!-- en: 6700d53fb5 -->
### Função com vários parâmetros

```onion
def multiply(a: Int, b: Int): Int = a * b

println(multiply(6, 7))  // 42
```

<!-- en: 6985cd4223 -->
## Listas e mapas

```onion
val colors = ["red", "green", "blue"]
val ages = ["alice": 30, "bob": 25]

println(colors[0])        // "red"
println(colors.size)      // 3
println(ages["alice"])    // 30

foreach color: String in colors {
  println(color)
}
```

As operações encadeadas já vêm embutidas, então raramente você precisa de um índice:

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

A biblioteca padrão recebe e devolve listas. Arrays existem para conversar com Java (`main(args: String[])`, `byte[]`) e usam `.length` onde uma lista usa `.size`.

<!-- en: 42b1456afd -->
## Classes e objetos

<!-- en: 68d284783b -->
### Classe básica

```onion
class Person {
  val name: String
  var age: Int

  public:
    def this(n: String, a: Int) {
      this.name = n
      this.age = a
    }

    def greet: String = "Hello, I'm " + this.name
}

val person: Person = new Person("Alice", 30)
println(person.greet)
```

Pontos principais:
- Os campos são acessados com `this.field`
- Os membros são privados por padrão
- Use `public:` para marcar membros públicos
- `def this` declara um construtor

<!-- en: 7f72ddf620 -->
### Herança

```onion
interface Logger {
  def log(message: String): void
  def count(): Int
}

class BasicLogger conforms Logger {
  var n: Int

  public:
    def this { this.n = 0 }
    def log(message: String): void {
      this.n = this.n + 1
      println(message)
    }
    def count(): Int = n
}

// `forward` auto-implements the Logger interface by delegating to `delegate`.
class PrefixLogger conforms Logger {
  forward val delegate: Logger

  public:
    def this(delegate: Logger) {
      this.delegate = delegate
    }
}
```

Sintaxe:
- `class Child extends Parent` - estende uma classe
- `class Impl conforms Interface` - implementa uma interface
- `class Multi extends Parent conforms Interface` - as duas coisas
- `forward val m: Interface` - implementa `Interface` automaticamente, delegando a `m`

<!-- en: b5ca04976f -->
## Interoperabilidade com Java

Onion acessa bibliotecas Java sem atrito:

```onion
import {
  java.io.File;
  javax.swing.JFrame;
  javax.swing.JButton;
}

val frame: JFrame = new JFrame("My Window")
frame.setSize(400, 300)
frame.setVisible(true)

val file: File = new File("data.txt")
if file.exists {
  println("File exists!")
}
```

<!-- en: a67cc138b0 -->
### Classes Java comuns

```onion
// Math operations
val random: Double = Math::random()
val sqrt: Double = Math::sqrt(16.0)

// String operations
val upper: String = "hello".toUpperCase()
val length: Int = "hello".length

// Parsing
val num: Int = JInteger::parseInt("42")
```

<!-- en: d45c27e5f4 -->
## Tratamento de exceções

```onion
try {
  val value: Int = JInteger::parseInt("not a number")
  println(value)
} catch e: NumberFormatException {
  println("Invalid number format: " + e.getMessage)
}
```

<!-- en: 7d8adcd05c -->
## Conversão de tipos

Use a palavra-chave `as` para converter tipos. Ao encadear chamadas de métodos, use parênteses:

```onion
val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

val obj: Object = "Hello"
val str: String = obj as String

// When chaining method calls, parentheses are required
val btn: Object = getButton()
val text: String = (btn as JButton).getText()
```

<!-- en: c3a530ad0a -->
## Sistema de módulos

```onion
// Import Java classes
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

// Use fully qualified names without import
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c148b716b0 -->
## Shapes: lendo dados bagunçados

Esta é a parte do Onion que não se parece com as linguagens acima. Uma cláusula `shape` descreve como um texto e um registro se correspondem, e as duas direções vêm dessa única descrição:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
  shape doc  = json
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

A leitura devolve um `Outcome`: um valor, ou **todos** os motivos de não haver um:

```onion
val o = Pt::text().parse("3,x")
if o.isOk() { println(o.get().x()) }
else        { println(o.describe()) }
// <input>:1: : expected match of /(-?\d+),(-?\d+)/, found 3,x
```

Uma falha sabe de onde veio e o que esperava. `null` não consegue dizer nenhuma das duas coisas.

E a leitura de muitas linhas guarda as que falharam, em vez de descartá-las:

```onion
val each = file"points.txt".eachLine(Pt::text())
println(Outcome::values(each).size + " read, " + Outcome::defects(each).size + " not")
```

O `ensures result` acima não é um comentário. O compilador executa `roundtrip` com valores de amostra durante a compilação, e uma resposta falsa é um erro de compilação. Veja o [guia de Shapes](../guide/shapes.md).

<!-- en: 3985b147e9 -->
## Próximos passos

- [Shapes](../guide/shapes.md) - A parte diferente: fronteiras, `Outcome` e reversibilidade
- [Guia da linguagem](../guide/overview.md) - Os recursos da linguagem em profundidade
- [Exemplos](../examples/overview.md) - Programas de exemplo mais completos
- [Referência das ferramentas](../tools/compiler.md) - Conheça as opções do compilador
