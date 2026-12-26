<!-- en: a8d8d8ed39 -->
# Безопасность null

В Onion есть средства защиты от null, вдохновлённые Kotlin: они помогают избежать `NullPointerException` ещё при компиляции.

<!-- en: 13e59bea01 -->
## Типы, допускающие null

По умолчанию типы в Onion не могут содержать `null`. Чтобы разрешить `null`, добавьте суффикс `?`:

```onion
// Non-nullable: not meant to hold null
val name: String = "Alice"
// val name: String = null  // W0012 warning — see "Null Literal Checking" below

// Nullable: can be null
val maybeName: String? = null  // OK
val anotherName: String? = "Bob"  // Also OK
```

Присваивание литерала `null` типу, не допускающему null, — это **предупреждение**, а не ошибка. Так `null` остаётся доступным там, где это обычный код JVM, например `val anything: Object = null`. Причины такого выбора и способ превратить предупреждение в ошибку в своей сборке описаны в разделе [Проверка литерала null](#null-literal-checking-w0012).

<!-- en: c8678c83ac -->
### Совместимость типов

- Из `T` в `T?` — разрешено (расширение)
- Из `T?` в `T` — **не** разрешено (нужна явная обработка)

```onion
val s: String = "hello"
val nullable: String? = s  // OK: String → String?

val maybeS: String? = "world"
// val nonNull: String = maybeS  // Compile error: String? → String
```

<!-- en: 9b752e24eb -->
## Оператор безопасного вызова (`?.`)

Оператор безопасного вызова позволяет без риска обращаться к методам и свойствам значения, которое может быть null. Если цель равна `null`, всё выражение возвращает `null`, а не выбрасывает исключение.

<!-- en: 71bac31eb8 -->
### Простое использование

```onion
val s: String? = null
val upper: Object? = s?.toUpperCase()  // Returns null, no exception!

val s2: String? = "hello"
val upper2: Object? = s2?.toUpperCase()  // Returns "HELLO"
```

<!-- en: 80bcb9f4c4 -->
### Вызовы методов с аргументами

```onion
val s: String? = "hello world"
val sub: Object? = s?.substring(0, 5)  // Returns "hello"

val nullS: String? = null
val nullSub: Object? = nullS?.substring(0, 5)  // Returns null
```

<!-- en: 6b8bf7b61a -->
### Безопасный вызов для типов, не допускающих null

`?.` можно применять и к типам, не допускающим null (хотя пользы от этого меньше: `null` там быть не может):

```onion
val s: String = "hello"
val upper: Object? = s?.toUpperCase()  // Works, returns "HELLO"
```

<!-- en: 1923018995 -->
## Сочетание с оператором Элвиса (`?:`)

Безопасный вызов хорошо сочетается с оператором Элвиса, который задаёт значения по умолчанию:

```onion
val name: String? = null

// If name is null, use "unknown"
val displayName: String = name ?: "unknown"

// Chain safe call with Elvis
val s: String? = null
val upper: String = s?.toUpperCase() ?: "DEFAULT"  // Returns "DEFAULT"

val s2: String? = "hello"
val upper2: String = s2?.toUpperCase() ?: "DEFAULT"  // Returns "HELLO"
```

<!-- en: e455a1c483 -->
### Оператор Элвиса и примитивные типы, допускающие null

Оператор Элвиса работает и с *примитивными* типами, допускающими null. Результат — распакованное примитивное значение, поэтому его можно сразу присвоить обычному `Int`, `Long`, `Double` и т. д.:

```onion
val n: Int? = null
val v: Int = n ?: -1        // -1

val m: Int? = 42
val w: Int = m ?: -1        // 42
```

Он естественно сочетается с безопасным вызовом метода, возвращающего примитив: вызов даёт упакованный `Integer?`, а `?:` подставляет запасное примитивное значение, если получатель равен `null`:

```onion
val s: String? = null
val len: Int = s?.length() ?: -1    // -1 (s is null)

val s2: String? = "hello"
val len2: Int = s2?.length() ?: -1  // 5
```

<!-- en: a7cf810943 -->
### Запасное значение другого типа

Для значения и запасного варианта выбирается их общий тип:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

val circles: Map[String, Circle] = [:]
val shape: Shape = circles["a"] ?: new Square(2)

val found: Option[Circle] = Option::none()
val other: Shape = found.getOrElse(new Square(2))
```

- `orElse`, `orElseGet`, `recover` и `recoverWith` делают то же самое для `Option`, `Result`, `Outcome` и `Future`.
- Пустой литерал принимает тип значения: `m[key] ?: []` для `Map[String, List[Int]]` — это `List[Int]`.
- Два типа, у которых общий только `Object`, — ошибка: E0001 для `?:`, E0005 для метода.

<!-- en: 68d181a7ae -->
### Оператор Элвиса с управляющим выражением справа

Справа от `?:` может стоять любое выражение, в том числе управляющее, например `throw` или `return`. Поэтому с `?:` удобно кратко сообщить об ошибке или рано выйти, если значения нет:

```onion
def firstName(s: String?): String {
  // If s is null, throw instead of producing a value
  val name: String = s ?: throw new RuntimeException("nil")
  return name
}

def lenOrDefault(s: String?, default: Int): Int {
  // If s is null, return early from the method
  val v: String = s ?: return default
  return v.length()
}
```

В цикле `continue` пропускает отсутствующее значение, а `break` завершает цикл:

```onion
def total(prices: List[Int?]): Int {
  var sum = 0
  foreach p in prices {
    val price = p ?: continue
    sum += price
  }
  return sum
}
```

<!-- en: 52352b7af3 -->
## Проверка на null с помощью `if`

Проверить на `null` можно обычным оператором `if`:

```onion
val name: String? = getUserName()

if name != null {
  // Inside this block, we know name is not null
  println("Hello, " + name)
} else {
  println("Hello, guest")
}
```

<!-- en: b2942c4ee0 -->
### Отрицание условия

`!(cond)` меняет ветвь, в которой тип уточняется; это удобно для раннего выхода:

```onion
def f(s: String?): String {
  if !(s != null) {
    return "nil"
  } else {
    return "n" + s.length()   // s narrowed to String here
  }
}

if !(o is String) { return "not a string" }
```

<!-- en: 6b01bf0b7b -->
### Умное приведение полей, допускающих null

Проверка на null уточняет тип не только локальных переменных, но и неизменяемых (`val`) полей, допускающих null. Внутри блока `if field != null { ... }` поле `val` типа `T?` считается `T`, и его методы можно вызывать напрямую:

```onion
class Person {
  val name: String?
public:
  def this(name: String?) { this.name = name }
  def nameLength(): Int {
    if name != null {
      return name.length()   // name narrowed to String here
    } else {
      return -1
    }
  }
}

println(new Person("Alice").nameLength())  // 5
println(new Person(null).nameLength())     // -1
```

Тип изменяемого поля (`var`) **не** уточняется, потому что его значение может измениться между проверкой и использованием (попытка даёт E0041). Сначала скопируйте его в локальный `val` — тип локальных переменных уточняется всегда:

```onion
class Counter {
  var label: String?
public:
  def this(label: String?) { this.label = label }
  def show(): Int {
    val l = label            // snapshot into a local val
    if l != null {
      return l.length()      // l narrowed to String
    } else {
      return -1
    }
  }
}

println(new Counter("hi").show())   // 2
println(new Counter(null).show())   // -1
```

Тип изменяемой (`var`) **локальной переменной** тоже уточняется, если между проверкой и использованием ей ничего не присваивают. Поэтому `var`, которому значение присвоено один раз или меняется только в другом месте, уточняется там, где это важно:

```onion
def firstNonEmpty(lines: List[String]): String {
  var found: String? = null
  foreach line: String in lines {
    if found == null && line.length() > 0 {
      found = line
    }
  }
  if found != null {
    return found            // found (a var) narrowed to String here
  }
  return "(none)"
}
```

В проверенной ветви уточнение действует, пока переменной не присвоят новое значение. Оператор, который может это сделать (вложенный `if`, цикл), прекращает уточнение для всего, что следует дальше:

```onion
var shortest: String? = null
foreach s: String in words {
  if shortest == null {
    shortest = s
  } else {
    if shortest.length() > s.length() { shortest = s }   // narrowed in the condition
    // shortest is String? again here: the `if` above may have reassigned it
  }
}
```

Это относится и к привычному циклу чтения `while (line = next()) != null { ... }`, где тип `line` уточнён в начале тела. Присваивание *после* использования уточнение не отменяет, но `var`, захваченный замыканием, внутри него по-прежнему может быть null: замыкание может выполниться уже после изменения переменной.

<!-- en: 8944988a39 -->
### Проверка значения внутри другого значения

Проверка действует и для компонента записи, и для поля `val`, если путь к ним идёт через значения, которые не могут измениться:

```onion
record Address(city: String?)
record User(name: String, address: Address?)

def label(u: User): String {
  if u.address()?.city() != null {
    return u.address().city().toUpperCase()   // neither is null here
  }
  return "unknown"
}

println(label(new User("Ann", new Address("Oslo"))))   // OSLO
println(label(new User("Bob", null)))                  // unknown
```

- `x?.a() != null` сообщает, что и `x` не null.
- `is` работает так же: после `if e.left() is Num` выражение `e.left()` — это `Num`.
- Путь начинается с локальной переменной, которой больше не присваивают, с `this` или с `val` верхнего уровня.
- `var` на этом пути или метод, написанный вами, обрывает его, потому что второе чтение может дать другое. Сохраните значение в `val` и проверяйте его.

<!-- en: 4078164b5b -->
### Где проверка на null уточняет тип

Проверка на null уточняет тип везде, где поток управления гарантирует, что значение не null, а не только в ветви `then` оператора `if`. Всё это уточняет `x`:

```onion
if x != null && x.length() > 0 { ... }   // right operand of && (x is non-null there)
val ok = x == null || x.length() == 0    // right operand of || (x is non-null when the left is false)
while x != null { x.length() }           // while body (runs only when x != null)
for var i: Int = 0; x != null; i = i + 1 { x.length() }   // for body, same reason
v match { case s if s != null => s.length() ... }        // a case body, guarded by its `if`
```

Уточнение в `while`/`for` учитывает ход выполнения, поэтому обычный цикл с продвижением указателя работает: использование *до* продвижения уточнено, а присваивание отменяет уточнение с этого места:

```onion
var cur: Node? = head
while cur != null {
  visit(cur.value)   // cur narrowed to Node here
  cur = cur.next     // advance; narrowing cleared past this point
}
```

Проверка `if x == null || cond { return }` уточняет `x` на пути, который продолжается, поэтому после такого раннего возврата `x` не null.

<!-- en: 80f3035ead -->
## Тип результата безопасного вызова

Тип результата безопасного вызова всегда допускает null (`T?`), ведь вызов вернёт `null`, если цель равна `null`:

```onion
val s: String? = "hello"

// toUpperCase() returns String, but s?.toUpperCase() returns String?
val upper: Object? = s?.toUpperCase()
```

Примитивные типы результата упаковываются (например, `Int` становится `Integer?`):

```onion
val s: String? = "hello"
val len: Object? = s?.length()  // Returns boxed Integer (5), not primitive int
```

<!-- en: b60765a699 -->
## Полный пример

```onion
class Main {
public:
  static def main(args: String[]): void {
    // Nullable type declaration
    val maybeString: String? = null
    println("maybeString is null: " + (maybeString == null))

    val definiteString: String? = "hello"
    println("definiteString is null: " + (definiteString == null))

    // Safe call returns nullable result
    val upper: Object? = definiteString?.toUpperCase()
    if upper != null {
      println("Upper: " + upper)
    }

    // Safe call on null returns null
    val nullResult: Object? = maybeString?.toUpperCase()
    if nullResult == null {
      println("nullResult is null as expected")
    }

    // Safe call with arguments
    val sub: Object? = definiteString?.substring(0, 3)
    if sub != null {
      println("Substring: " + sub)
    }
  }
}
```

Вывод:
```
maybeString is null: true
definiteString is null: false
Upper: HELLO
nullResult is null as expected
Substring: hel
```

<!-- en: 91bed560e6 -->
## Рекомендации

1. **Предпочитайте типы, не допускающие null** - Используйте `T?`, только если `null` — осмысленное значение
2. **Используйте `?.` в цепочках** - Цепочки безопасных вызовов избавляют от вложенных проверок на null
3. **Задавайте значения по умолчанию через `?:`** - Подставляйте разумные значения оператором Элвиса
4. **Проверяйте рано** - Проверяйте входные данные, которые могут быть null, на границах функций

<!-- en: 8795fd3e66 -->
## Сравнение с другими языками

| Возможность | Onion | Kotlin | Java |
|---------|-------|--------|------|
| Тип, допускающий null | `T?` | `T?` | `@Nullable T` |
| Безопасный вызов | `?.` | `?.` | N/A |
| Безопасная индексация | `?[i]` | N/A | N/A |
| Оператор Элвиса | `?:` | `?:` | N/A |
| Утверждение «не null» | `!!` | `!!` | N/A |

<!-- en: c277914bf8 -->
## Проверка литерала null (W0012)

Присваивание литерала `null` типу, не допускающему null, вызывает предупреждение:

```onion
val s: String = null     // W0012: declare as String? or avoid null
val ok: String? = null   // fine
```

Предупреждение охватывает объявления, присваивания, аргументы и возвращаемые значения. Сделать его ошибкой можно с помощью `--warn error`, а отключить — с помощью `--Wno null-to-non-nullable`.

API Java не проверяются, потому что компилятор не знает, допускают ли они null:

- Значение, которое вернул метод Java.
- Аргумент `null` метода Java: `String::format("%s", null)` и `Http::encodeUrl(null)` предупреждения не вызывают.
- Исключение — когда параметр является собственным аргументом типа получателя: `xs.add(null)` для `List[String]` вызывает предупреждение, потому что `String` там выбрали вы. Если этот аргумент типа примитивный, это ошибка (E0000), а не предупреждение: `xs.add(null)` для `List[Int]`, `f(null)` для `(Int) -> T`. `Int` никогда не бывает null; чтобы хранить `null`, запишите аргумент типа как `Int?` (`List[Int?]`).

Метод, написанный на Onion, вызывает предупреждение, даже если он скомпилирован отдельно (`tests/` проекта вызывает `src/` или используется jar библиотеки на Onion).

<!-- en: db52893ae6 -->
### Почему предупреждение, а не ошибка

О записанном здесь значении статически известно, что это `null`, поэтому обращение к нему неизбежно приведёт к `NullPointerException`, и ошибка кажется явно лучшим решением. Но это предупреждение, потому что в нескольких местах, которые охватывает та же проверка, `null` — *законное* значение:

- `val anything: Object = null` — обычный код JVM.
- Поле или локальная переменная, тип которой — переменная типа `T` без ограничения: без экземпляра там доступно только значение `null` (см. issue #283).

Вариант с ошибкой пробовали и отвергли: он сломал 23 теста в 12 наборах, и почти все они были законными случаями вроде описанных выше, а не скрытыми NPE. Если в вашем коде таких случаев нет, `--warn error` включит строгое поведение в вашей сборке, не навязывая его при взаимодействии с Java.

Если строгость нужна только там, где она важнее всего, не пишите `null` в *объявлениях* типов, не допускающих null (`val s: String = null`): именно такая запись позже оборачивается неожиданным NPE. Оставьте его для аргументов API, в документации которых сказано, что null допустим.

<!-- en: 9114c028bc -->
## `==` для типов, допускающих null, — это безопасное сравнение по значению

`==` — это **сравнение по значению** (равносильно `java.util.Objects.equals`), даже если операнд по своему типу может быть null. Два null равны, один null не равен ничему другому, а в остальных случаях операнды сравниваются через `equals`. **Предварительная проверка на null не нужна:**

```onion
def compute(): String? = null

class Test {
public:
  static def main(args: String[]): void {
    val a: String? = compute()
    if a == "expected" { println("match") } else { println("no match") }
  }
}
```

Вывод:
```
no match
```

То же верно, когда в типе нет `?`. `Map` даёт `null` для отсутствующего ключа, и метод Java тоже может вернуть его:

```onion
val ages: Map[String, Int] = ["ann": 30]
println(ages["bob"] == 30)        // false
println(ages["bob"] != 30)        // true
```

Если нужно сравнить ссылки, а не значения, используйте `===`.

<!-- en: 8ead6d8f65 -->
## Безопасная индексация (`?[]`) и утверждение «не null» (`!!`)

`xs?[i]` берёт элемент у получателя, который может быть null: если `xs` равен null, получится null, иначе — элемент (его тип расширяется до допускающего null). Работает для массивов, `List` и словарей и соединяется в цепочки с `?.`:

```onion
val xs: List[String]? = loadOrNull()
val first = xs?[0]
val rest = xs?[1..]       // a slice works the same way
val len = names?[0]?.length()
```

`expr!!` утверждает, что значение не null: статический тип теряет один уровень допустимости null, а если значение на самом деле null, в этом месте выбрасывается `NullPointerException`. Предпочитайте `?.`, `?:` или проверку на null; используйте `!!`, когда знаете больше, чем система типов:

```onion
val s: String? = definitelyThere()
println(s!!.length())
```

<!-- en: 79d0d76a16 -->
## Обобщённые типы и null

Параметры типа взаимодействуют с допустимостью null так же, как в Kotlin.

<!-- en: 0c5f5f41e0 -->
### `[T]` без ограничения включает типы, допускающие null

Параметр типа, объявленный без ограничения, принимает в качестве аргумента и `String`, и `String?`:

```onion
class Box[T] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def get(): T { return this.item }
}

val maybe: String? = null
val box = new Box[String?](maybe)   // OK: T := String?
val out: String? = box.get()
```

Поскольку `T` может оказаться типом, допускающим null, к значениям типа `T` нельзя напрямую обращаться внутри обобщённого тела (E0057):

```onion
def show(): String {
  return this.item.toString()       // E0057: item may be null
}
```

Используйте безопасный вызов, оператор Элвиса или проверку на null — те же средства, что и для `T?`:

```onion
def safe(): String? { return this.item?.toString() }
def fallback(): String { return (this.item ?: "fb").toString() }
def checked(): String {
  val it = this.item
  if it != null { return it.toString() } else { return "<null>" }
}
```

<!-- en: a44d492030 -->
### `[T extends B]` не допускает null в T

Ограничение оставляет для параметра только типы, не допускающие null: аргументы типа, допускающие null, отвергаются, а к значениям `T` в теле можно обращаться свободно:

```onion
class Sorted[T extends Comparable] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def show(): String { return this.item.toString() }  // OK
}

new Sorted[String]("ok")      // OK
new Sorted[String?](maybe)    // E0000: String? does not satisfy the bound
```

Это относится и к `[T extends Object]`: в отличие от `[T]` без ограничения, он отвергает аргументы, допускающие null.

<!-- en: 7c8dbbb534 -->
### `[T extends B?]` снова разрешает null при наличии ограничения

```onion
class Cache[T extends Comparable?] { ... }   // accepts String and String?
```

<!-- en: 9a1ed86a39 -->
### Вывод типов

При выводе аргументов типа выбираются типы, допускающие null, если этого требуют аргументы, а смешанные случаи объединяются:

```onion
static def first[T](a: T, b: T): T { return a }

first(maybe, "solid")   // T := String?  (String? + String merge)
```

Переменные типа из классов Java — это *платформенные* параметры: неизвестно, допускают ли они null, поэтому они принимают аргументы, допускающие null, и к их значениям можно обращаться (так же, как с любыми значениями Java).

<!-- en: ca7fb99e77 -->
### Распаковка значения, которое может быть null (W0015)

Распаковка null в `Int` выбрасывает исключение, поэтому выдаётся предупреждение, если только само значение или коллекцию, из которой оно прочитано, не создал Onion:

```onion
def f(n: Int): Int = n
val made = [1, 2]
val java = Arrays::asList(new Integer[2])   // holds two nulls

f(made[0])          // no warning
f(java[0])          // W0015: Java made the list
f(["a": 1]["b"])    // W0015: a lookup that finds nothing is null
```

Решите вопрос значением по умолчанию или проверкой:

```onion
f(java[0] ?: 0)
val n = java[0]
if n != null { f(n) }
```

- Предупреждение есть всегда: поиск, который отвечает null в смысле «здесь ничего нет» (`map[k]`, `Map.get`, `Deque.poll()`).
- Чтение элемента (`xs[i]`, `List.get`, `Iterator.next`, `Map.Entry.getValue`) зависит от коллекции. Указание типа этого не меняет: `val l: List[Int] = Arrays::asList(..)` остаётся списком, созданным в Java.
- Параметру, полю или результату метода с объявленным типом `List[Int]` компилятор доверяет, когда элемент читается прямо из него. Проверьте список Java, прежде чем передавать его дальше.
- Для локальной переменной достаточно проверки. Поле или `var` верхнего уровня сначала прочитайте в `val`.
- `xs.add(null)` для `List[Int]` не компилируется. Код Java, получивший этот список, всё же может положить в него null, и чтение из `xs` об этом не предупреждает.

<!-- en: f39894bfc6 -->
### Вызовы библиотеки, которые могут вернуть null

Вызов стандартной библиотеки, который отвечает null в смысле «здесь ничего нет», имеет тип, допускающий null. Использование результата без проверки даёт E0070:

```onion
def agent(req: Server.Request): String = req.header("User-Agent") ?: "unknown"

def port(config: Object): Int = Json::getInt(config, "port") ?: 8080
```

| Когда null | Вызовы |
|---|---|
| нет заголовка, параметра или пути | `header(name)` запроса к серверу или ответа, `option(name)` у `Args`, `Config::get` |
| ключа нет или в нём значение другого типа | `Json::get`, `getString`, `getInt` и другие методы чтения, `asObject`, `asArray` |
| текст не удаётся разобрать | `Json::parseOrNull`, `Yaml::parseOrNull`, `Toml::parseOrNull`, `Xml::parseOrNull` |
| больше нечего читать | `readLine()` у `Net`, `receive()` и `receiveTimeout(n)` у канала |
| значения нет | `orNull()`, `minOrNull()`, `maxOrNull()`, `asString()` и `raw()` у `Json::value` |

У `Json::parse` просто тип `Object`, хотя документ `null` разбирается в null.

<!-- en: d073f7005b -->
## Что дальше

- [Управление потоком](control-flow.md) - if, while, for, match
- [Функции](functions.md) - Определение функций и лямбды
- [Переменные и типы](variables-and-types.md) - Обзор системы типов
