<!-- en: ab924c8e2d -->
# Onion для программистов на Java

Onion компилируется в такие же файлы классов, что и Java, и напрямую вызывает библиотеки Java. Здесь собрано то, что пишется иначе, и то, что вас удивит.

<!-- en: 8fb0c7f463 -->
## Та же программа

```onion
record Order(customer: String, amount: Int)

def totals(orders: List[Order]): Map[String, Int] {
  val result: Map[String, Int] = [:]
  foreach o in orders {
    result[o.customer()] = result.getOrDefault(o.customer(), 0) + o.amount()
  }
  return result
}

val orders = [new Order("ann", 30), new Order("bob", 5), new Order("ann", 12)]
foreach (name, total) in totals(orders) { println("#{name}: #{total}") }
```
```text
ann: 42
bob: 5
```

Нет ни `public static void main`, ни точек с запятой, ни класса вокруг. Сохраните файл как `totals.on` и запустите командой `onion totals.on`.

<!-- en: 642f8f234e -->
## Запись

| Java | Onion |
|---|---|
| `final int n = 1;` / `int n = 1;` | `val n = 1` / `var n = 1` |
| `int`, `long`, `boolean` | `Int`, `Long`, `Boolean` |
| `List<String>` | `List[String]` |
| `String[] a = new String[3]` | `val a: String[] = new String[3]` |
| `int add(int a, int b) { return a + b; }` | `def add(a: Int, b: Int): Int = a + b` |
| `if (x > 0) { ... }` | `if x > 0 { ... }` |
| `for (var x : xs) { ... }` | `foreach x in xs { ... }` |
| `switch (v) { case 1 -> ...; default -> ... }` | `v match { case 1 => ... case _ => ... }` |
| `cond ? a : b` | `if cond { a } else { b }` |
| `(Dog) animal` | `animal as Dog` |
| `animal instanceof Dog` | `animal is Dog` |
| `Math.max(1, 2)`, `System.out` | `Math::max(1, 2)`, `System::out` |
| `String.class` | `String::class` |
| `String::trim` как функция | `String::trim` |
| `"a" + x + "b"` | так же, или `"a#{x}b"` |
| `import java.util.*;` | `import { java.util.* }` |
| `catch (IOException e)` | `catch e: IOException` |
| `try (var in = open()) { ... }` | `try (val in = open()) { ... }` |
| `class A extends B implements C` | `class A extends B conforms C` |

<!-- en: 8b3cfff351 -->
## Классы

```onion
interface Greeter {
  def greet(name: String): String
}

class Polite(title: String) conforms Greeter {
  val prefix: String = "Dear " + title
  var count: Int = 0
public:
  def greet(name: String): String {
    count += 1
    return "#{prefix} #{name} (#{count})"
  }
  static def formal(): Polite = new Polite("Dr.")
}

val g = Polite::formal()
println(g.greet("Ito"))
println(g.greet("Sato"))
```
```text
Dear Dr. Ito (1)
Dear Dr. Sato (2)
```

- **Доступ задаётся разделом, а не словом у каждого члена.** Всё после `public:` открыто. Члены до первого раздела закрыты.
- **Параметры после имени класса** — это конструктор. Ещё один конструктор записывается как `def this(...) { ... }`.
- **Геттеры писать не нужно.** `class Point(val x: Int)` делает `x` открытым полем. Для простых данных берите `record`.

<!-- en: 4ed66fb801 -->
## Что вас удивит

| В Java | В Onion |
|---|---|
| `==` сравнивает ссылки | `==` сравнивает значения и безопасен для `null`. `===` сравнивает ссылки |
| Любая ссылка может быть `null` | Только `String?`. Компилятор заставит сначала проверить |
| Проверяемые исключения нужно объявлять | Ни одно исключение не нужно объявлять или перехватывать |
| `[1, 2]` — не выражение | Это изменяемый `List[Int]`. `["a": 1]` — это `Map` |
| `list.get(0)`, `map.get("a")` | `list[0]`, `map["a"]` |
| `list.stream().map(f).toList()` | `list.map(f)` |
| `if` и `switch` выбирают, что делать | `if`, `match` и `try` — ещё и значения |
| Лямбде нужен интерфейс, например `BiFunction` | `(Int, Int) -> Int` — тоже тип |
| `? extends T` | Подстановочных типов нет. `List[Dog]` — это не `List[Animal]` |

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }

val name = lookup(2)
println(name ?: "nobody")            // a default
println(name?.length() ?: 0)         // a call only when it is there

val found = lookup(1)
if found != null { println(found.toUpperCase()) }   // found is a String in here

val words = ["pear", "fig", "apple"]
println(words.filter { w -> w.length > 3 }.map(String::toUpperCase).sorted())
```
```text
nobody
0
ANN
[APPLE, PEAR]
```

Использовать `name` так, будто оно не может быть null, — ошибка компиляции:

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }
val name: String = lookup(2)
```

<!-- en: e08cb1f124 -->
## Использование библиотек Java

Назовите библиотеку, импортируйте класс и вызывайте его. Обёртка не нужна:

```onion
import {
  java.time.LocalDate
  java.util.concurrent.Executors
}

println(LocalDate::of(2026, 1, 31).plusMonths(1L))

val pool = Executors::newFixedThreadPool(2)
val answer = pool.submit(() -> 6 * 7)     // a lambda is a Callable where Java wants one
println(answer.get())
pool.shutdown()
```
```text
2026-02-28
42
```

Onion не знает, может ли значение, которое вернул метод Java, быть null. Его можно использовать сразу, как в Java. Если вы знаете, что оно может быть null, укажите тип с `?`.

<!-- en: cf5ff95241 -->
## Ваши инструменты

| Вы используете | Здесь |
|---|---|
| `javac`, `java` | `onionc`, `onion` |
| Maven или Gradle | `onion.toml` и команды `onion build`, `onion test`, `onion package` |
| `mvn dependency:tree`, плагин для фиксации версий | `onion.lock`, который пишет сборка |
| JUnit | `onion.test.FunSuite`. Смотрите [Тестирование](testing.md) |
| IDE | [Языковой сервер](../tools/language-server.md) |
| Отладчик | Любой отладчик JVM. Смотрите [Отладка](debugging.md) |

<!-- en: 7b1485e12e -->
## Что дальше

- [Безопасность null](null-safety.md) и [Классы и объекты](classes-and-objects.md)
- [Shape](shapes.md) - Чтение JSON, журналов и настроек в записи
- [Взаимодействие с Java](java-interop.md)
