<!-- en: d8db6f0429 -->
# Onion для программистов на Kotlin

Безопасность null, `val` и `var`, завершающие лямбды, расширения и закрытые (sealed) типы работают так, как вы привыкли. Здесь собрано то, что пишется иначе, и то, чего нет.

<!-- en: 0cfbef362d -->
## Та же программа

```onion
sealed interface Event {}
record Joined(name: String) conforms Event
record Left(name: String, reason: String?) conforms Event

def describe(e: Event): String = e match {
  case Joined(name) => "#{name} joined"
  case l: Left => "#{l.name()} left: #{l.reason() ?: "no reason"}"
}

val events: List[Event] = [new Joined("ann"), new Left("bob", null)]
foreach e in events { println(describe(e)) }
```
```text
ann joined
bob left: no reason
```

<!-- en: 7d46ae9b62 -->
## Запись

| Kotlin | Onion |
|---|---|
| `fun add(a: Int, b: Int) = a + b` | `def add(a: Int, b: Int): Int = a + b` |
| `fun f() { ... }` | `def f(): void { ... }` |
| `List<String>`, `Box<Int>(1)` | `List[String]`, `new Box[Int](1)` |
| `Point(1, 2)` | `new Point(1, 2)` |
| `data class Point(val x: Int, val y: Int)` | `record Point(x: Int, y: Int)` |
| `p.x` у data-класса | `p.x()` |
| `p.copy(y = 9)` | так же |
| `when (v) { 1 -> a; else -> b }` | `v match { case 1 => a case _ => b }` |
| `when (v) { in 1..9 -> a }` | `v match { case 1..9 => a }` |
| `when (e) { is Joined -> ... }` | `e match { case j: Joined => ... }` |
| `x as Dog`, `x is Dog` | так же. `x as Dog` выбрасывает исключение, если это не он |
| `"$name ${a + b}"` | `"#{name} #{a + b}"` |
| `for (x in xs)`, `for ((k, v) in map)` | `foreach x in xs`, `foreach (k, v) in map` |
| `0..9`, `0 until 10` | `0..9`, `0..<10` |
| `listOf(1, 2)`, `mapOf("a" to 1)` | `[1, 2]`, `["a": 1]`. Оба можно изменять |
| `xs.map { it * 2 }` | `xs.map { x -> x * 2 }` |
| `xs.asSequence().map { f(it) }`, `generateSequence(1) { it * 2 }` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n * 2 }` |
| `pairs.map { (a, b) -> a + b }` | так же. Для словаря — `m.map { k, v -> ... }`, без скобок |
| `val (a, b) = pair` | так же, для записей, списков и элементов словаря |
| `a?.b()`, `a ?: b`, `a!!` | так же |
| `class A : B(), C` | `class A extends B conforms C` |
| `companion object { fun of() ... }` | `static def of() ...` в классе |
| `object Registry { ... }` | Класс с членами `static` или функции верхнего уровня |
| `throw`, `try` и `if` как значения | так же |
| `x.let { f(it) }` | `x \|> f` |
| `import a.b.C as D` | `import { a.b.C as D }` |

<!-- en: bc9097011f -->
## Расширения

Расширения одного типа собраны в одном блоке:

```onion
extension String {
  def shout(): String = this.toUpperCase() + "!"
}

extension[T] List[T] {
  def second(): T = this[1]
}

println("hello".shout())
println(["a", "b", "c"].second())
```
```text
HELLO!
b
```

<!-- en: faea57f7dd -->
## Классы

```onion
class Account(val owner: String) {
  var balance: Int = 0
public:
  def deposit(amount: Int): void {
    if amount <= 0 { throw new IllegalArgumentException("amount must be positive") }
    balance += amount
  }
  def total(): Int = balance
}

val a = new Account("ann")
a.deposit(30)
println("#{a.owner}: #{a.total()}")
```
```text
ann: 30
```

- **Члены закрыты, пока не встретится `public:`.** В Kotlin они открыты, пока вы не укажете иное.
- **Классы открыты для наследования.** Чтобы закрыть класс, напишите `final class`.
- **Свойств с собственным `get()` нет.** Напишите метод; при вызове без аргументов скобки можно опустить.

<!-- en: 7630778d42 -->
## Чего нет

| Kotlin | Что вместо этого |
|---|---|
| Имя функции как значение, `::describe` | `describe`. Метод класса: `String::trim` |
| Корутины, `suspend` | `Future`, `Concurrent::pool` или исполнитель (executor) из Java |
| `it` | Дайте параметру имя |
| `out T`, `in T` | Обобщения инвариантны: `List[Dog]` — это не `List[Animal]` |
| `by lazy`, делегаты | Поле, которое заполняется при первом использовании |
| `inline`, `reified` | Передайте `Class[T]`, как в `db.queryAs(User::class, ...)` |
| Мультиплатформенность | Только JVM |

<!-- en: 2ccec64056 -->
## Чего нет в Kotlin

- **Shape** читает JSON, журналы и настройки в записи и сохраняет каждую причину, по которой что-то не подошло. Смотрите [Shape](shapes.md).
- **Типизированный `main`** даёт скрипту параметры и `--help`:

```onion
def main(name: String, times: Int = 1, loud: Boolean = false): void {
  val text = if loud { "HELLO " + name } else { "hello " + name }
  foreach i in 1..times { println(text) }
}
```

```console
$ onion hello.on ann --times 2
hello ann
hello ann
```

- **Одна команда на всё:** `onion test`, `onion add`, `onion package`. Файла Gradle нет.

<!-- en: ea0f8e4519 -->
## Что дальше

- [Безопасность null](null-safety.md) - Чем правила отличаются от Kotlin
- [Тестирование](testing.md) и [Отладка](debugging.md)
- [Взаимодействие с Java](java-interop.md)
