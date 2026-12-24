<!-- en: 81688c829f -->
# Variáveis e tipos

Onion é uma linguagem de tipagem estática: toda variável tem um tipo determinado na compilação.

<!-- en: a8bc8d5ab9 -->
## Anotações de tipo

Declarações `val` / `var` locais e de nível superior podem omitir o tipo quando têm um valor inicial. Um campo de uma classe só pode omiti-lo quando o próprio valor nomeia o tipo, como fazem `new T(...)` ou um literal. Uma declaração sem valor inicial sempre precisa dele:

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val height: Double = 5.8
```

<!-- en: 81438b58a8 -->
## Sistema de tipos

<!-- en: 6833dbbb5d -->
### Tipos primitivos

Onion oferece todos os tipos primitivos da JVM:

```onion
val byteVal: Byte = 127
val shortVal: Short = 32767
val intVal: Int = 2147483647
val longVal: Long = 9223372036854775807L
val floatVal: Float = 3.14f
val doubleVal: Double = 3.14159
val charVal: Char = 'A'
val boolVal: Boolean = true
```

<!-- en: 54d1c6256f -->
### Tipos de referência

<!-- en: b952a1cbbd -->
#### O tipo String

```onion
val message: String = "Hello, World!"
val empty: String = ""
val multiline: String = "Line 1\nLine 2"
```

<!-- en: fcd6f4e79d -->
#### Tipos de classe

Qualquer classe Java ou Onion pode ser usada como tipo:

```onion
import {
  java.util.ArrayList;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val file: File = new File("data.txt")
```

<!-- en: f70bc322ae -->
#### Tipos de interface

```onion
import {
  java.util.List;
  java.util.ArrayList;
}

val list: List[String] = new ArrayList[String]()  // Interface type
```

<!-- en: 24f58be676 -->
### Tipos de lista e de mapa

`List[T]` e `Map[K, V]` são os que você mais vai usar, e ambos têm uma forma literal, então raramente é preciso escrever o tipo:

```onion
val names = ["ann", "bo"]              // List[String], inferred
val ages  = ["ann": 30, "bo": 25]      // Map[String, Int], inferred

val empty: List[String] = []           // annotate when there is nothing to infer from
val blank: Map[String, Int] = [:]
```

A biblioteca padrão recebe e devolve listas, portanto são esses os tipos que circulam pelo seu programa.

<!-- en: f0536133f2 -->
### Tipos de array

Arrays são declarados com `Type[]` e existem principalmente para conversar com Java: `main(args: String[])`, `byte[]` para E/S binária e argumentos variáveis:

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val n = buffer.length     // .length for an array, .size for a list
```

`args.toList` converte um array em lista quando você quer as operações encadeáveis de volta.

<!-- en: ca815a5208 -->
### Tipo nulo e tipos anuláveis

O literal `null` pode ser atribuído a tipos de referência. Para mais segurança contra nulos, use tipos anuláveis (`T?`):

```onion
// Traditional (allows null implicitly)
val maybeString: String = null
val maybeObject: Object = null

// Recommended: Explicit nullable types
val safeName: String? = null        // Clearly nullable
val definite: String = "hello"      // Cannot be null
val upper: Object? = safeName?.toUpperCase()  // Safe call
```

Veja [Segurança contra null](null-safety.md) para detalhes sobre tipos anuláveis e o operador de chamada segura (`?.`).

<!-- en: 7dba8e4c01 -->
### Tipo inferior (Nothing)

`Nothing` é subtipo de todos os tipos e é usado para expressões que nunca retornam, como `return`, `throw`, `break` e `continue`.

<!-- en: 9fe479f218 -->
## Conversão de tipos

<!-- en: 7a55f9b963 -->
### Usando o operador `as`

Converta entre tipos com o operador `as`:

```onion
// Numeric casting
val x: Double = 3.14
val y: Int = (x as Int)  // 3

// Object casting
val obj: Object = "Hello"
val str: String = (obj as String)

// Random number to Int
val random: Int = (Math::random() * 100) as Int
```

<!-- en: 4e39a8e450 -->
### Alargamento automático

Tipos numéricos menores são alargados automaticamente para os maiores:

```onion
val i: Int = 42
val l: Long = i  // Int → Long (automatic)
val d: Double = l  // Long → Double (automatic)
```

<!-- en: 328f1e44ee -->
### Estreitamento explícito

Conversões que estreitam o tipo precisam ser escritas explicitamente:

```onion
val d: Double = 3.14
val i: Int = (d as Int)  // Must use an explicit cast
```

<!-- en: df1b6d5baa -->
## Compatibilidade de tipos

<!-- en: d5897ab911 -->
### Compatibilidade na atribuição

Um valor pode ser atribuído a uma variável se:

1. Os tipos são exatamente iguais
2. O tipo do valor é subtipo do tipo da variável
3. O alargamento automático se aplica (para primitivos)

```onion
import { java.util.ArrayList; java.util.List; }

// Same type
val s1: String = "Hello"
val s2: String = s1  // OK

// Subtype
val arrayList: ArrayList[String] = new ArrayList[String]()
val list: List[String] = arrayList  // OK (ArrayList implements List)

// Widening
val i: Int = 42
val l: Long = i  // OK (Int → Long)
```

<!-- en: af0a3486c8 -->
## Escopo das variáveis

<!-- en: 73b57e1291 -->
### Variáveis locais

Variáveis declaradas em métodos ou blocos:

```onion
def method: void {
  val local: Int = 10
  if true {
    val nested: Int = 20
    println(local)   // OK
    println(nested)  // OK
  }
  // println(nested)  // ERROR: nested not in scope
}
```

<!-- en: a39d4e674d -->
### Campos

Declare campos com `val` / `var` e acesse-os com `this.field`:

```onion
class Counter {
  var count: Int

  public:
    def this {
      this.count = 0  // Initialize member
    }

    def increment: void {
      this.count = this.count + 1  // Access member
    }

    def getCount: Int = this.count  // Return member value
}
```

<!-- en: 5f7e91f0c4 -->
### Variáveis estáticas

Membros estáticos pertencem à classe, não às instâncias:

```onion
class MathUtils {
  public:
    static val PI: Double = 3.14159

    static def square(x: Double): Double = x * x
}

// Access static members
val pi: Double = MathUtils::PI
val result: Double = MathUtils::square(5.0)
```

<!-- en: aa5fc1d117 -->
### Valores de nível superior em vários arquivos

Os arquivos de um projeto enxergam pelo nome os `val` e `var` de nível superior uns dos outros, assim como as funções:

```onion
// src/config.on
val names = ["a", "b"]
def size(): Int = names.size
```

```onion
// src/main.on
println(names[0])   // a
println(size())     // 2
```

- **O arquivo que é executado** define seus valores em ordem, entre suas outras instruções.
- **Qualquer outro arquivo** define todos os seus valores de uma vez, logo antes de ser usada uma função, um método ou uma classe que leia algum deles. Suas outras instruções não são executadas, e `args` fica vazio ali.
- Os nomes do próprio arquivo têm prioridade. Um nome declarado por dois outros arquivos é E0002.
- Um `var` pode ser alterado por outro arquivo de `src/`. Um teste em `tests/` só pode lê-lo.
- Quando dois valores em arquivos diferentes precisam cada um do tipo do outro, escreva o tipo de um deles: `val limit: Int = ...`.

As funções e os valores de uma biblioteca compilada chegam com o módulo dela. Seus `var` são somente leitura:

```onion
import { geo.* }          // the library has `module geo`

println(area(3, 2))       // a top-level function of geo
println(names.size)       // a top-level value of geo
```

- Os nomes do seu próprio projeto têm prioridade, assim como as importações estáticas. `max(1, 2)` continua sendo `Math::max`, que todo arquivo importa; escreva `geoMain::max(1, 2)` para usar o da biblioteca.
- Um nome que existe em duas bibliotecas importadas não é encontrado. Escreva a classe dele: `geoMain::area(3, 2)` para `area` de `geo.on`.
- `internal def` mantém uma função dentro do seu módulo.

<!-- en: 16601c5aae -->
## Inferência de tipos

Onion infere o tipo de um `val` / `var` local ou de nível superior a partir do valor inicial. Em um campo de uma classe é preciso escrever o tipo, a menos que o próprio valor o nomeie, como fazem `new T(...)` ou um literal:

```onion
// With explicit type
val name: String = "Alice"

// Inferred from the initializer
val age = 30         // Int
var greeting = "Hi"  // String
```

<!-- en: debba09019 -->
## Declarações com desestruturação

`val (a, b) = expr` associa nomes aos componentes de um registro pela posição (ou a um `Map.Entry` por meio de getKey/getValue). Com `var`, as variáveis são mutáveis. O valor inicial é avaliado uma única vez; quantidades diferentes são erro de compilação.

```onion
record Point(x: Int, y: Int)

val (a, b) = new Point(1, 2)   // a = 1, b = 2
var (mx, my) = new Point(7, 8)
mx = mx + 1
```

Uma `List` e um array são separados por índice. Se houver menos elementos do que nomes, uma exceção é lançada:

```onion
val (key, value) = "name=Alice".split("=", 2)   // key = "name", value = "Alice"
```

`_` ignora um valor, quantas vezes for preciso: `val (_, _, year) = date.split("/")`. Um `foreach` ([Controle de fluxo](control-flow.md)) e uma [lambda final](lambda-expressions.md#trailing-lambdas) decompõem um valor do mesmo jeito.

<!-- en: 770dc7d410 -->
## Tipos genéricos (genéricos do Java)

Ao usar tipos genéricos do Java, indique os parâmetros de tipo com `[]`:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
}

val list: ArrayList[String] = new ArrayList[String]
val map: HashMap[String, Int] = new HashMap[String, Int]
```

<!-- en: b3a86918f8 -->
### Primitivos como argumentos de tipo

Argumentos de tipo podem ser primitivos (por exemplo, `Int`). Onion usa o apagamento de tipos da JVM, então argumentos primitivos são convertidos em objeto e de volta nos limites das chamadas:

```onion
val list: ArrayList[Int] = new ArrayList[Int]
list.add(1)
val x: Int = list.get(0)
```

<!-- en: 87b300482b -->
### Invariância dos argumentos de tipo

Argumentos de tipo são **invariantes**: `Box[Dog]` *não* pode ser atribuído a `Box[Animal]`, mesmo que `Dog` seja subtipo de `Animal`. Isso evita a poluição do heap (caso contrário, por meio de `Box[Animal]` seria possível guardar algo que não é um `Dog`). Só uma parametrização idêntica é compatível:

```onion
class Animal { public: def this {} }
class Dog extends Animal { public: def this {} }

class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}

val bd: Box[Dog] = new Box(new Dog())
val same: Box[Dog] = bd        // OK: identical parameterization
// val wide: Box[Animal] = bd  // ERROR E0000: Box[Dog] is not a Box[Animal]
```

A invariância se aplica aos *argumentos* de tipo; a classe genérica em si continua participando da relação normal de subtipos (por exemplo, `ArrayList[String]` é uma `List[String]`).

<!-- en: 7cf480db6d -->
## Tipos de função

Funções são representadas pelas interfaces `Function0` a `Function10`:

```onion
val func: (Int) -> Int = (x: Int) -> { return x * 2; }
val result: Int = func(5)  // 10
```

Quando o tipo de função esperado é conhecido, os parâmetros da lambda podem omitir os tipos. Se nenhum tipo de função explícito for dado, o tipo de retorno é inferido a partir do corpo.

- `Function0` - Nenhum parâmetro
- `Function1` - Um parâmetro
- `Function2` - Dois parâmetros
- ... até `Function10`

<!-- en: 13405cb5bd -->
## Próximos passos

- [Segurança contra null](null-safety.md) - Tipos anuláveis e operador de chamada segura
- [Controle de fluxo](control-flow.md) - if, while, for, match
- [Funções](functions.md) - Definição de funções e lambdas
- [Classes e objetos](classes-and-objects.md) - Programação orientada a objetos
