<!-- en: 04553006dd -->
# Классы типов

Классы типов дают Onion *ad hoc полиморфизм*: обобщённый код можно ограничить операциями, которые должен поддерживать тип, а компилятор при каждом вызове подставит нужную реализацию. Объявляются они в стиле трейтов Rust: `trait`, `instance` и контекстное ограничение `[T: Trait]`.

<!-- en: 0115bf3540 -->
## Объявление трейта

`trait` описывает операции над параметром типа:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
```

У трейта, как и у интерфейса, могут быть методы по умолчанию:

```onion
trait Greeter {
  def name(): String
  def greet(): String = "Hi " + name()
}
```

<!-- en: 9f695a7b96 -->
## Создание экземпляров

`instance` реализует трейт для конкретного типа:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}
instance Numeric[Long] {
  def zero(): Long = 0L
  def plus(a: Long, b: Long): Long = a + b
}
```

Для каждой пары **`(trait, type)` существует не более одного экземпляра** (согласованность). Примитивная и упакованная формы — это один тип, поэтому `Numeric[Int]` и `Numeric[Integer]` — один экземпляр, и объявить оба нельзя. Правило действует во всей программе: второй `instance Numeric[Int]` в другом `module` или другом файле — та же ошибка (E0097).

Экземпляр находится, если он объявлен в модуле кода, которому он нужен, в модуле трейта, в модуле типа или в файле без строки `module`.

<!-- en: 2584ee1414 -->
## Обобщённые функции с ограничениями

Запись `[T: Numeric]` требует, чтобы у `T` был экземпляр `Numeric`. В теле методы трейта вызываются через `Numeric[T]::method(...)`:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}
instance Numeric[Double] {
  def zero(): Double = 0.0
  def plus(a: Double, b: Double): Double = a + b
}

def sum[T: Numeric](xs: List[T]): T {
  var acc: T = Numeric[T]::zero()
  foreach x: T in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}

def main(args: String[]): void {
  println(sum([1, 2, 3, 4]))     // => 10
  println(sum([1.5, 2.5, 3.0]))  // => 7.0
}
```

При каждом вызове компилятор находит экземпляр для выведенного `T` и передаёт его за вас; упоминать его не нужно. Вызов функции с ограничением для типа без экземпляра — ошибка компиляции, а не сбой во время выполнения.

Контекстное ограничение можно сочетать с верхней границей `extends` и использовать несколько ограничений: `[T extends Comparable[T]: Numeric]` или `[T: Numeric, U: Numeric]`.

<!-- en: c16344623f -->
## Прямое обращение к экземпляру конкретного типа

`Trait[ConcreteType]::method(...)` работает напрямую, вне обобщённого кода:

```onion
trait Numeric[T] {
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def plus(a: Integer, b: Integer): Integer = a + b
}

def main(args: String[]): void {
  println(Numeric[Integer]::plus(3, 4))  // => 7
}
```

<!-- en: b35da45612 -->
## Вызов одних функций с ограничениями из других

Функция с ограничением может вызвать другую с тем же абстрактным параметром типа; экземпляр передаётся автоматически:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}

def sum[T: Numeric](xs: List[T]): T {
  var acc: T = Numeric[T]::zero()
  foreach x: T in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}
def sumTwice[T: Numeric](xs: List[T]): T = Numeric[T]::plus(sum(xs), sum(xs))

def main(args: String[]): void {
  println(sumTwice([1, 2, 3]))  // => 12
}
```

<!-- en: 7fe042adf9 -->
## Встроенный `Numeric`

В Onion есть один готовый трейт, `onion.typeclass.Numeric[T]`, с методами `zero`, `one`, `plus` и `times`. Импортируйте его, и для перечисленных ниже экземпляров объявление `instance` не понадобится:

| Тип | Экземпляр | Примечание |
|---|---|---|
| `Int`, `Long` | точный | при переполнении выбрасывается `ArithmeticException` |
| `Double`, `Float` | с плавающей точкой | `Float` складывается с точностью float |
| `BigInteger`, `BigDecimal` | произвольная точность | `BigDecimal` никогда не округляется |

```onion
import { onion.typeclass.Numeric }

def total[T: Numeric](xs: List[T]): T {
  var acc = Numeric[T]::zero()
  foreach x in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}

def main(args: String[]): void {
  println(total([3, 4]))        // => 7, an Int
  println(total([1.5, 2.0]))    // => 3.5
}
```

- Для другого типа напишите собственный `instance Numeric[Short] { ... }` со всеми четырьмя методами.
- Второй экземпляр для типа из таблицы, например `instance Numeric[Int]`, даёт E0097.
- Код Java получает экземпляр через `Numeric.forInt()`, `forLong()`, `forDouble()`, `forFloat()`, `forBigInteger()` или `forBigDecimal()`.
- `Stats::sum` пока его не использует (RFC #2760).

<!-- en: 1811f71962 -->
## Собственные трейты

Классы типов не ограничены числами: определите любой нужный трейт:

```onion
trait Eq[T] {
  def eq(a: T, b: T): Boolean
}
instance Eq[Integer] {
  def eq(a: Integer, b: Integer): Boolean = a == b
}

def allSame[T: Eq](xs: List[T]): Boolean {
  if xs.size() < 2 { return true }
  val head: T = xs.get(0)
  foreach x: T in xs {
    if !Eq[T]::eq(head, x) { return false }
  }
  return true
}

def main(args: String[]): void {
  println(allSame([7, 7, 7]))  // => true
  println(allSame([7, 8, 7]))  // => false
}
```

<!-- en: dfd359a4ec -->
## Текущие ограничения

Первая версия рассчитана на частые случаи:

- Трейты с одним параметром (`trait C[T]`).
- Контекстные ограничения у функций и методов (`def f[T: C]`); ограничение у обобщённого *класса* (`class Box[T: C]`) разбирается, но пока не проверяется.
- Методы трейта вызываются явно через `Trait[T]::method(...)`; форма UFCS `value.method(...)` пока недоступна.
- Экземпляры создаются для конкретных типов (`instance Numeric[Integer]`), а не для параметризованных (`instance Numeric[List[T]]`).
- `Numeric` — единственный встроенный трейт; встроенных `Eq`/`Ord` пока нет.
- Прямое обращение к трейту из другого пакета, например `Numeric[Int]::zero()` для встроенного, пока даёт E0003 (#2962). Вызывайте его из функции с ограничением.
