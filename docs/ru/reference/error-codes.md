<!-- en: 00bf233eb5 -->
# Коды ошибок компилятора Onion

Onion сообщает об ошибках компиляции с постоянными кодами. Эта страница объясняет самые частые из них и подсказывает, как их исправить.

<!-- en: 5524f9afb0 -->
## Внутренние ошибки

<!-- en: 3314a98f47 -->
### `I0000`: внутренняя ошибка компилятора

Из фазы компилятора вырвалось неожиданное исключение. Это ошибка в компиляторе, а не в вашей программе. Сократите код до минимального примера, который её воспроизводит, и создайте issue.

<!-- en: c0a3d9009b -->
## Ошибки типов

<!-- en: 2ad12e0615 -->
### `E0000`: несовместимый тип

Значение одного типа использовано там, где ожидался другой.

```onion
val x: Int = "hello"   // E0000: String where Int expected
```

Решение: преобразуйте значение явно, например с помощью `Integer::parseInt(s)`. Значение, допускающее null (`T?`), там, где ожидается `T`, — это [`E0070`](#e0070--nullable-value-used-without-a-null-check).

<!-- en: 1b63cbafde -->
### `E0001`: несовместимый тип операнда

Оператор применён к типу, который его не поддерживает.

```onion
val b = true + 1   // E0001
```

<!-- en: b1b5297577 -->
### `E0066`: обобщённый тип без аргументов запрещён

Обобщённый тип использован без аргументов типа. Onion не допускает таких «сырых» типов; напишите аргументы типа.

```onion
val xs: List = [1]        // E0066: raw List
val ok: List[Int] = [1]   // fixed
```

<!-- en: 1776eed498 -->
### `E0067`: нет return

У метода, возвращающего значение, тело-блок может закончиться, ничего не вернув. Верните значение на каждом пути или используйте тело-выражение.

```onion
class C {
public:
  static def f(): Int { 5 + 10 }   // E0067: value is never returned
}
```

Решения:
- Добавьте явный `return`: `{ return 5 + 10 }`.
- Используйте тело-выражение: `def f(): Int = 5 + 10`.

<!-- en: 5dbc166ad4 -->
### `E0027`: упаковка этого типа невозможна

Выражение типа `void` (результат вызова метода `void`) использовано там, где нужно значение, например при сложении строк. У `void` нет объектной формы.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a" + IO::println("b")   // E0027: IO::println returns void
    return 0
  }
}
```

Решение: не используйте результат вызова `void` как значение; напишите вызов отдельной инструкцией.

<!-- en: 80a2a545f6 -->
### `E0028`: нужна цель для присваивания

Слева от присваивания стоит не то, чему можно присвоить (локальная переменная, поле или элемент массива), а, например, результат метода или литерал.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    "a".length() = 3   // E0028: the left side isn't an assignable location
    return 0
  }
}
```

Решение: присваивайте переменной, полю или элементу массива.

<!-- en: 2b86ccbae6 -->
### `E0036`: нельзя присвоить значение val

`val` присвоили ещё раз (или увеличили, или уменьшили) после первого присваивания. Это локальная переменная или поле экземпляра, записанное вне своего конструктора.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: Int = 1
    x = 2   // E0036: x is a val, not a var
    return x
  }
}
```

Решение: объявите `var`, если значение должно меняться, или присвойте полю `val` ровно один раз, в конструкторе.

<!-- en: a9e08f9a7c -->
### `E0030`: тип не обобщённый

Аргументы типа переданы типу, который их не принимает.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String[Int] = null   // E0030: String takes no type arguments
    return 0
  }
}
```

Решение: уберите аргументы типа (`String`, а не `String[Int]`).

<!-- en: 7506e97078 -->
### `E0031`: неверное число аргументов типа

Обобщённому типу передано неверное число аргументов типа.

```onion
class Box[T] { public: def this {} }
class Test {
public:
  static def main(args: String[]): Int {
    val b = new Box[String, String]()   // E0031: Box takes 1, not 2
    return 0
  }
}
```

Ошибка сообщается и внутри аннотации типа, допускающего null, например `val b: Box[String, String]? = null`.

<!-- en: 8e26e72290 -->
### `E0032`: аргумент типа должен быть ссылочным типом

`void` не может быть аргументом типа. Нынешний синтаксис не позволяет это написать: `new Box[void]()` и `type T = void` — синтаксические ошибки, поэтому этот код вы увидеть не должны.

<!-- en: ca4fbcf9fb -->
### `E0033`: метод не обобщённый

При вызове метода, который не принимает аргументов типа, они были указаны.

```onion
class Test {
public:
  static def main(args: String[]): Int { return "abc".length[String]() }   // E0033
}
```

Решение: уберите аргументы типа из вызова (`"abc".length()`).

<!-- en: 6e26d4585f -->
### `E0034`: неверное число аргументов типа у метода

При вызове обобщённого метода указано неверное число явных аргументов типа.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val l = java.util.Collections::emptyList[String, String]()   // E0034: expects 1, not 2
    return 0
  }
}
```

<!-- en: 7073727327 -->
### `E0035`: конфликт сигнатур JVM после стирания

У двух перегрузок типы параметров различаются в Onion, но совпадают в JVM. Обобщённые типы стираются, поэтому там `List[String]` и `List[Integer]` — один и тот же тип.

```onion
class C {
public:
  def this {}
  def f(x: java.util.List[String]): Int = 1
  def f(x: java.util.List[Integer]): Int = 2   // E0035: both erase to f(List)I
}
```

Решение: дайте одной из перегрузок другое число параметров или другой класс либо объедините обе в один метод.

<!-- en: 9e66fdcb0d -->
## Ошибки поиска имён

<!-- en: 0631ffd10c -->
### `E0002`: переменная не найдена

Использована локальная переменная, которой нет в области видимости. Когда возможно, компилятор подсказывает похожие имена.

```onion
val userName = "ok"
println(usrName)   // E0002, suggests userName
```

<!-- en: 515520e2e5 -->
### `E0003`: класс не найден

Не удалось найти тип по имени. Проверьте написание и импорты.

```onion
val xs = new ArrayLst[String]()   // E0003, suggests ArrayList
```

Блок `extension` объявляет свои параметры типа сразу после ключевого слова. Аргумент типа, который там не объявлен, считается обычной ссылкой на тип:

```onion
extension List[T] {               // E0003: T is not declared
  def second: T = this[1]
}

extension[T] List[T] {            // OK
  def second: T = this[1]
}
```

Сообщение подсказывает обе формы: `extension[T] List[T] { ... }` для любого `List` и `extension List[Int] { ... }` для одного конкретного варианта.

<!-- en: 5a05a09e39 -->
### `E0004`: поле не найдено

У типа нет поля с таким именем. Проверьте написание и видимость поля.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a".noSuchField   // E0004
    return 0
  }
}
```

<!-- en: 913dd27f9e -->
### `E0005`: метод не найден

Ни один метод не подходит к вызову. Если имя есть, но с другими типами аргументов, сообщение перечисляет доступные сигнатуры. Если есть доступный метод с похожим именем, сообщение его подсказывает.

Если подходит только одна сигнатура, подсказка говорит, у какого аргумента неверный тип, какого не хватает или что аргументов слишком много. `E0021` делает то же для конструктора.

<!-- en: 08969cb260 -->
### `E0006`: неоднозначный метод

Две перегрузки подходят к вызову одинаково хорошо, и ни одна не точнее другой. Так часто бывает, когда статический тип аргумента (например, `null` или общий супертип) подходит к нескольким не связанным между собой типам параметров.

```onion
class A {}
class B {}
class Test {
public:
  static def foo(x: A): Int = 1
  static def foo(x: B): Int = 2
  static def main(args: String[]): Int {
    foo(null)   // E0006: applicable to both foo(A) and foo(B)
    return 0
  }
}
```

Решение: выберите перегрузку приведением аргумента (`foo(null as A)`) либо переименуйте или объедините одну из них, чтобы остался один кандидат.

<!-- en: f878bac269 -->
### `E0011`: повторная глобальная переменная

У двух объявлений `var`/`val` верхнего уровня одинаковое имя, с модификатором вроде `static` или без него.

```onion
static var x: Int = 1
static var x: Int = 2   // E0011: x already defined
```

<!-- en: a54b867d99 -->
### `E0012`: повторная функция

У двух функций `def` верхнего уровня одинаковы имя и типы параметров. Перегрузка с другими типами разрешена.

```onion
def foo(x: Int): Int { return x }
def foo(x: Int): Int { return x + 1 }   // E0012: foo(Int) already defined

def bar(x: Int): Int { return x }
def bar(x: String): String { return x }   // fine: different parameter types
```

<!-- en: bd86b73700 -->
### `E0013`: метод недоступен

Метод, конструктор или статический метод с `private` (или с недостаточной видимостью) вызван вне класса, которому он виден.

```onion
class C {
private:
  static def s(): Int = 1
}
def main(args: String[]): void { IO::println(C::s()) }   // E0013
```

Метод `internal` можно вызвать только в его модуле, а метод Java без модификатора доступа — только из модуля, который называется как его пакет. Из любого другого места оба дают E0013.

<!-- en: 63f2415443 -->
### `E0014`: поле недоступно

Непубличное поле читается или записывается вне класса, который его объявил.

```onion
class Plain {
  var value: String
public:
  def this(v: String) { value = v }
}
val p = new Plain("orig")
p.value = "changed"   // E0014: value is not public
```

<!-- en: 2aab41ba18 -->
### `E0015`: класс недоступен

Идёт обращение к члену значения, статический тип которого — класс `internal` другого модуля. Класс `internal` виден только в модуле, который его объявил (это часть с точками перед именем класса).

```onion
module pkg.a
internal class Hidden {
public:
  var n: Int
  def this { n = 1 }
}
```

```onion
module pkg.b
import { pkg.a.Hidden }
class UseIt {
public:
  static def main(args: String[]): Int {
    val h: Hidden = null
    return h.n   // E0015: Hidden is internal to pkg.a
  }
}
```

Назвать такой класс — тоже E0015 (`new Hidden()`, `val h: Hidden`), как и назвать непубличный класс Java из другого пакета.

Тот же код сообщает о вложенном типе из раздела `private:`, который назван вне самого внешнего объемлющего типа:

```onion
class Outer {
private:
  record Secret(n: Int)
}
val s = new Outer.Secret(1)   // E0015: Secret is private to Outer
```

<!-- en: eee40cc424 -->
### `E0016`: циклическое наследование

Цепочка супертипов (`extends`/`conforms`) класса или интерфейса возвращается к нему самому, напрямую или через другой тип.

```onion
class A extends B {
}
class B extends A {   // E0016: A -> B -> A cyclicity
}
```

Решение: разорвите цикл; один из двух типов не должен расширять другой.

<!-- en: ac45a89506 -->
### `E0018`: недопустимое наследование

Класс или интерфейс указывает в `extends`/`conforms` супертип, который использовать нельзя: он `final`, на месте интерфейса стоит класс (или наоборот) либо он `sealed` и скомпилирован в другом месте. Лямбда тоже не может реализовать интерфейс sealed.

```onion
class A extends java.lang.String { public: def this {} }   // E0018: String is final
```

Решение: расширяйте класс, который не `final`; в `conforms` указывайте только интерфейсы, а в `extends` — только класс.

<!-- en: c3265b83e1 -->
### `E0019`: недопустимый вызов метода

Метод `static` вызван через экземпляр (`obj.m(...)` или `obj?.m(...)`), а не через класс.

```onion
class A {
public:
  def this {}
  static def s(): Int = 1
}
class Test {
public:
  static def main(args: String[]): Int { return new A().s() }   // E0019
}
```

Решение: вызовите его через класс, `A::s()`.

<!-- en: d20cdcdd83 -->
### `E0071`: статический вызов у экземпляра

Написано `s::m()`, но `s` — локальная переменная, а не тип. Это привычка из Java и Kotlin писать `::` у экземпляра. Вместо простого «тип не найден» компилятор называет решение.

```onion
class Test {
public:
  static def main(args: String[]): void {
    val s: String = "hi"
    IO::println(s::length())   // E0071: s is a variable, not a type
  }
}
```

Решение: для вызова у экземпляра пишите `.` (`s.length()`); `::` нужен только для статических членов типа. Настоящий тип, который называется как локальная переменная, по-прежнему находится правильно: ошибка возникает, только если `::` применён к переменной.

<!-- en: d28529afef -->
### `E0091`: класс использован как значение

Имя класса стоит там, где ожидается значение, обычно перед `.`. Это обратный случай к `E0071`.

```onion
static def main(args: String[]): void {
  IO::println(System.currentTimeMillis())   // E0091: System is a class, not a variable
}
```

Решение: для статического члена пишите `::` (`System::currentTimeMillis()`). `.` нужна для членов экземпляра.

<!-- en: 910411e56c -->
### `E0092`: нельзя создать экземпляр примитивного типа

`new` применён к примитивному типу (`Int`, `Long`, `Double`, `Boolean`, `Byte`, `Short`, `Char`, `Float`).

```onion
static def main(args: String[]): void {
  val d = new Double(1.5)   // E0092: Double is primitive, not a class
}
```

Решение: напишите литерал (`val d = 1.5`). Там, где нужен объект, упаковка происходит сама. Классы-обёртки: `JByte`, `JShort`, `JCharacter`, `JInteger`, `JLong`, `JFloat`, `JDouble` и `JBoolean`.

<!-- en: e2c59631e7 -->
### `E0020`: нельзя вернуть значение

`return;` без значения стоит в методе, тип возврата которого не `void`, или `return` возвращает выражение `void` там, где ожидалось значение.

```onion
class Test {
public:
  static def f(): Int { return }   // E0020: f must return an Int
  static def main(args: String[]): Int { return 0 }
}
```

Решение: верните значение объявленного типа (`return 0`) или измените тип возврата метода на `void`.

<!-- en: 945c18c891 -->
### `E0021`: конструктор не найден

Ни один конструктор не подходит к аргументам. Компилятор перечисляет доступные конструкторы.

<!-- en: 8cd040d089 -->
### `E0022`: неоднозначный конструктор

Два конструктора подходят к вызову `new` одинаково хорошо. Так часто бывает, когда статический тип аргумента (например, `null`) подходит к нескольким не связанным между собой типам параметров.

```onion
class C {
public:
  def this(a: String) {}
  def this(b: StringBuilder) {}
}
class Test {
public:
  static def main(args: String[]): Int { val c = new C(null); return 0 }   // E0022
}
```

Решение: выберите перегрузку приведением аргумента (`new C(null as String)`) либо измените или объедините один из конструкторов, чтобы остался один кандидат.

<!-- en: a77751308b -->
### `E0023`: нужен интерфейс

Там, где нужен интерфейс, указан другой тип (например, класс): как тип поля, делегируемого через `forward`, или как целевой тип замыкания `{ ... }`.

```onion
class A {
  forward val x: String   // E0023: String is a class, not an interface
public:
  def this { x = "a" }
}
```

Решение: объявите поле или цель с типом-интерфейсом либо уберите `forward`, если делегирование не нужно.

<!-- en: 6e193d5afd -->
### `E0037`: абстрактный метод не реализован

Класс не реализует абстрактный метод интерфейса из `conforms` (или абстрактного класса из `extends`), а сам не объявлен `abstract`.

```onion
interface I { def m(): Int }
class A conforms I {   // E0037: A must implement m() or be declared abstract
public:
  def this {}
}
```

Решение: реализуйте недостающие методы или объявите класс `abstract`.

<!-- en: 17173b592d -->
### `E0038`: нельзя создать экземпляр абстрактного класса

Выражение `new` использует класс, объявленный `abstract`, — неважно, есть ли у него свои абстрактные методы.

```onion
abstract class Shape {
public:
  abstract def area(): Int
}
class Test {
public:
  static def main(args: String[]): Int {
    val s: Shape = new Shape();   // E0038: Shape is abstract
    return 0
  }
}
```

Решение: создайте экземпляр конкретного подкласса.

<!-- en: 6ffe46f5a9 -->
### `E0039`: нельзя переопределить метод final

Метод с `override` пытается переопределить метод, который суперкласс объявил `final`.

```onion
class A {
public:
  def this {}
  final def m(): Int = 1
}
class B extends A {
public:
  def this {}
  override def m(): Int = 2   // E0039: A.m is final
}
```

Решение: уберите `override` либо уберите `final` у метода суперкласса, если переопределение действительно нужно.

<!-- en: 2cc5877bd4 -->
### `E0068`: нечего переопределять

Метод с `override` ничего не переопределяет: ни базовый класс, ни интерфейс не объявляет метода с таким именем (и такой сигнатурой).

```onion
class Base {
public:
  def helper(): Int { return 1; }
}
class Sub extends Base {
public:
  override def notInBase(): Int { return 2; }   // E0068: no such method on Base
}
```

Решение: приведите имя или сигнатуру в соответствие с исходным методом либо уберите `override`, если метод новый.

<!-- en: 739ae71fad -->
### `E0072`: абстрактный метод с телом

У метода, объявленного `abstract`, есть и тело. Одно противоречит другому, поэтому компилятор отклоняет его, а не отбрасывает тело молча.

```onion
abstract class B {
public:
  abstract def foo(): Int { return 99 }   // E0072: abstract method cannot have a body
}
```

Решение: уберите `abstract`, чтобы сохранить тело (конкретный метод), или уберите тело, чтобы метод остался абстрактным. Методов по умолчанию в интерфейсе (с телом и без слова `abstract`) это не касается.

<!-- en: 125af1186a -->
### `E0040`: нельзя вызвать метод у примитивного типа

Цель вызова имеет тип `void`. Так часто бывает, когда вызов пристроен к результату другого вызова, который ничего не возвращает.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    IO::println("a").toString()   // E0040: println returns void
    return 0
  }
}
```

Решение: разделите два вызова на отдельные инструкции.

<!-- en: 100a2c6d31 -->
### `E0041`: недопустимая цель вызова

Вызов метода (или обращение по индексу `[...]`) использует выражение, тип которого не может быть получателем: например, неразвёрнутое значение, допускающее null (`T?`), или подстановочный тип без конкретной верхней границы.

```onion
class Box {
public:
  def this {}
}
class Test {
public:
  static def main(args: String[]): Int {
    val b: Box? = null;
    val v = b[0];   // E0041: Box? is not a valid method call target
    return 0
  }
}
```

Решение: сначала исключите `null` (`if b != null { ... }`, `b ?: default` либо `b?.method()`/`b?[...]`), чтобы у получателя был определённый тип, не допускающий null.

<!-- en: 87d02d73c4 -->
### `E0061`: тип компонента не поддерживается `from re"..."` или предложением `shape`

Предложение, которое читает текст и создаёт запись, встретило компонент такого типа, который оно не умеет читать.

```onion
record Inner(x: Int)
record R(a: String, b: Inner) from re"(\S+) (\S+)"   // E0061: Inner is not a supported component type
```

| Предложение | Типы компонентов, которые оно читает |
|---|---|
| `from re"..."`, `shape name = re"..."`, `shape name = config` | `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`; enum; значение из `java.time`; `BigDecimal`, `BigInteger`, `UUID`, `URI`; и `T?` для любого из них |
| `shape name = json`, `yaml`, `toml` | те же; запись с собственным shape этого вида; `List[T]` и `Map[String, T]` из всего перечисленного; и `T?` для любого из них |

Отсутствующий компонент `T?` равен `null`. Вот что даёт E0061 в любом предложении: `Map` с другими ключами, массив, `List[List[S]]`, `List[S?]` и запись без shape:

```onion
record Inner(x: Int)                                   // no json shape
record R(a: String, b: Inner) { shape doc = json }     // E0061: shape doc = json cannot read Inner
```

Все shape одной записи читают одни и те же компоненты. Поэтому запись с `List[String]` не может иметь ещё и shape на регулярном выражении. Сообщение называет предложение, в котором ошибка.

Решение: используйте тип из таблицы или дайте вложенной записи собственный `shape doc = json`.

<!-- en: 060bb28f85 -->
### `E0062`: тип компонента не поддерживается `derive!`

`derive!(Json)` и `derive!(Yaml)` читают и пишут компоненты из одного значения: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, enum, значение из `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI` и `T?` для любого из них.

```onion
record Inner(z: Int)
record Bad(a: String, b: Inner) derive!(Json)   // E0062: Inner cannot be serialized
```

Компонент `T?` читает отсутствующий ключ или `null` как `null` и записывает обратно `null`. Значение неверного типа по-прежнему делает неудачным чтение всей записи:

```onion
record Person(name: String, nickname: String?) derive!(Json)
Person::fromJson("{\"name\": \"Ko\"}")                 // ok: nickname() is null
Person::fromJson("{\"name\": \"Ko\", \"nickname\": 5}") // null: nickname present as a number
```

Исправление: используйте тип из списка выше. Для списков и вложенных записей используйте `shape doc = json` вместо `derive!`.

<!-- en: 9f1941d6d1 -->
### `E0063`: неизвестный маркер `derive!`

`derive!(...)` называет формат, которого в компиляторе нет. Поддерживаются маркеры `Json` и `Yaml`, по отдельности или вместе: `derive!(Json, Yaml)`.

```onion
record U(a: String) derive!(Bogus)   // E0063: unknown derive! marker Bogus
```

Решение: используйте `derive!(Json)`, `derive!(Yaml)` или `derive!(Json, Yaml)` либо уберите предложение.

<!-- en: 473176fc53 -->
### `E0086`: повторный компонент записи

У двух компонентов записи одинаковое имя.

```onion
record R(a: Int, a: Int)   // E0086: duplicated record component a in R
```

Решение: переименуйте один из них.

<!-- en: 2378ff4fa3 -->
### `E0073`: Map нельзя перебрать напрямую

`foreach` перебирает массив или то, у чего есть `iterator()`; `Map` — ни то ни другое.

```onion
val m = ["a": 1]
foreach k: String in m { println(k) }   // E0073
```

Перебирайте элементы с разбором на части или выберите представление:

```onion
foreach (k, v) in m { println(k + "=" + v) }
foreach k: String in m.keySet() { println(k) }
```

<!-- en: 530349b5f7 -->
### `E0076`: неизвестный формат shape

Предложение `shape name = <format>` называет формат документа, которого компилятор не знает. Догадка дала бы shape, который молча ничего не читает, поэтому это ошибка с перечнем поддерживаемых форматов.

```onion
record Pt(x: Int, y: Int) {
  shape doc = xml      // E0076: supported formats are json, yaml, toml, config
}
```

Для шаблона прямо на месте пишите `shape name = re"..."`.

<!-- en: bd1e29e83a -->
## Ошибки прав

Объявление `tool` проводит границу предложением `requires { ... }`. Компилятор выводит эффекты всего тела (в том числе через обычные функции) и сравнивает их с объявлением.

<!-- en: 506f57cf61 -->
### `E0077`: у tool есть необъявленный эффект

У тела есть эффект, которого нет в предложении `requires`. Сообщение называет недостающий эффект, вызванную функцию и место вызова.

```onion
tool sneaky(src: String, dst: String): void
  requires { read(src) }
{
  Files::writeText(dst, Files::readText(src))   // E0077: performs `write` (writeText)
}
```

Если эффект возникает в более глубокой функции программы, сообщение показывает ведущие к нему вызовы, например `calling app.Report.save -> onion.Files::writeText`.

Решение: добавьте недостающее право: `requires { read(src), write(dst) }`.

<!-- en: 426bd26ef8 -->
### `E0078`: объявлено право, которым тело не может воспользоваться

Право из `requires` не используется: ничто в теле в нём не нуждается. Честная граница перечисляет только то, что происходит на самом деле.

```onion
tool overclaim(src: String): String
  requires { read(src), net }   // E0078: `net` is unused
{
  return Files::readText(src)
}
```

Решение: уберите неиспользуемое право.

<!-- en: 124a0adf71 -->
### `E0079`: недопустимое право

Элемент `requires` — не действительное право: такого эффекта нет, параметр дан эффекту, который его не принимает, или аргумент не называет параметр tool.

```onion
tool t(): Int requires { teleport } { return 0 }
  // E0079: `teleport` is not an effect

tool t2(x: String): Int requires { console(x) } { IO::println(x); return 0 }
  // E0079: `console` does not take a parameter argument

tool t3(src: String): String requires { read(nope) } { return Files::readText(src) }
  // E0079: `nope` does not name a parameter
```

Эффекты: `read write net exec env clock rand console unknown`; параметр принимают только `read`, `write`, `net` и `exec`.

<!-- en: 9d132cf860 -->
## Ошибки безопасности null

<!-- en: 9cbdf1d028 -->
### `E0057`: параметр типа может быть null

Параметр типа `[T]` без границы можно подставить типом, допускающим null. Поэтому к его членам нельзя обращаться напрямую без проверки на null или границы, исключающей null.

```onion
class Box[T] {
public:
  def size(x: T): Int = x.toString().length()   // E0057
}
```

Решения:
- Используйте `?.` / `?:` / `if x != null`.
- Объявите границу, исключающую null: `class Box[T extends Object]`.

<!-- en: 8124d25ebf -->
### `E0070`: значение, допускающее null, использовано без проверки

Значение типа, допускающего null (`T?`), использовано без проверки там, где `null` не разрешён.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String? = "abc"
    return x.length   // E0070: x may be null
  }
}
```

Исправьте одним из способов:

- `?.` или `?[` для безопасного доступа
- `?:` для значения по умолчанию
- `!!`, чтобы утверждать, что это не null
- проверка заранее: `if x != null { ... }`

Код охватывает такие использования значения, допускающего null:

| Использование | Пример |
|---|---|
| доступ к члену, обращение по индексу | `x.length`, `b[i]`, `b[i] = v` |
| операнд | `n + 1`, `-n`, `n++`, `n += 1` |
| условие или условие-страж в `match` | `if flag { }` с `Boolean?` |
| коллекция в `foreach`, граница диапазона, размер массива | `foreach x in xs { }`, `1..n`, `new Int[n]` |
| разбор на части | `val (a, b) = p` |
| значение в `match`, если ни один шаблон не принимает всё | `s match { case "a" => 1 }` |
| `throw` или ресурс в `try` | `throw e`, `try (val r = res) { }` |
| присваивание, инициализация или возврат там, где тип не допускает null | `val s: String = name` |

`catch e: E?` — тоже E0070. Пойманное исключение никогда не бывает null, поэтому уберите `?`.

**`var` верхнего уровня:** проверка на null не помогает, если переменной присваивает ещё и функция или лямбда. После проверки она снова может стать `null`:

```onion
var s: String? = "hi"
def clear(): void { s = null }
if s != null {
  IO::println(s.length)   // E0070
}
```

Сначала скопируйте её в `val` (`val t = s`) и проверяйте `t`.

<!-- en: 3efb4700d6 -->
### `E0081`: параметр tool нельзя прочитать из командной строки

Командная строка `tool` строится из его параметров, поэтому каждый должен читаться из одного аргумента.

```onion
record P(x: Int)

tool takeRec(p: P): Int requires { console } { IO::println("" + p.x()); return 0 }
// E0081: parameter `p` has type P, which cannot be read from an argument.
//        Supported: String, Int, Long, Double, Float, Boolean, Short, Byte,
//        an enum of the same module, or a List of these.
```

`String[]` — тоже E0081: пишите `List[String]`. Список без значения по умолчанию берёт все оставшиеся аргументы, поэтому должен быть последним обязательным параметром. Со значением по умолчанию это флаг, который можно повторять:

```onion
tool greet(names: List[String], titles: List[String] = []) requires { console } {
  foreach n in names { println("Hello, " + (titles + [n]).join(" ")) }
}
// $ onion greet.on ann bob --titles Dr.
```

<!-- en: 0fed4b0d9c -->
### `E0082`: повторное имя tool

У двух `tool` одинаковое имя. Перегружать функции можно, но командная строка выбирает tool **только по имени**. Второй нельзя было бы вызвать никогда, а `--contract` показал бы два одинаковых имени, которые не различить.

```onion
tool same(a: Int): Int requires { console } { IO::println("A"); return 0 }
tool same(b: String): Int requires { console } { IO::println("B"); return 0 }
// E0082: duplicate tool name `same`.
```

<!-- en: f0f707e8c3 -->
### `E0093`: два параметра отвечают на одну опцию

Параметр с опцией у `def main` с автоматическим CLI или у `tool` принимается под своим именем и в kebab-case (`makeSample` отвечает на `--makeSample` и `--make-sample`). Если у двух параметров совпадает хотя бы одна форма, один из них нельзя было бы задать никогда, поэтому о втором сообщается при компиляции.

```onion
def main(parseURL: Int = 1, parseUrl: Int = 2): void { IO::println(parseURL + parseUrl) }
// E0093: parameters `parseURL` and `parseUrl` of `main` would both answer to the
//        command-line flag `--parse-url`.
```

Переименуйте один из них. У позиционных параметров (без значения по умолчанию) опции нет, и они не проверяются.

<!-- en: e855469fd9 -->
### `E0094`: автоматический CLI не может прочитать тип параметра `main`

Тип параметра `main` верхнего уровня — не поддерживаемый скаляр (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`), не enum того же модуля и не `List` из них. `String[]` допускается последним параметром.

```onion
def main(name: String, count: Int = 3, opts: Map[String, String] = [:]): Int {
  return 0
}
// E0094: `main` cannot derive a command line: parameter `opts` has type
//        Map[String,String], which cannot be read from an argument.
```

Используйте скаляр или `List[String]`, чтобы собрать оставшиеся в конце аргументы (например, `def main(cmd: String, files: List[String])`).

Параметр varargs (`files: String...`) — тоже E0094: пишите `files: String[]`. Для `tool` та же ошибка сообщается как `E0081`.

<!-- en: bc27e069e1 -->
### `E0095` — Параметр `String[]` или `List` у `main` стоит не на месте

`String[]` или `List` без значения по умолчанию берёт все оставшиеся аргументы. Здесь аргумент нужен ещё одному параметру, или `String[]` стоит рядом с флагом.

```onion
def main(args: String[], flag: Boolean = false): void {
  IO::println("BODY RAN")
}
// E0095: `main` has a String[] or List parameter, `args`, that is not in a
//        supported position.
```

| Параметр | Где может стоять |
|---|---|
| `args: String[]` | один или последним после обязательных параметров |
| `files: List[String]` | последним из обязательных параметров; рядом могут быть флаги |
| `tags: List[String] = []` | где угодно: это флаг, который можно повторять |

С `args: List[String]` пример компилируется.

<!-- en: b00b3a1a24 -->
## Ошибки try/catch

<!-- en: d68ad4965a -->
### `E0083`: недостижимое предложение catch

Более позднее предложение `catch` ловит тот же тип, что и более раннее, или его подтип и никогда не выполняется: раннее обрабатывает его первым.

```onion
try {
  risky()
} catch e: RuntimeException {
  handle(e)
} catch e: IllegalArgumentException {
  // E0083: IllegalArgumentException is a RuntimeException, already caught above
}
```

Поставьте более конкретный тип раньше или уберите недостижимое предложение. Варианты внутри одного составного предложения (`catch e: A | B`) между собой не сравниваются.

<!-- en: d1efabd4d9 -->
## Ошибки методов расширения

<!-- en: 33b32a0268 -->
### `E0084`: повторный метод расширения

В блоке `extension` есть два метода с одинаковыми именем и типами параметров.

```onion
extension Double {
  def pct(): String = "" + this
  def pct(): String = "" + this   // E0084: duplicated extension method pct() on Double
}
```

Решение: уберите или переименуйте один. Методы с разными типами параметров — обычные перегрузки.

<!-- en: bfa6cf332b -->
### `E0102`: повторный блок `extension` для того же типа-получателя

В файле два блока `extension` для в точности одного и того же типа-получателя.

```onion
extension List[Int] { def foo(): Int = 1 }
extension List[Int] { def bar(): Int = 2 }   // E0102: an extension block for List[int] is already defined
```

Решение: соберите методы в один блок. `extension List[Int]` и `extension List[String]` — разные типы и могут стоять рядом.

<!-- en: e5ecf3c965 -->
### `E0103`: `foreach (a, b)` по элементам, которые нельзя разобрать на части

`foreach (a, b) in xs` перебирает элементы `Map` (или любого класса с собственным `entrySet()`). Во всех других случаях каждый элемент разбирается на части, как в `val (a, b) = p`: это запись, `Map.Entry`, `List` или массив. Элементы другого типа дают эту ошибку.

```onion
record P(x: Int, y: Int)
foreach (x, y) in [new P(1, 2), new P(3, 4)] { println(x + y) }   // 3, 7
foreach (a, b) in [1, 2, 3] { println(a) }                        // E0103: List[Int]
```

Решение: дайте одно имя элементу целиком.

```onion
foreach a in [1, 2, 3] { println(a) }
```

<!-- en: 4ded780655 -->
### `E0104`: переопределение меняет примитивный тип возврата

Метод или метод доступа компонента записи переопределяет унаследованный метод с другим типом возврата, и один из двух типов примитивный. В JVM это не переопределение, поэтому вызов через супертип выполнил бы унаследованный метод.

```onion
interface Shape { def area(): JInteger }
record Circle(area: Int) conforms Shape   // E0104: area(): Int cannot override Shape.area(): JInteger
```

Решение: используйте унаследованный тип (`area: JInteger`) или переименуйте компонент либо метод.

<!-- en: 1c11eaf1bd -->
### `E0105`: предложение контракта при выключенных контрактах

В программе есть предложение `requires`, `ensures`, `invariant` или `history`, а скомпилирована она с `--contracts off`. Молча пропущенный контракт вводил бы в заблуждение, поэтому это ошибка.

```onion
class Counter {
  var n: Int
public:
  def get(): Int ensures result == n { return n }   // E0105: contracts are off
}
```

Решение: компилируйте с `--contracts check` (по умолчанию) или уберите предложение.

<!-- en: fd5bfdefd8 -->
### `E0106`: контракт не чистый

Выражение контракта вызывает то, что выполняет ввод-вывод, пишет в память или за что анализ эффектов не может поручиться. Контракт говорит, что верно; менять он ничего не может. Метод программы можно вызвать, если он чистый.

```onion
import { java.util.* }
class A {
public:
  def f(xs: List[Int]): Int requires xs.add(1) { return 0 }   // E0106: List.add writes to memory
}
```

Решение: вызовите чистый метод (`xs.size`, `xs.get(0)`) или вынесите эту работу из контракта.

<!-- en: b0cd559f54 -->
### `E0107`: `old(...)` не на месте

`old(e)` — это значение `e` при входе в метод. Такой смысл у него только в `ensures` или `history`. В `requires` или `invariant` нет более раннего состояния, на которое можно посмотреть.

```onion
class A {
  var n: Int
public:
  def f(): void requires old(n) > 0 { }   // E0107
}
```

Решение: в `requires` используйте само значение или перенесите условие в `ensures`.

Внутри лямбды `old(...)` — это E0107 даже в `ensures` или `history`: значение при входе хранится в кадре метода, и лямбда не может его прочитать (она может захватить `result` и параметры, но не `old(...)`). Передайте значение аргументом:

```onion
def f(): void ensures ((o: Int) -> n >= o).call(old(n)) { n = n + 1 }
```

<!-- en: 88145b496c -->
### `E0108`: `history` не является предпорядком

`history` связывает два состояния объекта. Оно должно быть рефлексивным (`h(a, a)` верно) и транзитивным, чтобы проверка каждого вызова по отдельности проверяла всю жизнь объекта. `n == old(n) + 1` — ни то ни другое; `n > old(n)` не рефлексивно.

```onion
class A {
  var n: Int
  history n == old(n) + 1   // E0108
  history n >= old(n)       // ok
}
```

Решение: используйте `x >= old(x)`, `x <= old(x)` или `x == old(x)`.

<!-- en: 4d6f2af2be -->
### `E0109`: запись, которая может нарушить `history`

`history n >= old(n)` говорит, что `n` никогда не уменьшается. Метод, который уменьшает `n`, может это нарушить. Как и метод, который присваивает `n` константу, в то время как другой его увеличивает.

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def inc(): void requires n < 2147483647 { n = n + 1 }
}
class ResettableCounter extends Counter {
public:
  def reset(): void { n = 0 }   // E0109: inc raises n, so n can be above 0
}
```

Решение: уберите запись или ослабьте history.

- Запись внутри лямбды тоже считается.
- history подкласса обязывает и методы, которые он наследует. Переопределите такой метод или объявите history в суперклассе.
- Если компилятор не может решить, соблюдает ли запись history, он выдаёт предупреждение `W0024`.
- Запись через другой объект (`o.n = 0`) — это `E0110`.

<!-- en: cc05e7944c -->
### `E0110`: `invariant` или `history` об изменяемом объекте либо запись его поля через другой объект

Предложение может называть только поля примитивного типа, `String`, enum или записи. `List` или другой объект может измениться без ведома этого класса.

```onion
class A {
  var items: java.util.List
  invariant items != null   // E0110
}
```

Решение: назовите поле одного из этих типов или вызовите чистый метод, который читает объект.

Поле, названное в предложении, можно записывать только через `this` (`n` или `this.n`):

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def copyFrom(o: Counter): void { o.n = n }                      // E0110
  static def at(k: Int): Counter { val c = new Counter(); c.n = k; return c }   // E0110
}
```

Решение: вызовите метод другого объекта или задайте значение в конструкторе (`def this(k: Int) { n = k }`).

<!-- en: a6a2b36498 -->
### `E0111`: `invariant` или `history` в классе с суперклассом Java

У суперкласса Java могут быть методы, меняющие состояние, а компилятор не может ни доказать их корректность, ни следить за ними. Расширяйте только `Object` или класс Onion.

```onion
class A extends java.util.ArrayList[String] {
  invariant size >= 0   // E0111
}
```

<!-- en: 0df14b9433 -->
### `E0112`: history нарушается при выполнении кода

Решатель нашёл состояние, в котором метод нарушает `history`, и запуск скомпилированного кода из этого состояния это подтверждает. `n = n + 1` с `history n >= old(n)` не выполняется при `n = 2147483647`, где `n + 1` становится отрицательным числом.

Решение: добавьте `invariant` или `requires`, исключающий это состояние, либо ослабьте history. Контрпример, который при запуске не подтвердился, остаётся предупреждением `W0021`.

<!-- en: f355a3fad5 -->
### `E0113`: замкнутый предикат ложен

Сборка выполняет каждый `static def` или `def` верхнего уровня, который возвращает `Boolean` и объявляет `ensures result`. Он должен вернуть `true`. Если у него есть параметры — то для каждого пробного значения.

```onion
def sums(): Boolean
  ensures result
  = 1 + 1 == 3   // E0113: false when the build runs it
```

Решение: исправьте выражение или код, который оно проверяет.

Сборка не выполняет предикат, который печатает, выполняет ввод-вывод, вызывает что-то с неизвестными эффектами или работает дольше 10 секунд. Вместо этого она выдаёт предупреждение `W0023`, где сказано, откуда взялся эффект. Считается всё, до чего может дойти выполнение: переопределения, статические инициализаторы и методы вроде `toString`, которые вызывает библиотека.

<!-- en: 6faa6b6a0a -->
### `E0114`: `Shape`, который не проходит путь туда и обратно

У каждого `onion.Shape` есть контракт: `parse(print(v))` должен равняться `v` для каждого значения, которое shape умеет печатать. Сборка берёт пробные значения этого типа и проверяет это. Если значение вернулось другим, это E0114 — с самим значением и `--contract-seed` / `--contract-samples` для повторения.

```onion
class FixedWidth conforms Shape[Person] {
public:
  // ... print pads `name` to 10 columns and does not cut it ...
  def printable(v: Person): Boolean =   // states the domain; the default admits every value
    v.name().length() <= 10 && v.name() == v.name().trim()
}
```

Решение: переопределите `printable`, чтобы указать, какие значения shape умеет печатать, или исправьте `print` / `parse`. Shape с `canPrint() == false` ничего не должен. Тип, для которого нельзя взять пробные значения, даёт предупреждение `W0022`, а не молчаливый успех.

<!-- en: 5d6c0701a7 -->
### `E0115`: вызов `super` абстрактного метода

`super.f()` выполняет тело из суперкласса. Если `f` там абстрактный или абстрактный класс, реализующий интерфейс, оставил его без реализации, выполнять нечего. Без этой ошибки вызов компилировался и бросал `AbstractMethodError`.

```onion
abstract class Base {
public:
  abstract def f(): Int
}
class Child extends Base {
public:
  override def f(): Int = 2
  def g(): Int = super.f()   // E0115
}
```

Решение: вызовите переопределение у `this` (`f()`) или дайте методу суперкласса тело.

<!-- en: 9c1a85e213 -->
### `E0116`: несвязанные реализации по умолчанию для одного метода

Класс соответствует двум интерфейсам, которые дают тело одному и тому же методу, и ни один не расширяет другой. JVM не может выбрать; до этой ошибки вызов компилировался и бросал `AbstractMethodError`. Java тоже отклоняет такой класс.

```onion
interface A { def g(): Int = 1 }
interface B { def g(): Int = 2 }
class C conforms A, B {   // E0116
public:
  def this {}
}
```

Решение: переопределите метод в классе (`override def g(): Int = 1`). Подойдёт и метод, унаследованный от суперкласса, и реализация по умолчанию в интерфейсе, расширяющем остальные.

<!-- en: ab9821e3d9 -->
## Ошибки объявлений

<!-- en: f3e4cdb6aa -->
### `E0007`: повторная локальная переменная

Одна и та же локальная переменная объявлена дважды в одной области видимости.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x = 1
    val x = 2   // E0007: x is already declared in this scope
    return 0
  }
}
```

Решение: переименуйте одну из переменных или уберите лишнее объявление.

<!-- en: ca95c1581d -->
### `E0008`: повторный класс

У двух классов (или интерфейсов, записей, enum) верхнего уровня одинаковое имя.

```onion
class A { public: def this {} }
class A { public: def this {} }   // E0008: A is already declared
```

Решение: переименуйте или уберите одно из объявлений.

<!-- en: 9ffbc65ab5 -->
### `E0009`: повторное поле

Класс объявляет одно и то же поле дважды.

```onion
class A {
  var x: Int
  var x: Int   // E0009: x is already declared on A
public:
  def this {}
}
```

Решение: уберите повторное поле или дайте ему другое имя.

<!-- en: f23ac022c7 -->
### `E0010`: повторный метод

В классе два метода с одинаковыми именем и типами параметров.

```onion
class Test {
public:
  def m(): Int = 1
  def m(): Int = 2   // E0010: m() is already declared on Test
  static def main(args: String[]): Int { return 0 }
}
```

Решение: переименуйте один или дайте ему другие типы параметров.

У компонента записи уже есть метод доступа, поэтому запись не может определить метод с этим именем без параметров:

```onion
record R(a: Int) {
public:
  def a(): Int = 42   // E0010: component a: Int already generates a(): Int
}
```

У записи также есть `equals(Object)`, `hashCode()` и `toString()`. Публичный или защищённый метод экземпляра заменяет сгенерированный. Приватный или `static` — это E0010:

```onion
record R(name: String) {
public:
  static def toString(): String = "s"   // E0010: clashes with the generated toString()
}
```

<!-- en: 8c4552d33a -->
### `E0025`: повторный конструктор

У двух конструкторов класса одинаковые типы параметров, поэтому ни один не является допустимой перегрузкой другого.

```onion
class A {
public:
  def this(x: Int) {}
  def this(y: Int) {}   // E0025: this(Int) is already declared on A
}
```

Решение: дайте одному из них другие типы параметров или уберите повтор.

<!-- en: c148f3113b -->
### `E0026`: повторный сгенерированный метод

Предложение вроде `shape doc = json` создаёт метод со своим именем, здесь `doc()`. Это имя уже занято методом доступа компонента или другим предложением.

```onion
record Point(x: Int, doc: String) {
  shape doc = json   // E0026
}
```

Решение: переименуйте предложение или компонент.

<!-- en: efb4c3767e -->
### `E0029`: повторный параметр типа

Одно и то же имя дважды стоит в списке параметров типа класса, интерфейса или метода.

```onion
class Box[T, T] { public: def this {} }   // E0029: T is already declared
```

Решение: дайте параметрам типа разные имена.

<!-- en: 662b63bee2 -->
### `E0051`: нужен тип возврата

У функции верхнего уровня или метода расширения не указан тип возврата, и компилятор не может его вывести. Так часто бывает, когда функция вызывает сама себя и ещё нет типизированного тела, из которого можно вывести тип.

```onion
def f(n: Int) = f(n)   // E0051: f needs an explicit return type
def main(): void { }
```

Решение: напишите тип возврата, например `def f(n: Int): Int = f(n)`.

<!-- en: f566943dbf -->
### `E0052`: у параметра лямбды нужно указать тип

У параметра лямбды нет аннотации типа, а контекст не даёт компилятору типа функции, из которого его можно вывести.

```onion
val f = (x) -> x + 1   // E0052: x's type can't be inferred here
def main(): void { }
```

Решение: укажите тип параметра (`(x: Int) -> x + 1`) или используйте лямбду там, где её целевой тип известен, например аргументом метода с параметром типа функции.

<!-- en: 58e1e5abe8 -->
### `E0053`: циклический псевдоним типа

Два или более псевдонима `type` ссылаются друг на друга, и раскрытие любого из них никогда не закончилось бы.

```onion
type A = B
type B = A   // E0053: A -> B -> A
```

Решение: разорвите цикл, направив хотя бы один псевдоним на конкретный тип.

<!-- en: 0d11da177b -->
### `E0054`: повторный псевдоним типа

Один и тот же псевдоним `type` объявлен дважды в одной области видимости.

```onion
type A = java.lang.String
type A = java.lang.Integer   // E0054: A is already declared
```

Решение: переименуйте или уберите одно из объявлений.

<!-- en: b1e2d4b6dd -->
### `E0055`: функции нужно тело

Функция верхнего уровня объявлена без тела (нет ни `{ ... }`, ни `= expr`). В отличие от метода класса, она не бывает абстрактной, поэтому реализация нужна всегда.

```onion
def f(): Int;   // E0055: f requires a body
def main(): void { }
```

Решение: дайте функции тело.

<!-- en: 7a8cf9c07e -->
### `E0085`: статический метод без тела

У метода `static` нет тела. Абстрактным он тоже быть не может, потому что статический метод никогда не переопределяется.

```onion
class LineFilter {
public:
  static def main(args: String[]): void
  // E0085: static method main must have a body
}
```

Решение: добавьте тело или уберите `static`, чтобы объявить абстрактный метод экземпляра.

<!-- en: 5f469477f0 -->
### `E0120`: недопустимое объявление аннотации

Объявление `annotation` требует того, что файл класса не может хранить: компонент другого типа, значение по умолчанию, которое не является литералом этого типа, или неизвестное имя в `on` или `retention`.

```onion
annotation Route(path: Object)            // E0120: a component cannot be an Object
annotation Retry(times: Int = "three")    // E0120: the default is not an Int
```

Решение: используйте примитив, `String`, `Class`, enum, аннотацию или массив из них, а значением по умолчанию — литерал этого типа.

<!-- en: fb56dad59e -->
### `E0096`: приватный абстрактный метод

Абстрактный метод (`def` без тела) приватный. Таков каждый член, объявленный до раздела `public:`/`protected:`, и всё, что стоит под `private:`. Приватный метод нельзя переопределить, поэтому ни один подкласс не смог бы его реализовать. JVM отклоняет сочетание `ACC_PRIVATE|ACC_ABSTRACT`.

```onion
abstract class Shape {
  abstract def area(): Double
  // E0096: abstract method area cannot be private ...
}
```

Решение: объявите его под `public:` или `protected:`.

<!-- en: 6aa09c0bb3 -->
### `E0097`: повторный `instance` для той же пары (trait, тип)

Два объявления `instance` дают один и тот же trait одному и тому же типу.

```onion
trait Numeric[T] { def zero(): T }
instance Numeric[Integer] { def zero(): Integer = 0 }
instance Numeric[Integer] { def zero(): Integer = 1 }
// E0097: instance Numeric[Integer] is already defined ...
```

Решение: уберите одно или объедините их. Примитив и его обёртка (`Int` и `Integer`) считаются одним типом.

<!-- en: 5ac0e0255f -->
### `E0098`: enum-ADT смешивает общие параметры и варианты `case`

У enum с вариантами `case` есть ещё и собственные параметры. В таком enum каждый вариант объявляет свои поля сам.

```onion
enum Mixed(tag: String) {
  case A(x: Int)
  case B
}
// E0098: enum Mixed mixes shared parameters with `case` cases ...
```

Решение: перенесите общие данные в варианты или уберите ключевое слово `case` (`enum Mixed(tag: String) { A("a"), B("b") }`).

<!-- en: 4f100b179e -->
### `E0121`: поле или конструктор в теле enum с `case`

Тело enum с вариантами `case` объявляет `val`, `var` или `def this`. Такой enum становится интерфейсом sealed, в котором могут быть только методы. Раньше такой член отбрасывался без ошибки.

```onion
enum Shape {
  case Circle(radius: Double)
  case Origin
public:
  static val PI: Double = 3.14
}
// E0121: enum Shape has `case` cases, so its body can declare only methods ...
```

Решение: сделайте константу `static def` (`static def pi(): Double = 3.14`), а данные варианта поместите в сам вариант.

<!-- en: 60272777b2 -->
### `E0122`: предложение shape, недопустимое для enum

У enum с вариантами `case` может быть shape `json`. Ключ `type` содержит имя варианта. Так нельзя выразить следующее:

- другой формат, например `shape doc = yaml` или `shape line = re"..."`
- enum без вариантов `case`
- enum с параметрами типа
- вариант с полем по имени `type`

```onion
enum Event {
  shape doc = yaml
  case Closed(reason: String)
}
// E0122: enum Event can only have a json shape ...
```

Решение: напишите `shape doc = json`. Для enum из простых констант читайте `String` и используйте `Color::valueOf(name)`. Поле с именем `type` переименуйте.

<!-- en: 2e83a4d051 -->
### `E0123`: использование не подходит к синтаксису

У какой-то части использования неверный синтаксический тип или неверная форма.

```onion
import syntax { timing.* }

val a = "3"s                 // E0123: expected Expr[Int] here, but this is Literal[String]
retry!(3 time) { poll() }    // E0123: expected "times" here, but this is `time`
```

Решение: напишите ту форму, которую показывает сообщение. См. [Макросы](../guide/macros.md).

<!-- en: bdc843681e -->
### `E0124`: синтаксис не импортирован

Для использования вроде `1s` или `retry!(...)` нет импортированного синтаксиса, или оно стоит в том же файле, где синтаксис определён.

```onion
println(1s)
// E0124: `s` is not imported. Add this line after `module`: import syntax { timing.seconds }
```

Решение: добавьте строку `import syntax`. Определяйте синтаксис не в том файле, где вы его используете.

<!-- en: 87417a6960 -->
### `E0125`: неверный `import syntax`

`import syntax` называет модуль или синтаксис, которого нет, или два импорта дают одну и ту же форму.

```onion
import syntax { timing.*; other.* }

val t = 1s    // E0125: `s` could be timing.seconds or other.sec
```

Решение: импортируйте один из них по имени. Импорт по имени важнее, чем `.*`.

<!-- en: d072237a41 -->
### `E0126`: определение синтаксиса, которое не может работать

Образец не удаётся прочитать, или шаблон действовал бы на код вокруг места использования.

```onion
module lib

syntax(days) n:Expr[Int] "d" : Int = n                 // E0126: `3d` is already a Double
syntax(now)[T] now!() body:Block[T] : T = { return body }  // E0126: a template cannot use `return`
```

Решение: следуйте сообщению. Правила описаны в разделе [Макросы](../guide/macros.md#rules-for-a-definition).

<!-- en: a89eddaeab -->
### `E0127`: использование отклонено синтаксисом

Определение отклоняет это использование с собственным сообщением, написанным через `error("...")`.

```onion
within!(3) { poll() }    // E0127: write 3s or 500ms (from syntax timing.within)
```

Решение: сделайте то, что говорит сообщение.

<!-- en: ba259976ac -->
### `E0128`: реализация метода интерфейса не публичная

Метод, реализующий метод интерфейса, объявлен `protected` или `internal`. Вызов через интерфейс не смог бы до него дойти.

```onion
interface Greeter { def greet(): String }
class Impl conforms Greeter {
public:
  def this {}
protected:
  def greet(): String = "hi"   // E0128: greet() implements a method of Greeter, so it must be public
}
```

Решение: перенесите метод в раздел `public:` или уберите `internal`. Абстрактный класс может оставить его, если каждый конкретный подкласс переопределяет его публичным.

<!-- en: 9ba45f8e94 -->
### `E0129`: у `match`, использованного как значение, нет варианта по умолчанию

Результат `match` используется (присваивается, возвращается или передаётся), но `case _ =>` нет. Если бы ни один вариант не подошёл, значения бы не было.

```onion
val r: String = v match { case 1 => "a" }   // E0129
```

Решение: добавьте `case _ => ...`. `match` по типу sealed, перечисляющий все варианты, в нём не нуждается (если какого-то не хватает, это E0042).

Шаблон записи, заглядывающий внутрь компонента, охватывает только те значения, которые он принимает. Сообщение называет одно из пропущенных:

```onion
record Flags(a: Boolean, b: Boolean)

val n: Int = flags match {     // E0129: not covered: Flags(false, _)
  case Flags(true, _) => 1
}
```

<!-- en: e463b90a6f -->
### `E0130`: поле остаётся без значения

Конструктор может закончиться, не дав полю значения. Потом оно читалось бы как `null`, а для `val` — и как `0`.

```onion
class User {
  val name: String        // E0130 when a constructor does not set it
  var nickname: String?   // fine: null is a value of String?
  var visits: Int         // fine: starts at 0
public:
  def this(name: String) {
    if name != "" { this.name = name }   // not set when name is ""
  }
}
```

Проверяется каждый `val` и каждый `var`, тип которого не допускает `null`. Полю `static` значение нужно в объявлении.

Исправьте одним из способов:

- Дайте значение в объявлении: `var name: String = ""`.
- Присвойте полю значение на каждом пути каждого конструктора. Путь, который бросает исключение, не считается.
- Объявите тип как `T?`, если `null` действительно бывает значением поля.

<!-- en: fbd5976025 -->
### `E0099`: однородный enum с параметрами типа

Однородный enum (без вариантов `case`) объявляет параметры типа. Он компилируется в `java.lang.Enum`, которому JVM не позволяет быть обобщённым. Обобщённым может быть только enum-ADT (с вариантами `case`; он становится интерфейсом sealed и записями).

```onion
enum Color[T] { RED, GREEN }
// E0099: enum Color cannot take type parameters ...
```

Решение: уберите параметры типа или перейдите к enum-ADT (`case`), если каждому варианту действительно нужен свой аргумент типа.

<!-- en: 1f468a4d41 -->
### `E0100`: альтернативы, связывающие имя в одном `case`

`case` разделяет шаблоны знаком `|`, и один из них связывает имя: это шаблон типа, разбора на части или регулярного выражения либо просто имя. Если бы подошла другая альтернатива, у имени не было бы значения.

```onion
enum Shape { case Circle(radius: Double); case Square(side: Double); case Triangle(base: Double, height: Double) }
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square | t: Triangle => false   // E0100: only Triangle's binding survives
    case _ => false
  }
}
isRound(new Square(2.0))   // would throw: class Square cannot be cast to class Triangle
```

Решение: напишите для каждой отдельный `case`:

```onion
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square => false
    case t: Triangle => false
  }
}
```

С простыми значениями (`case 1 | 2 | 3 =>`) всё в порядке.

<!-- en: ff76f126c4 -->
### `E0101`: у лямбды неверное число параметров

Число параметров лямбды не такое, как у ожидаемого типа функции. Сообщение приводит оба числа и ожидаемый тип.

```onion
val m = ["a": 1, "b": 2]
m.filter { e -> e.getValue() > 0 }      // E0101: Map's filter takes (key, value)
[1, 2].fold(0) { acc -> acc }           // E0101: fold's function takes (acc, element)
```

Решение: напишите лямбду с теми параметрами, которые принимает тип функции: `m.filter { k, v -> v > 0 }`, `[1, 2].fold(0) { acc, x -> acc + x }`.

<!-- en: fe5818d017 -->
### `E0069`: локальному val нужно начальное значение

Локальный `val` объявлен без начального значения (нет `= expr`). В отличие от `var`, ему нельзя присвоить значение позже, так что читался бы только ноль JVM по умолчанию: это ошибка, а не значение.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String   // E0069: x is never initialized
    IO::println(x)
    return 0
  }
}
```

Решение: дайте начальное значение в объявлении (`val x: String = ...`) или используйте `var`, если присвоить действительно нужно позже. Поля `val`, инициализируемого в конструкторе, это не касается.

<!-- en: a1d1642401 -->
## Ошибки конструкторов

<!-- en: 99d650a73b -->
### `E0087`: вторичный конструктор должен делегировать первичному

У класса есть первичный конструктор: список параметров или аргументы в `extends`. А `def this` класса ему не делегирует. Только первичный вызывает суперкласс и сохраняет параметры `val`/`var`.

```onion
class Point(val x: Int, val y: Int) {
public:
  def this(x: Int) { }   // E0087: must delegate — write `: this(x, 0)`
}
```

Решение: добавьте делегирование: `def this(x: Int) : this(x, 0) { }`.

Допускается один `def this { ... }` без параметров. Он выполняется после установки полей; второй — это E0087.

<!-- en: f19b908d54 -->
### `E0088`: цикл делегирования конструкторов

Два или более конструктора делегируют друг другу по кругу, и ни один путь не доходит до того, который вызывает суперкласс. При `new` это был бы `StackOverflowError`.

```onion
class C {
public:
  def this(a: Int) : this("s") { }   // E0088
  def this(s: String) : this(1) { }
}
```

Решение: пусть один конструктор из цикла не делегирует (или, если у класса есть первичный, делегирует ему).

<!-- en: 37275f48d7 -->
### `E0089`: конструктор в теле записи или enum

У записи и enum один конструктор, созданный из списка компонентов или параметров. Тело не может объявить другой.

```onion
record R(a: Int, b: Int) {
public:
  def this(a: Int) { }   // E0089
}
```

Решение: используйте статический фабричный метод (`static def of(a: Int): R = new R(a, 0)`). Чтобы проверить компоненты записи, напишите один `def this { ... }` без параметров и без `return`.

<!-- en: d18f2f6611 -->
### `E0090`: `this` до делегирования другому конструктору

Аргументы `: this(...)` или `extends B(...)` используют `this` или поле. В этот момент объекта ещё нет.

```onion
class F(val x: Int) {
public:
  var seed: Int = 3
  def this : this(seed) { }   // E0090: `seed` is a field of the not-yet-built object
}
```

Решение: передайте параметр или константу. Лямбда там может использовать `this`, потому что выполняется позже.

<!-- en: 1c587532f1 -->
## Ошибки управления потоком

<!-- en: 8b356543ec -->
### `E0048`: break вне цикла

`break` (с меткой или без) стоит вне любого цикла.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    break   // E0048: no enclosing loop
    return 0
  }
}
```

Решение: используйте `break` только внутри цикла `while`, `for` или `foreach`.

<!-- en: 2f5b35350f -->
### `E0049`: continue вне цикла

`continue` (с меткой или без) стоит вне любого цикла.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    continue   // E0049: no enclosing loop
    return 0
  }
}
```

Решение: используйте `continue` только внутри цикла `while`, `for` или `foreach`.

<!-- en: 4ea1d1bd5b -->
### `E0050`: в статическом контексте нет текущего экземпляра

`this` использован в методе `static`, где нет экземпляра-получателя.

```onion
class Test {
public:
  static def s(): Int { return this.hashCode() }   // E0050: s is static
  static def main(args: String[]): Int { return 0 }
}
```

Решение: уберите `static` или передайте экземпляр параметром.

`super` в методе `extension` — тоже E0050, со своим сообщением: получатель — это `this`, вызывайте метод у него.

<!-- en: 6545da5cd9 -->
### `E0117`: `self` упразднён

`self` был другим способом написать `this`. Он упразднён (RFC #2788), поэтому любой `self` даёт эту ошибку. Обо всех `self` в файле сообщается сразу. В статическом коде E0117 заменяет E0050.

```onion
class Counter {
  var n: Int
public:
  def this { self.n = 0 }   // E0117: write this.n
}
```

Решение: пишите `this`. `onion migrate <path>` переписывает каждый `self` в указанных файлах, в том числе внутри `#{...}` в строках.

<!-- en: 346985323d -->
### `E0118`: шаг блока do не является значением монады

В блоке `do[M]` правая часть каждого `x <- e` и каждая отдельная инструкция должны быть значением `M`. Код один и тот же, каким бы ни был тип шага (раньше шаг `void` давал E0040, а любой другой тип — E0005).

```onion
val r = do[Option] { x <- 42; yield x }   // E0118: 42 is an Int, not an Option
val s = do[Option] { x <- [1, 2]; yield x } // E0118: a List is another monad, not an Option
```

Шаг другой монады — тоже E0118: блок `do` работает в одной монаде.

Решение: оберните значение (`x <- Option::some(42)`) или свяжите обычное значение через `val` вне блока. Побочный эффект поместите в блок `yield`: `yield { println(".."); x }`.

<!-- en: c83cdcd676 -->
### `E0119`: для `sum` нужен экземпляр `Numeric` для типа элементов

`sum` работает для списков, у элементов которых есть экземпляр `Numeric`: `Int`, `Long`, `Double`, `Float`, `BigInteger` и `BigDecimal`. Другой тип (`Short`, `Number`, ваш собственный) даёт E0119. Раньше сообщение говорило о несуществующем типе `instance`.

```onion
val xs: List[Short] = [1 as Short]
xs.sum()   // E0119: sum needs a Numeric instance for Short
```

Решение: `xs.sumBy { x -> x.doubleValue() }` для суммы типа `Double` или объявление `instance Numeric[Short] { ... }` после `import { onion.typeclass.Numeric }`.

<!-- en: 4e7aefe4e0 -->
### `E0058`: метка не найдена

`break`/`continue` с меткой называет метку, которой нет ни у одного объемлющего цикла.

```onion
class Test {
public:
  static def main(args: String[]): void {
    foreach i: Int in 0..3 {
      break nosuch   // E0058: no enclosing loop labeled nosuch
    }
  }
}
```

Решение: поставьте метку нужному циклу (`outer: foreach ... { break outer }`) или исправьте написание метки.

<!-- en: 166a136a77 -->
## Ошибки сопоставления с образцом

<!-- en: 53afec7fee -->
### `E0042`: неполный match

`match` по типу sealed охватывает не все варианты.

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

shape match {
  case Circle(r) => println("circle")
  // missing Rect case → E0042
}
```

<!-- en: 00f71d3d40 -->
### `E0043`: неизвестный именованный аргумент

В вызове использовано `name = value` с именем, которому не соответствует ни один параметр метода, конструктора или функции.

```onion
class T {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, nope = 2) }   // E0043: f has no parameter named nope
}
```

Решение: сверьте написание имени с объявлением.

<!-- en: 31235725fc -->
### `E0044`: повторный аргумент

Один и тот же параметр получил в вызове два значения, например из-за именованного аргумента, повторяющего уже переданный.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, x = 2) }   // E0044: x is already bound
}
```

Решение: уберите повторный аргумент.

<!-- en: eca6d47e80 -->
### `E0045`: позиционный аргумент после именованного

В вызове позиционный аргумент стоит после именованного. Начиная с первого именованного, все следующие аргументы должны быть именованными; иначе неясно, какому параметру соответствует позиционный.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, 2) }   // E0045: 2 comes after a named argument
}
```

Решение: назовите все оставшиеся аргументы или перенесите позиционные в начало.

<!-- en: 82b28f7ae2 -->
### `E0046`: неверное число имён при разборе на части

В объявлении `val`/`var (a, b, ...)` (или во вложенном шаблоне) переменных не столько, сколько компонентов у записи.

```onion
record Point(x: Int, y: Int)
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b, c) = new Point(1, 2)   // E0046: Point has 2 fields, 3 bindings given
    return 0
  }
}
```

Решение: укажите столько имён, сколько у записи компонентов.

<!-- en: cfe613d755 -->
### `E0047`: тип не является записью

`val`/`var (a, b, ...) = expr` применено к значению, тип которого не запись; компонентов, которые можно связать по позиции, нет.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b) = "not a record"   // E0047: String is not a record type
    return 0
  }
}
```

Решение: разбирайте на части запись или свяжите значение целиком обычным `val`/`var`.

<!-- en: 642ae5ef31 -->
### `E0059`: недопустимый литерал регулярного выражения

Литерал `re"..."` (сам по себе, в `match case` или в предложении `from re"..."`) — некорректное регулярное выражение. Он проверяется при компиляции, поэтому неверный шаблон не ждёт выполнения, чтобы бросить `PatternSyntaxException`.

```onion
val p = re"(unclosed"   // E0059: invalid regular expression literal
```

Решение: исправьте шаблон.

<!-- en: ccfba498e0 -->
### `E0131` — Неверный литерал длительности

Текст литерала `duration"..."` не является длительностью.

```onion
val limit = duration"5 minutes"   // E0131
```

Исправление: пишите числа с единицами `w`, `d`, `h`, `m`, `s` и `ms`, от больших к меньшим: `duration"5m"`, `duration"1h30m"`.

<!-- en: eb89a48646 -->
### `E0060`: группы захвата не соответствуют именам

В шаблоне `case re"..." (b1, b2, ...)` (или в предложении `record ... from re"..."`) имён или компонентов не столько, сколько групп захвата.

```onion
"x" match {
  case re"(\d+)-(\d+)" (a) => a   // E0060: pattern has 2 groups, 1 binding given
  case _ => "no"
}
```

Решение: укажите столько имён (или компонентов записи), сколько в шаблоне групп захвата.

<!-- en: c5e26879b8 -->
## Ошибки синтаксического анализатора

У синтаксических ошибок нет кода `E`; они называют найденную лексему и те, что ожидались.

```
Test.on:2:10: Syntax error. Encountered "{", but expecting ";"
```

<!-- en: 4bd6ecef53 -->
## Предупреждения

В отличие от кодов `E`, коды `W` по умолчанию не прерывают компиляцию (`--warn error` превращает их в ошибки). Их можно отключать по одному через `--Wno` (имя каждого кода для `--Wno` есть на странице [Инструменты компилятора](../tools/compiler.md#-wno-codes)).

Код с пометкой **(reserved)** (зарезервирован) объявлен и может быть указан в `--Wno`, но ни одна фаза компилятора его пока не выдаёт. Поэтому в журнале сборки он появиться не может.

| Код | Значение |
|------|---------|
| `W0001` | неиспользуемая переменная |
| `W0002` | неиспользуемый импорт (зарезервирован) |
| `W0003` | недостижимый код |
| `W0004` | устаревшая возможность (зарезервирован) |
| `W0005` | скрытая переменная |
| `W0006` | неиспользуемый параметр |
| `W0007` | пустой блок (зарезервирован) |
| `W0008` | лишнее приведение (зарезервирован) |
| `W0009` | возможный доступ к null (зарезервирован) |
| `W0010` | ненужное преобразование типа (зарезервирован) |
| `W0011` | непроверяемое приведение: `e as D`, где проверка при выполнении не может проверить аргументы типа у D (`o as List[String]`) или переменную типа D (`o as T`). Предупреждения нет для приведения к супертипу, для аргументов, которые все `Object`, и для приведения к подтипу, аргументы которого следуют из источника (`ls as ArrayList[String]`) |
| `W0012` | null присвоен типу, не допускающему null |
| `W0013` | подозрительный синтаксис интерполяции строк |
| `W0014` | инструкции верхнего уровня пропущены, потому что определён main |
| `W0015` | упакованное платформенное значение неявно преобразуется в примитив, не допускающий null |
| `W0016` | аннотация `@TailRecursive` есть, но метод или его группу взаимной рекурсии оптимизировать не удалось |
| `W0017` | файл `META-INF/onion/effect-table.txt` в jar библиотеки повреждён и пропущен целиком (называются jar и строка) |
| `W0018` | таблица эффектов в jar библиотеки называет классы, которых в этом jar нет; эти строки пропущены |
| `W0019` | результат неизменяемого метода-построителя (`Http.Request.header`, ...) отброшен как инструкция, поэтому вызов ничего не делает. То же относится к изменённой копии `String`, `List`, значения из `java.time` или `BigDecimal`: `xs.sort()` и `s.trim()` оставляют `xs` и `s` прежними |
| `W0020` | имя и число параметров метода `extension` совпадают с существующим членом (своим или унаследованным); существующий член всегда побеждает, поэтому метод расширения никогда не вызывается |
| `W0021` | метод может нарушить `history`: решатель нашёл контрпример (это предупреждение, потому что он может опираться на целочисленное переполнение, до которого программа никогда не доходит) |
| `W0022` | контракт Shape не проверен: для типа его значений нельзя взять пробные значения |
| `W0023` | сборка не выполнила предикат контракта: его эффекты выходят за пределы `mutate` (он печатает, выполняет ввод-вывод или вызывает что-то `unknown`), или он не закончил за 10 секунд. Также `Shape`, проверка которого туда и обратно (`E0114`) выполнила бы код с таким эффектом или не закончилась вовремя |
| `W0024` | метод пишет в поле, названное в `history`, и ни одна проверка не решила, сохраняется ли history: поле не `Int`, решатель не моделирует тело метода, запись стоит в лямбде, для доказательства нужен `invariant` класса (при компиляции ни один ещё не доказан, поэтому конструктор мог бы его нарушить) или history не имеет вида `x >= old(x)`, `x <= old(x)`, `x == old(x)`. Там history ничем не гарантировано |
| `W0025` | переопределение может нарушить унаследованный контракт: решатель нашёл контрпример (это предупреждение, потому что он может опираться на целочисленное переполнение, до которого программа никогда не доходит) |
| `W0026` | `--contracts runtime` не обеспечивает предложение контракта при выполнении, и названа причина (это предупреждение, чтобы предложение без охраны не прошло молча) |
| `W0027` | контракт метода принят без проверки (`@Trusted`): его тело не проверяется, а вызывающие на него полагаются; перечисляется каждое использование |
| `W0028` | метод может нарушить свой `ensures`: решатель нашёл значения, при которых тело заканчивается с ложным предложением |
| `W0030` | метод без `override` отличается от унаследованного конкретного метода только знаком `?` или упаковкой (`dec(k: Int?)` рядом с `Base.dec(k: Int)` или наоборот). Это отдельная перегрузка, и вызов через базовый тип выполняет базовый метод. Переопределение использует в точности типы параметров базового метода: добавьте `override` с ними (`override def dec(k: Int)`) или переименуйте метод, чтобы он остался отдельным |
| `W0031` | импорт со звёздочкой (`import { totally.nonexistent.pkg.* }`) называет пакет, классов которого нет ни в JDK, ни в classpath, ни в исходниках. Проверьте написание или добавьте jar в classpath. |
| `W0032` | больше не выдаётся. Класс, читающий `val` верхнего уровня, теперь видит его значение, с какого бы файла ни начиналась программа. |
| `W0033` | тип функции записан на месте типа как `Function1[A, B]` (или `Function0[R]`, `Function2[A, B, R]`, ...). Это тот же тип, что `A -> B`, `() -> R`, `(A, B) -> R`; пишите форму со стрелкой. `onion migrate` переписывает все такие места. О полном имени `onion.Function1[...]` и об `import` не сообщается. |
| `W0034` | `split` у `String` принимает регулярное выражение, а здесь ему дан один специальный символ: `path.split(".")` не даёт ни одной части, а `split("\|")` режет между любыми двумя буквами. Чтобы разделить по самому символу, пишите `path.split(re"\.")`; это тоже даёт `List`. |

<!-- en: bf2566f419 -->
## Все коды диагностики

Разделы выше объясняют на примерах коды, которые вы встретите скорее всего. Эта таблица перечисляет все коды `E` и `I`, поэтому в ней всегда можно найти код из журнала сборки. Коды `W` смотрите в разделе [Предупреждения](#warnings).

| Код | Значение |
|------|---------|
| `I0000` | внутренняя ошибка компилятора: ошибка в компиляторе, а не в вашей программе |
| `E0000` | ожидался тип …, но использован тип … |
| `E0001` | оператор … нельзя применить к типу … |
| `E0002` | переменная не найдена |
| `E0003` | класс не найден |
| `E0004` | поле ….… не найдено |
| `E0005` | подходящий метод ….…(…) не найден |
| `E0006` | неоднозначный метод |
| `E0007` | локальная переменная … определена дважды |
| `E0008` | класс … определён дважды |
| `E0009` | поле ….… определено дважды |
| `E0010` | метод ….…(…) определён дважды |
| `E0011` | глобальная переменная … определена дважды |
| `E0012` | функция …(…) определена дважды |
| `E0013` | метод ….…(…) недоступен из класса … |
| `E0014` | поле ….… недоступно из класса … |
| `E0015` | класс … недоступен из класса … |
| `E0016` | отношения наследования с участием … образуют цикл |
| `E0018` | у класса … недопустимое наследование: … |
| `E0019` | нельзя вызвать метод ….… |
| `E0020` | этот метод не может вернуть значение |
| `E0021` | подходящий конструктор …(…) не найден |
| `E0022` | неоднозначный конструктор |
| `E0023` | нужен интерфейс, но использован тип … |
| `E0025` | конструктор …(…) определён дважды |
| `E0026` | сгенерированный метод ….…(…) определён дважды |
| `E0027` | упаковка типа … невозможна |
| `E0028` | нужна цель для присваивания |
| `E0029` | параметр типа … определён дважды |
| `E0030` | тип … не принимает аргументов типа |
| `E0031` | тип … ожидает аргументов типа: …, но получил: … |
| `E0032` | аргумент типа … должен быть ссылочным типом |
| `E0033` | метод ….… не принимает аргументов типа |
| `E0034` | метод ….… ожидает аргументов типа: …, но получил: … |
| `E0035` | конфликт сигнатур JVM после стирания: ….…… |
| `E0036` | нельзя присвоить значение val … |
| `E0037` | класс … должен реализовать абстрактный метод …(…) или быть объявлен abstract |
| `E0038` | нельзя создать экземпляр абстрактного класса … |
| `E0039` | метод …(…) не может переопределить метод final из … |
| `E0040` | нельзя вызвать метод … у примитивного типа … |
| `E0041` | тип … — недопустимая цель вызова |
| `E0042` | неполный match |
| `E0043` | неизвестное имя параметра: … |
| `E0044` | повторный аргумент: … |
| `E0045` | позиционный аргумент не разрешён после именованного |
| `E0046` | неверное число имён в шаблоне разбора на части |
| `E0047` | … не является записью или не существует |
| `E0048` | break разрешён только внутри цикла |
| `E0049` | continue разрешён только внутри цикла |
| `E0050` | в статическом контексте нет текущего экземпляра |
| `E0051` | методу … нужен тип возврата |
| `E0052` | у параметра … лямбды нужно указать тип |
| `E0053` | циклический псевдоним типа: … |
| `E0054` | повторный псевдоним типа: … |
| `E0055` | функции … нужно тело |
| `E0057` | значение параметра типа … может быть null; напрямую обращаться к нему нельзя |
| `E0058` | ни один объемлющий цикл не определяет метку … |
| `E0059` | недопустимый литерал регулярного выражения: … |
| `E0060` | групп захвата в шаблоне: …, а имён указано: … |
| `E0061` | у компонента … тип …, который нельзя получить из предложения `…` |
| `E0062` | у компонента … тип …, который derive! не умеет сериализовать |
| `E0063` | неизвестный маркер derive!: `…` |
| `E0066` | «сырой» тип … запрещён; укажите аргументы типа (напр. |
| `E0067` | метод … может дойти до конца тела, не вернув … |
| `E0068` | метод …(…) помечен override, но не переопределяет метод базового класса или интерфейса у … |
| `E0069` | локальный val … нужно инициализировать при объявлении |
| `E0070` | значение типа … может быть null; напрямую обращаться к нему нельзя |
| `E0071` | … — переменная, а не тип |
| `E0072` | у абстрактного метода … не может быть тела (оно было бы молча пропущено) |
| `E0073` | foreach не может перебрать Map (…) напрямую |
| `E0076` | неизвестный формат shape: `…` |
| `E0077` | tool `…` выполняет здесь `…` (вызов …), но не объявляет этого |
| `E0078` | tool `…` объявляет право `…`, но ничто в его теле не может им воспользоваться |
| `E0079` | у tool `…` недопустимое право `…`: … |
| `E0081` | параметр tool нельзя преобразовать из командной строки |
| `E0082` | повторное имя tool: `…` |
| `E0083` | это предложение catch для … недостижимо: более раннее для … уже его обрабатывает |
| `E0084` | повторный метод расширения …(…) для … |
| `E0085` | у статического метода … должно быть тело |
| `E0086` | повторный компонент записи … в … |
| `E0087` | у класса … есть первичный конструктор, поэтому каждый `def this` должен делегировать ему |
| `E0088` | делегирование конструкторов в … никогда не доходит до того, который вызывает суперкласс |
| `E0089` | запись или enum не может объявить `def this`: у … уже есть канонический конструктор |
| `E0090` | `this` использован в аргументах делегирования конструктора, когда объекта … ещё нет |
| `E0091` | … — класс, а не переменная |
| `E0092` | нельзя создать экземпляр примитивного типа … через `new` |
| `E0093` | параметры `…` и `…` у `…` отвечали бы на одну и ту же опцию `--…` |
| `E0094` | у параметра `…` метода `main` тип …, который нельзя прочитать из аргумента |
| `E0095` | у `main` есть параметр String[] или List `…` в неподдерживаемой позиции |
| `E0096` | абстрактный метод … не может быть приватным |
| `E0097` | экземпляр … уже определён (не более одного на пару (trait, тип)) |
| `E0098` | enum … смешивает общие параметры и варианты `case` |
| `E0099` | у enum … не может быть параметров типа |
| `E0100` | этот `case` соединяет через `,` несколько шаблонов типа, разбора на части, регулярного выражения или имени |
| `E0101` | параметров у этой лямбды: …, а ожидаемый тип функции … принимает: … |
| `E0102` | блок extension для … уже есть (соберите методы одного типа в один блок) |
| `E0103` | `foreach (a, b) in ...` перебирает элементы Map или разбирает на части записи, элементы Map, списки и массивы, а это … |
| `E0104` | …(): … не может переопределить ….…(): … (если один из типов возврата примитивный, оба должны совпадать) |
| `E0105` | предложение `…` — это контракт, а контракты выключены (компилируйте с `--contracts check`) |
| `E0106` | этот контракт вызывает …, а это … (контракт не может выполнять ввод-вывод или писать в память) |
| `E0107` | `old(...)` разрешён только в `ensures` или `history` |
| `E0108` | этот `history` не предпорядок: … не является рефлексивным и транзитивным одновременно |
| `E0109` | эта запись может нарушить history … у … |
| `E0110` | `invariant` или `history` называет поле с изменяемым объектом, или такое поле записывается через другой объект |
| `E0111` | класс с `invariant` или `history` расширяет класс Java |
| `E0112` | этот метод нарушает history … при запуске из … |
| `E0113` | замкнутый предикат … при выполнении сборкой равен … |
| `E0114` | Shape … нарушает свой контракт пути туда и обратно |
| `E0115` | `super.…(...)` вызывает абстрактный метод у … |
| `E0116` | класс … наследует …(…) по умолчанию от каждого из …, и ни один не переопределяет остальные |
| `E0117` | `self` упразднён; пишите `this` |
| `E0118` | правая часть `<-` (или инструкция) в блоке do должна быть значением монады, а это … |
| `E0119` | для `sum` нужен экземпляр `Numeric` для типа элементов: подходят Int, Long, Double, Float, BigInteger и BigDecimal; для других пишите `xs.sumBy { x -> x.doubleValue() }` |
| `E0120` | аннотация …: неизвестная цель, неизвестное значение retention либо недопустимый тип компонента или значение по умолчанию |
| `E0121` | у enum … есть варианты `case`, поэтому его тело может объявлять только методы |
| `E0122` | у enum … может быть только shape json |
| `E0123` | здесь ожидалось …, а это …. Форма такая: … |
| `E0124` | … не импортирован; добавьте `import syntax { … }` |
| `E0125` | такого синтаксиса для импорта нет, или … может быть и …, и … |
| `E0126` | определение синтаксиса: образец или шаблон не может работать |
| `E0127` | сообщение, которое определение синтаксиса даёт через `error("...")` |
| `E0128` | метод …(…) у … реализует метод интерфейса …, поэтому должен быть публичным |
| `E0129` | этот `match` использован как значение, поэтому ему нужен `case _ =>` |
| `E0130` | поле … остаётся без значения |
| `E0131` | «…» не является длительностью |

<!-- en: 73c9499ed9 -->
## См. также

- [Спецификация языка](specification.md)
- [Стандартная библиотека](stdlib.md)
