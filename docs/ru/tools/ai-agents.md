<!-- en: 0adba3b5cc -->
# Onion и ИИ-агент

ИИ-агент вроде Claude Code или Codex угадывает Onion по Java, Scala и Kotlin — и ошибается. С `onion mcp` он может спросить: проверить код, найти методы и прочитать документацию именно той версии, которая у вас установлена.

<!-- en: 8b91556a0a -->
## Настройка

Установите Onion новее 0.170.0, а затем плагин для своего агента:

| Агент | Что сделать |
|---|---|
| Claude Code | `claude plugin marketplace add onion-lang/onion`, затем `claude plugin install onion@onion-lang` |
| Codex | `codex plugin marketplace add onion-lang/onion`, затем `codex plugin add onion@onion-lang` |
| Antigravity | `git clone --depth 1 https://github.com/onion-lang/onion`, затем `agy plugin install ./onion/plugins/onion` |
| Другие | Запустите `onion` с аргументом `mcp`; обмен идёт через стандартный ввод и вывод |

Что даёт плагин:

| Часть | Что делает | Где |
|---|---|---|
| Навык (skill) | Объясняет язык на одной странице, только когда агент пишет на Onion | Во всех трёх |
| Сервер MCP | Инструменты, перечисленные ниже | Во всех трёх |
| Проверка после каждой правки | Запускает `onion check` для проекта и передаёт ошибки агенту, который исправляет их без вопросов | Claude Code, Codex |
| Языковой сервер | Переход к определению, поиск ссылок | Claude Code |

- **Codex один раз спросит,** доверяете ли вы этой проверке. Посмотреть на неё можно через `/hooks`.
- **Проверка молчит,** когда ошибок нет, и ничего не запускает для файлов, отличных от `.on`.
- **Без плагина** команда `claude mcp add onion -- onion mcp` или `codex mcp add onion -- onion mcp` добавит только инструменты.

Чтобы инструменты были у всех, кто работает над проектом, добавьте в репозиторий файл `.mcp.json` на верхнем уровне:

```json
{
  "mcpServers": {
    "onion": { "command": "onion", "args": ["mcp"] }
  }
}
```

`onion` должен быть в `PATH`. Иначе укажите полный путь.

<!-- en: 5e963057cd -->
## Что получает агент

| Инструмент | Что делает |
|---|---|
| `check` | Ошибки и предупреждения для фрагмента, файлов или всего проекта. Ничего не выполняет |
| `run` | Выполняет фрагмент, скрипт или проект; возвращает код завершения и вывод |
| `test` | Запускает тесты проекта или тесты с заданным именем |
| `debug` | Выполняет программу и показывает переменные: при исключении, на строке или для каждой строки функции |
| `members` | Методы типа с сигнатурами, например методы `List[Int]` |
| `docs` | Ищет в этой документации и возвращает части с ответом. А также страницу или её раздел |
| `explain` | Что означает код ошибки |

- **Относительные пути** отсчитываются от каталога, в котором запущен сервер.
- **`run`, `test` и `debug` выполняют код с вашими правами.** Обычно агенты спрашивают, прежде чем их вызвать. С `onion mcp --read-only` этих инструментов нет.
- **Они останавливаются сами:** через 60 секунд или по истечении времени, заданного агентом, но не более 10 минут. Вывод каждого потока обрезается на 30 000 байт.
- **`check` может загрузить** библиотеки, указанные в проекте или в строке `//> using dep`.

<!-- en: 6e2185b66c -->
## Указания для проекта

Сначала агенты читают файл вроде `AGENTS.md` или `CLAUDE.md`. Достаточно нескольких строк:

```markdown
This project is written in Onion. Before writing it, load the onion skill, or read
the page tools/ai-agents, section "The language on one page", with the `docs` tool of the onion MCP server.
After each edit run `onion check`. Before you finish run `onion test`.
When a result is wrong, look at the variables with `onion debug` instead of adding println.
```

<!-- en: 4c4c33ec92 -->
## Как заглянуть внутрь программы

Агент не может щёлкать мышью в отладчике. Зато `debug` отвечает за один вызов: выполняет программу, записывает переменные в указанных местах и продолжает работу.

| Вопрос | Аргументы |
|---|---|
| Почему возникает исключение? | `{"path": "cart.on"}` |
| Какие здесь значения? | `{"path": "cart.on", "at": ["7 if sum > 100"]}` |
| Какая строка портит результат? | `{"path": "cart.on", "trace": ["total"]}` |
| Почему этот тест не проходит? | `{"tests": ["empty cart"], "at": ["cart.on:7"]}` |
| Где программа зависает? | `{"path": "cart.on", "timeoutSeconds": 5}` |

То же самое есть в командной строке: [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: a5489367f7 -->
## Язык на одной странице

Эта программа работает как есть. Она показывает то, что сильнее всего отличается от Java, Scala и Kotlin.

```onion
import {
  java.time.LocalDate
  java.util.concurrent.ConcurrentHashMap as Table
}

// Values. Types are inferred; `var` can change.
val name: String = "Onion"
var count = 0
val big = 42L
val maybe: String? = System::getenv("HOME")       // `?`: may be null
val home = maybe ?: "/tmp"                        // a default instead of null
val length = maybe?.length()                      // null when maybe is null
println("#{name} has #{count + 1} user in #{home}, #{length}")

// Control flow: no parentheses around the condition. `if` and `match` are also expressions.
val size = if big > 10L { "large" } else if big > 5L { "medium" } else { "small" }
foreach i in 1..3 { count += i }
for var i: Int = 0; i < 3; i++ { if i == 1 { continue } }
while count > 0 { count -= 1 }

// Collections. A List and a Map read and write with [].
val xs = [3, 1, 2]
val ages = ["ann": 31, "bob": 25]
val none: Map[String, Int] = [:]
println(xs[0] + xs.size)
println(xs.map { x -> x * 2 }.filter { x -> x > 2 }.sorted())
foreach (person, age) in ages { println(person + " " + age) }
val table = new Table[String, Int]()

// Functions. The last expression is returned only from an expression body and a lambda.
def add(a: Int, b: Int = 1): Int = a + b
def sign(n: Int): String {
  if n < 0 { return "-" }
  return "+"
}
val twice: Int -> Int = x -> x * 2
println(add(b = 5, a = twice(2)) + sign(-1))

// Types. A member section starts with `public:` or `private:`; before it, members are private.
interface Greeter { def greet(who: String): String }
class Polite(val prefix: String) conforms Greeter {
  var used: Int = 0
public:
  def greet(who: String): String {
    used += 1
    return prefix + ", " + who
  }
  static def standard(): Polite = new Polite("Hello")
}
println(Polite::standard().greet("Ann"))

// Records have accessor methods. An enum with `case`s is a closed set of records.
record Point(x: Int, y: Int)
println(new Point(1, 2).copy(y = 9).y())
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
}
def area(s: Shape): Double = s match {
  case Circle(r) => 3.14 * r * r
  case q: Square => q.side() * q.side()
}
def word(n: Int): String = n match {
  case 1 | 2 => "few"
  case _ => "many"
}
def kind(v: Object?): String = v match {
  case s: String if s.isEmpty() => "empty"
  case s: String => s
  case _ => "other"
}
println(area(new Circle(1.0)) + kind("text") + word(2))

// Errors.
try {
  println(Integer::parseInt("x"))
} catch e: NumberFormatException {
  println("not a number: " + e.getMessage())
} finally { println(LocalDate::of(2026, 1, 2)) }

// JSON, read into a typed value.
record User(name: String, tags: List[String]) { shape doc = json }
User::doc().parse("{\"name\": \"ann\", \"tags\": [\"a\"]}") match {
  case ok: Outcome.Ok => println(ok.value().name())
  case bad: Outcome.Bad => println(bad.defects())
}

// Files. The other modules are listed in reference/stdlib.
if Files::exists("data.csv") { println(file"data.csv".csvRows()) }
```

<!-- en: 24b4f64f7a -->
### Частые ошибки

| Неправильно | Onion |
|---|---|
| `if (x > 0) { }`, `switch`, `x ? a : b` | `if x > 0 { }`, `x match { case ... => ... }`, `if x { a } else { b }` |
| `List<String>`, `int`, `String \| null` | `List[String]`, `Int`, `String?` |
| `Files.readText(p)`, `System.out` | `Files::readText(p)`, `System::out` |
| `(String) x`, `x as String.length()` | `(x as String).length()` |
| `x => x * 2` в лямбде | `x -> x * 2`; `=>` относится к `case` |
| `list.stream().map(f).collect(...)` | `list.map(f)` |
| `"$name"`, `"${name}"` | `"#{name}"` |
| `class A : B`, `implements I` | `class A extends B conforms I` |
| `A(int x) { }` в качестве конструктора | `def this(x: Int) { }` |
| `point.x` для записи | `point.x()` |
| `x ?? y` | `x ?: y` |
| `import java.util.*;` | `import { java.util.* }` |

<!-- en: e5c5a1cc5b -->
## Проверка из другого агента

`onion check --hook` читает из стандартного ввода в формате JSON, что только что сделал агент, и проверяет названные там файлы `.on`. Если есть ошибки, он печатает их в стандартный поток ошибок и завершается с кодом `2`.

| Агент | Событие, которое он читает |
|---|---|
| Claude Code | `{"tool_input": {"file_path": "/work/cart.on"}}` |
| Codex | `{"cwd": "/work", "tool_input": {"command": "*** Update File: cart.on ..."}}` |

<!-- en: e0d1c58e29 -->
## Без MCP

Те же ответы даёт командная строка: [`onion check`](project-cli.md#onion-check) с `--format json`, [`onion explain`](project-cli.md#onion-explain) и [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).
