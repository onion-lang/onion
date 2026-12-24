<!-- en: 81688c829f -->
# Переменные и типы

Onion — язык со статической типизацией: тип каждой переменной определяется при компиляции.

<!-- en: a8bc8d5ab9 -->
## Указание типов

В локальных объявлениях `val` / `var` и объявлениях верхнего уровня тип можно опустить, если есть начальное значение. У поля класса его можно опустить, только если тип назван в самом значении, как в `new T(...)` или в литерале. Объявлению без начального значения тип нужен всегда:

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val height: Double = 5.8
```

<!-- en: 81438b58a8 -->
## Система типов

<!-- en: 6833dbbb5d -->
### Примитивные типы

Onion поддерживает все примитивные типы JVM:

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
### Ссылочные типы

<!-- en: b952a1cbbd -->
#### Тип String

```onion
val message: String = "Hello, World!"
val empty: String = ""
val multiline: String = "Line 1\nLine 2"
```

<!-- en: fcd6f4e79d -->
#### Типы-классы

Любой класс Java или Onion можно использовать как тип:

```onion
import {
  java.util.ArrayList;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val file: File = new File("data.txt")
```

<!-- en: f70bc322ae -->
#### Типы-интерфейсы

```onion
import {
  java.util.List;
  java.util.ArrayList;
}

val list: List[String] = new ArrayList[String]()  // Interface type
```

<!-- en: 24f58be676 -->
### Типы списков и словарей

Чаще всего нужны `List[T]` и `Map[K, V]`. У обоих есть литералы, поэтому сам тип приходится писать редко:

```onion
val names = ["ann", "bo"]              // List[String], inferred
val ages  = ["ann": 30, "bo": 25]      // Map[String, Int], inferred

val empty: List[String] = []           // annotate when there is nothing to infer from
val blank: Map[String, Int] = [:]
```

Стандартная библиотека принимает и возвращает списки, так что именно эти типы и проходят через вашу программу.

<!-- en: f0536133f2 -->
### Типы массивов

Массивы объявляются как `Type[]` и нужны в основном для работы с Java: `main(args: String[])`, `byte[]` для двоичного ввода-вывода, переменное число аргументов:

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val n = buffer.length     // .length for an array, .size for a list
```

`args.toList` превращает массив в список, когда снова нужны цепочки операций.

<!-- en: ca815a5208 -->
### Нулевой тип и типы, допускающие null

Литерал `null` можно присвоить ссылочным типам. Чтобы надёжнее защититься от null, используйте типы, допускающие null (`T?`):

```onion
// Traditional (allows null implicitly)
val maybeString: String = null
val maybeObject: Object = null

// Recommended: Explicit nullable types
val safeName: String? = null        // Clearly nullable
val definite: String = "hello"      // Cannot be null
val upper: Object? = safeName?.toUpperCase()  // Safe call
```

Подробнее о типах, допускающих null, и об операторе безопасного вызова (`?.`) читайте в разделе [Безопасность null](null-safety.md).

<!-- en: 7dba8e4c01 -->
### Нижний тип (Nothing)

`Nothing` — подтип всех типов. Он нужен для выражений, которые никогда не возвращают управление: `return`, `throw`, `break` и `continue`.

<!-- en: 9fe479f218 -->
## Приведение типов

<!-- en: 7a55f9b963 -->
### Оператор `as`

Для преобразования типов служит оператор `as`:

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
### Автоматическое расширение

Меньшие числовые типы автоматически расширяются до больших:

```onion
val i: Int = 42
val l: Long = i  // Int → Long (automatic)
val d: Double = l  // Long → Double (automatic)
```

<!-- en: 328f1e44ee -->
### Явное сужение

Сужающие преобразования нужно писать явно:

```onion
val d: Double = 3.14
val i: Int = (d as Int)  // Must use an explicit cast
```

<!-- en: df1b6d5baa -->
## Совместимость типов

<!-- en: d5897ab911 -->
### Совместимость при присваивании

Значение можно присвоить переменной, если:

1. Типы полностью совпадают
2. Тип значения — подтип типа переменной
3. Применимо автоматическое расширение (для примитивных типов)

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
## Область видимости переменных

<!-- en: 73b57e1291 -->
### Локальные переменные

Переменные, объявленные в методах или блоках:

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
### Поля

Объявляйте поля с `val` / `var` и обращайтесь к ним через `this.field`:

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
### Статические переменные

Статические члены принадлежат классу, а не экземплярам:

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
### Значения верхнего уровня в нескольких файлах

Файлы проекта видят `val` и `var` верхнего уровня друг друга по имени, как и функции:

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

- **Запускаемый файл** задаёт свои значения по порядку, вперемежку с другими инструкциями.
- **Любой другой файл** задаёт все свои значения сразу, непосредственно перед использованием функции, метода или класса, где читается одно из них. Другие его инструкции не выполняются, а `args` там пуст.
- Собственные имена файла имеют приоритет. Имя, объявленное в двух других файлах, даёт E0002.
- `var` можно изменить из другого файла в `src/`. Тест в `tests/` может только читать его.
- Если двум значениям в разных файлах нужен тип друг друга, укажите тип одного из них: `val limit: Int = ...`.

Функции и значения скомпилированной библиотеки приходят вместе с её модулем. Её `var` доступны только для чтения:

```onion
import { geo.* }          // the library has `module geo`

println(area(3, 2))       // a top-level function of geo
println(names.size)       // a top-level value of geo
```

- Собственные имена проекта имеют приоритет, как и статические импорты. `max(1, 2)` остаётся `Math::max`, который импортирует каждый файл; чтобы вызвать библиотечную функцию, пишите `geoMain::max(1, 2)`.
- Имя, которое есть в двух импортированных библиотеках, не находится. Укажите класс: `geoMain::area(3, 2)` для `area` из `geo.on`.
- `internal def` оставляет функцию внутри её модуля.

<!-- en: 16601c5aae -->
## Вывод типов

Onion выводит тип локального `val` / `var` или объявления верхнего уровня из начального значения. У поля класса тип нужно указать, если только он не назван в самом значении, как в `new T(...)` или в литерале:

```onion
// With explicit type
val name: String = "Alice"

// Inferred from the initializer
val age = 30         // Int
var greeting = "Hi"  // String
```

<!-- en: debba09019 -->
## Объявления с деструктуризацией

`val (a, b) = expr` связывает имена с компонентами записи по порядку (для `Map.Entry` — через getKey/getValue). С `var` эти переменные изменяемы. Начальное значение вычисляется один раз; несовпадение количества — ошибка компиляции.

```onion
record Point(x: Int, y: Int)

val (a, b) = new Point(1, 2)   // a = 1, b = 2
var (mx, my) = new Point(7, 8)
mx = mx + 1
```

`List` и массив разбираются по индексу. Если элементов меньше, чем имён, выбрасывается исключение:

```onion
val (key, value) = "name=Alice".split("=", 2)   // key = "name", value = "Alice"
```

`_` пропускает значение, сколько бы раз это ни понадобилось: `val (_, _, year) = date.split("/")`. `foreach` ([Управление потоком](control-flow.md)) и [лямбда в конце вызова](lambda-expressions.md#trailing-lambdas) разбирают значение так же.

<!-- en: 770dc7d410 -->
## Обобщённые типы (generics Java)

При использовании обобщённых типов Java указывайте параметры типа в `[]`:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
}

val list: ArrayList[String] = new ArrayList[String]
val map: HashMap[String, Int] = new HashMap[String, Int]
```

<!-- en: b3a86918f8 -->
### Примитивные типы как аргументы

Аргументом типа может быть примитивный тип (например, `Int`). Onion использует стирание типов JVM, поэтому на границах вызовов такие значения упаковываются и распаковываются:

```onion
val list: ArrayList[Int] = new ArrayList[Int]
list.add(1)
val x: Int = list.get(0)
```

<!-- en: 87b300482b -->
### Инвариантность аргументов типа

Аргументы типа **инвариантны**: `Box[Dog]` *нельзя* присвоить `Box[Animal]`, хотя `Dog` — подтип `Animal`. Это предотвращает загрязнение кучи (иначе через `Box[Animal]` можно было бы сохранить не `Dog`). Совместимы только одинаковые аргументы типа:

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

Инвариантность касается *аргументов* типа; сам обобщённый класс по-прежнему участвует в обычных отношениях подтипов (например, `ArrayList[String]` — это `List[String]`).

<!-- en: 7cf480db6d -->
## Типы функций

Функции представлены интерфейсами `Function0`–`Function10`:

```onion
val func: (Int) -> Int = (x: Int) -> { return x * 2; }
val result: Int = func(5)  // 10
```

Если ожидаемый тип функции известен, типы параметров лямбды можно опустить. Если явного типа функции нет, тип результата выводится из тела.

- `Function0` - Без параметров
- `Function1` - Один параметр
- `Function2` - Два параметра
- ... вплоть до `Function10`

<!-- en: 13405cb5bd -->
## Что дальше

- [Безопасность null](null-safety.md) - Типы, допускающие null, и оператор безопасного вызова
- [Управление потоком](control-flow.md) - if, while, for, match
- [Функции](functions.md) - Определение функций и лямбды
- [Классы и объекты](classes-and-objects.md) - Объектно-ориентированное программирование
