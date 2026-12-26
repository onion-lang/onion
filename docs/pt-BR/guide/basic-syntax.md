<!-- en: cd444f31cc -->
# Sintaxe básica

Este guia cobre os elementos sintáticos fundamentais da linguagem de programação Onion.

<!-- en: 5adaacd267 -->
## Comentários

Os comentários são escritos como em C e Java:

```onion
// Single-line comment

/*
 * Multi-line comment
 * Spans multiple lines
 */
```

<!-- en: e68ef70099 -->
## Variáveis

<!-- en: cec8d298e8 -->
### Declaração de variáveis

Variáveis são declaradas com `val` (imutável) ou `var` (mutável). Declarações locais podem omitir o tipo quando há um valor inicial; caso contrário, escreva o tipo explicitamente:

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val price: Double = 19.99
val isActive: Boolean = true
```

Atribuições atualizam variáveis existentes; elas não declaram novas.

<!-- en: 539baab165 -->
### Convenções de nomes

- Nomes de variáveis usam camelCase: `firstName`, `totalCount`
- Nomes de classes usam PascalCase: `Person`, `Calculator`
- Campos são acessados com `this.field`

<!-- en: 0ecddfbb00 -->
## Tipos primitivos

Onion oferece os tipos primitivos padrão da JVM:

| Tipo | Descrição | Exemplo |
|------|-------------|---------|
| `Int` | Inteiro de 32 bits | `42` |
| `Long` | Inteiro de 64 bits | `42L` |
| `Double` | Ponto flutuante de 64 bits | `3.14` |
| `Float` | Ponto flutuante de 32 bits | `3.14f` |
| `Boolean` | verdadeiro ou falso | `true`, `false` |
| `Char` | Um único caractere | `'A'` |
| `Byte` | Inteiro de 8 bits | `127` |
| `Short` | Inteiro de 16 bits | `1000` |

<!-- en: 21c8d3ed4c -->
## Literais

<!-- en: 8f0a5f2ffa -->
### Literais de string

```onion
val greeting: String = "Hello, World!"
val multiline: String = "Line 1\nLine 2\nLine 3"
val withQuotes: String = "She said \"Hello\""
```

<!-- en: f10f5ce3bc -->
### Literais numéricos

```onion
val decimal: Int = 42
val hex: Int = 0xFF
val binary: Int = 0b1010
val octal: Int = 077
val longValue: Long = 100L
val byteValue: Byte = 5B
val shortValue: Short = 5S
val doubleValue: Double = 3.14
val floatValue: Float = 3.14f
val scientific: Double = 1.23e10
```

Sublinhados agrupam dígitos em qualquer literal numérico:

```onion
val million = 1_000_000
val mask = 0xFF_FF
val flags = 0b1010_1010
val precise = 1_234.5
```

<!-- en: 19b7c161e6 -->
### Literais de caractere

```onion
val letter: Char = 'A'
val newline: Char = '\n'
val tab: Char = '\t'
```

<!-- en: c9c81d809b -->
### Literais booleanos

```onion
val isTrue: Boolean = true
val isFalse: Boolean = false
```

<!-- en: 9b8083ba20 -->
### Literal nulo

```onion
val nullable: String? = null   // null needs a nullable type (W0012 otherwise)
```

<!-- en: e844bf426f -->
## Operadores

<!-- en: d827676d34 -->
### Operadores aritméticos

```onion
val a: Int = 10
val b: Int = 3

val sum: Int = a + b        // 13
val diff: Int = a - b       // 7
val product: Int = a * b    // 30
val quotient: Int = a / b   // 3
val remainder: Int = a % b  // 1
```

<!-- en: 179f176bec -->
### Operadores de comparação

```onion
val x: Int = 5
val y: Int = 10

x == y  // false (equal)
x != y  // true  (not equal)
x < y   // true  (less than)
x > y   // false (greater than)
x <= y  // true  (less than or equal)
x >= y  // false (greater than or equal)
```

<!-- en: 6da96c262f -->
### Operadores lógicos

```onion
val a: Boolean = true
val b: Boolean = false

a && b  // false (logical AND)
a || b  // true  (logical OR)
!a      // false (logical NOT)
```

<!-- en: 9f815a4008 -->
### Operadores de atribuição

```onion
var x: Int = 10

x = 20       // Simple assignment
x += 5       // Add and assign
x -= 3       // Subtract and assign
x *= 2       // Multiply and assign
```

<!-- en: 960869a9b6 -->
### Incremento e decremento

```onion
var count: Int = 0
count++      // 1
count--      // 0
```

<!-- en: 49522c30ca -->
### Operador de conversão de tipos

A palavra-chave `as` converte tipos. Para encadear uma chamada de método em seguida, use parênteses:

```onion
val x: Double = 3.14
val y: Int = x as Int  // Cast to Int (3)

val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

// When chaining method calls, parentheses are required
val btn: Object = getButton()
val text: String = (btn as JButton).getText()
```

<!-- en: 2bbb3ae3c8 -->
### Operador para acrescentar a listas

O operador `<<` acrescenta elementos a uma lista:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"
```

Em um `StringBuilder`, `sb << "text"` é `sb.append("text")`.

<!-- en: 370d505098 -->
## Listas e mapas

Escreva uma lista entre colchetes. É o que você vai usar quase sempre: a biblioteca padrão recebe e devolve listas, nunca arrays.

```onion
val colors = ["red", "green", "blue"]
val scores = [95.5, 87.3, 91.0]
val empty: List[String] = []          // annotate when there is nothing to infer from
```

Leia e escreva elementos com `[]` e obtenha o tamanho com `.size`:

```onion
val first = colors[0]      // "red"
val n = colors.size        // 3
```

Um literal de mapa associa chaves a valores:

```onion
val ages = ["alice": 30, "bob": 25]
val lookup = ages["alice"]            // 30
val nothing: Map[String, Int] = [:]   // the empty map
```

As listas já vêm com operações encadeáveis, então você raramente precisa de um índice:

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

Veja [Coleções](collections.md) para o conjunto completo.

<!-- en: 38e2caa951 -->
### Arrays

Arrays existem, mas você só precisa deles em um lugar: ao conversar com Java. Os casos comuns são `main(args: String[])`, `byte[]` para E/S binária e argumentos variáveis.

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val length: Int = buffer.length   // .length, not .size — arrays are the Java type
```

`args.toList` transforma um array em lista quando você quer as operações encadeáveis de volta.

<!-- en: 0c077656c3 -->
## Expressões

<!-- en: de218e72f2 -->
### Expressões aritméticas

```onion
val result: Int = (10 + 5) * 2 - 3  // 27
val average: Double = (10 + 20 + 30) / 3.0
```

<!-- en: 3e077f50a5 -->
### Concatenação de strings

```onion
val firstName: String = "Alice"
val lastName: String = "Smith"
val fullName: String = firstName + " " + lastName

val age: Int = 30
val message: String = "I am " + age + " years old"
```

<!-- en: 908c534a10 -->
### Chamadas de métodos

```onion
// Static method call
println("Hello")

// Instance method call
val text: String = "hello"
val upper: String = text.toUpperCase()
val len: Int = text.length
```

<!-- en: dc8be68e44 -->
### Criação de objetos

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
val array: String[] = new String[10]
val grid: Int[][] = new Int[2][3]    // 2 rows of 3
val rows: Int[][] = new Int[3][]     // 3 rows, each null until assigned
rows[0] = new Int[5]
```

<!-- en: 8f9ed94d94 -->
## Elementos de um bloco

<!-- en: 3696e3efff -->
### Expressões em blocos

Qualquer expressão pode aparecer diretamente dentro de um bloco:

```onion
println("Hello")
var x: Int = 10
x = x + 1
```

<!-- en: e3a0c4c627 -->
### Expressões de bloco

Blocos ficam entre chaves:

```onion
{
  val temp: Int = 5
  println(temp)
  // temp is only visible in this block
}
```

<!-- en: e46e696e3c -->
## Escopo e visibilidade

<!-- en: 8b461c4c61 -->
### Variáveis locais

Variáveis declaradas em um método ou bloco são locais a esse escopo:

```onion
def method: void {
  val local: Int = 10
  // local is only visible here
}
```

<!-- en: f21919d478 -->
### Campos

Campos são declarados com `val` / `var` e acessados com `this.field`:

```onion
class Example {
  var count: Int
  val name: String = "default"

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 372ecccc04 -->
### Modificadores de acesso

Por padrão, os membros são privados. Use `public:` para marcar os públicos:

```onion
class Person {
  val ssn: String = "000-00-0000"  // Private by default

  public:
    val name: String = "Alice"  // Public

    def getName: String = this.name  // Public method
}
```

<!-- en: 2354489eaa -->
## Interfaces

Uma interface declara assinaturas de métodos sem corpo. Uma interface inteira pode caber em uma única linha, e um método sem corpo pode ser seguido pela `}` de fechamento na mesma linha:

```onion
interface Shape { def area(): Double }

class Circle extends Object conforms Shape {
  val r: Double
public:
  def this(r: Double) { this.r = r }
  override def area(): Double = 3.14 * this.r * this.r
}

val s: Shape = new Circle(2.0)
println(s.area())   // 12.56
```

<!-- en: e29c4f55b3 -->
## Sistema de módulos

<!-- en: ad86c77e93 -->
### Instruções de importação

Importe classes Java para usar no seu código Onion:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val file: File = new File("data.txt")
```

<!-- en: ccc8759435 -->
### Nomes totalmente qualificados

Você também pode usar nomes totalmente qualificados sem importar:

```onion
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c5077a3cc8 -->
## Próximos passos

- [Variáveis e tipos](variables-and-types.md) - O sistema de tipos em detalhes
- [Controle de fluxo](control-flow.md) - Condicionais e laços
- [Funções](functions.md) - Definição de funções e lambdas
