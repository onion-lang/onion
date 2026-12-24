<!-- en: 1b80019c20 -->
# Быстрый старт

Это руководство показывает самое важное в Onion, чтобы вы быстро начали работать.

<!-- en: 60cd8713c2 -->
## Переменные и типы

Onion — язык со статической типизацией. В локальных объявлениях `val` / `var` тип можно указать, а при наличии начального значения — опустить:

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
## Управление потоком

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
### Цикл while

```onion
var i: Int = 0
while i < 5 {
  println(i)
  i = i + 1
}
```

<!-- en: 387dcc6b5a -->
### Цикл for

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println("Count: " + i)
}
```

<!-- en: e8f96be3f1 -->
### Цикл foreach

```onion
val names: java.util.List[String] = ["Alice", "Bob", "Charlie"]
foreach name: String in names {
  println("Hello, " + name)
}
```

<!-- en: 8ad39685c3 -->
### Match (сопоставление с образцом)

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
## Функции

<!-- en: 5551b8c5bd -->
### Простая функция

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("World")
println(message)
```

<!-- en: ef684bfe77 -->
### Лямбда-выражения

```onion
// Lambda syntax: (params) -> { body }
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val result: Int = add(5, 3)  // 8
println(result)
```

<!-- en: 6700d53fb5 -->
### Функция с несколькими параметрами

```onion
def multiply(a: Int, b: Int): Int = a * b

println(multiply(6, 7))  // 42
```

<!-- en: 6985cd4223 -->
## Списки и словари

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

Цепочки обработки встроены в язык, поэтому индекс нужен редко:

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

Стандартная библиотека принимает и возвращает списки. Массивы нужны для общения с Java (`main(args: String[])`, `byte[]`); у них `.length` там, где у списка `.size`.

<!-- en: 42b1456afd -->
## Классы и объекты

<!-- en: 68d284783b -->
### Простой класс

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

Главное:
- К полям обращаются через `this.field`
- По умолчанию члены класса закрыты
- `public:` отмечает открытые члены
- `def this` объявляет конструктор

<!-- en: 7f72ddf620 -->
### Наследование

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

Синтаксис:
- `class Child extends Parent` - расширяет класс
- `class Impl conforms Interface` - реализует интерфейс
- `class Multi extends Parent conforms Interface` - и то и другое
- `forward val m: Interface` - автоматически реализует `Interface`, делегируя вызовы `m`

<!-- en: b5ca04976f -->
## Взаимодействие с Java

Библиотеки Java доступны в Onion напрямую:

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
### Часто используемые классы Java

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
## Обработка исключений

```onion
try {
  val value: Int = JInteger::parseInt("not a number")
  println(value)
} catch e: NumberFormatException {
  println("Invalid number format: " + e.getMessage)
}
```

<!-- en: 7d8adcd05c -->
## Приведение типов

Для приведения типов служит ключевое слово `as`. Если дальше идёт вызов метода, поставьте скобки:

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
## Система модулей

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
## Shape: чтение неаккуратных данных

Здесь Onion не похож на перечисленные выше языки. Предложение `shape` описывает, как соответствуют друг другу текст и запись, и из одного этого описания получаются оба направления:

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

Чтение возвращает `Outcome`: значение или **все** причины, по которым его нет:

```onion
val o = Pt::text().parse("3,x")
if o.isOk() { println(o.get().x()) }
else        { println(o.describe()) }
// <input>:1: : expected match of /(-?\d+),(-?\d+)/, found 3,x
```

Неудача знает, откуда она взялась и чего ожидала. `null` не скажет ни того, ни другого.

А при чтении многих строк неудачные сохраняются, а не отбрасываются:

```onion
val each = file"points.txt".eachLine(Pt::text())
println(Outcome::values(each).size + " read, " + Outcome::defects(each).size + " not")
```

`ensures result` выше — не комментарий. Во время сборки компилятор выполняет `roundtrip` на примерах значений, и ложный ответ становится ошибкой компиляции. Смотрите [руководство по Shape](../guide/shapes.md).

<!-- en: 3985b147e9 -->
## Что дальше

- [Shape](../guide/shapes.md) - То, чем Onion отличается: границы, `Outcome`, обратимость
- [Руководство по языку](../guide/overview.md) - Возможности языка подробно
- [Примеры](../examples/overview.md) - Более полные примеры программ
- [Справочник по инструментам](../tools/compiler.md) - Параметры компилятора
