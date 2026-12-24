<!-- en: fa95b38a87 -->
# Shape

**Shape** описывает соответствие между текстом и типизированным значением. Он объявляется один раз, а разбор, вывод и сообщения о неудачах берутся из этого единственного описания.

<!-- en: 18daa864af -->
## `from re"…"` или `shape`? {#from-re-or-shape}

Оба создают из регулярного выражения парсер для записи. Различаются они тем, что вы получаете при неудаче.

| Что нужно | Что писать |
|---|---|
| значение или `null`; плохие строки пропускаются | `record R(...) from re"…"` → `R::parse`, `R::parseAll` |
| причина, по которой строка не подошла, или обратный вывод через `print` | `record R(...) { shape name = re"…" }` → `R::name()` |
| несколько форматов для одной записи | несколько частей `shape` (`from` может стоять рядом с ними) |

Коротко: `from`, если важны только совпадения; `shape`, если важно и остальное.

<!-- en: a750fa35e5 -->
## `derive!(Json, Yaml)` или `shape doc = json`? {#derive-or-json-shape}

Оба превращают запись в JSON и обратно. Различаются они охватом и тем, что вы получаете при неудаче.

|  | `derive!(Json, Yaml)` | `shape doc = json` |
|---|---|---|
| Компоненты | скаляры, даты, enum, `T?` | скаляры, даты, enum, `T?`, `List`, `Map`, вложенные записи |
| Неудача | `null` | `Outcome` со всеми дефектами и путями к ним |
| Форматы | JSON и YAML | JSON; также `= yaml`, `= toml` |
| Вызов | `u.toJson()`, `User::fromJson(s)` | `Doc::doc().print(d)`, `Doc::doc().parse(s)` |
| Дополнительно | `toMap` / `fromMap` | `jsonSchema()`, законы |

- **`derive!(Json, Yaml)`:** плоская запись, нужен вызов в одну строку или нужен YAML.
- **`shape doc = json`:** в записи есть списки или вложенные записи, нужно сообщить, *почему* входные данные не подошли, или нужна JSON Schema.

<!-- en: 8a2247b95e -->
## Какую задачу это решает

Прочитать строку журнала в запись можно было всегда:

```onion
record Access(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val rows = Access::parseAll(logText)
```

Примените это к тысяче строк, из которых пять повреждены, и получите 995 результатов. Остальные пять исчезли: их никто не посчитал и о них не сообщил, и такой случай не отличить от файла, в котором всегда было лишь 995 строк. `Access::parse` для любой из них возвращает `null` — как и для строки, которая вообще не относится к журналу доступа.

<!-- en: f7052a78f6 -->
## Объявление shape

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}
```

`shape name = ...` даёт этой границе имя, поэтому у записи их может быть сколько нужно:

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
  shape tabbed = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
  shape doc    = json
}
```

`shape` — контекстное ключевое слово: его по-прежнему можно использовать как обычный идентификатор.

<!-- en: fadba0313c -->
## Чтение

`parse` возвращает `Outcome`: значение или **все** причины, по которым его нет.

```onion
val o = Access::common().parse(line)
if o.isOk() { println(o.get().path()) }
else        { println(o.describe()) }
```

Дефект знает, откуда он взялся и что ожидалось:

```onion
Access::common().parse("10.0.0.1 GET")
// ip: ... no. The whole line did not match:
//   expected "match of /(\S+) (\w+) (\S+) (\d+)/", found "10.0.0.1 GET"

Access::common().parse("10.0.0.1 GET /x 99999999999")
//   status: expected Int, found 99999999999      <- a broken field, not a non-match
```

Именно это различие нельзя выразить через `from re"..."`: в обоих случаях он возвращает `null`.

<!-- en: 01a9d23661 -->
## Чтение многих строк

```onion
val each = Access::common().eachLine(logText)

val rows    = Outcome::values(each)     // the 995 that read
val defects = Outcome::defects(each)    // the 5 that did not, with line numbers

foreach d: Defect in defects {
  println("line " + d.origin().line() + ": " + d.expected())
}
```

Если частичный результат не имеет смысла, используйте `lines()`: он работает по принципу «всё или ничего» и сообщает дефекты всех плохих строк вместе.

<!-- en: 8c2aa9eb3d -->
## Запись

Shape не только разбирает, но и выводит, и оба направления согласованы:

```onion
val s = Access::common()
s.parse(s.print(row)).get() == row     // true
```

Выводить может не каждый шаблон. У разделителя `\s+` нет единственной записи (сколько пробелов?), поэтому такой shape доступен только для чтения и сообщает об этом:

```onion
record Pt(x: Int, y: Int) {
  shape loose = re"(-?\d+)\s+(-?\d+)"
}

Pt::loose().canPrint()     // false
```

Об этом можно спросить; это не метод, которого молча не оказалось.

Некоторые shape умеют выводить, но всё же отвергают конкретное значение, если его вывод нарушил бы обратимость. `lines()` и `sepBy(separator)` соединяют тексты элементов разделителем (переводом строки или заданным текстом), чтобы при чтении настоящую границу можно было отличить от содержимого элемента. Если разделитель уже есть в тексте элемента, при соединении молча появился бы лишний ложный элемент. Вместо неверного вывода оба метода выбрасывают `IllegalArgumentException` с индексом этого элемента:

```onion
val intList: Shape[List[Int]] = intShape.sepBy(",")
intList.print(evilInts)   // throws: element at index 1 contains the separator, ...
```

У `shape name = config` такая же защита уровнем выше: строка `key = value` продолжается до конца строки, поэтому значение, в тексте которого есть перевод строки, тоже нельзя представить. `print` и `printLossless` выбрасывают исключение с именем поля, а не вставляют ложную запись.

<!-- en: a0f46e4061 -->
## Документы

Если вместо шаблона указать формат, читается структурированный документ, ключами в котором служат имена компонентов:

```onion
record Person(name: String, age: Int) {
  shape doc = json
}

Person::doc().parse("{\"age\": 30}")
//   name: expected String, found absent
```

Поддерживаются форматы `json`, `yaml`, `toml` и `config`. Неизвестное имя — ошибка компиляции (E0076).

<!-- en: d1e2b8041e -->
### Списки, вложенные записи и отсутствующие ключи

Shape `json`, `yaml` или `toml` читает структуру, а не только скаляры. Помимо скалярных типов, его компонентами могут быть:

- `List[S]` для скаляра `S`: массив JSON из таких скаляров
- `R` — запись с собственным json, yaml или toml shape: вложенный объект
- `List[R]` из таких записей: массив объектов
- перечисление с `case`, объявляющее json shape: [один из нескольких объектов](#one-of-several)
- enum без `case`: имя константы
- значение из `java.time`, `BigDecimal`, `BigInteger`, `UUID` или `URI`: [см. ниже](#dates-money-and-enums)
- `Map[String, T]` из любых этих типов: объект с произвольными ключами
- `T?` от любого из них: ключ может отсутствовать или быть `null`, и тогда компонент равен `null`

```onion
record Action(owner: String, task: String) {
  shape doc = json
}

record Summary(title: String, decisions: List[String], actions: List[Action], lead: Action?) {
  shape doc = json
public:
  static def nested(): Boolean
    ensures result
  {
    val v = new Summary("sync", ["ship"], [new Action("sato", "review")], null)
    return Summary::doc().parse(Summary::doc().print(v)).get() == v
  }
}
```

Вложенная запись читается через свой **первый** json shape в порядке объявления, а если json shape у неё нет — через первый yaml или toml shape. Запись можно объявить где угодно, и она может содержать даже саму себя (`record Node(name: String, kids: List[Node])`).

Неудачи по-прежнему накапливаются, и каждая указывает полный путь к своему месту. Плохой элемент никогда не скрывает соседей:

```onion
Summary::doc().parse("{\"title\": \"t\", \"decisions\": [\"a\", 3], \"actions\": [{\"owner\": \"o\"}, 5]}")
//   decisions[1]: expected String, found 3
//   actions[0].task: expected String, found absent
//   actions[1]: expected object, found 5
```

Shape `yaml` так же читает workflow или файл compose, shape `toml` — `Cargo.toml`, а в описании дефекта указана строка:

```onion
record Step(name: String?, uses: String?, run: String?) { shape doc = yaml }
record Job(steps: List[Step]) { shape doc = yaml }

val job = Job::doc().parse(Files::readText("job.yaml"))
job.defects().forEach { d -> println(d) }
// <input>:4: steps[1].run: expected String, found 5
```

<!-- en: 65ae96a76b -->
### Даты, деньги и enum

Этим типам не нужен собственный shape:

```onion
import {
  java.math.BigDecimal
  java.time.LocalDate
}

enum State { DRAFT, SENT, PAID }

record Invoice(number: String, due: LocalDate, state: State, amounts: Map[String, BigDecimal]) {
  shape doc = json
}

val text = """{"number": "A-1", "due": "2026-01-31", "state": "SENT", "amounts": {"JPY": 1200, "USD": 19.99}}"""
val invoice = Invoice::doc().parse(text).get()
println(invoice.due().plusDays(30L))       // 2026-03-02
println(invoice.amounts()["USD"])          // 19.99

Invoice::doc().parse(text.replace("SENT", "sent")).defects().forEach { d -> println(d) }
// <input>:1: state: expected "DRAFT" or "SENT" or "PAID", found "sent"
```

| Компонент | В документе |
|---|---|
| `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime`, `Instant` | текст ISO 8601; в TOML — собственный тип даты |
| `Duration` | `1h30m`, `2d 4h`, `1.5s`, `250ms` или текст ISO 8601, например `PT1H30M`. Записывается в ISO 8601 |
| `BigDecimal`, `BigInteger` | число, читается со всеми цифрами; текст с числом тоже читается |
| enum | точное имя константы |
| `UUID`, `URI` | текст |

<!-- en: 5c7ade45af -->
### Значения по умолчанию

Значение компонента по умолчанию используется, если его ключа нет в документе `json`, `yaml`, `toml` или `config`:

```onion
record Service(host: String, port: Int = 8080, note: String? = "none") {
  shape doc = json
}

println(Service::doc().parse("{\"host\": \"a\"}").get())
println(Service::doc().parse("{\"host\": \"a\", \"note\": null}").get())
// Service(host=a, port=8080, note=none)
// Service(host=a, port=8080, note=null)
```

- Имеющийся ключ читается как обычно. Неверное значение — это дефект, и значение по умолчанию его не заменяет.
- Явный `null` сохраняется для `T?`. Для любого другого компонента это дефект.
- Значение по умолчанию может читать предыдущий компонент: `record Span(from: Int, to: Int = from + 1)`.
- `print` записывает все компоненты. `parseLossless` и `printLossless` у `config` shape не добавляют строку для использованного значения по умолчанию. Для компонента со значением по умолчанию `config` shape не может записать `null` и выбрасывает `IllegalArgumentException`.
- Shape на регулярном выражении и `derive!` значения по умолчанию не используют.

<!-- en: c64a14effd -->
### Что читает каждый формат

Списки, отображения и вложенные записи читают только `json`, `yaml` и `toml`. Shape на регулярном выражении и `config` читают по одному значению на компонент: скаляр, дату, enum, `BigDecimal`, `UUID`:

```onion
import { java.time.Instant }

enum Level { INFO, WARN, ERROR }
record Line(at: Instant, level: Level, text: String) from re"(\S+) (\w+) (.*)"

val line = Line::parse("2026-12-24T10:00:00Z WARN disk is full")
println(line?.level())                                        // WARN
println(Line::parse("2026-12-24T10:00:00Z LOUD disk"))        // null: no such Level
```

Поскольку все shape записи читают одни и те же компоненты, это относится и к записи, где они смешаны. E0061 называет часть, которая не может прочитать компонент.

При этом shape на регулярном выражении и `config`, как и остальные, принимают `T?`: отсутствующий ключ или группа захвата, не участвовавшая в совпадении, читаются как `null`, а не как замещающее значение, которое получает отсутствующий компонент без `?` (`""` для `String`). `derive!(Json, Yaml)` тоже принимает `T?`: отсутствующий ключ или null в JSON читается как `null`, а компонент `null` записывается настоящим `null` JSON/YAML, без пропуска ключа. В обоих случаях имеющийся ключ с неверным типом приводит к неудаче всей записи.

<!-- en: c74b8c01ce -->
### Один из нескольких {#one-of-several}

Перечисление с `case` читает объект одного из нескольких видов. Какого именно, говорит ключ `type`:

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Left(number: Int)
  case Closed
}

Event::doc().parse(text) match {
  case Outcome.Ok(Renamed(title)) => println("now " + title)
  case Outcome.Ok(event) => println("something else: " + event)
  case Outcome.Bad(defects) => foreach d in defects { println(d) }
}
```

| Значение | Текст |
|---|---|
| `new Renamed("Plan")` | `{"type":"Renamed","title":"Plan"}` |
| `new Closed()` | `{"type":"Closed"}` |

- Эта часть стоит перед первым `case`.
- Неизвестный или отсутствующий `type` — это дефект в `type`, в котором перечислены варианты.
- JSON Schema — это `anyOf`, а тип TypeScript — объединение.

<!-- en: d62ad7f053 -->
### JSON Schema для структурированного вывода

Json shape может описать читаемые документы в виде JSON Schema — в той форме, которую принимает режим структурированного вывода LLM. Тогда запись становится единственным описанием ответа, и не нужно вручную писать схему и поддерживать её в согласии с записью:

```onion
Summary::doc().jsonSchema()
// {"type":"object",
//  "properties":{"title":{"type":"string"},
//                "decisions":{"type":"array","items":{"type":"string"}},
//                "actions":{"type":"array","items":{"type":"object", ... }},
//                "lead":{"anyOf":[{"type":"object", ... },{"type":"null"}]}},
//  "required":["title","decisions","actions"],
//  "additionalProperties":false}
```

Каждый объект закрыт (`additionalProperties: false`) и требует каждый компонент, который не допускает null и не имеет значения по умолчанию; компонент, допускающий null, принимает `null`. Целые числа становятся `integer`, а `Double`/`Float` — `number`. Схема — это текст JSON; `Json::parse` превращает его в словарь, который можно вставить в тело запроса.

`hasJsonSchema()` отвечает, умеет ли это shape. Умеет только json shape; `jsonSchema()` любого другого выбрасывает исключение, а не описывает документы, которые он не читает.

`describe(component, text)` добавляет компоненту `"description"` — пояснение к полю, какие бывают в схемах, написанных вручную. От него зависит качество структурированного вывода, а менять язык для этого не нужно:

```onion
val schema = Summary::doc()
  .describe("title", "a one-line summary of the decision")
  .describe("risk", "1 (low) to 5 (high)")
  .jsonSchema()
```

Метод возвращает новый shape; разбор и вывод не меняются, а вызовы можно соединять в цепочку. Он выбрасывает `UnsupportedOperationException` там, где не сработал бы `jsonSchema()`, и `IllegalArgumentException` для имени компонента, которого у shape нет.

<!-- en: 05c294239e -->
## Файлы и URL

```onion
val one  = file"person.json".read(Person::doc())
val many = file"access.log".eachLine(Access::common())
val api  = http"https://example.com/p".read(Person::doc())
```

Каждый дефект содержит путь или URL, поэтому видно, *какой* ресурс подвёл. Нечитаемый файл — тоже дефект, а не исключение: на границе чтение того, чего может не быть, — обычное дело.

Метод называется `read`, а не `as`, потому что `as` — ключевое слово приведения типа.

<!-- en: c690ea02eb -->
## Shape без потерь: L1 и L2

Каждый shape, умеющий выводить, гарантирует **L1** — закон обратимости: `parse(print(v)) == Ok(v)`. Обратный закон, **L2**, `print(parse(t)) == t`, в общем случае неверен по самым обычным причинам: `"007"` — вполне допустимый `Int`, который выводится как `"7"`, а два документа, различающиеся только пробелами, разбираются одинаково. Shape, для которого верен и L2, работает **без потерь**, и именно на этом строится правка с записью обратно.

`shape name = config` — первый shape без потерь: документ `key = value` с комментариями. `parseLossless` возвращает значение вместе с `Residue` — всем, что shape не использовал: комментариями, пустыми строками, порядком ключей, отступами, неизвестными ключами и исходной записью каждого значения. `printLossless` собирает их вместе:

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
public:
  static def l2(): Boolean
    ensures result
  {
    val t = "# prod\nhost = h\nport = 007\ndebug = true\n"
    val r = Server::cfg().parseLossless(t).get()
    return Server::cfg().printLossless(r.value(), r.residue()) == t
  }
}
```

Главное здесь — предикат `ensures result`: L2 — не комментарий, он автоматически проверяется при сборке, и shape, переставший ему удовлетворять, перестанет компилироваться. Правка идёт через ту же пару: при изменении компонента заново выводится только место его значения; *неизменённый* компонент сохраняет исходную запись, поэтому `007` остаётся `007`, пока программа действительно не изменит порт.

Отсутствие потерь — это утверждение, а не свойство по умолчанию: `isLossless()` отвечает честно, shape с потерями отказывает в `parseLossless`, а не притворяется с пустым остатком, и остаток принимает только тот shape, который его создал.

Значение `String` в файле конфигурации подчиняется одному правилу: текст в двойных кавычках берётся буквально, а у всего остального убираются пробелы по краям. `print` ставит кавычки только при необходимости (пробелы по краям, `"` в начале или ` #` в тексте), поэтому при обратимости L1 пробелы не теряются:

| В файле | Читается как |
|---|---|
| `name = "Alice"` | `Alice` |
| `name =   Alice  ` | `Alice` |
| `name = "  Alice  "` | `  Alice  ` |
| `name = Alice   # admin` | `Alice` |
| `name = "A #1"  # admin` | `A #1` |
| `name = a#b` | `a#b` |

Пробел, за которым следует `#`, начинает комментарий в конце строки — в любом компоненте. Значение, которому нужно ` #`, заключите в кавычки. Правка через `printLossless` сохраняет комментарий строки.

Внутри кавычек `\"` — это кавычка, а `\\` — обратная косая черта; любая другая обратная косая черта остаётся как есть. Значение без закрывающей `"` или с неэкранированной `"` внутри — это `Defect` в своей строке.

<!-- en: 3c7a3189b5 -->
### Правка файла через линзу

`Lossless` — это линза: `edit` изменяет только значение, а `render` собирает текст заново с помощью остатка. Поскольку `file"..."` читает с точностью до байта, задача «изменить один ключ в конфигурации, не испортив её», с которой не справляется ни один наспех написанный редактор конфигурации, занимает три строки; а внутри `tool` запись обратно становится объявленным и проверяемым эффектом:

```onion
val lens = file(path).readLossless(Server::cfg()).get()
val out  = lens.edit { v -> v.copy(port = 9090) }.render()
Files::writeText(path, out)
```

После этого `diff` показывает ровно одну изменённую строку. Демонстрация (`run/ConfigEditDemo.on`) выполняет это как tool, поэтому `--plan` показывает чтение и запись до того, как что-либо произойдёт.

<!-- en: 6023207c41 -->
## Проверка shape при сборке

`static def`, который возвращает `Boolean` и содержит `ensures result`, выполняется при компиляции, поэтому обратимость можно проверить автоматически. Если есть параметры, проверка идёт на выборке значений:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Предикат с параметром такого типа, для которого нельзя построить выборку, — это ошибка (E0113), а не молчаливый пропуск: невыполненная проверка не должна выглядеть как пройденная.

<!-- en: 13975a5aed -->
## Собственный shape

Готовые способы (`re""`, `json`, `yaml`, `toml`, `config`) намеренно образуют закрытый набор, и законы прилагаются к ним. Для формата, о котором компилятор не знает (записи фиксированной ширины, двоичные кадры, собственный протокол), реализуйте `onion.Shape[T]` напрямую:

```onion
class FixedWidth conforms Shape[Person] {
public:
  def this {}
  def parse(text: String, origin: Origin): Outcome[Person] { ... }
  def canPrint(): Boolean = true
  def print(v: Person): String { ... }
  def describe(): String = "fixed-width Person"
}

def fixedWidthL1(): Boolean
  ensures result
{
  val s = new FixedWidth()
  val v = new Person("KOTA", 42)
  return s.parse(s.print(v)).get() == v
}
```

Комбинаторы `eachLine`, `sepBy`, `xmap` и `orElse` достаются даром, а неудачи описываются теми же `Outcome`/`Defect`, что и у всех готовых shape.

Обратимость написанного вами shape сборка проверяет сама, без вашей просьбы. Она создаёт выборку значений и требует, чтобы `parse(print(v))` снова давал `v`:

- Значение, которое не вернулось прежним, — это ошибка компиляции (**E0114**), и сообщение его показывает.
- Переопределите `printable(v)`, если shape умеет выводить лишь некоторые значения.
- Тип значений, для которого нельзя построить выборку, даёт предупреждение W0022, а shape с вводом-выводом — W0023.
- Shape, который только разбирает, сообщает об этом через `canPrint(): false` и не проверяется.

Предикат вроде `fixedWidthL1` добавляет значение, выбранное вами. Если он ложен, это E0113.

<!-- en: 7b40655664 -->
## Когда использовать `Shapes` напрямую

`onion.Shapes` предоставляет в виде обычного API те же четыре способа, что и `shape name = ...`, — для типа, который объявили не вы:

- `Shapes::regex` — форма `re"..."`
- `Shapes::json` — форма `json`; её перегрузка с пятью аргументами принимает расширенные обозначения компонентов (`List[Int]`, `Nested`, `?` в конце) и для каждого компонента функцию, возвращающую вложенный shape
- `Shapes::yaml` — форма `yaml`
- `Shapes::toml` — форма `toml`
- `Shapes::config` — форма `config`, без потерь (`parseLossless`/`printLossless`), как и `shape name = config`

<!-- en: 357ead54ab -->
## См. также

- [Скрипты](scripting.md) — литералы со схемой, `|>`, автоматический CLI
- [Спецификация языка](../reference/specification.md#records)
- `run/BrokenLogDemo.on` — всё вместе в одной программе
