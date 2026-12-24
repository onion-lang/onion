<!-- en: 6904097b73 -->
# Функции

Функции в Onion позволяют выделить код для повторного использования. Есть именованные функции (методы) и анонимные функции (лямбды).

<!-- en: 9d24e45942 -->
## Определение функций

<!-- en: 2de40987e8 -->
### Простая функция

Функции определяются с помощью ключевого слова `def`:

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("Alice")
println(message)  // "Hello, Alice!"
```

<!-- en: dcbbbac98e -->
### Функция с несколькими параметрами

```onion
def add(a: Int, b: Int): Int = a + b

val sum: Int = add(5, 3)
println(sum)  // 8
```

Длинный список параметров можно переносить: после `(`, после `,` и перед `)`.

```onion
def volume(
  width: Int,
  height: Int,
  depth: Int
): Int = width * height * depth

println(volume(2, 3, 4))  // 24
```

<!-- en: 00409adc3c -->
### Функция без параметров

```onion
def getCurrentTime: String = "#{System::currentTimeMillis()}"

println(getCurrentTime())
```

<!-- en: 27000ce52e -->
### Функция без возвращаемого значения

У функции, которая ничего не возвращает, тип результата — `void`:

```onion
def printMessage(msg: String): void {
  println("Message: " + msg)
}

printMessage("Hello")
```

<!-- en: adf6d2eb25 -->
### Значения по умолчанию и именованные аргументы

У параметров могут быть значения по умолчанию; при вызове такие аргументы можно опустить или передать по имени (в любом порядке). Это работает и для методов, и для конструкторов:

```onion
def greet(name: String, greeting: String = "Hello"): String {
  return greeting + ", " + name
}

greet("kota")                  // Hello, kota
greet("kota", "Yo")            // Yo, kota
greet(greeting = "Hi", name = "kota")
```

Значение по умолчанию вычисляется в вызванном методе каждый раз, когда аргумент опущен. В нём можно использовать:
- параметры, объявленные раньше: `def range(from: Int, to: Int = from + 10)`
- поля и методы получателя, включая закрытые: `def f(n: Int, m: Int = this.limit)`

Значение по умолчанию, в котором упомянут сам параметр или более поздний, даёт `E0002`.

Значение по умолчанию берётся у того метода, который выбран при компиляции вызова, а не у класса объекта во время выполнения:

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

Одноимённый метод подкласса никогда не заменяет унаследованное значение по умолчанию.

<!-- en: 8d2888d715 -->
### Переменное число аргументов

Последний параметр вида `Type...` собирает оставшиеся аргументы в массив; можно передать и сам массив:

```onion
def join(parts: String...): String {
  var r = ""
  foreach p: String in parts { r = r + p }
  return r
}

join("a", "b", "c")   // "abc"
join(existingArray)   // array passes through
```

Лямбда на месте такого аргумента преобразуется к типу элемента, как и везде:

```onion
def runAll(tasks: Runnable...): void {
  foreach t: Runnable in tasks { t.run() }
}

runAll(() -> println("first"), () -> println("second"))
```

<!-- en: 209b493212 -->
### Методы расширения

Блоки `extension` добавляют методы к существующим типам, в том числе к классам Java; выбор метода происходит статически в месте вызова:

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}

println("hello".shout())   // HELLO!
```

Блок объявляет свои параметры типа после ключевого слова. Они видны в типе получателя и во всех методах, а при вызове выводятся из получателя:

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

- Ограничение пишется так же, как у класса: `extension[T extends Comparable[T]] List[T]`.
- Метод может добавить свои: `def pairWith[U](u: U): Map[T, U]`.
- Если рядом с `extension[T] List[T]` есть `extension List[Int]`, вызов для `List[Int]` становится неоднозначным (E0006); то же происходит рядом с `extension List`.
- Расширения библиотеки приходят вместе с её модулем: `import { geo.text.* }`. Тесты проекта видят расширения из `src/` без импорта, если только `src/` не объявляет модуль.

Эти методы расширения входят в Onion и не требуют импорта. Они написаны на Onion (`src/main/onion/onion/prelude/Prelude.on`):

| Вызов | Результат |
|---|---|
| `(0..<10).step(3)` | `[0, 3, 6, 9]`: каждое n-е значение диапазона |
| `m.toList` для `Map[K, V]` | `List[Map.Entry[K, V]]` в порядке словаря |
| `arr.toList` для `Int[]`, `Double[]` и других | `List[Int]`, `List[Double]`, ... |
| `m.mapValues { ... }`, `m.filter { k, v -> ... }` и другие для `Map[K, V]` | см. [Методы Map](../reference/stdlib.md#map-methods) |
| `xs.groupBy { ... }`, `xs.countBy { ... }` для `List[T]` | `Map` из каждого ключа в его элементы или в их количество |
| `a.union(b)`, `a.filter { ... }` и другие для `Set[T]` | см. [Методы Set](../reference/stdlib.md#set-methods) |
| `(1..5).map { ... }`, `it.foldl(0) { acc, x -> ... }` и другие для `Iterable[T]` | см. [Методы Iterable](../reference/stdlib.md#iterable-methods) |

Ваш собственный `extension` с тем же именем имеет приоритет над ними.

<!-- en: 7473bfa133 -->
## Инструкции return

<!-- en: 5500bc572e -->
### Явный возврат

С помощью `return` можно выйти из функции раньше:

```onion
def max(a: Int, b: Int): Int {
  if a > b {
    return a
  }
  return b
}
```

<!-- en: a8303a19c0 -->
### Тело-выражение

Короткие функции лучше записывать выражением через `=`:

```onion
def square(x: Int): Int = x * x
```

<!-- en: 140bbbf7d8 -->
## Локальные функции

`def` внутри метода или любого блока объявляет функцию, видимую только в этом блоке:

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

- Она читает и изменяет окружающие локальные переменные (`sum` в примере).
- Она может вызывать саму себя. Видна она от объявления до конца блока.
- Функции, объявленные сразу одна за другой, могут вызывать друг друга в любом порядке ([пример](#local-functions-that-call-each-other)).
- Внутри блока она скрывает любую одноимённую функцию или метод. Неподходящие аргументы — ошибка компиляции; внешняя функция при этом не рассматривается.
- Это значение-функция, поэтому её можно передать дальше: `val f: (Int) -> Int = fact`.
- Скобки обязательны, даже если параметров нет: `def now(): Long = ...`.
- Последние параметры могут иметь значения по умолчанию: `def log(text: String, level: Int = 1): void { ... }`. Значение по умолчанию вычисляется при каждом вызове, в котором оно опущено.
- Аргументы передаются по порядку, а не по имени. Varargs и параметров типа у неё нет, но параметры типа внешнего метода доступны.
- Вызов самой себя в позиции возврата превращается, как и в методе, в [цикл](#tail-recursion): стек не растёт.

<!-- en: da65e290b9 -->
### Локальные функции, которые вызывают друг друга

`sum` вызывает `atom`, объявленную после неё:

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

Это работает для функций, объявленных сразу одна за другой. Другая инструкция между ними, например `val`, завершает группу: функция выше неё не видит функцию ниже.

<!-- en: d0b7621d36 -->
## Лямбда-выражения

<!-- en: f7478270b5 -->
### Синтаксис лямбд

Анонимные функции пишутся в виде `(params) -> { body }`. Значение-функция вызывается как любая функция: `f(args)`:

```onion
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

val result: Int = double(5)  // 10
```

Если ожидаемый тип функции известен, типы параметров можно опустить:

```onion
val double: (Int) -> Int = (x) -> { return x * 2; }
```

Если явного типа функции нет, тип результата выводится:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

<!-- en: 7fdd9b70b0 -->
### Лямбда с несколькими параметрами

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val sum: Int = add(3, 7)  // 10
```

<!-- en: 334fecef6e -->
### Лямбда без параметров

```onion
val sayHello: () -> String = () -> { println("Hello!"); return "done"; }

sayHello()
```

<!-- en: 07680e65a0 -->
### Лямбда, которая вызывает себя

`val` с типом функции может использовать собственное имя внутри лямбды:

```onion
val fact: (Int) -> Int = n -> if n <= 1 { 1 } else { n * fact(n - 1) }

println(fact(5))  // 120
```

Тип обязателен. Если функция с именем `fact` уже доступна, вызов идёт к ней.

<!-- en: 176abfa0c9 -->
## Замыкания

Лямбды могут захватывать переменные из внешней области видимости:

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
### Захват переменных цикла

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
## Типы функций

Можно использовать интерфейсы `Function0`–`Function10` или запись со стрелкой `(A, B) -> R` (для одного параметра скобки необязательны: `A -> R`):

```onion
// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

// Function with no parameters
val func0: () -> Int = () -> { return 42; }
```

Число означает количество параметров:
- `Function0` - Без параметров
- `Function1` - Один параметр
- `Function2` - Два параметра
- ... вплоть до `Function10` - Десять параметров

<!-- en: 4438d4847c -->
## Функции высшего порядка

Функции, которые принимают или возвращают другие функции:

```onion
def applyTwice(f: (Int) -> Int, value: Int): Int {
  val temp: Int = f(value)
  return f(temp)
}

val increment: (Int) -> Int = (x: Int) -> { return x + 1; }
val result: Int = applyTwice(increment, 5)  // 7
```

<!-- en: 073e300c63 -->
## Рекурсивные функции

Функция может вызывать саму себя:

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
### Хвостовая рекурсия

**Оптимизация хвостовых вызовов:** Onion автоматически превращает функции с хвостовой рекурсией в циклы, поэтому глубокая рекурсия не переполняет стек.

При компиляции с `--verbose` компилятор сообщает, какие методы оптимизированы как хвостовая рекурсия.

Функции с хвостовой рекурсией выдерживают большую глубину без переполнения стека:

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

**Что такое хвостовая рекурсия?** Рекурсивный вызов стоит в «хвостовой позиции», если это последняя операция перед возвратом. Компилятор сам находит такой случай и превращает рекурсию в эффективный цикл.

**Преимущества:**
- Нет `StackOverflowError` при глубокой рекурсии
- Постоянный расход стека
- Производительность как у цикла

**Ограничения:**
- Прямая рекурсия оптимизируется автоматически; взаимная рекурсия (два или больше методов вызывают друг друга в хвостовой позиции) автоматически *не* распознаётся
- Рекурсивный вызов должен стоять в позиции возврата (после него нет других операций)
- [Локальная функция](#local-functions) тоже оптимизируется, как и [лямбда, которая вызывает себя](#lambda-that-calls-itself)

<!-- en: 4bd7b91da8 -->
### Взаимная рекурсия

Два метода, которые вызывают друг друга в хвостовой позиции, автоматически не распознаются: каждый вызов обращён к *другому* методу и не похож на «метод, вызывающий сам себя». Чтобы включить оптимизацию, пометьте все методы группы аннотацией `@TailRecursive`; компилятор объединит их не в цикл, а в один метод с конечным автоматом:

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

Группа оптимизируется, только если все её методы `private`, имеют одинаковые типы результата и параметров, а каждый хвостовой вызов внутри группы обращён к другому её методу. Если помеченная группа не отвечает этим условиям, это не ошибка: аннотация просто не действует, а компилятор выдаёт предупреждение `W0016` уже при компиляции, не дожидаясь `StackOverflowError`. Все условия описаны в разделе [Оптимизация хвостовых вызовов](../compiler/tail-call-optimization.md#mutual-recursion-with-tailrecursive).

<!-- en: d80357b363 -->
## Перегрузка методов

В классе может быть несколько методов с одним именем и разными типами параметров:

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
## Статические методы

Метод может быть статическим, то есть принадлежать классу, а не экземпляру:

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
## Примеры функций

<!-- en: 542dbb6421 -->
### Функция фильтрации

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
### Функция преобразования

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
## Рекомендации

<!-- en: 4cdee96386 -->
### Одна задача

Каждая функция должна хорошо делать что-то одно:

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
### Понятные имена

Давайте функциям ясные, говорящие имена:

```onion
// Good
def calculateTotalPrice(items: Item[]): Double { ... }
def isValidEmail(email: String): Boolean { ... }

// Bad
def calc(arr: Item[]): Double { ... }
def check(s: String): Boolean { ... }
```

<!-- en: 65833d821b -->
### Короткие функции

Старайтесь, чтобы функция помещалась на один экран:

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
## Что дальше

- [Классы и объекты](classes-and-objects.md) - Методы в классах
- [Лямбда-выражения](lambda-expressions.md) - Подробно о лямбдах
- [Примеры](../examples/functional.md) - Примеры функционального программирования
