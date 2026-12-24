<!-- en: e8ec7d6bd8 -->
# Expressões lambda

Expressões lambda são uma forma concisa de criar funções anônimas em Onion.

<!-- en: db4ac7975e -->
## Sintaxe das lambdas

Lambdas são escritas como `(parameters) -> body`, em que o corpo é uma expressão ou um bloco:

```onion
// Expression body
val double = (x: Int) -> x * 2

// Bare single parameter (type inferred from the expected function type)
val triple: Int -> Int = x -> x * 3

// Multiple parameters
val add = (a: Int, b: Int) -> a + b

// Block body for multiple statements
val greet: () -> String = () -> { println("Hello!"); return "done"; }
```

<!-- en: 495dc7635d -->
### Lambdas finais

Quando uma lambda é o último argumento de uma chamada, ela pode vir depois da chamada como um bloco entre chaves. Os parâmetros ficam antes de `->`, dentro das chaves, e uma lambda sem parâmetros não precisa de seta: a última expressão do bloco é o seu valor. Isso funciona em chamadas de instância, estáticas e não qualificadas, com ou sem uma lista de argumentos no meio:

```onion
list.map { x -> x * 2 }
list.fold(0) { acc, x -> acc + x }
val f: Future[Int] = Future::async { compute() }
val g: Future[Int] = Future::async { -> compute() }   // same, with an explicit arrow
Timing::measure("step") { expensiveOperation() }
```

Parâmetros com valor padrão antes da lambda podem ser omitidos, e os argumentos antes dela podem ser nomeados:

```onion
def retry(times: Int, wait: Int = 100, body: () -> Int): Int = body()

retry(3) { 5 }               // retry(3, body = () -> 5)
retry(times = 3) { 5 }
```

Uma sobrecarga que aceita os argumentos na ordem escrita tem prioridade.

Um parâmetro que seja um registro, um `Map.Entry`, uma lista ou um array pode ser decomposto na hora. Os parênteses marcam as partes, e `_` ignora uma delas:

```onion
val prices = ["tea", "milk"].zip([300, 200])
println(prices.map { (name, yen) -> "#{name}: #{yen}" })       // [tea: 300, milk: 200]
println(prices.fold(0) { total, (_, yen) -> total + yen })     // 500
```

- `{ (a, b) -> ... }` recebe **um** valor de duas partes. `{ a, b -> ... }` recebe **dois** valores, como os que os métodos do próprio mapa fornecem: `ages.filter { name, age -> age > 20 }`.
- Usar uma forma onde a outra é necessária é E0101, com uma dica que mostra a forma certa.

Em uma posição de condição (a condição de `if`, `while` e `do ... while`, a coleção de `foreach ... in`, o valor examinado por `match`, o cabeçalho do `for`), uma `{` sozinha é o bloco de instruções, então `if flag { ... }` e `foreach x in xs { ... }` significam o mesmo de sempre. Ali só a forma com seta é uma lambda; para passar uma lambda sem seta dentro de uma condição, coloque a chamada entre parênteses:

```onion
if xs.any { x -> x > 0 } { println("positive") }   // arrow form: a lambda
if (once { 1 }) == 1 { println("one") }             // parenthesized: a lambda
if ready { println("go") }                          // block of the if
```

Dentro de uma lista de argumentos, ou em qualquer outro lugar em que se espera um valor, uma lambda entre chaves precisa da seta. Ali `{ -> body }` é uma lambda sem parâmetros, então uma chamada que recebe duas lambdas ainda pode usar chaves nas duas. Sem a seta, `{ "c" }` é um bloco cujo valor é `"c"`, não uma lambda:

```onion
opt.fold({ -> "none" }, { s -> s.toUpperCase() })
val h: () -> Int = { -> 7 }
twice({ "c" })     // E0005: the argument is the String "c"
```

<!-- en: 3046f6048b -->
## Inferência de tipos

Quando o tipo de função de destino é conhecido, os tipos dos parâmetros podem ser omitidos:

```onion
val add: (Int, Int) -> Int = (x, y) -> { return x + y; }
```

Se a lambda não tem um tipo de função explícito, o tipo de retorno é inferido do corpo:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

Quando não há um tipo de função de destino, os tipos dos parâmetros precisam ser explícitos.

Uma lambda também obtém os tipos dos seus parâmetros dos outros argumentos, onde quer que estejam:

```onion
def check[T](test: T -> Boolean, make: () -> T): Boolean = test.call(make.call())
def chain[T, U](x: T, f: T -> U, g: U -> Boolean): Boolean = g.call(f.call(x))

check((n) -> n > 2) { 3 }                  // `make` gives an Int, so `n` is an Int
chain(3, (x) -> "n" + x) { s -> s.length() == 2 }   // `f` gives a String, so `s` is a String
```

Os argumentos continuam sendo executados na ordem em que estão escritos.

<!-- en: 9386a1368a -->
## Chamando lambdas

Valores de função são chamados diretamente com a sintaxe de chamada:

```onion
val double = (x: Int) -> x * 2
println(double(21))   // 42
```

Por baixo, um valor de função é um objeto que implementa `onion.Function0` .. `onion.Function10`, cujo único método é `call`; `double(21)` é compilado como `double.call(21)`. O código Java o invoca por esse nome.

Qualquer valor que seja uma função é chamado do mesmo jeito, com o `(` na mesma linha:

```onion
def adder(n: Int): Int -> Int = x -> x + n
val steps: List[Int -> Int] = [adder(1), adder(10)]

println(adder(1)(2))             // 3
println(steps[1](5))             // 15
println(((x: Int) -> x * x)(7))  // 49
```

O mesmo vale para um campo que guarda uma função. Um método ou um método de extensão com esse nome vem primeiro:

```onion
class Rule(val check: Int -> Boolean) { }

val even = new Rule(n -> n % 2 == 0)
println(even.check(4))           // true
```

<!-- en: dce76680e1 -->
## Tipos de função

O tipo de uma lambda pode ser escrito com a sintaxe de seta `(A, B) -> R`. Com um único parâmetro, os parênteses são opcionais (`A -> R`):

```onion
// Function with 0 parameters
val func0: () -> Int = () -> { return 42; }
val value: Int = func0()

// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }
val doubled: Int = func1(10)

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val sum: Int = func2(3, 7)
```

Um tipo de função pode ficar entre parênteses. `(Int -> Int)` é `Int -> Int`, e fica mais legível depois de `as`:

```onion
val stored: Object = (x: Int) -> x * 2
val twice = stored as (Int -> Int)
println(twice(21))   // 42
```

<!-- en: bd66163707 -->
### Funções que retornam void

Em lambdas que só têm efeitos colaterais, o tipo de retorno pode ser escrito como `void` ou `Unit`. Em tempo de execução eles são apagados para `Object`, então o corpo da lambda retorna `null`:

```onion
def repeat(n: Int, block: () -> Unit): void {
  for var i: Int = 0; i < n; i = i + 1 {
    block()
  }
}

repeat(3, () -> { println("tick") })
```

Ninguém usa o valor de uma lambda assim, então os ramos de um `try`, `if` ou `match` final não precisam de um tipo em comum. O mesmo vale para uma interface Java cujo método retorna `void`:

```onion
repeat(1) { try { Integer::parseInt("x") } catch e: Exception { println("not a number") } }
```

Onde o resultado é usado, todos os ramos ainda precisam dar um valor (`E0000`).

<!-- en: c9a26fadc8 -->
## Passando uma função ou um método

Onde se espera uma função, basta o nome dela:

```onion
def twice(n: Int): Int = n * 2

println([1, 2].map(twice))        // [2, 4]
val f: Int -> Int = twice
[1, 2].forEach(println)
```

O nome pode ser de uma função deste arquivo, de outro arquivo ou de uma biblioteca importada, de um método da classe em que você está ou de um método estático que você importa. Uma variável com o mesmo nome tem prioridade.

Para um método de outra classe, escreva `Type::method`:

```onion
val nums = ["1", "2"].map(Json::parse)       // s -> Json::parse(s)
val names = [" a ", "b "].map(String::trim)  // (s: String) -> s.trim()
["x", "y"].forEach(IO::println)
val larger: (Int, Int) -> Int = Math::max
```

- Um método estático recebe os argumentos da função. Um método de instância recebe primeiro o seu receptor.
- Quando os dois tipos de método têm o nome, o estático é escolhido.
- Como argumento de uma chamada, usa-se a sobrecarga com menos parâmetros. Escreva uma lambda para usar outra.
- Um campo estático, ou uma função que retorna um valor sem argumentos, continua sendo esse valor.
- `val f = String::trim` é E0004 e `val f = twice` é E0002, porque nada diz de qual tipo de função se trata.

<!-- en: 8a805bdc18 -->
## Interfaces funcionais do Java (conversão SAM)

Lambdas são convertidas para qualquer interface Java com um único método abstrato:

```onion
val r: Runnable = () -> println("ran")
new Thread(r).start()

val cmp: Comparator[Integer] = (a, b) -> (b as Int) - (a as Int)
Collections::sort(xs, cmp)

// Argument position works too
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 7d154db864 -->
### Argumentos de tipo primitivos

Onion empacota os argumentos de tipo primitivos nas interfaces genéricas, então `Comparator[Int]` é representado internamente como `Comparator[Integer]`. Mesmo assim, você pode escrever os parâmetros da lambda com os tipos primitivos:

```onion
import { java.util.Comparator }

val cmp: Comparator[Int] = (a: Int, b: Int) -> a - b
Collections::sort(xs, cmp)

// The same lambda can be written directly at argument position.
Collections::sort(xs, (a: Int, b: Int) -> a - b)
```

O compilador associa os tipos primitivos dos parâmetros à assinatura empacotada da interface e gera automaticamente o método ponte necessário. Isso também funciona com tipos de retorno primitivos:

```onion
import { java.util.function.Supplier }

val s: Supplier[Int] = () -> 42
```

<!-- en: c2cb8346fe -->
## Closures

Lambdas podem capturar variáveis do escopo ao redor:

<!-- en: c509e36649 -->
### Closure simples

```onion
val multiplier: Int = 10
val multiply: (Int) -> Int = (x: Int) -> { return x * multiplier; }

println(multiply(5))  // 50
```

<!-- en: 4b554d65fb -->
### Closures que modificam

Closures podem modificar as variáveis capturadas:

```onion
var count: Int = 0
val increment: () -> Int = () -> {
  count = count + 1
  return count;
}

println(increment())  // 1
println(increment())  // 2
println(increment())  // 3
```

<!-- en: 4521bfba4a -->
### Fábrica de contadores

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter1: () -> Int = makeCounter()
val counter2: () -> Int = makeCounter()

println(counter1())  // 1
println(counter1())  // 2
println(counter2())  // 1
println(counter1())  // 3
```

<!-- en: 3563a451d1 -->
## Funções de ordem superior

Funções que aceitam lambdas como parâmetros:

<!-- en: 6310b98a8f -->
### Função de filtro

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filter(items: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    if predicate(item) {
      result << item
    }
  }

  return result
}

val lines: List[String] = [
  "INFO: System started",
  "ERROR: Connection failed",
  "INFO: Processing data",
  "ERROR: Timeout"
]

val isError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val errors: List[String] = filter(lines, isError)
foreach error: String in errors {
  println(error)
}
// Output:
// ERROR: Connection failed
// ERROR: Timeout
```

<!-- en: f46926caa9 -->
### Função de mapeamento

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def map(items: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    result << transform(item)
  }

  return result
}

val words: List[String] = ["hello", "world", "onion"]
val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val upper: List[String] = map(words, toUpper)
foreach word: String in upper {
  println(word)
}
// Output:
// HELLO
// WORLD
// ONION
```

<!-- en: a80322774b -->
### Função de redução

```onion
import { java.util.List; }

def reduce(items: List[Int], operation: (Int, Int) -> Int, initial: Int): Int {
  var accumulator: Int = initial

  foreach item: Int in items {
    accumulator = operation(accumulator, item)
  }

  return accumulator
}

val numbers: List[Int] = [1, 2, 3, 4, 5]
val sum: (Int, Int) -> Int = (acc: Int, n: Int) -> { return acc + n; }

val total: Int = reduce(numbers, sum, 0)
println(total)  // 15
```

<!-- en: f818a3ffba -->
## Exemplos práticos

<!-- en: 8231e5035b -->
### Filtrando linhas

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

def filterFile(filename: String, predicate: (String) -> Boolean): void {
  val reader: BufferedReader = new BufferedReader(
    new FileReader(filename)
  )

  var line: String? = null
  while (line = reader.readLine()) != null {
    if predicate(line) {
      println(line)
    }
  }

  reader.close()
}

// Filter lines starting with ERROR
val errorFilter: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

filterFile("logfile.txt", errorFilter)
```

<!-- en: 840ee27c53 -->
### Comparador de ordenação próprio

```onion
import {
  java.util.ArrayList;
  java.util.Collections;
  java.util.Comparator;
}

class LambdaComparator conforms Comparator[Object] {
  val compareFunc: (Object, Object) -> Int

  public:
    def this(func: (Object, Object) -> Int) {
      this.compareFunc = func
    }

    def compare(a: Object, b: Object): Int = compareFunc(a, b)
}

val list: ArrayList[String] = new ArrayList[String]()
list << "banana"
list << "apple"
list << "cherry"

val alphabetical: (Object, Object) -> Int = (a: Object, b: Object) -> {
  val s1: String = (a as String)
  val s2: String = (b as String)
  return s1.compareTo(s2);
}

val comparator: LambdaComparator = new LambdaComparator(alphabetical)
Collections::sort(list, comparator)

foreach item: Object in list {
  println((item as String))
}
// Output:
// apple
// banana
// cherry
```

<!-- en: fa8e633f5d -->
### Tratadores de eventos

```onion
import {
  javax.swing.JButton;
  java.awt.event.ActionListener;
  java.awt.event.ActionEvent;
}

class LambdaActionListener conforms ActionListener {
  val handler: (ActionEvent) -> Int

  public:
    def this(h: (ActionEvent) -> Int) {
      this.handler = h
    }

    def actionPerformed(event: ActionEvent): void {
      handler(event)
    }
}

val button: JButton = new JButton("Click me")

val onClick: (ActionEvent) -> Int = (event: ActionEvent) -> {
  println("Button was clicked!")
  return 0
}

val listener: LambdaActionListener = new LambdaActionListener(onClick)
button.addActionListener(listener)
```

<!-- en: b570f1fa73 -->
## Boas práticas com lambdas

<!-- en: 297e99483a -->
### Mantenha as lambdas curtas

```onion
// Good: Simple, focused lambda
val isEven: (Int) -> Boolean = (n: Int) -> { return n % 2 == 0; }

// Bad: Complex lambda (use named function instead)
val complex: (Int) -> Int = (n: Int) -> {
  val temp: Int = n * 2
  val result: Int = temp + 10
  if result > 100 {
    return result / 2;
  } else {
    return result * 3;
  }
}
```

<!-- en: b37fd52d7f -->
### Use nomes de variáveis descritivos

```onion
// Good
val filterErrors: (String) -> Boolean = (logLine: String) -> { return logLine.startsWith("ERROR"); }

// Bad
val f: (String) -> Boolean = (x: String) -> { return x.startsWith("ERROR"); }
```

<!-- en: fb012a786b -->
### Evite efeitos colaterais quando possível

```onion
// Good: Pure function
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

// Less ideal: Side effect
var count: Int = 0
val incrementCounter: () -> Int = () -> {
  count = count + 1  // Modifies external state
  return count
}
```

<!-- en: 8968c2b685 -->
## Próximos passos

- [Funções](functions.md) - Funções nomeadas e métodos
- [Classes e objetos](classes-and-objects.md) - Programação orientada a objetos
- [Exemplos](../examples/functional.md) - Exemplos de programação funcional
