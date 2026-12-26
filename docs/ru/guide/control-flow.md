<!-- en: 91544410c9 -->
# Управление потоком

В Onion есть несколько управляющих конструкций: условия, циклы и сопоставление с образцом.

<!-- en: f00e805083 -->
## Условные инструкции

<!-- en: 4fad95e061 -->
### Управляющие конструкции как выражения

Управляющие конструкции — это выражения. Значение блока равно значению последнего выражения, а `return`/`throw`/`break`/`continue` имеют нижний тип (они никогда не дают значения). Значение цикла — `void`.

```onion
val label: String = if age >= 18 { "Adult" } else { "Minor" }

val word: String = {
  val base = "a"
  base + "!"
}
```

<!-- en: 4f3f76b076 -->
### if-else

Простое условное выполнение:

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

Несколько условий:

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
### Присваивание в условии

Присвоить и проверить можно в одном выражении:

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
## Циклы

<!-- en: 5247c5dcb1 -->
### Цикл while

Выполняется, пока условие истинно:

```onion
var count: Int = 0
while count < 5 {
  println("Count: " + count)
  count = count + 1
}
```

Вывод:
```
Count: 0
Count: 1
Count: 2
Count: 3
Count: 4
```

<!-- en: 72fb5a5fe9 -->
### Цикл for

Традиционный цикл for в стиле C:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println(i)
}
```

Синтаксис: `for init; condition; update { body }`

<!-- en: d4e41addba -->
### Цикл do-while

Выполняет тело хотя бы один раз, а условие проверяет после. `continue` переходит к проверке, `break` завершает цикл:

```onion
var i = 0
do {
  i = i + 1
} while i < 3
```

<!-- en: aa9b70dd48 -->
### Цикл foreach

Перебирает список, массив, символы строки или всё, у чего есть `iterator()`:

```onion
val fruits = ["apple", "banana", "cherry"]

foreach fruit: String in fruits {
  println("Fruit: " + fruit)
}
```

С коллекциями:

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

Диапазоны перебираются без создания массива (`a..b` включает конец, `a..<b` — нет), а словари разбираются на пары «ключ — значение»:

```onion
foreach i: Int in 0..<5 { println("" + i) }     // 0 1 2 3 4

val ages = ["alice": 30, "bob": 25]
foreach (name, age) in ages {
  println(name + " is " + age)
}
```

У дат, `Long` и символов тоже есть диапазоны, а `in` спрашивает, лежит ли значение в диапазоне:

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 2026-01-31, 2026-02-01
foreach c in 'a'..'e' { print(c) }                       // abcde
println(0.5 in 0.0..<1.0)                                // true
```

Другие элементы тоже разбираются, если это записи, элементы словаря, списки или массивы:

```onion
record Point(x: Int, y: Int, z: Int)
foreach (x, y, z) in [new Point(1, 2, 3)] { println(x + y + z) }   // 6
foreach (key, value) in ["a=1", "b=2"].map { s -> s.split("=") } { println(key) }
```

<!-- en: 7de67cf867 -->
## Сопоставление с образцом

<!-- en: 788164a69b -->
### match

Сопоставление в стиле switch, где в одной ветви может быть несколько значений:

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

`match` может и давать значение:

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
### Диапазоны

`case 90..100 =>` подходит для всех значений между границами, включая обе. `80..<90` не включает конец.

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

- Границы сравниваются так же, как в `<=` и `<`, поэтому подходят и `String`, и `LocalDate`: `case start..end =>`.
- `null` не входит ни в один диапазон.
- Диапазоны не покрывают ни один тип целиком, поэтому `match`, который используется как значение, всё равно требует `case _ =>`.

<!-- en: 9b7f23766e -->
### Значения, которые могут быть null

`case null =>` принимает null из `T?`. Остальные ветви должны охватить всё прочее, как для `T`:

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

Без `case null =>` и без `case _ =>` выражение `match` над `T?` даёт E0070.

<!-- en: 2ed8f76c66 -->
### Несколько значений в одной ветви

Объедините несколько значений в одной ветви:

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
### match с выражениями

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
### Образцы типов, деструктуризация и условия

`match` проверяет также типы и структуру записей. Образец типа вводит новое имя, которое в своей ветви имеет уточнённый тип:

```onion
o match {
  case s: String => println("string of length " + s.length())
  case i: Integer => println("int " + i)
  case _ => println("something else")
}
```

Записи разбираются по порядку компонентов (`_` пропускает компонент), а `if` добавляет условие к любому образцу:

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

Образцы, включая образцы типов, можно вкладывать, так что тип компонента уточняется прямо на месте и дальше используется уточнённым:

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

Компонентом может быть и значение, которое сравнивается через `==`: литерал, `null`, `Color::RED` или выражение вроде `limit + 1`:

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

- Такая ветвь не покрывает свою запись целиком: без последнего `case` этот `match` даёт E0042.
- Несколько ветвей могут покрыть запись вместе: `F(true, _)`, `F(false, true)` и `F(false, false)` обходятся без `case _`.
- Одиночное имя всегда создаёт переменную, поэтому константу пишите с именем класса: `Color::RED`.

Если тип проверяемого значения — `sealed`-интерфейс, компилятор проверяет полноту (E0042) и перечисляет непокрытые подтипы. Когда обработаны все случаи, `case _` не нужен.

<!-- en: 472410891e -->
### Сопоставление с вложенными типами Java

В образце типа вложенный класс Java записывается через точку, как в коде на Java: `Result.Ok`, `onion.Result.Ok`, `Map.Entry`. Так разбираются по случаям и типы-суммы самой стандартной библиотеки: `onion.Result` (`Ok`/`Err`), `onion.Outcome` (`Ok`/`Bad`) и `onion.Option` (`Some`/`None`):

```onion
def describe(r: Result[Int, String]): String = r match {
  case o: Result.Ok => "ok " + (o.value() + 1)    // o: Result.Ok[Int, String]
  case e: Result.Err => "failed: " + e.error()
}
```

Переменная восстанавливает аргументы типа проверяемого значения, как и для `enum` в Onion, поэтому `o.value()` — это `Int`, а `e.error()` — `String`. Все три интерфейса — `sealed`-интерфейсы Java, и проверка полноты читает также список `permits` класса Java: уберите `Result.Err` из примера, и match даст E0042, а когда есть оба случая, `case _` не нужен. То же верно для sealed-иерархии в вашем собственном jar.

Вложенный класс можно также импортировать по имени с точками, с псевдонимом или без него, и дальше использовать простое имя:

```onion
import {
  onion.Result.Ok
  onion.Result.Err as Failed
}
```

Имя с точками читается так же, как в Java: выбирается самое длинное начало, которое называет класс верхнего уровня, а остальное — вложенные в него классы. Поэтому `a.b.C.D` — это прежде всего `D` внутри класса `a.b.C` и лишь затем `C.D` внутри класса `a.b`. Неизвестный член (`Result.Okk`) даёт E0003 с подсказкой из членов внешнего класса (`did you mean: Result.Ok`).

Деструктуризация работает с любой записью, в том числе из скомпилированной библиотеки, по её имени с точками: `case Result.Ok(v) => v`.

<!-- en: 93dbef94cc -->
### Образцы с регулярными выражениями

Литерал регулярного выражения — полноценный образец: `case re"..." (g1, g2)` сопоставляет `String` с регулярным выражением **целиком** (должна совпасть вся строка) и связывает группы захвата с локальными переменными типа `String`. В условиях эти группы можно использовать:

```onion
request match {
  case re"GET (\S+) HTTP/(\S+)" (path, ver) => handleGet(path, ver)
  case re"POST (\S+)" (path) => handlePost(path)
  case re"(\d+)-(\d+)" (lo, hi) if Integer::parseInt(lo) < 20 => low(lo, hi)
  case re"PING" => pong()   // exact-match test
  case _ => bad()
}
```

Поскольку образец — литерал, он проверяется при компиляции: ошибка в регулярном выражении даёт E0059, а несовпадение числа групп и переменных — E0060. Содержимое берётся как есть: `\d` не нужно экранировать дважды.

<!-- en: 2a48c18871 -->
## Нотация do (монадическая композиция)

Нотация do — удобный способ соединять операции над монадическими типами, такими как `Option`, `Result` и `Future`. Она преобразуется в вызовы `flatMap`/`map`.

<!-- en: 64e9a022f0 -->
### Базовый синтаксис

```onion
do[MonadType] {
  x <- expr1   // Bind: extract value from monad
  y <- expr2   // Chain multiple bindings
  yield result   // Return: wrap result in monad
}
```

<!-- en: ee371df477 -->
### С Option

Соединяйте операции, которые могут не удаться:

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
### С Result

Аккуратно обрабатывайте ошибки:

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
### С Future

Соединяйте асинхронные операции:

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
### С List (генераторы списков)

`do[List]` перебирает все сочетания своих переменных, то есть работает как генератор списка:

```onion
val pairs = do[List] {
  x <- [1, 2]
  y <- ["a", "b"]
  yield x + y
}
// [1a, 1b, 2a, 2b]
```

<!-- en: f6d7b5825a -->
### Промежуточные значения и побочные эффекты

В блоке do есть только связывания `x <- expr` и завершающий `yield`. Ни `val`/`var`, ни отдельных инструкций в нём нет.

- Чтобы назвать промежуточное значение, свяжите его: `doubled <- Option::some(x * 2)`.
- В `do[Result]` запись `y <- Result::ok(e)` (или `Result::successful(e)`) равносильна `val y = e`; тип ошибки блока тогда определяют другие связывания. Это относится только к `onion.Result`, но не к вашему собственному классу с именем `Result`.
- Чтобы выполнить побочный эффект, поместите его в блок `yield` перед результатом.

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

Вывод:
```
Valid: 42
42
```

<!-- en: a22c073db5 -->
### Остановка при ошибке

Если какой-либо шаг не удался, весь блок do сразу завершается:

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
## break и continue

<!-- en: 27e7f3b3b4 -->
### Инструкция break

Досрочно завершает цикл:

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
### Инструкция continue

Переходит к следующей итерации:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  if i % 2 == 0 {
    continue  // Skip even numbers
  }
  println(i)  // Print odd numbers only
}
```

Вывод: `1 3 5 7 9`

<!-- en: 1837eea4d8 -->
### break и continue с меткой

У цикла может быть метка (`name: while ...`, `name: for ...`, `name: foreach ...` или `name: do { ... } while ...`), и тогда `break name` / `continue name` (метка должна стоять в одной строке с `break`/`continue`) относится к этому внешнему циклу, а не к самому внутреннему. Это единственный способ завершить или продолжить внешний цикл изнутри вложенного. Метка, которой нет ни у одного из внешних циклов, даёт `[E0058]`.

`break name` полностью завершает цикл с меткой:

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

Вывод:
```
0,0
0,1
0,2
1,0
```

`continue name` пропускает остаток обоих тел и сразу переходит к следующей итерации цикла с меткой:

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

Вывод:
```
0,0
1,0
2,0
```

`break`/`continue` с меткой корректно выходит и из всех блоков `synchronized` и `try` (включая try-with-resources) между ним и помеченным циклом: мониторы освобождаются, а ресурсы закрываются точно так же, как при обычном выходе.

<!-- en: f1798268cb -->
## Обработка исключений

<!-- en: db5b2636c7 -->
### try-catch

Исключения обрабатываются в блоках try-catch:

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
### Несколько блоков catch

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
### Перехват нескольких типов сразу

Один обработчик для нескольких типов исключений:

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

Ресурсы, объявленные в скобках после `try`, закрываются автоматически при выходе из блока, обычном или из-за исключения. Несколько ресурсов закрываются в порядке, обратном объявлению; `catch`/`finally` сочетаются как обычно:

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

Типу ресурса нужен метод `close(): void` (`AutoCloseable` / `Closeable` из Java работают напрямую).

<!-- en: d81e833c93 -->
### Сведения об исключении

```onion
try {
  val result: Int = 10 / 0
} catch e: ArithmeticException {
  println("Error: " + e.getMessage())
  println("Type: " + e.getClass().getName())
}
```

<!-- en: aae7097a88 -->
## Рекомендации

<!-- en: 9d3767a844 -->
### Ранний возврат

Ранний возврат уменьшает вложенность:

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
### Проверки в начале

Проверяйте предусловия как можно раньше:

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
### Избегайте глубокой вложенности

Плоский код лучше глубоко вложенных условий:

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
## Что дальше

- [Функции](functions.md) - Определение функций и лямбды
- [Классы и объекты](classes-and-objects.md) - Объектно-ориентированное программирование в Onion
- [Примеры](../examples/basic.md) - Управление потоком на практике
