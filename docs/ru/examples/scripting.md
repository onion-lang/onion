<!-- en: 30948890a4 -->
# Примеры скриптов и командной строки

Onion хорошо подходит для скриптов командной строки и небольших задач автоматизации. На этой странице показаны практические приёмы разбора аргументов, запуска процессов, чтения и записи файлов.

<!-- en: cc857aecb2 -->
## Разбор аргументов командной строки

Модуль `Args` разбирает флаги, параметры и позиционные аргументы.

```onion
val parsed = Args::parse(args)

val name: String = parsed.option("name", "World")
val count: Int = parsed.intOption("count", 1)
val verbose: Boolean = parsed.flag("verbose")
val rest: List[String] = parsed.positional()

if verbose {
  println("name=" + name + " count=" + count)
}

for var i: Int = 0; i < count; i = i + 1 {
  println("Hello, " + name + "!")
}
```

Запустите так:

```bash
onion greet.on --name Alice --count 3 --verbose
```

<!-- en: 251f0aaa47 -->
## Чтение и запись файлов

Используйте литералы ресурсов `file"..."` или функцию `file(...)`, если путь вычисляется.

```onion
val content: String = file("input.txt").text()
println("Read " + content.length() + " characters")

file("output.txt").write("Hello from Onion\n")
```

Поддерживаются и файлы CSV:

```onion
val rows: List[Map[String, String]] = file("data.csv").csvRows()
foreach row: Object in rows {
  val m = row as Map
  println("name=" + m.get("name") + " age=" + m.get("age"))
}
```

<!-- en: d7aed3cb24 -->
## Запуск команд оболочки

Модуль `Proc` позволяет легко запускать внешние программы и получать их вывод.

```onion
val result = Proc::capture("git", "status")
if result.succeeded() {
  println(result.stdout())
} else {
  println("failed: " + result.stderr())
}
```

Через оболочку можно запускать и конвейеры:

```onion
val sorted = Proc::capture("sh", "-c", "cat words.txt | sort | uniq -c")
println(sorted.stdout())
```

<!-- en: 223a3c8ce8 -->
## Статический импорт для более ясных скриптов

Импортируйте отдельные статические методы, чтобы не повторять имя класса:

```onion
import { java.lang.Math::max; java.lang.Math::min; }

println(max(10, 20))
println(min(10, 20))
```

Можно импортировать и все статические члены класса:

```onion
import { java.lang.Math }

println(max(10, 20))
println(Math::PI)
```

<!-- en: 6c7c37b0c4 -->
## Полный пример: командная строка и файл конфигурации

**`ConfigApp.on`** сочетает разбор аргументов с файлом конфигурации YAML.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

def defaultConfig(): ServerConfig {
  return new ServerConfig("localhost", 8080, false)
}

val parsed = Args::parse(args)
val configPath: String = parsed.option("config", "")
val portOverride: Int = parsed.intOption("port", -1)
val debugFlag: Boolean = parsed.flag("debug")

val base: ServerConfig =
  if configPath.length() > 0 {
    val loaded = ServerConfig::fromYaml(file(configPath).text())
    if loaded != null { loaded } else { defaultConfig() }
  } else {
    defaultConfig()
  }

val port = if portOverride >= 0 { portOverride } else { base.port() }
val debug = if debugFlag { true } else { base.debug() }

println("host=" + base.host())
println("port=" + port)
println("debug=" + debug)
```

Запустите так:

```bash
onion ConfigApp.on --config server.yaml --port 9000 --debug
```

<!-- en: 6b3779d669 -->
## Пример конвейера процессов

**`ShellPipeline.on`** запускает `wc`, `sort` и `head` как конвейер.

```onion
val inputPath = "words.txt"

val countResult = Proc::capture("wc", "-l", inputPath)
println("wc exit=" + countResult.status() + " out=" + countResult.stdout().trim())

val pipelineResult = Proc::capture("sh", "-c", "sort " + inputPath + " | head -n 3")
println(pipelineResult.stdout())
```

<!-- en: b5a512c21c -->
## Конвертер единиц на методах расширения

**`UnitConverter.on`** добавляет к `Double` преобразование единиц с помощью методов расширения.

```onion
extension Double {
  def celsiusToFahrenheit(): Double {
    return this * 9.0 / 5.0 + 32.0
  }
  def kilometersToMiles(): Double {
    return this * 0.621371
  }
  def rounded(decimals: Int): Double {
    val factor = Math::pow(10.0, decimals as Double)
    return (Math::round(this * factor) as Double) / factor
  }
}

val celsius = 25.0
println(celsius + "C = " + celsius.celsiusToFahrenheit().rounded(2) + "F")
```

<!-- en: 841fe08d68 -->
## Прочитать журнал и сообщить о нечитаемых строках

`parseAll` отбрасывает неправильную строку бесследно. Shape возвращает по одному `Outcome` на строку, поэтому у вас есть и прочитанные строки, и причины, по которым не удались остальные, с номерами строк.

**`LogLines.on`**

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

def main(): void {
  val log = "10.0.0.1 GET /a 200\nbroken line\n10.0.0.2 GET /b 404"
  val each = Access::common().eachLine(log, Origin::atLine("access.log", 1))

  val rows = Outcome::values(each)
  val bad = Outcome::defects(each)

  println(rows.size + " read, " + bad.size + " not read")
  foreach d: Defect in bad {
    println("  line " + d.origin().line() + ": " + d.expected())
  }

  val first = rows[0] as Access
  println(Access::common().print(first))
}
```

<!-- en: 722b67310f -->
## Изменить конфигурацию, не испортив её

**ConfigEdit.on**

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
}

tool setport(path: String, port: Int): Int
  requires { read(path), write(path), console }
{
  val read = file(path).readLossless(Server::cfg())
  if read.isBad() { return 1 }
  val out = read.get().edit { v -> v.copy(port = port) }.render()
  Files::writeText(path, out)
  IO::println("port -> " + port)
  return 0
}
```

Комментарии, пустые строки, порядок ключей, пробелы и неизвестные ключи сохраняются; `diff` показывает одну строку. `--plan` показывает чтение и запись до того, как что-либо произойдёт.

<!-- en: 33ccf282a7 -->
## Что дальше

- [JSON и HTTP](json-http.md) - скрипты для сети и форматов данных
- [Обработка ошибок](error-handling.md) - проверка ввода и обработка неудач
- [Запуск скриптов](../tools/script-runner.md) - запуск скриптов напрямую
