<!-- en: e8ec7d6bd8 -->
# Лямбда-выражения

Лямбда-выражения — краткий способ создавать в Onion анонимные функции.

<!-- en: db4ac7975e -->
## Синтаксис лямбд

Лямбда записывается как `(parameters) -> body`, где тело — это выражение или блок:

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
### Лямбды в конце вызова

Если лямбда — последний аргумент вызова, её можно записать после него как блок в фигурных скобках. Параметры ставятся в скобках перед `->`, а лямбде без параметров стрелка не нужна: её значение — последнее выражение блока. Это работает для вызовов методов экземпляра, статических и неквалифицированных вызовов, со списком аргументов между ними или без него:

```onion
list.map { x -> x * 2 }
list.fold(0) { acc, x -> acc + x }
val f: Future[Int] = Future::async { compute() }
val g: Future[Int] = Future::async { -> compute() }   // same, with an explicit arrow
Timing::measure("step") { expensiveOperation() }
```

Параметры со значениями по умолчанию перед лямбдой можно опустить, а аргументы перед ней — указать по имени:

```onion
def retry(times: Int, wait: Int = 100, body: () -> Int): Int = body()

retry(3) { 5 }               // retry(3, body = () -> 5)
retry(times = 3) { 5 }
```

Перегрузка, которая принимает аргументы в записанном порядке, имеет приоритет.

Параметр, который является записью, `Map.Entry`, списком или массивом, можно разобрать на месте. Круглые скобки обозначают части, а `_` пропускает одну из них:

```onion
val prices = ["tea", "milk"].zip([300, 200])
println(prices.map { (name, yen) -> "#{name}: #{yen}" })       // [tea: 300, milk: 200]
println(prices.fold(0) { total, (_, yen) -> total + yen })     // 500
```

- `{ (a, b) -> ... }` принимает **одно** значение из двух частей. `{ a, b -> ... }` принимает **два** значения, как их передают собственные методы словаря: `ages.filter { name, age -> age > 20 }`.
- Если использовать одну форму там, где нужна другая, получится E0101 с подсказкой, показывающей верную запись.

На месте условия (условие `if`, `while` и `do ... while`, коллекция в `foreach ... in`, проверяемое значение `match`, заголовок `for`) одиночная `{` начинает блок операторов, поэтому `if flag { ... }` и `foreach x in xs { ... }` означают то же, что и всегда. Лямбдой там считается только форма со стрелкой; чтобы передать в условии лямбду без стрелки, заключите вызов в круглые скобки:

```onion
if xs.any { x -> x > 0 } { println("positive") }   // arrow form: a lambda
if (once { 1 }) == 1 { println("one") }             // parenthesized: a lambda
if ready { println("go") }                          // block of the if
```

В списке аргументов и везде, где ожидается значение, лямбде в фигурных скобках нужна стрелка. `{ -> body }` там — лямбда без параметров, поэтому в вызове с двумя лямбдами обе можно записать в фигурных скобках. Без стрелки `{ "c" }` — это блок со значением `"c"`, а не лямбда:

```onion
opt.fold({ -> "none" }, { s -> s.toUpperCase() })
val h: () -> Int = { -> 7 }
twice({ "c" })     // E0005: the argument is the String "c"
```

<!-- en: 3046f6048b -->
## Вывод типов

Если ожидаемый тип функции известен, типы параметров можно опустить:

```onion
val add: (Int, Int) -> Int = (x, y) -> { return x + y; }
```

Если у лямбды нет явного типа функции, тип результата выводится из тела:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

Если ожидаемого типа функции нет, типы параметров нужно указать явно.

Лямбда берёт типы своих параметров и из остальных аргументов, где бы они ни стояли:

```onion
def check[T](test: T -> Boolean, make: () -> T): Boolean = test.call(make.call())
def chain[T, U](x: T, f: T -> U, g: U -> Boolean): Boolean = g.call(f.call(x))

check((n) -> n > 2) { 3 }                  // `make` gives an Int, so `n` is an Int
chain(3, (x) -> "n" + x) { s -> s.length() == 2 }   // `f` gives a String, so `s` is a String
```

Аргументы по-прежнему выполняются в том порядке, в котором записаны.

<!-- en: 9386a1368a -->
## Вызов лямбд

Значения-функции вызываются напрямую обычным синтаксисом вызова:

```onion
val double = (x: Int) -> x * 2
println(double(21))   // 42
```

Внутри значение-функция — это объект, реализующий `onion.Function0` .. `onion.Function10`, с единственным методом `call`; `double(21)` компилируется в `double.call(21)`. Код Java вызывает её по этому имени.

Любое значение, которое является функцией, вызывается так же, с `(` на той же строке:

```onion
def adder(n: Int): Int -> Int = x -> x + n
val steps: List[Int -> Int] = [adder(1), adder(10)]

println(adder(1)(2))             // 3
println(steps[1](5))             // 15
println(((x: Int) -> x * x)(7))  // 49
```

То же верно для поля, которое хранит функцию. Метод или метод-расширение с таким именем имеет приоритет:

```onion
class Rule(val check: Int -> Boolean) { }

val even = new Rule(n -> n % 2 == 0)
println(even.check(4))           // true
```

<!-- en: dce76680e1 -->
## Типы функций

Тип лямбды можно записать стрелкой: `(A, B) -> R`. Для одного параметра круглые скобки необязательны (`A -> R`):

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

Тип функции можно заключить в круглые скобки. `(Int -> Int)` — это `Int -> Int`; после `as` так легче читать:

```onion
val stored: Object = (x: Int) -> x * 2
val twice = stored as (Int -> Int)
println(twice(21))   // 42
```

<!-- en: bd66163707 -->
### Функции, возвращающие void

Для лямбд, которые нужны только ради побочных эффектов, тип результата можно записать как `void` или `Unit`. Во время выполнения они стираются до `Object`, поэтому тело лямбды возвращает `null`:

```onion
def repeat(n: Int, block: () -> Unit): void {
  for var i: Int = 0; i < n; i = i + 1 {
    block()
  }
}

repeat(3, () -> { println("tick") })
```

Значение такой лямбды никто не использует, поэтому ветвям последнего `try`, `if` или `match` не нужен общий тип. То же верно для интерфейса Java, метод которого возвращает `void`:

```onion
repeat(1) { try { Integer::parseInt("x") } catch e: Exception { println("not a number") } }
```

Там, где результат используется, каждая ветвь по-прежнему должна давать значение (`E0000`).

<!-- en: c9a26fadc8 -->
## Передача функции или метода

Там, где ожидается функция, достаточно её имени:

```onion
def twice(n: Int): Int = n * 2

println([1, 2].map(twice))        // [2, 4]
val f: Int -> Int = twice
[1, 2].forEach(println)
```

Это может быть имя функции из этого файла, другого файла или импортированной библиотеки, метода текущего класса или импортированного статического метода. Переменная с тем же именем имеет приоритет.

Для метода другого класса пишите `Type::method`:

```onion
val nums = ["1", "2"].map(Json::parse)       // s -> Json::parse(s)
val names = [" a ", "b "].map(String::trim)  // (s: String) -> s.trim()
["x", "y"].forEach(IO::println)
val larger: (Int, Int) -> Int = Math::max
```

- Статический метод принимает аргументы функции. Метод экземпляра первым принимает своего получателя.
- Если такое имя есть у методов обоих видов, выбирается статический.
- В качестве аргумента вызова берётся перегрузка с наименьшим числом параметров. Для другой напишите лямбду.
- Статическое поле или функция, возвращающая значение без аргументов, по-прежнему означает это значение.
- `val f = String::trim` даёт E0004, а `val f = twice` — E0002, потому что неясно, какой тип функции имеется в виду.

<!-- en: 8a805bdc18 -->
## Функциональные интерфейсы Java (преобразование SAM)

Лямбды преобразуются в любой интерфейс Java с одним абстрактным методом:

```onion
val r: Runnable = () -> println("ran")
new Thread(r).start()

val cmp: Comparator[Integer] = (a, b) -> (b as Int) - (a as Int)
Collections::sort(xs, cmp)

// Argument position works too
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 7d154db864 -->
### Примитивные аргументы типа

Onion упаковывает примитивные аргументы типа на уровне обобщённого интерфейса, поэтому `Comparator[Int]` внутри представлен как `Comparator[Integer]`. Параметры лямбды всё равно можно записывать с примитивными типами:

```onion
import { java.util.Comparator }

val cmp: Comparator[Int] = (a: Int, b: Int) -> a - b
Collections::sort(xs, cmp)

// The same lambda can be written directly at argument position.
Collections::sort(xs, (a: Int, b: Int) -> a - b)
```

Компилятор сопоставляет примитивные типы параметров с упакованной сигнатурой интерфейса и автоматически создаёт нужный метод-мост. Это работает и для примитивных типов результата:

```onion
import { java.util.function.Supplier }

val s: Supplier[Int] = () -> 42
```

<!-- en: c2cb8346fe -->
## Замыкания

Лямбды могут захватывать переменные из окружающей области видимости:

<!-- en: c509e36649 -->
### Простое замыкание

```onion
val multiplier: Int = 10
val multiply: (Int) -> Int = (x: Int) -> { return x * multiplier; }

println(multiply(5))  // 50
```

<!-- en: 4b554d65fb -->
### Изменяющие замыкания

Замыкания могут изменять захваченные переменные:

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
### Фабрика счётчиков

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
## Функции высшего порядка

Функции, которые принимают лямбды как параметры:

<!-- en: 6310b98a8f -->
### Функция фильтрации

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
### Функция преобразования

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
### Функция свёртки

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
## Практические примеры

<!-- en: 8231e5035b -->
### Фильтрация строк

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
### Собственный компаратор для сортировки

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
### Обработчики событий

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
## Рекомендации по лямбдам

<!-- en: 297e99483a -->
### Делайте лямбды короткими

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
### Используйте понятные имена переменных

```onion
// Good
val filterErrors: (String) -> Boolean = (logLine: String) -> { return logLine.startsWith("ERROR"); }

// Bad
val f: (String) -> Boolean = (x: String) -> { return x.startsWith("ERROR"); }
```

<!-- en: fb012a786b -->
### По возможности избегайте побочных эффектов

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
## Что дальше

- [Функции](functions.md) - Именованные функции и методы
- [Классы и объекты](classes-and-objects.md) - Объектно-ориентированное программирование
- [Примеры](../examples/functional.md) - Примеры функционального программирования
