<!-- en: 1f23c807b4 -->
# Переход на 1.0

Onion приводит в порядок синтаксис и библиотеку до версии 1.0, пока сломать несколько программ ещё недорого. На этой странице перечислены все такие изменения и то, что писать вместо старого.

После 1.0 Onion держит обещание: программа, которая компилируется в 1.x, будет компилироваться и значить то же самое в следующих версиях 1.x.

<!-- en: bb325f2331 -->
## Как обновиться

1. Запустите `onion migrate src/ tests/`. Команда внесёт правки из [первой таблицы](#what-onion-migrate-rewrites).
2. Скомпилируйте код. Большинство остальных изменений — это ошибки, которые говорят, что написать. Таблицы ниже перечисляют их по темам.
3. Прочитайте [Изменения без ошибки](#changes-without-an-error). На них компилятор не указывает.
4. Перекомпилируйте старые файлы классов. Файл, который вызывает удалённый или изменённый метод библиотеки, завершится ошибкой при выполнении.

<!-- en: d3f715da7d -->
## Что переписывает `onion migrate`

| Раньше | Теперь |
|---|---|
| `select x { case 1, 2: a; else: b }` | `x match { case 1 \| 2 => a; case _ => b }` |
| `case s is String:` | `case s: String =>` |
| `case n when n > 0:` | `case n if n > 0 =>` |
| `case limit:` при сравнении с переменной | `` case `limit` => `` |
| `do[Option] { a <- f(); ret a }` | `do[Option] { a <- f(); yield a }` |
| `self.name` | `this.name` |
| `law same(p: Pt) { e }` | `static def same(p: Pt): Boolean ensures result = e` |
| `example { e }` | `static def example1(): Boolean ensures result = e` |
| `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)`, где конец не включается |

- Команда переписывает и код внутри `#{...}`, а комментарии и обычный текст не трогает.
- Место, о котором она не может судить, остаётся как было, и команда называет строку.
- `yield` теперь зарезервированное слово. Метод Java вызывайте как ``Thread::`yield`()``.
- Вручную: `--law-seed` и `--law-samples` теперь называются `--contract-seed` и `--contract-samples`, а `--no-check-laws` — это `--contracts off`.

<!-- en: ab70ec31e2 -->
## Числа

| Раньше | Теперь | Пишите |
|---|---|---|
| `1 - 2147483648` | вне диапазона; раньше значение переполнялось | `1 - 2147483648L` |
| `-2147483648 as Long` | вне диапазона, так как `as` связывает сильнее, чем `-` | `-2147483648L` |
| `val m: Byte = 255B` | вне диапазона | `0b11111111B` |
| `val p: Short = 40000S` | вне диапазона | `val p: Int = 40000` |
| `val n: Byte = -b`, где `b` — это `Byte` | E0000: `-b` — это `Int` | `(-b) as Byte` |

<!-- en: 227b1d3810 -->
## Null

| Раньше | Теперь | Пишите |
|---|---|---|
| `xs.add(null)`, где `xs: List[Int]` | E0000 | тип `List[Int?]` |
| `["a", null][0].length()` | E0070: список имеет тип `List[String?]` | `?.length()` |
| `total([1, null])`, где `total(xs: List[Int])` | E0005 | `total(xs: List[Int?])` |
| `val n: String = names.find { ... }` | E0070 | `names.find { ... } ?: "nobody"` |
| `val n: Int = xs.reduce { a, b -> a + b }` | E0070 | `xs.reduce(0) { a, b -> a + b }` |
| `val n: Int = Json::getInt(obj, "n")` | E0070 | `Json::getIntOr(obj, "n", 0)` |
| `req.header("X").trim()` | E0070 | `req.header("X")?.trim()` |
| `db.queryOne(sql).size()` | E0070 | `db.queryOne(sql)?.size() ?: 0` |
| `var name: String`, которому ни один конструктор не даёт значения | E0130 | `var name: String = ""` или `String?` |

- `first`, `last`, `head`, `maxBy` и `minBy` у списка тоже могут дать null. Если значение точно есть, пишите `xs[0]` или добавьте `!!`.
- `db.queryValue` имеет тип `Object?`. Другие такие вызовы перечислены в [руководстве по безопасности null](../guide/null-safety.md#library-calls-that-can-return-null).

<!-- en: 3ffd2a33cc -->
## Типы, которые определяются точнее

| Раньше | Теперь | Пишите |
|---|---|---|
| `val adj = [[1, 2], []]`, затем `adj.add("x")` | E0005: a `List[List[Int]]` | `val adj: List[Object] = ...` |
| `val xs = [new Circle(1), new Square(2)]`, используется как `List[Object]` | E0000: a `List[Shape]` | `val xs: List[Object] = ...` |
| `val xs = [[1], ["a"]]`, используется как `List[Object]` | E0000: a `List[List[Object]]` | `val xs: List[Object] = ...` |
| `var xs = (1..3).map { ... }`, затем `TreeSet` в `xs` | E0000: a `List[Int]` | `var xs: Iterable[Int] = ...` |
| `val c: Option[Int] = if b { some } else { other }`, где `other` имеет тип `Option[String]` | E0000 на этой ветви | один тип в обеих ветвях |
| `val r: P[Object, Int] = p.copy(y = 3)`, где `p: P[String, Int]` | E0000 | `new P[Object, Int](p.x(), 3)` |
| `t = u` в обобщённом классе, где `t: T` и `u: U` | E0000 | `t = (u as T)`, если это действительно `T` |
| `get().toString()` в `class Mid[U] extends Box[U]` | E0057: `U` может быть null | `get()?.toString()` |
| `val l = [t.due()]` после `if t.due() != null`, используется как `List[String?]` | E0000: a `List[String]` | `val l: List[String?] = ...` |
| `val l = [k]` в `case k =>` после `case null =>`, используется как `List[Int?]` | E0000: a `List[Int]` | `val l: List[Int?] = ...` |
| `w match { case W(s: String) => 5 }`, если в `W` бывают и другие значения | E0129, а для запечатанного типа E0042 | вариант для остального или `case _ =>` |

<!-- en: e365a04b9a -->
## Классы, записи и перечисления

| Раньше | Теперь | Пишите |
|---|---|---|
| `override def dec(k: Int?)` поверх `dec(k: Int)` | E0068 | те же типы параметров, что в базовом классе |
| `def n(x: Int)` для абстрактного `n(x: JInteger)` | E0037 | `def n(x: JInteger)` |
| `abstract def f(n: Int = "x")` | E0000: значение по умолчанию проверяется | значение по умолчанию правильного типа |
| `new A(9)` или `a.f(b = 3, a = 7)` для члена с доступом `protected` | E0013, как и при передаче всех аргументов | член в разделе `public:` |
| `record R(hashCode: Long)`, а также `toString` и `getClass` | E0010 | другое имя |
| `def toString(): String?` в записи | E0000, а для `Int` — E0104 | `def toString(): String` |
| `val unit: Int = 1` в перечислении с вариантами `case` | E0121; раньше это отбрасывалось | `static def unit(): Int = 1` |
| два `instance Show[Int]` в одной программе, в любых модулях | E0097 | только один из них |
| `internal def helper()` на верхнем уровне при вызове из другого модуля | E0005 или E0013 | без `internal` |

<!-- en: 797ea3ae40 -->
## Вызовы, которые подходят нескольким методам

Вызов теперь может дать E0006, потому что, как в Java, учитывается больше перегрузок. Укажите, какая вам нужна.

| Раньше | Теперь | Пишите |
|---|---|---|
| `g("a")`, когда есть `g(c: CharSequence)` и `g[T](c: Comparable[T])` | E0006 | `g("a" as CharSequence)` |
| `f(1)`, когда есть `f(n: Long)` и два `f(n: Int, ...)` со значениями по умолчанию | E0006 | `f(1L)` |
| `f(x = 1)`, когда есть `f(x: Int)` и `f(x: Int, y: Int = 2)` | E0006 | `f(x = 1, y = 2)` |
| `"a".k { "v" }`, когда есть перегрузки для `Supplier` и для `Callable` | E0006 | значение с типом: `val s: Supplier[String] = ...` |
| `b(arg0 = 1, arg1 = 2)` | E0043 | настоящие имена параметров |
| `val n: List[String[]] = JList::of(sa)`, где `sa: String[]` | E0000 | `JList::of[String[]](sa)` |

<!-- en: 9d2b5f94a1 -->
## Контракты и инструменты

| Раньше | Теперь | Пишите |
|---|---|---|
| `c.t = 5`, когда `invariant` или `history` его класса упоминает `t` | E0110 | метод или конструктор этого класса |
| `old(n)` внутри лямбды в `ensures` или `history` | E0107 | `((o: Int) -> n >= o).call(old(n))` |
| `tool`, вызываемый код которого имеет эффект, не указанный в `requires` | E0077 | право, которое называет ошибка |
| `tool`, где указано право, которым никто не пользуется | E0078 | `requires` без него |

`tool` теперь учитывает также переопределяющие методы, статические инициализаторы и `close()` в `try (val r = ...)`.

<!-- en: 26d9fd6afe -->
## Библиотека

| Раньше | Теперь |
|---|---|
| `Colls::map(xs, f)`, `Iterables::map(xs, f)` | `xs.map(f)` |
| `Maps::filter(m, f)`, `Sets::union(a, b)` | `m.filter(f)`, `a.union(b)` |
| `Colls::listOf(1, 2)`, `Iterables::listOf(1, 2)` | `[1, 2]` |
| `Colls::mapOf(Colls::entry("a", 1))` | `["a": 1]` |
| `Colls::setOf(1, 2)`, `Sets::of(1, 2)` | `[1, 2].toSet` |
| `Colls::emptyList()`, `Iterables::newList(n)` | `[]` |
| `Colls::emptyMap()`, `Maps::newMap()` | `[:]` |
| `Colls::entry(k, v)` | `Map::entry(k, v)` |
| `Colls::range(0, 5)`, `Colls::rangeWithStep(0, 10, 2)` | `0..<5`, `(0..<10).step(2)` |
| `Iterables::sort(xs, comparator)` | `xs.sortedBy { x -> key }` |
| `foreach p: List[Object] in xs.zip(ys)` | `foreach (x, y) in xs.zip(ys)` |
| `pair[0]`, `pair[1]` из `zip` | `pair.first()`, `pair.second()` |
| `Stats::sumInt(xs)`, `Stats::sumLong(xs)` | `Stats::sum(xs)` |
| `xs.sum()` в роли `Double` | `(xs.sum() as Double)` |
| `sum` для `List[Short]` или `List[Number]` (E0119) | `xs.sumBy { x -> x.doubleValue() }` |
| `val h: Map[String, Object] = req.headers()` | `val h: Map[String, String] = req.headers()` |

- `Colls`, `Iterables`, `Maps` и `Sets` больше нет: упоминание любого из них даёт E0003. Вызов метода на `null` выбрасывает исключение, а эти классы читали его как пустую коллекцию.
- **Из Java:** читайте `Http.Response` через `status()`, `body()` и `headers()`; его поля закрыты. `Result.Ok` и другие записи библиотеки — обычные классы, поэтому вместо шаблона записи используйте `value()`.

<!-- en: 85d398deea -->
## Изменения без ошибки

Эти программы по-прежнему компилируются, но могут работать иначе. Поищите их в своём коде.

| Программа | Раньше | Теперь | Чтобы получить прежний результат |
|---|---|---|---|
| `0x1B`: `B` — шестнадцатеричная цифра | 1 | 27 | `1B` |
| `[1, 2].sumBy { x -> x } / 2` | 1.5 | 1, так как делятся целые числа | `[1, 2].averageBy { x -> x }` |
| `Strings::split("a,b,", ",").size` | 2 | 3: пустой конец сохраняется | `Regex::split(s, ",", 0)`, а для строк текста `Strings::lines(s)` |
| `xs.take(2)`, `xs.map(f)` и подобные | иногда неизменяемый список или сам `xs` | всегда новый список, который можно менять | `java.util.Collections::unmodifiableList(...)` |
| `foreach p: Object in xs.zip(ys)`, затем `p as List` | список | `ClassCastException` | `p as Pair` |
| `f("a")`, когда есть `f(o: Object)` и `f[T](c: Comparable[T])` | первый | второй | `f("a" as Object)` |
| `pick()` выше `pick()` и `pick(n: Int = 1)` | первый | второй, как и при вызове ниже | другое имя для одного из них |
| `JList::of(sa).size()`, когда в `sa: String[]` три строки | 1 | 3 | `JList::of[String[]](sa)` |
| `def dec(k: Int?)` рядом с унаследованным `dec(k: Int)` | переопределение | перегрузка (W0030) | `override def dec(k: Int)` |
| `val m: Int = n` в `class C(n: Int) extends P(n + 1)`, где у `P` есть поле `n` | поле | параметр | `this.n` |
| локальная функция, вызывающая следующую локальную с именем внешней функции | внешняя | локальная | другое имя для локальной |
| `Server` после `import { geo.* }`, где в модуле `geo` есть `Server` | `onion.Server` | `geo.Server` | `import { onion.Server }` |
| `def main(path: String): Int { return 1 }` | код завершения 0 | код завершения 1 | `void` как тип результата |
| `name = "Alice"` в файле `config` | кавычки остаются | `Alice` | `name = "\"Alice\""` |
| документ `json`, `yaml` или `config` без ключа, у компонента которого есть значение по умолчанию | дефект или `null` | значение по умолчанию | компонент без значения по умолчанию |
| `opts.intOption("count", 3)` для `--count abc` | 3 | `IllegalArgumentException` | `catch`, который даёт 3 |
| блок `db.transaction`, который возвращает `Result.Err` | его изменения остаются | они откатываются | изменения вне транзакции |
| тело запроса больше 10 MiB, отправленное в `Server` | читается | отклоняется с 413 | `server.maxBodySize(...)` |
| `:id` в пути, переданном в `server.handle` | только сам себя | любой сегмент | путь без `:` |
