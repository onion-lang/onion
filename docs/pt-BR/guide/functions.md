<!-- en: 6904097b73 -->
# Funções

As funções do Onion permitem encapsular código reutilizável. Onion tem funções com nome (métodos) e funções anônimas (lambdas).

<!-- en: 9d24e45942 -->
## Definição de funções

<!-- en: 2de40987e8 -->
### Função básica

Defina funções com a palavra-chave `def`:

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("Alice")
println(message)  // "Hello, Alice!"
```

<!-- en: dcbbbac98e -->
### Função com vários parâmetros

```onion
def add(a: Int, b: Int): Int = a + b

val sum: Int = add(5, 3)
println(sum)  // 8
```

Uma lista longa de parâmetros pode ocupar várias linhas: depois de `(`, depois de uma `,` e antes de `)`.

```onion
def volume(
  width: Int,
  height: Int,
  depth: Int
): Int = width * height * depth

println(volume(2, 3, 4))  // 24
```

<!-- en: 00409adc3c -->
### Função sem parâmetros

```onion
def getCurrentTime: String = "#{System::currentTimeMillis()}"

println(getCurrentTime())
```

<!-- en: 27000ce52e -->
### Função sem valor de retorno

Uma função que não devolve valor tem o tipo de retorno `void`:

```onion
def printMessage(msg: String): void {
  println("Message: " + msg)
}

printMessage("Hello")
```

<!-- en: adf6d2eb25 -->
### Valores padrão e argumentos nomeados

Parâmetros podem declarar valores padrão; na chamada, é possível omiti-los ou passar os argumentos pelo nome (em qualquer ordem). As duas coisas valem para métodos e construtores:

```onion
def greet(name: String, greeting: String = "Hello"): String {
  return greeting + ", " + name
}

greet("kota")                  // Hello, kota
greet("kota", "Yo")            // Yo, kota
greet(greeting = "Hi", name = "kota")
```

Um valor padrão é avaliado no método chamado, cada vez que o argumento é omitido. Ele pode usar:
- os parâmetros declarados antes dele: `def range(from: Int, to: Int = from + 10)`
- os campos e métodos do receptor, inclusive os privados: `def f(n: Int, m: Int = this.limit)`

Um valor padrão que cita o próprio parâmetro ou um posterior é `E0002`.

O valor padrão pertence ao método para o qual a chamada é resolvida na compilação, não à classe do objeto durante a execução:

```onion
class A {
public:
  def this {}
  def f(n: Int = 5): Int = n
}
class B extends A {
public:
  def this {}
  override def f(n: Int = 9): Int = n * 100
}

val b = new B()
val a: A = b
a.f()   // 500: A's default (5), then B's f
b.f()   // 900: B's default (9)
```

Um método de subclasse com o mesmo nome nunca substitui um valor padrão herdado.

<!-- en: 8d2888d715 -->
### Argumentos variáveis

Um parâmetro final `Type...` reúne os argumentos restantes em um array; passar um array diretamente também funciona:

```onion
def join(parts: String...): String {
  var r = ""
  foreach p: String in parts { r = r + p }
  return r
}

join("a", "b", "c")   // "abc"
join(existingArray)   // array passes through
```

Uma lambda na posição de um argumento variável é convertida para o tipo do elemento, como em qualquer outro lugar:

```onion
def runAll(tasks: Runnable...): void {
  foreach t: Runnable in tasks { t.run() }
}

runAll(() -> println("first"), () -> println("second"))
```

<!-- en: 209b493212 -->
### Métodos de extensão

Blocos `extension` acrescentam métodos a tipos existentes, inclusive classes Java, e são resolvidos estaticamente no local da chamada:

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}

println("hello".shout())   // HELLO!
```

Um bloco declara seus próprios parâmetros de tipo depois da palavra-chave. Eles são visíveis no tipo do receptor e em todos os métodos, e a chamada os infere a partir do receptor:

```onion
extension[K, V] Map[K, V] {
  def firstKey(): K? {
    foreach e in this.entrySet() { return e.getKey() }
    return null
  }
}

val ages: Map[String, Int] = ["ann": 31]
val name: String? = ages.firstKey()   // K is String
```

- Um limite é escrito como em uma classe: `extension[T extends Comparable[T]] List[T]`.
- Um método pode acrescentar os seus: `def pairWith[U](u: U): Map[T, U]`.
- `extension[T] List[T]` ao lado de `extension List[Int]` torna ambígua uma chamada em uma `List[Int]` (E0006), assim como ao lado de `extension List`.
- As extensões de uma biblioteca chegam com o módulo dela: `import { geo.text.* }`. Os testes de um projeto enxergam as do seu `src/` sem importar, a menos que `src/` declare um módulo.

Estes métodos de extensão vêm com o Onion e não precisam de importação. Eles são escritos em Onion (`src/main/onion/onion/prelude/Prelude.on`):

| Chamada | Resultado |
|---|---|
| `(0..<10).step(3)` | `[0, 3, 6, 9]`: um a cada n valores de um intervalo |
| `m.toList` em um `Map[K, V]` | `List[Map.Entry[K, V]]`, na ordem do mapa |
| `arr.toList` em um `Int[]`, `Double[]` etc. | `List[Int]`, `List[Double]`, ... |
| `m.mapValues { ... }`, `m.filter { k, v -> ... }` etc. em um `Map[K, V]` | veja [Métodos de Map](../reference/stdlib.md#map-methods) |
| `xs.groupBy { ... }`, `xs.countBy { ... }` em uma `List[T]` | um `Map` de cada chave para seus elementos, ou para a quantidade deles |
| `a.union(b)`, `a.filter { ... }` etc. em um `Set[T]` | veja [Métodos de Set](../reference/stdlib.md#set-methods) |
| `(1..5).map { ... }`, `it.foldl(0) { acc, x -> ... }` etc. em um `Iterable[T]` | veja [Métodos de Iterable](../reference/stdlib.md#iterable-methods) |

Uma `extension` sua com o mesmo nome tem prioridade sobre eles.

<!-- en: 7473bfa133 -->
## Instruções return

<!-- en: 5500bc572e -->
### Retorno explícito

Use `return` para sair de uma função antes do fim:

```onion
def max(a: Int, b: Int): Int {
  if a > b {
    return a
  }
  return b
}
```

<!-- en: a8303a19c0 -->
### Corpo de expressão

Para funções curtas, prefira um corpo de expressão com `=`:

```onion
def square(x: Int): Int = x * x
```

<!-- en: 140bbbf7d8 -->
## Funções locais

Um `def` dentro de um método, ou de qualquer bloco, declara uma função que só esse bloco enxerga:

```onion
def total(xs: List[Int]): Int {
  var sum = 0
  def add(x: Int): void { sum += x }
  def fact(k: Int): Int {
    if k <= 1 { return 1 }
    return k * fact(k - 1)
  }
  foreach x in xs { add(fact(x)) }
  return sum
}
```

- Ela lê e altera as variáveis locais ao redor (`sum` no exemplo).
- Ela pode chamar a si mesma. É visível da declaração até o final do bloco.
- Funções declaradas logo uma após a outra podem chamar umas às outras em qualquer ordem ([exemplo](#local-functions-that-call-each-other)).
- Dentro do bloco, ela esconde qualquer função ou método de mesmo nome. Passar argumentos que ela não aceita é erro de compilação; a função externa não é tentada.
- Ela é um valor de função, então pode ser passada adiante: `val f: (Int) -> Int = fact`.
- Os parênteses são obrigatórios, mesmo sem parâmetros: `def now(): Long = ...`.
- Seus últimos parâmetros podem ter valores padrão: `def log(text: String, level: Int = 1): void { ... }`. O valor padrão é calculado em cada chamada que o omite.
- Seus argumentos são dados em ordem, não por nome. Ela não aceita varargs nem parâmetros de tipo, mas os do método que a contém estão disponíveis.
- Uma chamada a si mesma em posição de retorno é [um laço](#tail-recursion), como em um método: a pilha não cresce.

<!-- en: da65e290b9 -->
### Funções locais que chamam umas às outras

`sum` chama `atom`, declarada depois dela:

```onion
def value(s: String): Int {
  var at = 0
  def sum(): Int {
    var n = atom()
    while at < s.length() && s[at] == '+' { at++; n += atom() }
    return n
  }
  def atom(): Int {
    if s[at] == '(' { at++; val n = sum(); at++; return n }
    at++
    return s[at - 1] - '0'
  }
  return sum()
}

println(value("1+(2+3)+4"))   // 10
```

Isso funciona para funções declaradas logo uma após a outra. Outra instrução entre elas, como um `val`, encerra o grupo: uma função acima não enxerga uma abaixo.

<!-- en: d0b7621d36 -->
## Expressões lambda

<!-- en: f7478270b5 -->
### Sintaxe de lambda

Funções anônimas usam a sintaxe `(params) -> { body }`. Um valor de função é chamado como qualquer função, com `f(args)`:

```onion
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

val result: Int = double(5)  // 10
```

Se o tipo de função esperado é conhecido, os tipos dos parâmetros podem ser omitidos:

```onion
val double: (Int) -> Int = (x) -> { return x * 2; }
```

Quando nenhum tipo de função explícito é dado, o tipo de retorno é inferido:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

<!-- en: 7fdd9b70b0 -->
### Lambda com vários parâmetros

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val sum: Int = add(3, 7)  // 10
```

<!-- en: 334fecef6e -->
### Lambda sem parâmetros

```onion
val sayHello: () -> String = () -> { println("Hello!"); return "done"; }

sayHello()
```

<!-- en: 07680e65a0 -->
### Uma lambda que chama a si mesma

Um `val` com tipo de função pode usar o próprio nome dentro da lambda:

```onion
val fact: (Int) -> Int = n -> if n <= 1 { 1 } else { n * fact(n - 1) }

println(fact(5))  // 120
```

O tipo é obrigatório. Se já houver uma função chamada `fact` ao alcance, a chamada vai para ela.

<!-- en: 176abfa0c9 -->
## Closures

Lambdas podem capturar variáveis do escopo ao redor:

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
println(counter())  // 3
```

<!-- en: ff8688f098 -->
### Capturando variáveis de laço

```onion
var i: Int = 0
val filter: (String) -> String = (line: String) -> {
  i = i + 1
  return line + " (line " + i + ")";
}

println(filter("First"))   // "First (line 1)"
println(filter("Second"))  // "Second (line 2)"
```

<!-- en: 57dfc6c85f -->
## Tipos de função

Você pode usar as interfaces `Function0` a `Function10` ou a sintaxe de seta `(A, B) -> R` (com um único parâmetro, os parênteses são opcionais: `A -> R`):

```onion
// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

// Function with no parameters
val func0: () -> Int = () -> { return 42; }
```

O número indica a quantidade de parâmetros:
- `Function0` - Nenhum parâmetro
- `Function1` - Um parâmetro
- `Function2` - Dois parâmetros
- ... até `Function10` - Dez parâmetros

<!-- en: 4438d4847c -->
## Funções de ordem superior

Funções que recebem ou devolvem outras funções:

```onion
def applyTwice(f: (Int) -> Int, value: Int): Int {
  val temp: Int = f(value)
  return f(temp)
}

val increment: (Int) -> Int = (x: Int) -> { return x + 1; }
val result: Int = applyTwice(increment, 5)  // 7
```

<!-- en: 073e300c63 -->
## Funções recursivas

Funções podem chamar a si mesmas:

```onion
def factorial(n: Int): Int {
  if n <= 1 {
    return 1
  }
  return n * factorial(n - 1)
}

println(factorial(5))  // 120
```

<!-- en: b5735f3c4d -->
### Recursão de cauda

**Otimização de chamadas de cauda:** Onion converte automaticamente em laços as funções com recursão de cauda. Assim, uma recursão profunda não estoura a pilha.

Ao compilar com `--verbose`, o compilador registra quais métodos foram otimizados por recursão de cauda.

Funções com recursão de cauda suportam recursões muito profundas sem estourar a pilha:

```onion
// Tail-recursive factorial with accumulator
def factorialTail(n: Int, acc: Int): Int {
  if (n <= 1) {
    return acc
  }
  return factorialTail(n - 1, n * acc)  // Tail call - optimized to loop
}

def factorial(n: Int): Int {
  return factorialTail(n, 1)
}

println(factorial(5))     // 120
println(factorial(1000))  // Works without stack overflow!
```

**O que é recursão de cauda?** Uma chamada recursiva está em “posição de cauda” quando é a última operação antes do retorno. O compilador detecta esse padrão e converte a recursão em um laço eficiente.

**Vantagens:**
- Evita o `StackOverflowError` em recursões profundas
- Uso constante da pilha
- Desempenho equivalente ao de um laço

**Limitações:**
- A autorrecursão direta é otimizada automaticamente; a recursão mútua (dois ou mais métodos que se chamam em posição de cauda) *não* é detectada automaticamente
- A chamada recursiva precisa estar em posição de retorno (sem operações depois da chamada)
- Uma [função local](#local-functions) também é otimizada, assim como uma [lambda que chama a si mesma](#lambda-that-calls-itself)

<!-- en: 4bd7b91da8 -->
### Recursão mútua

A detecção automática não reconhece dois métodos que se chamam em posição de cauda: cada chamada vai para um método *diferente*, então nunca parece “um método chamando a si mesmo”. Marque todos os métodos do grupo com `@TailRecursive` para ativá-la; o compilador os funde em um único método com uma máquina de estados, em vez de um laço:

```onion
class Parity {
private:
  @TailRecursive
  def isEven(n: Int): Boolean {
    if n == 0 { return true }
    return isOdd(n - 1)
  }

  @TailRecursive
  def isOdd(n: Int): Boolean {
    if n == 0 { return false }
    return isEven(n - 1)
  }
public:
  def check(n: Int): Boolean = isEven(n)
}

println(new Parity().check(100000))  // true, no stack overflow
```

O grupo só é otimizado se todos os membros forem `private`, tiverem o mesmo tipo de retorno e os mesmos tipos de parâmetros, e se cada chamada de cauda dentro do grupo for para outro membro. Um grupo anotado que não atende a esses requisitos não é um erro: a anotação apenas não tem efeito, e o compilador emite o aviso `W0016` para apontar isso na compilação, em vez de deixar terminar em um `StackOverflowError`. Veja os requisitos completos em [Otimização de chamadas de cauda](../compiler/tail-call-optimization.md#mutual-recursion-with-tailrecursive).

<!-- en: d80357b363 -->
## Sobrecarga de métodos

Uma classe pode ter vários métodos com o mesmo nome e tipos de parâmetros diferentes:

```onion
class Calculator {
  public:
    def add(a: Int, b: Int): Int = a + b

    def add(a: Double, b: Double): Double = a + b

    def add(a: String, b: String): String = a + b
}

val calc: Calculator = new Calculator
println(calc.add(5, 3))           // 8
println(calc.add(2.5, 3.7))       // 6.2
println(calc.add("Hello", "!"))   // "Hello!"
```

<!-- en: 7fe1b3439e -->
## Métodos estáticos

Métodos podem ser estáticos (da classe) em vez de pertencer à instância:

```onion
class MathUtils {
  public:
    static def square(x: Int): Int = x * x

    static def cube(x: Int): Int = x * x * x
}

// Call static methods with ::
println(MathUtils::square(5))  // 25
println(MathUtils::cube(3))    // 27
```

<!-- en: 24c1feb7d8 -->
## Exemplos de funções

<!-- en: 542dbb6421 -->
### Função de filtragem

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filterLines(lines: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    if predicate(line) {
      result << line
    }
  }

  return result
}

val startsWithError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val lines: List[String] = ["INFO: OK", "ERROR: Failed", "ERROR: Timeout"]
val errors: List[String] = filterLines(lines, startsWithError)
```

<!-- en: 569c06a01e -->
### Função de transformação

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def mapLines(lines: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    result << transform(line)
  }

  return result
}

val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val lines: List[String] = ["hello", "world"]
val upper: List[String] = mapLines(lines, toUpper)
```

<!-- en: 0f443fd6dc -->
## Boas práticas

<!-- en: 4cdee96386 -->
### Responsabilidade única

Cada função deve fazer bem uma única coisa:

```onion
// Good: Each function has a single purpose
def readFile(path: String): String { ... }
def parseData(content: String): Data { ... }
def validateData(data: Data): Boolean { ... }

// Bad: Function does too much
def processFile(path: String): Boolean {
  // Reads, parses, validates, and saves
  ...
}
```

<!-- en: 44f668c5d2 -->
### Nomes descritivos

Use nomes de função claros e descritivos:

```onion
// Good
def calculateTotalPrice(items: Item[]): Double { ... }
def isValidEmail(email: String): Boolean { ... }

// Bad
def calc(arr: Item[]): Double { ... }
def check(s: String): Boolean { ... }
```

<!-- en: 65833d821b -->
### Funções curtas

Procure escrever funções que caibam em uma tela:

```onion
def processOrder(order: Order): Boolean {
  if !validateOrder(order) {
    return false
  }

  if !chargePayment(order) {
    return false
  }

  if !shipOrder(order) {
    return false
  }

  true
}
```

<!-- en: ba2a621d7a -->
## Próximos passos

- [Classes e objetos](classes-and-objects.md) - Métodos em classes
- [Expressões lambda](lambda-expressions.md) - Lambdas em detalhes
- [Exemplos](../examples/functional.md) - Exemplos de programação funcional
