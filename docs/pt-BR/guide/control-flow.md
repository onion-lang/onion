<!-- en: 91544410c9 -->
# Controle de fluxo

Onion oferece várias construções de controle de fluxo para condicionais, laços e casamento de padrões.

<!-- en: f00e805083 -->
## Instruções condicionais

<!-- en: 4fad95e061 -->
### Controle de fluxo como expressão

As formas de controle de fluxo são expressões. Um bloco vale o que vale sua última expressão, e `return`/`throw`/`break`/`continue` têm o tipo inferior (nunca produzem um valor). Laços valem `void`.

```onion
val label: String = if age >= 18 { "Adult" } else { "Minor" }

val word: String = {
  val base = "a"
  base + "!"
}
```

<!-- en: 4f3f76b076 -->
### if-else

Execução condicional básica:

```onion
val age: Int = 18

if age >= 18 {
  println("Adult")
} else {
  println("Minor")
}
```

<!-- en: 6ebcea8014 -->
### if-else if-else

Várias condições:

```onion
val score: Int = 85

if score >= 90 {
  println("Grade: A")
} else if score >= 80 {
  println("Grade: B")
} else if score >= 70 {
  println("Grade: C")
} else if score >= 60 {
  println("Grade: D")
} else {
  println("Grade: F")
}
```

<!-- en: f8ea4708df -->
### Atribuição em condições

Você pode atribuir e testar em uma única expressão:

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)

var line: String? = null
while (line = reader.readLine()) != null {
  println("Read: " + line)
}
```

<!-- en: 98a40227ba -->
## Laços

<!-- en: 5247c5dcb1 -->
### Laço while

Executa enquanto a condição for verdadeira:

```onion
var count: Int = 0
while count < 5 {
  println("Count: " + count)
  count = count + 1
}
```

Saída:
```
Count: 0
Count: 1
Count: 2
Count: 3
Count: 4
```

<!-- en: 72fb5a5fe9 -->
### Laço for

O laço for tradicional no estilo do C:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println(i)
}
```

Sintaxe: `for init; condition; update { body }`

<!-- en: d4e41addba -->
### Laço do-while

Executa o corpo pelo menos uma vez e verifica a condição depois. `continue` pula para a verificação, e `break` sai:

```onion
var i = 0
do {
  i = i + 1
} while i < 3
```

<!-- en: aa9b70dd48 -->
### Laço foreach

Percorre uma lista, um array, os caracteres de uma String ou qualquer coisa que tenha um `iterator()`:

```onion
val fruits = ["apple", "banana", "cherry"]

foreach fruit: String in fruits {
  println("Fruit: " + fruit)
}
```

Com coleções:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"

foreach item: Object in list {
  println((item as String))
}
```

Intervalos são percorridos sem criar um array (`a..b` inclui o final, `a..<b` o exclui), e mapas são separados em pares de chave e valor:

```onion
foreach i: Int in 0..<5 { println("" + i) }     // 0 1 2 3 4

val ages = ["alice": 30, "bob": 25]
foreach (name, age) in ages {
  println(name + " is " + age)
}
```

Datas, `Long` e caracteres também têm intervalos, e `in` pergunta se um valor está dentro de um deles:

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 2026-01-31, 2026-02-01
foreach c in 'a'..'e' { print(c) }                       // abcde
println(0.5 in 0.0..<1.0)                                // true
```

Outros elementos também são separados quando são registros, entradas, listas ou arrays:

```onion
record Point(x: Int, y: Int, z: Int)
foreach (x, y, z) in [new Point(1, 2, 3)] { println(x + y + z) }   // 6
foreach (key, value) in ["a=1", "b=2"].map { s -> s.split("=") } { println(key) }
```

<!-- en: 7de67cf867 -->
## Casamento de padrões

<!-- en: 788164a69b -->
### match

Casamento de padrões no estilo do switch, com vários valores por caso:

```onion
val day: Int = 3

day match {
  case 1 =>
    println("Monday")
  case 2 =>
    println("Tuesday")
  case 3 =>
    println("Wednesday")
  case 4 =>
    println("Thursday")
  case 5 =>
    println("Friday")
  case 6 | 7 =>
    println("Weekend")
  case _ =>
    println("Invalid day")
}
```

`match` também pode produzir um valor:

```onion
val grade: String = score match {
  case 90..100 =>
    "A"
  case 80..<90 =>
    "B"
  case _ =>
    "F"
}
```

<!-- en: 3c7bb213c3 -->
### Intervalos

`case 90..100 =>` aceita todos os valores entre os limites, ambos incluídos. `80..<90` deixa o final de fora.

```onion
def kind(c: Char): String = c match {
  case 'a'..'z' | 'A'..'Z' => "letter"
  case '0'..'9' => "digit"
  case _ => "other"
}

def level(load: Double): String = load match {
  case 0.0..<0.5 => "low"
  case 0.5..<0.9 => "busy"
  case _ => "full"
}
```

- Os limites são comparados como fazem `<=` e `<`, então uma `String` ou uma `LocalDate` também funciona: `case start..end =>`.
- Um `null` não está em nenhum intervalo.
- Intervalos não cobrem nenhum tipo por completo, então um `match` usado como valor ainda precisa de `case _ =>`.

<!-- en: 9b7f23766e -->
### Valores que podem ser null

`case null =>` recebe o null de um `T?`. Os outros casos precisam cobrir o restante, como para um `T`:

```onion
def label(n: Int?): String = n match {
  case null => "none"
  case 0 => "zero"
  case k => "#{k + 1}"      // k is an Int here, not an Int?
}

def show(p: Pair[Int, String]?): String = p match {
  case null => "none"
  case Pair(id, name) => "#{id}: #{name.trim()}"
}
```

Sem `case null =>` nem `case _ =>`, um `match` sobre um `T?` é E0070.

<!-- en: 2ed8f76c66 -->
### Vários valores por caso

Agrupe vários valores em um único caso:

```onion
val num: Int = (Math::random() * 10) as Int

num match {
  case 0 | 1 | 2 | 3 =>
    println("Low")
  case 4 | 5 | 6 =>
    println("Medium")
  case 7 | 8 | 9 =>
    println("High")
  case _ =>
    println("Other")
}
```

<!-- en: 0189587d1d -->
### match com expressões

```onion
val score: Int = 85
var grade: String? = null

score match {
  case 90..100 =>
    grade = "A"
  case 80..<90 =>
    grade = "B"
  case 70..<80 =>
    grade = "C"
  case _ =>
    grade = "F"
}

println("Grade: " + grade)
```

<!-- en: d85e2e5ab3 -->
### Padrões de tipo, desestruturação e guardas

`match` também compara tipos e a estrutura de registros. Um padrão de tipo cria um novo nome que, no seu ramo, tem o tipo mais específico:

```onion
o match {
  case s: String => println("string of length " + s.length())
  case i: Integer => println("int " + i)
  case _ => println("something else")
}
```

Registros são desestruturados por posição (`_` ignora um componente), e `if` acrescenta uma guarda a qualquer padrão:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

val shape: Shape = new Circle(12)
shape match {
  case Circle(r) if r > 10 => println("big circle")
  case Circle(r) => println("circle " + r)
  case Rect(w, _) => println("rect of width " + w)
}
```

Padrões podem ser aninhados, inclusive os de tipo, de modo que um componente pode ser especializado ali mesmo e usado com o tipo mais específico:

```onion
sealed interface E {}
record Num(v: Int) conforms E
record Add(l: E, r: E) conforms E
record Wrap(x: Object)

e match {
  case Add(l, n: Num) => println("added " + n.v())  // n is a Num here
  case Add(l, r) => println("added something else")
  case n: Num => println("just " + n.v())
}

// Works for a component whose declared type is not a record, which a
// nested constructor pattern cannot express:
w match {
  case Wrap(s: String) => println(s.toUpperCase())
  case Wrap(o) => println("not a string")
}
```

Um componente também pode ser um valor, comparado com `==`: um literal, `null`, `Color::RED` ou uma expressão como `limit + 1`:

```onion
sealed interface Expr {}
record Lit(n: Int) conforms Expr
record Bin(op: String, l: Expr, r: Expr) conforms Expr

def eval(e: Expr): Int = e match {
  case Lit(n) => n
  case Bin("+", l, r) => eval(l) + eval(r)
  case Bin("*", l, r) => eval(l) * eval(r)
  case Bin(op, _, _) => throw new Exception("unknown operator: " + op)
}
```

- Um caso assim não cobre o seu registro: sem o último `case`, este `match` é E0042.
- Vários casos podem cobrir juntos um registro: `F(true, _)`, `F(false, true)` e `F(false, false)` dispensam o `case _`.
- Um nome sozinho sempre cria uma variável, então escreva constantes com a classe: `Color::RED`.

Quando o tipo do valor comparado é uma interface `sealed`, o compilador verifica se todos os casos foram cobertos (E0042) e lista os subtipos que faltam. Com todos os casos tratados, `case _` é desnecessário.

<!-- en: 472410891e -->
### Casamento com tipos Java aninhados

Um padrão de tipo pode nomear uma classe Java aninhada com pontos, como no código Java: `Result.Ok`, `onion.Result.Ok`, `Map.Entry`. É assim que os tipos soma da própria biblioteca padrão são comparados por caso: `onion.Result` (`Ok`/`Err`), `onion.Outcome` (`Ok`/`Bad`) e `onion.Option` (`Some`/`None`):

```onion
def describe(r: Result[Int, String]): String = r match {
  case o: Result.Ok => "ok " + (o.value() + 1)    // o: Result.Ok[Int, String]
  case e: Result.Err => "failed: " + e.error()
}
```

A variável recupera os argumentos de tipo do valor comparado, como acontece com um `enum` do Onion, então `o.value()` é um `Int` e `e.error()` uma `String`. As três são interfaces Java `sealed`, e a verificação também lê a lista `permits` de uma classe Java: sem o `Result.Err` acima, o match é E0042, e com os dois casos o `case _` não é necessário. O mesmo vale para uma hierarquia selada de um jar seu.

Uma classe aninhada também pode ser importada pelo nome com pontos, com ou sem apelido, e depois usada pelo nome simples:

```onion
import {
  onion.Result.Ok
  onion.Result.Err as Failed
}
```

Um nome com pontos é lido como o Java lê: vence o maior prefixo que nomeia uma classe de nível superior, e o restante são classes-membro dentro dela. Por isso `a.b.C.D` é `D` dentro da classe `a.b.C` antes de ser `C.D` dentro da classe `a.b`. Um membro desconhecido (`Result.Okk`) é E0003, com uma sugestão tirada dos membros da classe externa (`did you mean: Result.Ok`).

A desestruturação aceita qualquer registro, inclusive o de uma biblioteca compilada, escrito com o nome com pontos: `case Result.Ok(v) => v`.

<!-- en: 93dbef94cc -->
### Padrões de expressão regular

Um literal de expressão regular é um padrão de primeira classe: `case re"..." (g1, g2)` compara uma `String` com uma expressão regular **ancorada** (a string inteira precisa casar) e associa os grupos de captura a variáveis locais `String`. As guardas podem usar esses grupos:

```onion
request match {
  case re"GET (\S+) HTTP/(\S+)" (path, ver) => handleGet(path, ver)
  case re"POST (\S+)" (path) => handlePost(path)
  case re"(\d+)-(\d+)" (lo, hi) if Integer::parseInt(lo) < 20 => low(lo, hi)
  case re"PING" => pong()   // exact-match test
  case _ => bad()
}
```

Como o padrão é um literal, ele é validado na compilação: uma expressão regular malformada é E0059, e uma quantidade diferente de grupos e variáveis é E0060. O conteúdo é texto bruto: `\d` não precisa de escape duplo.

<!-- en: 2a48c18871 -->
## Notação do (composição monádica)

A notação do oferece uma sintaxe limpa para encadear operações em tipos monádicos como `Option`, `Result` e `Future`. Ela é convertida em chamadas a `flatMap`/`map`.

<!-- en: 64e9a022f0 -->
### Sintaxe básica

```onion
do[MonadType] {
  x <- expr1   // Bind: extract value from monad
  y <- expr2   // Chain multiple bindings
  yield result   // Return: wrap result in monad
}
```

<!-- en: ee371df477 -->
### Com Option

Encadeie operações que podem falhar:

```onion
def findUser(id: Int): Option[User] { /* ... */ }
def getEmail(user: User): Option[String] { /* ... */ }

val email: Option[String] = do[Option] {
  user <- findUser(42)
  email <- getEmail(user)
  yield email
}

// Equivalent to:
// findUser(42).flatMap((user) -> getEmail(user).map((email) -> email))
```

<!-- en: 4a4c792ba2 -->
### Com Result

Trate erros com elegância:

```onion
def parseNumber(s: String): Result[Int, String] { /* ... */ }
def divide(a: Int, b: Int): Result[Int, String] { /* ... */ }

val result: Result[Int, String] = do[Result] {
  x <- parseNumber("10")
  y <- parseNumber("2")
  z <- divide(x, y)
  yield z
}
```

<!-- en: 247211eded -->
### Com Future

Componha operações assíncronas:

```onion
def fetchUser(id: Int): Future[User] { /* ... */ }
def fetchPosts(user: User): Future[List[String]] { /* ... */ }

val posts: Future[List[String]] = do[Future] {
  user <- fetchUser(42)
  posts <- fetchPosts(user)
  yield posts
}
```

<!-- en: d55f381280 -->
### Com List (compreensões)

`do[List]` percorre todas as combinações de suas variáveis; é uma compreensão de lista:

```onion
val pairs = do[List] {
  x <- [1, 2]
  y <- ["a", "b"]
  yield x + y
}
// [1a, 1b, 2a, 2b]
```

<!-- en: f6d7b5825a -->
### Valores intermediários e efeitos colaterais

Um bloco do contém apenas associações `x <- expr` e um `yield` final. Não há `val`/`var` nem instruções soltas.

- Para dar nome a um valor intermediário, associe-o: `doubled <- Option::some(x * 2)`.
- Em `do[Result]`, `y <- Result::ok(e)` (ou `Result::successful(e)`) é o mesmo que `val y = e`; o tipo de erro do bloco vem então das outras associações. Isso vale apenas para `onion.Result`, não para uma classe sua chamada `Result`.
- Para executar um efeito colateral, coloque-o no bloco `yield`, antes do resultado.

```onion
def parseNumber(s: String): Option[Int] = Option::some(JInteger::parseInt(s))
def validateRange(n: Int): Option[Int] = if n < 100 { Option::some(n) } else { Option::none() }

val result: Option[Int] = do[Option] {
  x <- parseNumber("21")
  doubled <- Option::some(x * 2)   // an intermediate value
  y <- validateRange(doubled)
  yield {
    println("Valid: " + y)         // a side effect
    y
  }
}
println(result.get())
```

Saída:
```
Valid: 42
42
```

<!-- en: a22c073db5 -->
### Interrupção em caso de erro

Se qualquer etapa falhar, o bloco do inteiro termina ali:

```onion
val result: Option[Int] = do[Option] {
  x <- Option::some(10)    // Success
  y <- Option::none()      // Fails here - short circuits
  z <- Option::some(30)    // Never executed
  yield x + y + z
}
// result is Option::none()
```

<!-- en: 589f10c26d -->
## break e continue

<!-- en: 27e7f3b3b4 -->
### A instrução break

Sai de um laço antes do fim:

```onion
var i: Int = 0
while true {
  if i >= 5 {
    break
  }
  println(i)
  i = i + 1
}
```

<!-- en: 80fb453194 -->
### A instrução continue

Pula para a próxima iteração:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  if i % 2 == 0 {
    continue  // Skip even numbers
  }
  println(i)  // Print odd numbers only
}
```

Saída: `1 3 5 7 9`

<!-- en: 1837eea4d8 -->
### break e continue com rótulo

Um laço pode ter um rótulo (`name: while ...`, `name: for ...`, `name: foreach ...` ou `name: do { ... } while ...`), e `break name` / `continue name` (o rótulo precisa estar na mesma linha que `break`/`continue`) se aplica a esse laço em vez do mais interno. É a única maneira de sair de um laço externo, ou de continuá-lo, de dentro de um laço aninhado. Usar um rótulo que não pertence a nenhum laço ao redor é `[E0058]`.

`break name` sai completamente do laço rotulado:

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if i == 1 && j == 1 {
      break outer
    }
    println(i + "," + j)
  }
}
```

Saída:
```
0,0
0,1
0,2
1,0
```

`continue name` pula o resto dos dois corpos e vai direto para a próxima iteração do laço rotulado:

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if j == 1 {
      continue outer
    }
    println(i + "," + j)
  }
}
```

Saída:
```
0,0
1,0
2,0
```

Um `break`/`continue` com rótulo também sai corretamente dos blocos `synchronized` e `try` (inclusive try-with-resources) que estejam entre ele e o laço rotulado: os monitores são liberados e os recursos são fechados exatamente como em uma saída normal.

<!-- en: f1798268cb -->
## Tratamento de exceções

<!-- en: db5b2636c7 -->
### try-catch

Trate exceções com blocos try-catch:

```onion
import { java.lang.NumberFormatException; }

val input: String = "not a number"

try {
  val number: Int = JInteger::parseInt(input)
  println("Parsed: " + number)
} catch e: NumberFormatException {
  println("Invalid number: " + e.getMessage())
}
```

<!-- en: 26deef558d -->
### Vários blocos catch

```onion
import {
  java.io.FileReader;
  java.io.FileNotFoundException;
  java.io.IOException;
}

try {
  val reader: FileReader = new FileReader("file.txt")
  // Use reader...
} catch e: FileNotFoundException {
  println("File not found: " + e.getMessage())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}
```

<!-- en: 60df600088 -->
### Captura múltipla

Um único bloco para vários tipos de exceção:

```onion
try {
  risky()
} catch e: IllegalArgumentException | IllegalStateException {
  println("bad state or argument: " + e.getMessage())
} catch e: Exception {
  println("anything else")
}
```

<!-- en: 82485388b8 -->
### try-with-resources

Recursos declarados entre parênteses depois de `try` são fechados automaticamente ao sair do bloco, normalmente ou por exceção. Vários recursos são fechados na ordem inversa da declaração; `catch`/`finally` combinam como de costume:

```onion
import { java.io.* }

try (val reader = new BufferedReader(new FileReader("file.txt"))) {
  println(reader.readLine())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}

try (val a = openA(); val b = openB()) {
  // b closes first, then a
}
```

O tipo do recurso precisa de um método `close(): void` (os `AutoCloseable` / `Closeable` do Java funcionam diretamente).

<!-- en: d81e833c93 -->
### Acessando as informações da exceção

```onion
try {
  val result: Int = 10 / 0
} catch e: ArithmeticException {
  println("Error: " + e.getMessage())
  println("Type: " + e.getClass().getName())
}
```

<!-- en: aae7097a88 -->
## Boas práticas de controle de fluxo

<!-- en: 9d3767a844 -->
### Retorno antecipado

Use retornos antecipados para reduzir o aninhamento:

```onion
def processData(data: String): Int {
  if data == null {
    return 0
  }

  if data.length() == 0 {
    return 0
  }

  // Process data...
  return data.length()
}
```

<!-- en: 26721a7557 -->
### Cláusulas de guarda

Valide as precondições logo no início:

```onion
def divide(a: Int, b: Int): Int {
  if b == 0 {
    println("Error: Division by zero")
    return 0
  }

  return a / b
}
```

<!-- en: ebc8d9eadc -->
### Evite aninhamento profundo

Prefira código plano a condições muito aninhadas:

```onion
// Bad: Deep nesting
if condition1 {
  if condition2 {
    if condition3 {
      // Code here
    }
  }
}

// Good: Early returns or guard clauses
if !condition1 { return }
if !condition2 { return }
if !condition3 { return }
// Code here
```

<!-- en: cd577e93da -->
## Próximos passos

- [Funções](functions.md) - Definição de funções e lambdas
- [Classes e objetos](classes-and-objects.md) - Orientação a objetos em Onion
- [Exemplos](../examples/basic.md) - Veja o controle de fluxo em ação
