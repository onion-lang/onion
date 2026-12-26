<!-- en: 592c9d6056 -->
# Скрипты

Onion создан, чтобы заменять shell-скрипты, когда они перерастают bash. Эта страница от начала до конца знакомит с инструментами для скриптов.

<!-- en: 275a0da261 -->
## Запуск скриптов

```bash
onion script.on arg1 arg2     # compile in memory and run
onion --watch script.on       # rerun on every save
onion repl                    # interactive REPL
```

В скрипте можно указать shebang:

```onion
#!/usr/bin/env onion
println("hello")
```

Инструкции верхнего уровня выполняются по порядку; `args` содержит аргументы командной строки. При ошибках компиляции код завершения не равен нулю.

<!-- en: fa4e5194d6 -->
## Аргументы командной строки

```onion
val opts = Args::parse(args)

if opts.flag("verbose") { ... }          // --verbose (-v is flag("v"))
val out = opts.option("output", "a.txt") // --output=x or --output x
val n = opts.intOption("count", 1)       // numeric with default
val files = opts.positional()            // everything else
```

Вызывайте `flag(..)` и `option(..)` **до** `positional()`. `--verbose a.txt` может означать флаг и файл или параметр со значением; парсер решает это в момент запроса. Если запросить только `flag("verbose")`, `a.txt` вернётся в `positional()`. Если прочитать `positional()` первым, `a.txt` там ещё нет.

<!-- en: c64dc96ceb -->
## Запуск внешних команд

```onion
val branch = Proc::run("git", "branch", "--show-current")  // capture stdout, throw on failure

val r = Proc::capture("sh", "-c", "ls missing")            // never throws
if r.failed() { println(r.stderr()) }

val code = Proc::exec("make", "build")                     // inherit console, exit status
```

Варианты `Proc::runIn(dir, ...)` принимают рабочий каталог. `Proc::command("make").eachLine { l -> ... }` отдаёт вывод по мере поступления, а `Proc::command("node", "api.js").start()` выполняет команду [рядом со скриптом](../reference/stdlib.md#proc-module).

<!-- en: 5c0426ca91 -->
## Вопросы, цвета и ход работы

```onion
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }
if Terminal::confirm("Start on #{port}?", true) { println(Terminal::green("started")) }
Terminal::progress("Copying", Files::glob(".", "*.txt")) { f -> Files::copy(f, f + ".bak") }
```

Всё это правильно ведёт себя в конвейере и в CI: без цветов, без полосы, а вопрос с готовым ответом берёт его. См. [модуль Terminal](../reference/stdlib.md#terminal-module).

<!-- en: fcc4af613c -->
## Файлы и шаблоны glob

```onion
val text = Files::readText("config.txt")
Files::writeText("out.txt", text.toUpperCase())

foreach f: String in Files::glob(".", "*.on") {
  println(f)
}
Files::glob("src", "**/*.java")    // recursive
```

<!-- en: 74f8e50199 -->
## JSON и HTTP

```onion
val body = Http::get("https://api.github.com/repos/onion-lang/onion")
val v = Json::value(body)
println(v["name"].asString() + " stars=" + v["stargazers_count"].asInt())
```

`Json::value` возвращает значение, по которому можно перемещаться: входите в объекты и массивы по индексу, а затем преобразуйте через `asString` / `asInt` / `asDouble` / `asBoolean`; об отсутствующем пути сообщает `isNull()`, исключение не выбрасывается.

<!-- en: ebf03e4cff -->
## Литералы с префиксом

`re"..."` / `file"..."` / `http"..."` — это СЫРЫЕ строковые литералы (обратная косая черта передаётся как есть, писать `\\d` не нужно), которые превращаются в вызовы `re(...)`, `file(...)`, `http(...)`:

```onion
val p    = re"\d+-\d+"                        // compiled Pattern
val rows = file"data.csv".csvRows()           // read + RFC 4180 parse, header-mapped
val text = file"notes.txt".text()             // also: lines() / json() / write() / append()
val body = http"https://api.example.com".get() // also: getJson() / post() / postJson()
```

Литерал и функция равнозначны, поэтому для динамических значений просто используйте `file(path)`.

Префикс не ограничен `re`/`file`/`http`: **любой идентификатор**, сразу за которым идёт сырая строка, — это такой литерал, и он превращается в `prefix("...")`. Поэтому свой литерал получается простым определением функции с этим именем, без дополнительных механизмов:

```onion
def sql(query: String): String = "[SQL] " + query.trim()
def money(raw: String): Double = Double::parseDouble(raw.substring(1))

sql"SELECT * FROM users WHERE id = 5"   // -> sql("SELECT ...")
money"$19.99"                            // -> money("$19.99") -> 19.99
```

Идентификатор должен стоять вплотную к кавычке (`prefix"..."`); с пробелом (`prefix "..."`) это обычный идентификатор, за которым идёт строка. Зарезервированного слова перед строкой это не касается: `return"x"` остаётся `return "x"`, а не вызовом. Неопределённый префикс даёт обычную ошибку «метод не найден», а не лексическую ошибку.

<!-- en: d2171cc26b -->
## Записи с шаблоном

Добавьте к записи регулярное выражение, и из него будет создан типизированный парсер: группы захвата преобразуются в типы компонентов:

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val hits = Access::parseAll(file"access.log".text())   // List[Access], bad lines skipped
val one  = Access::parse(line)                          // Access? (null on no match)
```

Чтобы узнать, почему строка не подошла, а не получать `null`, используйте `shape`. В руководстве по shape есть таблица, [что когда выбирать](shapes.md#from-re-or-shape).

<!-- en: 6014fea5de -->
## Сериализация с помощью `derive!`

`derive!(Json)` / `derive!(Yaml)` создают оба направления формата по структуре записи, без сериализатора, написанного вручную. `derive!` — это макрос (`!` отмечает раскрытие в месте использования), а не класс типов. Записывайте через `u.toJson()`, читайте через `User::fromJson(s)`.

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

u.toJson()                   // {"name":"ko","age":3}
val a = User::fromJson(s)    // User?  (null on bad input)
u.toYaml()                   // name: ko\nage: 3
val b = User::fromYaml(s)    // User?
```

У всех форматов общее ядро `toMap` / `fromMap`, поэтому для нового формата достаточно типа стандартной библиотеки с `parse` / `stringify` над общим `Map`; сам макрос не меняется. `derive!(...)` и `from re"..."` могут стоять у одной записи вместе. Поддерживаются компоненты скалярных типов String / Int / Long / Double / Float / Boolean / Short / Byte, enum, значение из `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI` и `T?` от них; список или вложенная запись — ошибка компиляции (E0062). Неизвестный маркер — E0063.

<!-- en: 57c99ab3eb -->
## Проверки, которые выполняет сборка

`static def`, который возвращает `Boolean` и содержит `ensures result`, компилятор выполняет при каждой сборке скрипта. Спецификация находится рядом с кодом, а не в отдельном наборе тестов:

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

- **Без параметров:** метод должен вернуть `true`.
- **С параметрами:** компилятор создаёт выборку значений, и метод должен вернуть `true` для каждого из них. `roundtrip` проверяет, что `parse` читает обратно то, что записал `format`.
- **Непройденная проверка** — ошибка компиляции (E0113). Сообщение показывает значения, на которых она не прошла.
- **Тип параметра, для которого нельзя построить выборку,** — тоже E0113, а не молчаливый пропуск.

<!-- en: 3ba22ea000 -->
## Оператор конвейера

`e |> f` вызывает `f(e)`; `e |> f(a)` подставляет `e` первым аргументом. Перенос строки перед `|>` продолжает конвейер:

```onion
file"access.log".lines()
  .map { l -> classify(l) }
  .groupBy { c -> c }
  .mapValues { xs -> xs.size }
  |> println
```

<!-- en: 12f5a57859 -->
## Автоматический CLI

Из `main` верхнего уровня с типизированными параметрами выводится весь интерфейс командной строки: обязательные параметры становятся позиционными, параметры со значением по умолчанию — флагами `--name` (для `Boolean` — переключателями), а при ошибке выводится созданная строка справки:

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void {
  var msg = "hello " + name + " x" + count
  if loud { msg = msg.toUpperCase() }
  println(msg)
}
```

```console
$ onion greet.on world --count 5 --loud
HELLO WORLD X5
$ onion greet.on world --count=5 --loud     # --name=value form works too
HELLO WORLD X5
$ onion greet.on --help                      # prints usage and exits 0
usage: greet.on <name> [--count VALUE] [--loud] [--help]
$ onion greet.on
error: missing argument: name
usage: greet.on <name> [--count VALUE] [--loud] [--help]
```

Флаги принимают и `--name value`, и `--name=value`; `--help` (или `-h`) печатает созданную справку и завершает программу. Параметр в camelCase можно указать и как флаг в kebab-case: `def main(makeSample: Boolean = false)` принимает `--make-sample` (он показан в справке) и `--makeSample`.

`List` принимает несколько значений. Без значения по умолчанию он собирает оставшиеся аргументы, а с ним это флаг, который можно повторять:

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void {
  println("#{files.size} files, tags #{tags}, depth #{depth}")
}
```

```console
$ onion index.on a.md b.md --tags x --tags y
2 files, tags [x, y], depth 3
```

Число `Int`, которое возвращает `main`, — это код завершения, поэтому оболочка или задание CI может распознать неудачу:

```onion
def main(path: String): Int {
  if !Files::exists(path) {
    System::err.println("no such file: " + path)
    return 1
  }
  println(Files::readLines(path).size)
  return 0
}
```

<!-- en: eccfe8ed0f -->
## Всё вместе

```onion
#!/usr/bin/env onion
record Hit(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

def main(log: String, minStatus: Int = 500): void {
  Hit::parseAll(file(log).text())
    .filter { h -> h.status() >= minStatus }
    .groupBy { h -> h.path() }
    .mapValues { xs -> xs.size }
    |> println
}
```
