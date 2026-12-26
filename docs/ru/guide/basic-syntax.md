<!-- en: cd444f31cc -->
# Базовый синтаксис

Это руководство описывает основные элементы синтаксиса языка программирования Onion.

<!-- en: 5adaacd267 -->
## Комментарии

Комментарии пишутся так же, как в C и Java:

```onion
// Single-line comment

/*
 * Multi-line comment
 * Spans multiple lines
 */
```

<!-- en: e68ef70099 -->
## Переменные

<!-- en: cec8d298e8 -->
### Объявление переменных

Переменные объявляются с `val` (неизменяемые) или `var` (изменяемые). В локальном объявлении с начальным значением тип можно опустить; иначе укажите его явно:

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val price: Double = 19.99
val isActive: Boolean = true
```

Присваивание меняет существующую переменную и не объявляет новую.

<!-- en: 539baab165 -->
### Соглашения об именах

- Имена переменных пишутся в camelCase: `firstName`, `totalCount`
- Имена классов пишутся в PascalCase: `Person`, `Calculator`
- К полям обращаются через `this.field`

<!-- en: 0ecddfbb00 -->
## Примитивные типы

Onion поддерживает стандартные примитивные типы JVM:

| Тип | Описание | Пример |
|------|-------------|---------|
| `Int` | 32-битное целое | `42` |
| `Long` | 64-битное целое | `42L` |
| `Double` | 64-битное число с плавающей точкой | `3.14` |
| `Float` | 32-битное число с плавающей точкой | `3.14f` |
| `Boolean` | истина или ложь | `true`, `false` |
| `Char` | Один символ | `'A'` |
| `Byte` | 8-битное целое | `127` |
| `Short` | 16-битное целое | `1000` |

<!-- en: 21c8d3ed4c -->
## Литералы

<!-- en: 8f0a5f2ffa -->
### Строковые литералы

```onion
val greeting: String = "Hello, World!"
val multiline: String = "Line 1\nLine 2\nLine 3"
val withQuotes: String = "She said \"Hello\""
```

<!-- en: f10f5ce3bc -->
### Числовые литералы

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

Подчёркивания разделяют группы цифр в любом числовом литерале:

```onion
val million = 1_000_000
val mask = 0xFF_FF
val flags = 0b1010_1010
val precise = 1_234.5
```

<!-- en: 19b7c161e6 -->
### Символьные литералы

```onion
val letter: Char = 'A'
val newline: Char = '\n'
val tab: Char = '\t'
```

<!-- en: c9c81d809b -->
### Логические литералы

```onion
val isTrue: Boolean = true
val isFalse: Boolean = false
```

<!-- en: 9b8083ba20 -->
### Литерал null

```onion
val nullable: String? = null   // null needs a nullable type (W0012 otherwise)
```

<!-- en: e844bf426f -->
## Операторы

<!-- en: d827676d34 -->
### Арифметические операторы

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
### Операторы сравнения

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
### Логические операторы

```onion
val a: Boolean = true
val b: Boolean = false

a && b  // false (logical AND)
a || b  // true  (logical OR)
!a      // false (logical NOT)
```

<!-- en: 9f815a4008 -->
### Операторы присваивания

```onion
var x: Int = 10

x = 20       // Simple assignment
x += 5       // Add and assign
x -= 3       // Subtract and assign
x *= 2       // Multiply and assign
```

<!-- en: 960869a9b6 -->
### Инкремент и декремент

```onion
var count: Int = 0
count++      // 1
count--      // 0
```

<!-- en: 49522c30ca -->
### Оператор приведения типов

Ключевое слово `as` приводит тип. Если дальше идёт вызов метода, нужны скобки:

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
### Оператор добавления в список

Оператор `<<` добавляет элементы в список:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"
```

Для `StringBuilder` запись `sb << "text"` означает `sb.append("text")`.

<!-- en: 370d505098 -->
## Списки и словари

Список пишется в квадратных скобках. Чаще всего вам понадобится именно он: стандартная библиотека принимает и возвращает списки, а не массивы.

```onion
val colors = ["red", "green", "blue"]
val scores = [95.5, 87.3, 91.0]
val empty: List[String] = []          // annotate when there is nothing to infer from
```

Элементы читаются и записываются через `[]`, а размер даёт `.size`:

```onion
val first = colors[0]      // "red"
val n = colors.size        // 3
```

Литерал словаря связывает ключи со значениями:

```onion
val ages = ["alice": 30, "bob": 25]
val lookup = ages["alice"]            // 30
val nothing: Map[String, Int] = [:]   // the empty map
```

У списков есть встроенные цепочки операций, поэтому индекс нужен редко:

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

Полный набор описан в разделе [Коллекции](collections.md).

<!-- en: 38e2caa951 -->
### Массивы

Массивы есть, но нужны они только в одном случае: при работе с Java. Обычно это `main(args: String[])`, `byte[]` для двоичного ввода-вывода и переменное число аргументов.

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val length: Int = buffer.length   // .length, not .size — arrays are the Java type
```

`args.toList` превращает массив в список, когда снова нужны цепочки операций.

<!-- en: 0c077656c3 -->
## Выражения

<!-- en: de218e72f2 -->
### Арифметические выражения

```onion
val result: Int = (10 + 5) * 2 - 3  // 27
val average: Double = (10 + 20 + 30) / 3.0
```

<!-- en: 3e077f50a5 -->
### Конкатенация строк

```onion
val firstName: String = "Alice"
val lastName: String = "Smith"
val fullName: String = firstName + " " + lastName

val age: Int = 30
val message: String = "I am " + age + " years old"
```

<!-- en: 908c534a10 -->
### Вызовы методов

```onion
// Static method call
println("Hello")

// Instance method call
val text: String = "hello"
val upper: String = text.toUpperCase()
val len: Int = text.length
```

<!-- en: dc8be68e44 -->
### Создание объектов

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
val array: String[] = new String[10]
val grid: Int[][] = new Int[2][3]    // 2 rows of 3
val rows: Int[][] = new Int[3][]     // 3 rows, each null until assigned
rows[0] = new Int[5]
```

<!-- en: 8f9ed94d94 -->
## Элементы блока

<!-- en: 3696e3efff -->
### Выражения в блоках

Любое выражение может стоять прямо внутри блока:

```onion
println("Hello")
var x: Int = 10
x = x + 1
```

<!-- en: e3a0c4c627 -->
### Блочные выражения

Блоки заключаются в фигурные скобки:

```onion
{
  val temp: Int = 5
  println(temp)
  // temp is only visible in this block
}
```

<!-- en: e46e696e3c -->
## Область видимости и доступ

<!-- en: 8b461c4c61 -->
### Локальные переменные

Переменные, объявленные в методе или блоке, видны только в нём:

```onion
def method: void {
  val local: Int = 10
  // local is only visible here
}
```

<!-- en: f21919d478 -->
### Поля

Поля объявляются с `val` / `var`, обращаются к ним через `this.field`:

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
### Модификаторы доступа

По умолчанию члены закрыты. Открытые члены отмечаются с помощью `public:`:

```onion
class Person {
  val ssn: String = "000-00-0000"  // Private by default

  public:
    val name: String = "Alice"  // Public

    def getName: String = this.name  // Public method
}
```

<!-- en: 2354489eaa -->
## Интерфейсы

Интерфейс объявляет сигнатуры методов без тел. Весь интерфейс может уместиться в одной строке, а после метода без тела на той же строке может стоять закрывающая `}`:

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
## Система модулей

<!-- en: ad86c77e93 -->
### Инструкции импорта

Импортируйте классы Java, чтобы использовать их в коде на Onion:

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
### Полные имена

Полные имена можно использовать и без импорта:

```onion
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c5077a3cc8 -->
## Что дальше

- [Переменные и типы](variables-and-types.md) - Подробно о системе типов
- [Управление потоком](control-flow.md) - Условия и циклы
- [Функции](functions.md) - Определение функций и лямбды
