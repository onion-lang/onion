<!-- en: 1e31a587ce -->
# Стандартная библиотека

Стандартная библиотека Onion состоит из встроенных модулей и интерфейсов для типичных задач.

<!-- en: 614d36526c -->
## Модули вкратце

| Область | Модули |
|------|---------|
| **Ввод-вывод и система** | `IO` (консоль), `Terminal` (вопросы, цвета, ход работы), `Files` (файлы и пути), `FileResource` (литерал `file"…"`), `Resources` (литералы `file"…"`/`http"…"`/`re"…"` в виде обычных функций), `System`, `Proc` (подпроцессы), `Args` (командная строка), `Cli` (поддержка автоматического CLI во время выполнения) |
| **Сеть** | `Http` (HTTP-клиент), `Url` (адреса по частям), `HttpResource` (литерал `http"…"`), `Net` (TCP-сокеты), `Server` (HTTP-сервер), `WebApi` (типизированный JSON API для одностраничного приложения), `Sessions` (кто вошёл в систему), `RateLimit` (как часто можно что-то пробовать) |
| **Хранение данных** | `Db` (SQL через JDBC) |
| **Архивы** | `Archive` (zip, gzip) |
| **Параллельность** | `Future`, `Concurrent` (пулы, повторяющаяся работа, счётчики, блокировки, каналы) |
| **Коллекции** | [методы коллекций](#collection-methods) (map/filter/fold, chunked/windowed, sumBy/maxBy), [методы `Iterable`](#iterable-methods), [методы `Map`](#map-methods), [методы `Set`](#set-methods), `Range` (тип литералов `a..b`/`a..<b`), [`Lazy`](#lazy) (по одному значению за раз), `Pair` (два значения, каждое со своим типом) |
| **Текст** | `Strings` (регистр, разбиение, дополнение, разбор), `Text` (перенос/отступ/таблица), `Regex` |
| **Числа** | [методы чисел](#number-methods) (`n.abs()`, `d.round(2)`), `Math`, `OnionMath` (гиперболические функции, `clamp`, `hypot`), `Stats` (сумма/среднее/медиана/стандартное отклонение), `Format` (разделение разрядов, байты, длительности) |
| **Форматы данных** | `Json`, `Yaml`, `Toml`, `Xml`, `Csv`, `Config` (настройки по путям через точку) |
| **Кодирование** | `Codec` (base64/hex/url), `Hash` (md5/sha256/…) |
| **Функциональные типы** | `Option`, `Result`, `Future`, `Outcome` + `Defect` (чтение внешних данных) |
| **Позиции** | `Origin` (откуда взято значение в прочитанном тексте) |
| **Границы** | `Shape` + `Shapes` (текст <-> типизированное значение), `Scalars`, `Lossless` + `Residue` (линза над shape без потерь, которая сохраняет текст при обратной записи) |
| **Даты и случайность** | `DateTime`, `Rand` (choice/shuffle/sample/uuid) |
| **Тестирование и измерение времени** | `Assert`, `Timing` |
| **Журналирование** | `Log` (уровни, время, строки текста или JSON) |

Большинство функций можно вызывать не только статически через `Module::`, но и цепочкой методов: коллекции (`list.filter { ... }.map { ... }`, `m.mapValues { ... }`), строки (`"s".capitalize()`), хеширование и кодирование (`"pw".sha256()`, `"x".base64Encode()`), вёрстка текста (`text.wrap(40)`), расчёты по спискам чисел (`nums.sum()`, `nums.average()`) и форматирование чисел (`(1536L).bytes()`, `(21L).ordinal()`).

<!-- en: 2bafa4604c -->
## Модуль IO

Ввод и вывод в консоли.

Если стандартный ввод — это канал или файл, он декодируется как UTF-8 на любом JDK; консоль Windows декодируется в её собственной кодовой странице (см. [Кодировка консоли](../getting-started/installation.md#console-encoding-windows)).

<!-- en: 39ad26599b -->
### IO::println

Выводит строку в стандартный вывод:

```onion
IO::println("Hello, World!")
IO::println("Value: " + value)
IO::println()                          // an empty line
```

<!-- en: 7369e3ff67 -->
### IO::print

Выводит без перевода строки:

```onion
IO::print("Enter name: ")
val name: String = IO::readln()
```

<!-- en: 25a8c9f1e5 -->
### IO::readln

Читает строку, введённую пользователем:

```onion
val name: String = IO::readln("What's your name? ")
IO::println("Hello, " + name)
```

`IO::input(prompt)` — та же операция под другим именем; `readln(prompt)` реализована через неё:

```onion
val name: String = IO::input("What's your name? ")
```

<!-- en: 3b065dfa09 -->
### IO::readLine

Читает строку из стандартного ввода или возвращает `null` в конце ввода. `IO::readln()` (без приглашения) — её псевдоним:

```onion
val line: String? = IO::readLine()
```

<!-- en: 2420f4df18 -->
### IO::readAll

Читает весь оставшийся стандартный ввод в одну строку:

```onion
val everything: String = IO::readAll()
```

<!-- en: 996f79017c -->
### Форматированный вывод

```onion
IO::printf("%s is %d\n", "age", 30)
val s: String = IO::format("%.2f", 3.14159)
```

<!-- en: 5370d55985 -->
### Вывод ошибок (stderr)

```onion
IO::eprint("warning: ")
IO::eprintln("disk almost full")
IO::eprintf("failed after %d retries\n", 3)
```

<!-- en: fbb924f535 -->
### Типизированный ввод

Читает строку и преобразует её в заданный тип; при неверном вводе бросает исключение. У каждой функции есть перегрузка, которая сначала выводит приглашение:

```onion
val age: Int = IO::readInt("Age: ")
val price: Long = IO::readLong("Price: ")
val ratio: Double = IO::readDouble("Ratio: ")
val ok: Boolean = IO::readBoolean("Continue? ")  // accepts true/yes/1, false/no/0
```

<!-- en: 11de23a8dc -->
### Безопасный ввод

То же, что функции выше, но при неверном вводе или в конце ввода они возвращают `null`, а не бросают исключение:

```onion
val n: Int? = IO::tryReadInt("N: ")
val d: Double? = IO::tryReadDouble("D: ")
val l: Long? = IO::tryReadLong("L: ")
```

<!-- en: 07a1cb0ca9 -->
### Построчный ввод-вывод

```onion
val lines: List[String] = IO::readLines()  // reads until end of input
IO::eachLine { line -> IO::println(line) } // applies a callback to each remaining line
IO::printLines(["a", "b", "c"])            // one item per line
IO::printAll("a", "b", "c")                // varargs form of printLines
```

<!-- en: d34c4c4667 -->
### Вспомогательные функции

```onion
IO::flush()    // flushes standard output
IO::newline()  // prints a blank line
IO::clear()    // clears the terminal screen (ANSI escape codes)
```

<!-- en: 47446c8cba -->
## Модуль Terminal

Для команды, которая общается с тем, кто её запустил: вопросы, цвета и ход работы (`onion.Terminal`).

```onion
val name = Terminal::ask("Project name?", "demo")            // an empty answer is "demo"
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }   // Int; asks again until it is one
val plan = Terminal::choose("Which plan?", ["free", "pro"])  // by number or by text
if Terminal::confirm("Delete 3 files?", false) { println("deleted") }
val key = Terminal::password("API key?")                     // not shown while typing
```

| Вопрос | Даёт |
|---|---|
| `Terminal::ask(q)` | непустой текст |
| `Terminal::ask(q, preset)` | текст или `preset` |
| `Terminal::ask(q) { s -> ... }` | то, что даёт блок. При `null` или `IllegalArgumentException` вопрос задаётся снова |
| `Terminal::confirm(q)`, `Terminal::confirm(q, preset)` | `Boolean` из `y`/`yes`/`n`/`no` |
| `Terminal::choose(q, choices)`, `Terminal::choose(q, choices) { c -> label }` | один из вариантов |
| `Terminal::password(q)` | текст в том виде, в каком он введён |

- Вопросы и ход работы выводятся в стандартный поток ошибок, поэтому в `tool > out.txt` попадают только результаты.
- Они работают и из конвейера: `yes | tool`. Когда ввод заканчивается, вопрос с готовым ответом берёт его. Остальные выбрасывают `UncheckedIOException`.
- `Terminal::isInteractive()` равно false, когда ввод или вывод — конвейер или файл.

<!-- en: 9351fd6a07 -->
### Цвета

```onion
println(Terminal::green("ok") + " " + Terminal::bold("3 files") + " " + Terminal::gray("(1.2 s)"))
println(Text::table([[Terminal::red("failed"), "2"], [Terminal::green("passed"), "40"]]))   // columns still line up
```

- `Terminal::red`, `Terminal::green`, `Terminal::yellow`, `Terminal::blue`, `Terminal::magenta`, `Terminal::cyan`, `Terminal::gray`, `Terminal::bold`, `Terminal::dim`, `Terminal::underline` принимают любое значение и дают `String`.
- Они раскрашивают текст только в терминале. `NO_COLOR=1` отключает цвета, `FORCE_COLOR=1` включает их для конвейера.
- `Terminal::useColor(false)` пригодится для вашего собственного флага `--no-color`; `Terminal::useColor(null)` снова следует окружению. `Terminal::usesColor()` сообщает, включены ли цвета.
- `Terminal::plain(text)` убирает цвета.

<!-- en: 6a4e21f2b6 -->
### Ход работы

```onion
val files = ["a.txt", "b.txt"]
Terminal::progress("Copying", files) { f -> Thread::sleep(10L) }

try (val bar = Terminal::progress("Fetching", files.size)) {
  files.parallelMap(8) { f -> bar.step(); f.length() }
  bar.println("all fetched")              // a line above the bar
}
```

`Terminal::progress` рисует полосу с оставшимся временем. Без терминала, например в CI, он ничего не рисует. Вызывать `step()` или `step(n)` могут несколько потоков. `done()` — это текущий счёт.

<!-- en: 3ab4d7333a -->
## Модуль System

Доступ к системным операциям через класс Java `System`.

<!-- en: 22479f92d5 -->
### System::out

Стандартный поток вывода:

```onion
System::out.println("Direct system output")
System::out.print("No newline")
```

<!-- en: 0382e99349 -->
### System::in

Стандартный поток ввода:

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)
```

<!-- en: d7aee0d3a2 -->
### System::currentTimeMillis

Возвращает текущее время в миллисекундах:

```onion
val time: Long = System::currentTimeMillis()
IO::println("Current time: " + time)
```

<!-- en: 0aec2e9e43 -->
### System::getProperty

Возвращает системные свойства:

```onion
val os: String = System::getProperty("os.name")
val user: String = System::getProperty("user.name")
val home: String = System::getProperty("user.home")
```

<!-- en: 9be5228b6f -->
### System::exit

Завершает программу:

```onion
System::exit(0)  // Success
System::exit(1)  // Error
```

<!-- en: 3574ea9dc5 -->
## Модуль Math

Математические операции через класс Java `Math`.

<!-- en: b89dd99611 -->
### Math::random

Создаёт случайное число от 0.0 до 1.0:

```onion
val r: Double = Math::random()
val randomInt: Int = (Math::random() * 100) as Int
```

<!-- en: 9f62a0c5e7 -->
### Math::sqrt

Квадратный корень:

```onion
val result: Double = Math::sqrt(16.0)  // 4.0
```

<!-- en: 57f8e9631d -->
### Math::pow

Возведение в степень:

```onion
val result: Double = Math::pow(2.0, 3.0)  // 8.0
```

<!-- en: 2829065d3a -->
### Math::abs

Модуль числа:

```onion
val abs1: Int = Math::abs(-10)     // 10
val abs2: Double = Math::abs(-3.14)  // 3.14
```

<!-- en: 26e83fdde1 -->
### Math::max / Math::min

Максимум и минимум:

```onion
val max: Int = Math::max(10, 20)    // 20
val min: Int = Math::min(10, 20)    // 10
```

<!-- en: ba671f31a5 -->
### Math::floor / Math::ceil / Math::round

Функции округления:

```onion
val floor: Double = Math::floor(3.7)  // 3.0
val ceil: Double = Math::ceil(3.2)    // 4.0
val round: Long = Math::round(3.5)    // 4
```

<!-- en: 6efee13ef6 -->
### Math::sin / Math::cos / Math::tan

Тригонометрические функции (радианы):

```onion
val sine: Double = Math::sin(Math::PI / 2)    // 1.0
val cosine: Double = Math::cos(0.0)           // 1.0
val tangent: Double = Math::tan(Math::PI / 4) // 1.0
```

<!-- en: 8c5fb05fb7 -->
### Константы Math

```onion
val pi: Double = Math::PI       // 3.14159...
val e: Double = Math::E         // 2.71828...
```

<!-- en: afc061556d -->
## Методы чисел {: #number-methods }

У `Int`, `Long` и `Double` обычная арифметика есть и в виде методов, поэтому её можно писать цепочкой.

```onion
(-3).abs()              // 3
10.max(3)               // 10, also min
120.clamp(0, 100)       // 100, the nearest value of the range
2.pow(10)               // 1024, an Int
255.toRadix(16)         // "ff"; the other way is "ff".toInt(16)
12.gcd(18)              // 6, the greatest common divisor
2.345.round(2)          // 2.35, a half away from zero
2.5.round()             // 3, a Long
2.0.sqrt()              // 1.4142135623730951, also floor, ceil, pow
2.9.toInt()             // 2, also toLong, toDouble
```

- `abs` и `pow` для `Int` или `Long` бросают `ArithmeticException`, если результат не помещается в тип.
- `min` и `max` для двух типов дают более широкий: `5.max(2.5)` — это `Double`.
- `-3.abs()` — это `-(3.abs())`. Берите отрицательный литерал в скобки.
- `toInt` и `toLong` отбрасывают дробную часть и бросают `ArithmeticException`, если тип не вмещает значение. `(n as Int)` никогда не бросает исключение: он даёт ближайшее значение или результат переполнения.
- Для денег используйте `BigDecimal`: `round(2)` всё равно даёт двоичный `Double`.

<!-- en: dc00fb8fd5 -->
## Модуль OnionMath

Числовой модуль из `onion.*`, отличный от `Math` в JDK: гиперболические функции, безопасное округление и ограничение, случайный `Double`. Для случайного `Int` в диапазоне используйте `Rand::nextInt(min, max)`. Он импортируется по умолчанию, как и вся стандартная библиотека, поэтому явный импорт не нужен.

<!-- en: c582da3262 -->
### OnionMath::sin / OnionMath::cos / OnionMath::tan / OnionMath::asin / OnionMath::acos / OnionMath::atan / OnionMath::atan2

Тригонометрические и обратные тригонометрические функции (радианы):

```onion
val sine: Double = OnionMath::sin(OnionMath::PI / 2)     // 1.0
val angle: Double = OnionMath::atan2(1.0, 1.0)           // pi/4
```

<!-- en: ffb5ceb401 -->
### OnionMath::sinh / OnionMath::cosh / OnionMath::tanh

Гиперболические функции:

```onion
val h: Double = OnionMath::sinh(1.0)
```

<!-- en: 535e2ac67c -->
### OnionMath::exp / OnionMath::log / OnionMath::log10

Экспонента и логарифмы:

```onion
val e2: Double = OnionMath::exp(1.0)     // e
val l: Double = OnionMath::log(OnionMath::E)   // 1.0
val l10: Double = OnionMath::log10(100.0)      // 2.0
```

<!-- en: 5daa5fdadd -->
### OnionMath::pow / OnionMath::sqrt / OnionMath::cbrt

Степени и корни:

```onion
val cube: Double = OnionMath::pow(2.0, 3.0)  // 8.0
val root: Double = OnionMath::sqrt(16.0)     // 4.0
val croot: Double = OnionMath::cbrt(27.0)    // 3.0
```

<!-- en: 823bd1e65e -->
### OnionMath::abs / OnionMath::absFloat / OnionMath::absInt / OnionMath::absLong

Модуль числа для каждого примитивного типа:

```onion
val a1: Double = OnionMath::abs(-3.14)
val a2: Int = OnionMath::absInt(-10)      // 10
val a3: Long = OnionMath::absLong(-10L)   // 10
```

<!-- en: 49afda629a -->
### OnionMath::min / OnionMath::minInt / OnionMath::minLong / OnionMath::max / OnionMath::maxInt / OnionMath::maxLong

Минимум и максимум для каждого примитивного типа:

```onion
val lo: Int = OnionMath::minInt(10, 20)   // 10
val hi: Int = OnionMath::maxInt(10, 20)   // 20
```

<!-- en: b06231bf12 -->
### OnionMath::floor / OnionMath::ceil / OnionMath::round / OnionMath::roundFloat

Функции округления:

```onion
val f: Double = OnionMath::floor(3.7)     // 3.0
val c: Double = OnionMath::ceil(3.2)      // 4.0
val r: Long = OnionMath::round(3.5)       // 4
val rf: Int = OnionMath::roundFloat(3.5f) // 4
```

<!-- en: 688d0a61ab -->
### OnionMath::random

Случайный `Double`, который проверка эффектов учитывает как эффект `Rand`. Для случайного `Int` в диапазоне используйте `Rand::nextInt(min, max)` (ниже); его `max` не включается.

```onion
val r: Double = OnionMath::random()          // [0.0, 1.0)
val n: Int = Rand::nextInt(1, 11)            // 1 to 10
```

<!-- en: 09882c8a58 -->
### OnionMath::signum / OnionMath::signumFloat

Знак числа (`-1.0`, `0.0` или `1.0`):

```onion
val s: Double = OnionMath::signum(-5.0)   // -1.0
```

<!-- en: d6ff0e3f1b -->
### OnionMath::toRadians / OnionMath::toDegrees

Перевод единиц угла:

```onion
val rad: Double = OnionMath::toRadians(180.0)  // pi
val deg: Double = OnionMath::toDegrees(OnionMath::PI)  // 180.0
```

<!-- en: e6af130688 -->
### OnionMath::clamp / OnionMath::clampInt

Ограничивает значение диапазоном:

```onion
val c1: Double = OnionMath::clamp(15.0, 0.0, 10.0)  // 10.0
val c2: Int = OnionMath::clampInt(-5, 0, 10)        // 0
```

Если границы переставлены (`min > max`), бросается `IllegalArgumentException`.

<!-- en: deff618c53 -->
### OnionMath::hypot

Гипотенуза без промежуточного переполнения и потери малых значений:

```onion
val h: Double = OnionMath::hypot(3.0, 4.0)  // 5.0
```

<!-- en: 7281490c57 -->
### Константы OnionMath

```onion
val pi: Double = OnionMath::PI  // 3.14159...
val e: Double = OnionMath::E    // 2.71828...
```

<!-- en: 8828aa5fd1 -->
## Origin

Место в тексте (`onion.Origin`), чтобы ошибка могла сказать, где она находится.

- `source` — любой текст: путь к файлу, URL, `"<stdin>"`.
- Строки и столбцы считаются с 1. Столбец `0` означает, что известна только строка.

```onion
import { onion.Origin; }

val o = Origin::at("access.log", 12, 5)
println(o.describe())          // access.log:12:5

val lineOnly = Origin::atLine("data.json", 4)
println(lineOnly.describe())   // data.json:4
println(lineOnly.hasColumn())  // false
```

<!-- en: 1594158736 -->
### Origin::at / Origin::atLine / Origin::spanning

- `at(source, line, column)`: один символ
- `atLine(source, line)`: строка без столбца
- `spanning(source, line, column, span)`: `span` символов

<!-- en: bbffcf46bf -->
### origin.onLine / origin.inSource

Если читать текст построчно, места получаются внутри одной строки. `onLine` даёт им строку во всём тексте, а `inSource` — другой источник.

```onion
Origin::at("log.txt", 1, 3).onLine(40).describe()   // log.txt:40:3
```

<!-- en: e36b7dfd41 -->
### origin.describe

Даёт `file:line:column` или `file:line`, когда известна только строка. Редакторы умеют переходить туда. `toString` даёт то же самое.

<!-- en: 5cbb1dbc18 -->
## Pair

`onion.Pair[A, B]` — запись из двух значений, каждое со своим типом: `record Pair[A, B](first: A, second: B)`. `xs.zip(ys)` даёт список таких пар.

```onion
def minMax(xs: List[Int]): Pair[Int, Int] = new Pair(xs.min(), xs.max())

val (low, high) = minMax([3, 1, 2])
println(high - low)                              // 2

foreach (name, age) in ["Ann", "Bob"].zip([30, 25]) {
  println(name + " " + (age + 1))                // Ann 31, Bob 26
}
```

Если у двух значений есть собственный смысл, объявите запись, которая даёт им имена.

<!-- en: 0c293c152f -->
## Outcome и Defect

Результат чтения внешних данных: значение или **все** причины, по которым его не удалось прочитать. `Outcome[T]` — это значение или список `Defect` (дефектов), а `isOk()` и `isBad()` говорят, что именно.

`Defect` сообщает три вещи:

- где в тексте: `origin()`, если `hasOrigin()` равно true
- где в значении: `path()`
- что ожидалось и что было найдено

```onion
import { onion.Outcome; onion.Defect; onion.Origin; }

val d = Defect::at(Origin::atLine("config.json", 4), "port", "Int", "\"http\"")
println(d.describe())     // config.json:4: port: expected Int, found "http"
println(d.hasOrigin())    // true -- it knows where in config.json

val missing = Defect::of("name", "String", "absent")
println(missing.describe())     // name: expected String, found absent
println(missing.hasOrigin())    // false -- a missing key has no position to point at
```

<!-- en: e30da5af93 -->
### Почему не Result?

`Result` останавливается на первой ошибке. Если в записи неверны три поля, `zip` у `Outcome` сообщит обо всех трёх:

```
Ok(f)   zip Ok(x)   = Ok(f(x))
Bad(d1) zip Ok(_)   = Bad(d1)
Ok(_)   zip Bad(d2) = Bad(d2)
Bad(d1) zip Bad(d2) = Bad(d1 ++ d2)     <- the reason this type exists
```

```onion
val a: Outcome[JInteger] = Outcome::bad(Defect::of("x", "Int", "p"))
val b: Outcome[JInteger] = Outcome::bad(Defect::of("y", "Int", "q"))
println(a.zip(b) { p, q -> p + q }.defects().size)   // 2, not 1
```

`bind` останавливается на первой ошибке, потому что следующему шагу может понадобиться значение. `do[Outcome]` использует `bind`.

<!-- en: f3f7dd11e0 -->
### Чтение многих значений

`all` даёт все значения или все дефекты. Если хорошие значения полезны сами по себе, как в файле журнала, используйте `values` и `defects`:

```onion
val os: List[Outcome[JInteger]] =
  [Outcome::ok(1), Outcome::bad(Defect::of("a", "Int", "x")), Outcome::ok(3)]

println(Outcome::values(os).size)    // 2
println(Outcome::defects(os).size)   // 1
println(Outcome::all(os).isOk())     // false
```

<!-- en: d53554cffa -->
### Место при вложенном или построчном чтении

`under` ставит префикс перед путём каждого дефекта. `onLine` даёт месту внутри строки её номер во всём тексте.

```onion
o.under("address")     // "city" becomes "address.city"
o.onLine(40)           // a defect at line 1 of a fragment becomes line 40 of the file
```

<!-- en: de35329e5b -->
## Shape

Соответствие между текстом и типизированным значением (`onion.Shape`). `Shape[T]` читает текст как `T`, и большинство shape умеют записать его обратно. [Руководство](../guide/shapes.md) начинает с самого начала.

```onion
import { onion.Shape; onion.Shapes; onion.Outcome; }

val r = pointShape.parse("3,4")
if r.isOk() { println(r.get()) }
println(pointShape.print(pt))
```

<!-- en: 4846e113ac -->
### Два закона, разделённые намеренно

```
L1  round-trip      parse(print(v)) == Ok(v)     guaranteed wherever print exists
L2  normalization   print(parse(t)) == t         false in general
```

Второй закон часто не выполняется: `"007"` — правильный `Int`, но записывается он как `"7"`. Shape, который соблюдает оба, называется *без потерь*.

<!-- en: 2979458d6c -->
### canPrint

Говорит, работает ли `print`. Регулярное выражение с `\s+` между группами умеет только читать, потому что записать пробелы можно по-разному.

<!-- en: 4a5b67dfc0 -->
### printable

`printable(v)` говорит, может ли shape записать `v` так, чтобы оно прочиталось таким же. По умолчанию это верно для любого значения. Переопределите его, если для некоторых это не так, например для имени длиннее своего столбца.

Сборка пробует образцы значений, которые принимает `printable`. Если значение не читается обратно таким же, это **E0114**.

<!-- en: 9ea621455a -->
### describe

`describe()` говорит, что читает shape, например `re"\d+-\d+"`. Так его называют сообщения об ошибках.

<!-- en: 9fab0260a2 -->
### Ошибки компонентов накапливаются

Чтение двух компонентов `Int` из `"abc,def"` сообщает о **двух** дефектах, а не только о первом.

<!-- en: 4ec23a3029 -->
### Shape без потерь и линзы

Shape без потерь меняет одно значение в файле и оставляет все остальные байты как есть. `isLossless()` говорит, таков ли shape.

```onion
val r   = file"app.conf".readLossless(configShape).get()
val out = r.edit { v -> v.copy(port = 9090) }.render()
// diff app.conf out  ->  one changed line
```

| Вызов | Даёт |
|---|---|
| `shape.parseLossless(text)` | `Lossless[T]`: значение и `Residue` вокруг него (комментарии, пробелы, порядок ключей) |
| `r.value()`, `r.residue()` | Две части |
| `r.withValue(v)`, `r.edit { v -> ... }` | То же с другим значением |
| `r.render()` | Снова текст. Переписывается только то, что вы изменили |
| `shape.printLossless(value, residue)` | Текст из этих двух. Residue должен быть от того же shape |

Метка порядка байтов (BOM) в начале файла тоже сохраняется.

`Shapes::config` и `Shapes::yaml` создают shape без потерь, которые стоят за `shape name = config` и `shape name = yaml`. `Shapes::regex` и `Shapes::json` создают те, что стоят за `shape name = re"..."` и `shape name = json`.

В тексте `config` на каждой строке одно `key = value`:

- Строку делит первый `=`. Пробелы вокруг него произвольны, а пустая строка пропускается.
- Строка, которая начинается с `#`, — комментарий. После значения комментариев не бывает: `host = a.com  # main` читает `host` как `"a.com  # main"`.
- Пробелы по краям значения убираются. Двойные кавычки их сохраняют: `name = "  padded  "`. Внутри них экранируются только `\"` и `\\`, поэтому `\n` остаётся двумя символами.
- `print` берёт текст в кавычки, только если у него есть пробелы по краям или он начинается с `"`.
- Значение в кавычках без закрывающей `"` или с одиночной `"` внутри — это `Defect`.

<!-- en: 20c2177991 -->
### Структурированный JSON и JSON Schema

Компонентом json-shape может быть:

- скаляр, enum, значение из `java.time`, `BigDecimal`, `BigInteger`, `UUID` или `URI`
- запись, которая объявляет json-shape
- `List[T]` или `Map[String, T]` из них
- `T?` от любого из них: ключ может отсутствовать или быть `null`

Дефект внутри несёт свой путь, например `actions[2].owner`.

`jsonSchema()` даёт JSON Schema json-shape в виде текста. Она подходит для структурированного вывода LLM: объекты закрыты, а `required` перечисляет каждый компонент, который не `T?` и не имеет значения по умолчанию.

```onion
val schema = Json::parse(summaryShape.jsonSchema())   // embed in a request body
```

- `hasJsonSchema()` равно true только для json-shape. У любого другого `jsonSchema()` бросает `UnsupportedOperationException`.
- `shape.describe("owner", "Who does it")` добавляет в схему описание одного компонента. Имя, которого у shape нет, — это `IllegalArgumentException`.
- `Shapes::ofClass(type)` даёт shape, который объявляет класс, или встроенный — для enum, даты и подобного.
- `Shapes::json(names, tags, nested, build, explode)` строит shape без записи. Его использует компилятор.

<!-- en: 5e3c5fd15e -->
### Комбинаторы

| Вызов | Даёт |
|---|---|
| `shape.eachLine(text)` | По одному `Outcome[T]` на строку, хорошую или плохую. `Outcome::values` и `Outcome::defects` разделяют их |
| `shape.lines()` | `Shape[List[T]]` с одним значением на строку; одна плохая строка приводит к неудаче |
| `shape.sepBy(separator)` | `Shape[List[T]]` значений между разделителями; одно плохое значение приводит к неудаче |
| `shape.list()` | `Shape[List[T]]` массива JSON, только для json-shape |
| `shape.xmap(forward, backward)` | Shape другого типа через функции в обе стороны |
| `shape.orElse(other)` | Читает через `other`, если этот не смог, а записывает через этот |

<!-- en: adffaadfc7 -->
## Модуль Scalars

Строго читает числа и логические значения (`onion.Scalars`). Его используют парсеры, которые Onion выводит для `from re"..."` и `shape`.

<!-- en: 84b77bd3ee -->
### Почему не `Boolean::parseBoolean`?

`Boolean::parseBoolean` превращает в `false` всё, что не `"true"`, в том числе `"yes"` и `"1"`. `Scalars::toBoolean` вместо этого бросает исключение:

```onion
Scalars::toBoolean("TRUE")     // true
Scalars::toBoolean("false")    // false
Scalars::toBoolean("yes")      // throws IllegalArgumentException
Scalars::isBoolean("yes")      // false -- check before you call toBoolean
```

<!-- en: 4fe91e5b29 -->
### Scalars::read

Читает текст как тип, который называет тег: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short` или `Byte`. Плохой текст даёт `Defect`, а не исключение:

```onion
import { onion.Scalars; onion.Outcome; }

val port: Outcome[Object] = Scalars::read("Int", "8080", null, "port")
println(port.get())                                    // 8080

val bad: Outcome[Object] = Scalars::read("Int", "http", null, "port")
println(bad.defects().get(0).describe())                // port: expected Int, found http
```

Третий аргумент — `Origin` текста или `null`. Четвёртый — путь, который называет дефект.

<!-- en: 276dbd6898 -->
### Scalars::coerce

То же для уже прочитанного значения, например из `Json` или `Yaml`. Значение другого вида — это дефект:

```onion
Scalars::coerce("Int", 8080, null, "port")        // Outcome::ok(8080)
Scalars::coerce("Int", "8080", null, "port")      // Outcome::ok(8080) -- numeric string still parses
Scalars::coerce("Int", [1, 2], null, "port")      // a defect: expected Int, found an array
```

<!-- en: fb4e7c0cc6 -->
### Scalars::isStrictDecimal и Scalars::integral

Две проверки, на которых основаны `read` и `coerce`.

```onion
Scalars::isStrictDecimal("1.5e3")   // true: sign, digits, fraction, exponent
Scalars::isStrictDecimal("NaN")     // false, like "Infinity", "1.5f" and "0x1p3"
Scalars::integral(42, 0L, 255L)     // 42
Scalars::integral(42.5, 0L, 255L)   // null: not a whole number
Scalars::integral(300, 0L, 255L)    // null: outside the range
```

- `isStrictDecimal(text)`: true для обычного десятичного числа или числа в научной записи. `null` даёт false.
- `integral(n, min, max)`: `n` как `Long`, если это целое число в пределах `[min, max]`, иначе `null`. Число никогда не превращается в другое из-за переполнения или отбрасывания.

<!-- en: 799dd66e80 -->
## Функциональные интерфейсы

Встроенные типы функций для лямбд и замыканий. Они пишутся со стрелками: `Int -> Int`, `(Int, Int) -> Int`, `() -> Int` и `(Int -> Int)?`, если допустим null. Java видит их как интерфейсы от `onion.Function0` до `Function10`. Значение можно вызвать как `f(args)`, это краткая форма `f.call(args)`.

<!-- en: 4f105d636d -->
### Function0

Функция без параметров:

```onion
val func: () -> Int = () -> { return 42; }
val result: Int = func()
```

<!-- en: c262a3065c -->
### Function1

Функция с одним параметром:

```onion
val double: Int -> Int = (x: Int) -> { return x * 2; }
val result: Int = double(5)
```

<!-- en: cfe8a39d0b -->
### Function2

Функция с двумя параметрами:

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val result: Int = add(3, 7)
```

<!-- en: ca6227d2c9 -->
### От Function3 до Function10

Функции с 3–10 параметрами устроены так же.

<!-- en: 774910e20e -->
## Классы-обёртки

Классы Java для примитивных типов под именами, которые начинаются с `J`.

<!-- en: 59ee7071bd -->
### JInteger

Операции с Integer:

```onion
val i: Int = JInteger::parseInt("42")
val s: String = JInteger::toString(42)
val max: Int = JInteger::MAX_VALUE
val min: Int = JInteger::MIN_VALUE
```

<!-- en: 2b119dbffa -->
### JLong

Операции с Long:

```onion
val l: Long = JLong::parseLong("1234567890")
val s: String = JLong::toString(1234567890L)
```

<!-- en: 0ac454b1e9 -->
### JDouble

Операции с Double:

```onion
val d: Double = JDouble::parseDouble("3.14")
val s: String = JDouble::toString(3.14)
```

<!-- en: 99c111638e -->
### JBoolean

Операции с Boolean:

```onion
val b: Boolean = JBoolean::parseBoolean("true")
val s: String = JBoolean::toString(true)
```

<!-- en: 019b45d330 -->
## Распространённые классы Java

Часто используемые классы стандартной библиотеки Java.

<!-- en: cd55abbab6 -->
### String

Операции со строками (доступны без импорта):

```onion
val text: String = "Hello, World!"
val upper: String = text.toUpperCase()
val lower: String = text.toLowerCase()
val length: Int = text.length()
val sub: String = text.substring(0, 5)
val contains: Boolean = text.contains("World")
val starts: Boolean = text.startsWith("Hello")
val ends: Boolean = text.endsWith("!")
val first: Char = text[0]            // the character at an index
foreach c in text { print(c) }       // walks the characters
```

<!-- en: d88112b478 -->
### StringBuilder

Эффективная сборка строк:

```onion
import { java.lang.StringBuilder; }

val builder: StringBuilder = new StringBuilder()
builder.append("Hello")
builder.append(" ")
builder.append("World")
val result: String = builder.toString()
```

<!-- en: 58f7c59c99 -->
### ArrayList

Динамические массивы:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]
list.add("First")
list << "Second"  // Using << operator
val size: Int = list.size()
val item: Object = list.get(0)
list.remove(0)
val empty: Boolean = list.isEmpty()
```

<!-- en: 7a23a7504c -->
### HashMap

Отображения ключей в значения:

```onion
import { java.util.HashMap; }

val map: HashMap[String, String] = new HashMap[String, String]
map.put("key1", "value1")
map.put("key2", "value2")
val value: Object = map.get("key1")
val has: Boolean = map.containsKey("key1")
val size: Int = map.size()
```

<!-- en: f4f635fdd3 -->
### File

Операции с файлами:

```onion
import { java.io.File; }

val file: File = new File("data.txt")
val exists: Boolean = file.exists()
val isFile: Boolean = file.isFile()
val isDir: Boolean = file.isDirectory()
val name: String = file.getName()
val path: String = file.getPath()
val length: Long = file.length()
```

<!-- en: 327916afe8 -->
### BufferedReader

Чтение текста:

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

val reader: BufferedReader = new BufferedReader(
  new FileReader("file.txt")
)

var line: String? = null
while (line = reader.readLine()) != null {
  IO::println(line)
}

reader.close()
```

<!-- en: 4ececc4c8f -->
### BufferedWriter

Запись текста:

```onion
import {
  java.io.BufferedWriter;
  java.io.FileWriter;
}

val writer: BufferedWriter = new BufferedWriter(
  new FileWriter("output.txt")
)

writer.write("Hello, World!")
writer.newLine()
writer.close()
```

<!-- en: 9a75f1a219 -->
## Range

Тип, стоящий за литералами диапазонов `a..b` (с концом) и `a..<b` (без конца), — `onion.Range`. Это `Iterable[Int]`, поэтому он работает прямо в `foreach` и с [методами `Iterable`](#iterable-methods), а кроме того, у него есть несколько собственных членов:

```onion
val r = 2..5                 // Range(2..<6), inclusive endpoint folded in
r.start()                    // 2, the first value
r.endExclusive()             // 6, one past the last value (works the same for a..<b)
r.isEmpty()                  // false
r.size()                     // 4
r.contains(3)                // true
r.contains(9)                // false
r.toString()                 // "Range(2..<6)"; empty ranges print "Range(empty)"

foreach i: Int in r { IO::println(i) }   // 2 3 4 5

val evens = (1..10).filter { x -> x % 2 == 0 }   // a List[Int]: [2, 4, 6, 8, 10]
evens.size                   // 5
```

<!-- en: 50f8371691 -->
### Диапазоны других значений

Если хотя бы одна граница не `Int`, получается один из классов `onion.Interval`:

| Запись | Тип | В `foreach` |
|---|---|---|
| `1L..n` (`Int` рядом с `Long` расширяется) | `Interval.Longs` | да |
| `'a'..'z'` | `Interval.Chars` | да |
| `from..to`, два `LocalDate` | `Interval.Days` | да, по одному дню |
| `0.0..<1.0` | `Interval.Doubles` | нет |
| два значения любого другого `Comparable` | `Interval[T]` | нет |

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 01-31, 02-01
(from..<from.plusDays(15)).step(7)      // once a week: a List of 01-30, 02-06, 02-13
(from..<from.plusDays(15)).size         // 15
0.5 in 0.0..<1.0                        // true
"m" in "a".."n"                         // true: any Comparable
```

- У всех есть `start()`, `end()`, `isInclusive()`, `isEmpty()` и `contains(x)`, который вызывает `in`.
- У тех, что принимает `foreach`, есть ещё `size`, `step(n)` и методы, описанные ниже.
- Границы, между которыми нет порядка, например `1.."x"`, — это E0000.
- Для них компилятор вызывает `Interval::longs`, `Interval::doubles`, `Interval::chars`, `Interval::days` и `Interval::of`. `Interval::of(a, b, true)` — это `a..b`, а `false` исключает конец.

<!-- en: a485820ff8 -->
## Lazy

`xs.lazy` отдаёт значения любого `Iterable` по одному, когда кто-то запрашивает следующее (`onion.Lazy`). Используйте его, когда шаг медленный, когда значений много или когда у них нет конца:

```onion
val hit = (1..1000).lazy.map { id -> id * id }.find { n -> n > 50 }   // 64, after 8 steps
Lazy::iterate(1) { n -> n * 2 }.takeWhile { n -> n < 100 }.toList     // [1, 2, 4, 8, 16, 32, 64]
val fib = Lazy::iterate(new Pair(0, 1)) { (a, b) -> new Pair(b, a + b) }.map { (a, _) -> a }
fib.take(6).toList                                                    // [0, 1, 1, 2, 3, 5]

var page = 0
val rows = Lazy::generate { page++; if page > 3 { null } else { [page, page * 10] } }.flatMap { p -> p }
rows.toList                                                           // [1, 10, 2, 20, 3, 30]
```

- Шаги, которые дают другой `Lazy` и пока не выполняют никакой работы: `map`, `filter`, `filterNot`, `mapNotNull`, `flatMap`, `take`, `drop`, `takeWhile`, `dropWhile`, `distinct`, `chunked`, `zip`, `onEach`.
- `foreach` и все остальные методы `Iterable` выполняют работу, каждый раз с начала. `toList` сохраняет результат.
- У `Lazy::iterate(first) { x -> next }` нет конца. `Lazy::generate { ... }` заканчивается на первом `null`. `Lazy::of(xs)` — это `xs.lazy`.
- От бесконечного требуйте только то, у чего есть ответ: `take(n)`, `find`, `first`, `any`. `toList` или `sum` никогда бы не завершились.

<!-- en: cd2c65da63 -->
## Методы Iterable

Методы, которые есть у каждого `Iterable`: диапазона, `Deque`, `m.values()`, `List`, `Set`. Они написаны на Onion в прелюдии и не требуют импорта. Получатель не должен быть `null`. Они заменили класс `onion.Iterables`: см. [Переход на 1.0](../migration/pre-1.0.md).

```onion
val r = 1..5
r.toList()                                  // [1, 2, 3, 4, 5]; a new mutable List
r.map((x: Int) -> x * 2)                    // [2, 4, 6, 8, 10]; a new mutable List
r.filter((x: Int) -> x % 2 == 0)            // [2, 4]; a new mutable List
r.foldl(0, (acc: Int, x: Int) -> acc + x)   // 15; the start value when there are no elements
r.exists((x: Int) -> x > 4)                 // true if at least one element is accepted
r.forAll((x: Int) -> x > 0)                 // true if every element is accepted (true when empty)
```

- `foldl` идёт слева направо: `f(f(f(init, x1), x2), x3)`.
- `exists` и `forAll` останавливаются на первом элементе, который решает ответ.
- Предикат, вернувший `null`, в `filter`, `exists` и `forAll` считается `false`.
- Подходит и завершающая лямбда: `r.map { x -> x * 2 }`, `r.foldl(0) { acc, x -> acc + x }`.

<!-- en: 02b1369ce9 -->
### Группировка, упорядочивание и остальное

Они делают то же, что одноимённый метод `List`. Получатель не меняется.

```onion
val r = 1..5
r.groupBy(x -> x % 2)                               // {1=[1, 3, 5], 0=[2, 4]}
r.groupBy(x -> x % 2, x -> x * 10)                  // {1=[10, 30, 50], 0=[20, 40]}; what each element adds
r.countBy(x -> x % 2)                               // {1=3, 0=2}
r.partition(x -> x > 3)                             // [[4, 5], [1, 2, 3]]
r.sortedBy(x -> -x)                                 // [5, 4, 3, 2, 1]
r.sortedByDescending(x -> x)                        // [5, 4, 3, 2, 1]
r.sortedWith((a, b) -> b - a)                       // [5, 4, 3, 2, 1]
r.maxBy(x -> x % 4)                                 // 3
r.minBy(x -> x % 4)                                 // 4
r.sumBy(x -> x * 2)                                 // 30
r.count(x -> x > 3)                                 // 2
r.find(x -> x > 3)                                  // 4
r.flatMap(x -> [x, x])                              // [1, 1, 2, 2, ...]
r.mapNotNull(x -> if x > 3 { x } else { null })     // [4, 5]
r.associateBy(x -> "k" + x)                         // {k1=1, k2=2, ...}
r.associateWith(x -> x * x)                         // {1=1, 2=4, ...}
r.toMap(x -> new Pair(x, x * x))                    // {1=1, 2=4, ...}
r.join(", ")                                        // "1, 2, 3, 4, 5"
r.reduce((a, b) -> a * b)                           // 120
r.fold(100, (a, x) -> a + x)                        // 115; the same as foldl
r.first()                                           // 1
r.last()                                            // 5
r.take(2)                                           // [1, 2]
r.drop(2)                                           // [3, 4, 5]
r.takeLast(2)                                       // [4, 5]
r.dropLast(2)                                       // [1, 2, 3]
r.scan(0, (a, x) -> a + x)                          // [0, 1, 3, 6, 10, 15]
r.takeWhile(x -> x < 3)                             // [1, 2]
r.dropWhile(x -> x < 3)                             // [3, 4, 5]
r.chunked(2)                                        // [[1, 2], [3, 4], [5]]
r.windowed(4)                                       // [[1, 2, 3, 4], [2, 3, 4, 5]]
r.windowed(3, 2)                                    // [[1, 2, 3], [3, 4, 5]]; each window starts 2 later
r.zipWithNext((a, b) -> b - a)                      // [1, 1, 1, 1]; without a function, pairs of neighbours
r.splitAt(2)                                        // Pair([1, 2], [3, 4, 5])
r.zip(["a", "b"]).size                              // 2 pairs: Pair(1, a), Pair(2, b)
r.zip(["a", "b"], (n, s) -> s + n)                  // [a1, b2]
r.withIndex()                                       // {0=1, 1=2, ...}
r.mapIndexed((i, x) -> i * x)                       // [0, 2, 6, 12, 20]
r.forEachIndexed((i, x) -> println(i + ": " + x))
r.onEach(x -> println(x))                           // calls the function, then gives the elements on
r.indexOfFirst(x -> x > 3)                          // 3
r.lazy()                                            // the same values, one at a time: see Lazy above
r.indexOfLast(x -> x < 3)                           // 1; -1 when no element is accepted
r.findLast(x -> x < 3)                              // 2; null when no element is accepted
r.reverse()                                         // [5, 4, 3, 2, 1]
r.reversed()                                        // the same; works on Java 17 too
r.filterIsInstance(Circle::class)                   // the elements that are a Circle, as a List[Circle]
r.distinct()                                        // [1, 2, 3, 4, 5]
r.distinctBy(x -> x % 2)                            // [1, 2]; the first element for each key
r.parallelMap(x -> x * x)                           // [1, 4, 9, 16, 25]; as map, several at a time
r.filterNot(x -> x > 3)                             // [1, 2, 3]
r.chunkWhile((a, b) -> b % 3 != 0)                  // [[1, 2], [3, 4, 5]]; a new list starts where it is false
r.combinations(2)                                   // [[1, 2], [1, 3], ...]; each way to choose 2, 10 in all
r.permutations()                                    // each order of the elements; n! lists, so for a few elements only
r.maxOf(x -> x * 2)                                 // 10; the value, where maxBy gives the element
r.minOf(x -> x * 2)                                 // 2; null when there are no elements, as for maxOf
r.toSet()                                           // the elements as a Set
r.any(x -> x > 4)                                   // true; the same as exists
r.all(x -> x > 4)                                   // false; the same as forAll
r.none(x -> x > 9)                                  // true
r.averageBy(x -> x * 2)                             // 6.0
r.mkString("-")                                     // "1-2-3-4-5"
r.contains(3)                                       // true
r.isEmpty()                                         // false
r.isNotEmpty()                                      // true
```

`maxBy`, `minBy`, `find`, `first`, `last` и `reduce` возвращают здесь `T?`: null, если такого элемента нет. `take`, `takeWhile` и `first` читают не больше, чем нужно.

Элементы с естественным порядком можно сортировать, а для чисел можно найти среднее. Если элементов нет, `min` и `max` бросают `NoSuchElementException`, а `average` равно `0.0`:

```onion
val r = 1..5
r.sorted()              // [1, 2, 3, 4, 5]
r.sortedDescending()    // [5, 4, 3, 2, 1]
r.min()                 // 1
r.max()                 // 5
r.minOrNull()           // 1
r.maxOrNull()           // 5
r.isSorted()            // true; false when an element is greater than the next
r.average()             // 3.0
```

Элементы, которые могут быть null, и строки таблицы:

```onion
val found: List[Int?] = [1, null, 3]
val known: List[Int] = found.filterNotNull()    // [1, 3]
[[1, 2], [3, 4]].transpose()                    // [[1, 3], [2, 4]]; rows of different lengths throw
```

<!-- en: 649832d2be -->
### `map`, `filter` и `toList` для List или Set

У `List` и `Set` есть собственные `map`, `filter` или `toList`. Какой из них вызывается, зависит от объявленного типа получателя:

| Объявленный тип | `map`, `filter` | `toList` |
|---------------|-----------------|----------|
| `Set`, `HashSet`, `TreeSet` или другой класс Set | новый `Set` | новый `List` |
| Всё остальное: `List`, `ArrayList`, `Range`, `ArrayDeque`, `Iterable`, ... | новый `List` | новый `List` |

<!-- en: e20263a5ab -->
### Метод коллекции возвращает новую коллекцию, которую можно менять

Это верно для любого метода коллекции, вызванного на значении: `xs.take(2)`, `m.keys()`, `s.union(t)`. Получатель никогда не меняется. Вложенные результаты (`groupBy`, `partition`, `zip`, `chunked`) тоже новые и изменяемые.

```onion
val xs: List[Int] = [1, 2, 3]
val ys = xs.map { x -> x * 2 }
ys.add(8)                           // ys is [2, 4, 6, 8]; xs is unchanged
```

- **Исключение — неизменяемые фабрики самой Java.** То, что они возвращают, менять нельзя.
- **Чтобы получить результат только для чтения,** оберните его: `java.util.Collections::unmodifiableList(xs.take(2))`.

`exists`, `forAll` и `foldl` одинаковы для любого получателя.

<!-- en: d371f72d27 -->
### `fold`, `reduce` и `foldl` начинают с вашего значения

Результат `xs.fold(init, f)`, `xs.reduce(init, f)` и `foldl` — это начальное значение или значение, которое вернула `f`. Если начальное значение — примитив, отличный от null, а лямбда возвращает только примитивы, результат не бывает null, и присваивание его `Int` не даёт `[W0015]`:

```onion
val total: Int = xs.fold(0) { a, b -> a + b }        // no warning
val t: Int = keys.fold(0) { a, k -> m.get(k) }      // [W0015]: Map.get can return null
```

Лямбда, которая возвращает `null`, по-прежнему получает `[W0012]`, а начальное значение, допускающее null (`Int?`), — это по-прежнему `E0070`. `[W0015]` остаётся для лямбды, которая возвращает значение Java, например `m.get(k)`, для функционального значения, которое не является лямбдой, и для других обобщённых статических методов, например `Objects::requireNonNullElse`.

<!-- en: d9ec230867 -->
### Сортировка List

```onion
val xs: List[Int] = [3, 1, 2]
xs.sort()                             // [1, 2, 3]; a new mutable List, xs is unchanged
xs.sort((a, b) -> b - a)              // xs is now [3, 2, 1]: java.util.List's own method, in place
val ys = xs.sort((a, b) -> a - b)     // [E0000]: that method returns void
```

- `xs.sort()` использует естественный порядок элементов. Они должны быть `Comparable`: `[new Object()].sort()` — ошибка компиляции.
- Чтобы получить копию, отсортированную по ключу, используйте `xs.sortedBy { x -> key }`.

<!-- en: 6106aa0628 -->
## Модуль Option

Предоставляется `onion.Option`.

- `Option::some(value)` / `Option::none()` / `Option::of(value)`
- `opt.isDefined()` / `opt.isEmpty()` / `opt.get()`: `get()` бросает `NoSuchElementException` для `None`
- `opt.getOrElse(defaultValue)` / `opt.orElseGet(() -> default)` / `opt.orNull()`
- `opt.orElseThrow()` / `opt.orElseThrow(() -> customException)`
- `opt.orElse(otherOption)`
- `opt.map(f)` / `opt.flatMap(f)` / `opt.filter(predicate)` / `opt.forEach(action)`
- `opt.contains(value)` / `opt.exists(predicate)`
- `opt.fold(() -> ifEmpty, v -> ifPresent)`: сводит к одному значению
- `opt.toList()`: список без элементов или из одного элемента

<!-- en: 49fd21b570 -->
## Модуль Result

Предоставляется `onion.Result`.

- `Result::ok(value)` / `Result::err(error)`
- `Result::ofNullable(value, errorIfNull)` / `Result::trying(operation)`
- `Result::all(results)`: `Ok` со всеми значениями по порядку или первый `Err`: `Result::all(lines.map(parse))`
- `res.isOk()` / `res.isErr()` / `res.get()` / `res.getError()`: `get()` бросает исключение для `Err`, `getError()` — для `Ok`
- `res.map(f)` / `res.mapError(f)` / `res.flatMap(f)` / `res.toOption()`
- `res.getOrElse(default)` / `res.orElseGet(() -> default)` / `res.orNull()`
- `res.getOrThrow()` / `res.getOrThrow(e -> customException)`: бросает ошибку (обёрнутую, если это не `Throwable`) или исключение, которое вернула функция
- `res.forEach(action)` / `res.forEachError(action)`
- `res.fold(e -> ifErr, v -> ifOk)`: сводит к одному значению
- `res.recover(e -> value)` / `res.recoverWith(e -> otherResult)`: восстанавливает после `Err`
- `res.exists(predicate)` / `res.toList()`
- Сопоставление по вариантам: `case o: Result.Ok` / `case e: Result.Err`, затем `o.value()` / `e.error()` с аргументами типа проверяемого значения; `match` с обоими вариантами исчерпывающий (см. [вложенные типы Java](../guide/control-flow.md#matching-nested-java-types)). `Option.Some`/`Option.None` и `Outcome.Ok`/`Outcome.Bad` сопоставляются так же.

<!-- en: fd906bcfc4 -->
## Модуль Future

Предоставляется `onion.Future`. Представляет асинхронные вычисления.

<!-- en: 53885aa99e -->
### Создание Future

```onion
// Already completed with a value
val done: Future[Int] = Future::successful(42)

// Already failed
val fail: Future[Int] = Future::failed(new RuntimeException("error"))

// Run async on background thread
val async: Future[String] = Future::async { compute() }

// Async with exception handling
val safe: Future[Int] = Future::asyncThrowing {
  riskyOperation()
}

// Delay
val delayed: Future[Void] = Future::delay(1000L)  // 1 second
```

Нулевая или отрицательная задержка завершается сразу, поэтому `Future::delay(deadline - Timing::millis())` безопасен и после наступления срока.

**На Java 21 и новее у каждой задачи `Future::async` есть виртуальный поток.** Десятки тысяч задач могут ждать одновременно, и задача может делать `await` для других задач, которые она запустила.

- До Java 21 задачи делят между собой по одному потоку на ядро. Там пусть задач, ожидающих друг друга, будет немного, или используйте `Concurrent::pool`.
- `ONION_JAVA_OPTS=-Donion.future.virtualThreads=false` возвращает общие потоки.
- `Future::delay` не занимает поток во время ожидания ни в какой версии.

<!-- en: b949229f49 -->
### Методы преобразования

```onion
val f: Future[Int] = Future::successful(10)

// Transform the value
f.map((x: Int) -> { return x * 2; })  // Future[Int] = 20

// Chain async operations
f.flatMap((x: Int) -> { return Future::successful(x + 1); })

// Filter (fails if predicate false)
f.filter((x: Int) -> { return x > 0; })

// Alias for flatMap (used by do notation)
f.bind((x: Int) -> { return Future::successful(x); })
```

<!-- en: 248f8a1954 -->
### Обработка ошибок

```onion
val f: Future[Int] = Future::failed(new RuntimeException("oops"))

// Recover with value
f.recover((e: Throwable) -> { return 0; })

// Recover with another Future
f.recoverWith((e: Throwable) -> { return Future::successful(42); })

// Transform error
f.mapError((e: Throwable) -> { return new CustomException(e); })
```

<!-- en: 0ccd2f943c -->
### Обратные вызовы

```onion
val f: Future[String] = Future::async { "result" }

f.onSuccess((value: String) -> { IO::println(value); })
f.onFailure((error: Throwable) -> { IO::println(error); })
f.onComplete(
  (value: String) -> { IO::println("ok: " + value); },
  (error: Throwable) -> { IO::println("err: " + error); }
)
```

<!-- en: bd61b33385 -->
### Блокирующие операции

```onion
val f: Future[Int] = Future::successful(42)

f.await()              // Block and get result (throws on failure)
f.awaitTimeout(5000L)  // Block with timeout in ms
f.getOrElse(0)         // Get result or default on failure
```

<!-- en: 8dcb41015d -->
### Ограничение времени

`f.timeout(limit)` — это Future, который завершается с ошибкой `TimeoutException`, если `f` не дал результата вовремя. В отличие от `awaitTimeout`, он ничего не блокирует, поэтому ответ можно задать в цепочке:

```onion
val price: Future[Int] = Future::async { askShop() }
  .timeout(duration"2s")          // or timeout(2000L), in milliseconds
  .recover { e -> 0 }
```

Сама задача не останавливается. Просто её результата больше не ждут.

<!-- en: aa8c88ab94 -->
### Запросы состояния

```onion
f.isCompleted()  // true if done (success or failure)
f.isSuccess()    // true if completed successfully
f.isFailure()    // true if completed with error
```

Они **не блокируют**: они сообщают *текущее* состояние future, поэтому для ещё выполняющегося future и `isSuccess()`, и `isFailure()` равны `false`. Чтобы дождаться результата, используйте `await()`/`getOrElse()` (или `onSuccess`/`onFailure`/`recover`), а не опрашивайте `isFailure()` в цикле.

<!-- en: 0c0dba28b0 -->
### Объединение нескольких Future

```onion
val f1: Future[Int] = Future::successful(1)
val f2: Future[Int] = Future::successful(2)

// Zip into tuple-like array
f1.zip(f2)  // Future[List[Object]] = [1, 2]

// Race: first to complete wins
f1.race(f2)

// Wait for all
Future::all(f1, f2, f3)  // Future[List[Int]] = [1, 2, 3]
Future::all([f1, f2, f3])  // same, but takes a List[Future[T]] built at runtime

// First to complete
Future::first(f1, f2, f3)  // or a List[Future[T]]
```

<!-- en: 1458b55daf -->
### Преобразования типов

```onion
val f: Future[Int] = Future::successful(42)

f.toOption()  // Option[Int] - Some(42) or None (blocks)
f.toResult()  // Result[Int, Throwable] (blocks)
f.underlying() // Java CompletableFuture for interop

// The reverse direction: wrap a Java CompletableFuture as a Future
val cf: java.util.concurrent.CompletableFuture[Int] = someJavaApi()
val wrapped: Future[Int] = Future::fromCompletableFuture(cf)
```

<!-- en: f3f2542bf9 -->
### Поддержка нотации do

Future работает с нотацией do для последовательного соединения асинхронных операций:

```onion
val result: Future[Int] = do[Future] {
  x <- Future::async { fetchA() }
  y <- Future::async { fetchB(x) }
  yield x + y
}
```

<!-- en: 9a0e5bb037 -->
## Модуль Rand

Функции для случайных чисел в `onion.Rand`.

<!-- en: fd0b8e8a06 -->
### Rand::nextInt / nextLong / nextDouble / nextBoolean

Создаёт случайные числа:

```onion
val randomInt: Int = Rand::nextInt()            // Random Int
val randomLong: Long = Rand::nextLong()         // Random Long
val randomDouble: Double = Rand::nextDouble()   // 0.0 to 1.0
val randomBool: Boolean = Rand::nextBoolean()   // Random Boolean
```

<!-- en: 260ca54a1c -->
### Rand::nextInt (с границами)

Создаёт случайное целое число в диапазоне:

```onion
val dice: Int = Rand::nextInt(6) + 1      // 1 to 6
val percent: Int = Rand::nextInt(100)     // 0 to 99
val d20: Int = Rand::nextInt(1, 21)       // 1 to 20 (min, exclusive max)
```

`max` не включается, как в `a..<b`, в `ThreadLocalRandom` из Java и в `Random.nextInt(from, until)` из Kotlin. Поэтому `Rand::nextInt(0, xs.size)` — допустимый индекс `xs`. Функция `randomInt` из `OnionMath`, у которой `max` включался, удалена (см. `docs/migration/pre-1.0.md`).

<!-- en: 5ccd910845 -->
### Rand::nextLong (с границами)

Создаёт случайный Long в диапазоне:

```onion
val bigId: Long = Rand::nextLong(1000000L)   // 0 to 999999
```

<!-- en: 5ef452e222 -->
### Rand::nextDouble (с границами)

```onion
val small: Double = Rand::nextDouble(10.0)         // 0.0 to 10.0
val ranged: Double = Rand::nextDouble(1.0, 2.0)    // 1.0 to 2.0
```

<!-- en: d933328eb5 -->
### Rand::choice

Выбирает случайный элемент списка:

```onion
val colors: List[String] = ["red", "green", "blue"]
val picked: String = Rand::choice(colors)
```

<!-- en: ad08dd44ae -->
### Rand::shuffle

Возвращает перемешанную копию списка:

```onion
val cards: List[String] = ["A", "B", "C", "D"]
val shuffled: List[String] = Rand::shuffle(cards)
```

<!-- en: 9f6d727c0c -->
### Rand::sample

Выбирает из списка `n` разных случайных элементов без возвращения:

```onion
val deck: List[String] = ["A", "B", "C", "D", "E"]
val hand: List[String] = Rand::sample(deck, 3)   // 3 distinct cards
```

`choice`, `shuffle` и `sample` принимают последним аргументом `java.util.Random`. С одним и тем же начальным значением они выбирают одинаково при каждом запуске:

```onion
val random = new java.util.Random(42L)
val order = Rand::shuffle(["A", "B", "C"], random)
```

<!-- en: 125e1f55e5 -->
### Rand::uuid

Создаёт случайную строку UUID:

```onion
val id: String = Rand::uuid()   // e.g. "3fa85f64-5717-4562-b3fc-2c963f66afa6"
```

<!-- en: 439935e02b -->
### Rand::token

Создаёт секрет, который никто не угадает, — для ссылки сброса пароля или ключа API:

```onion
val token: String = Rand::token()      // 43 characters, safe in a URL; 256 random bits
val short: String = Rand::token(16)    // from 16 random bytes, the least it accepts
```

<!-- en: a84aa96b84 -->
## Модуль Assert

Проверки для тестов в `onion.Assert`. При неудаче бросают `AssertionError`.

<!-- en: 281ddcbb66 -->
### Основные проверки

```onion
Assert::isTrue(x > 0)
Assert::isFalse(list.isEmpty())
Assert::equals(expected, actual)
Assert::notEquals(a, b)
```

У каждой есть и перегрузка, которая последним аргументом принимает собственное сообщение об ошибке:

```onion
Assert::isTrue(x > 0, "x must be positive")
Assert::isFalse(hasErrors, "must not have errors")
Assert::equals(expected, actual, "expected and actual should match")
Assert::notEquals(a, b, "a and b should differ")
```

`Assert::equals` для многострочных текстов показывает, какие строки различаются:

```text
The texts differ from line 4 on (- expected, + actual):
    ...
    b
    c
  - d
  + D
    e
```

<!-- en: 20506b35a2 -->
### Проверки на null

```onion
Assert::notNull(result)
Assert::isNull(errorMessage)
```

Они тоже принимают собственное сообщение об ошибке:

```onion
Assert::notNull(result, "result must not be null")
Assert::isNull(errorMessage, "errorMessage should be null")
```

<!-- en: 444763b0ee -->
### Явная неудача

```onion
if invalidState {
  Assert::fail("Should not reach here")
}
```

<!-- en: 88e3f657bb -->
## Модуль Timing

Функции для измерения времени в `onion.Timing`.

<!-- en: a906f44dcf -->
### Получение текущего времени

```onion
val startNanos: Long = Timing::nanos()     // High-precision (System.nanoTime)
val startMillis: Long = Timing::millis()   // Wall clock (System.currentTimeMillis)
```

<!-- en: 1c33f4b282 -->
### Измерение прошедшего времени

```onion
val start: Long = Timing::nanos()
// ... some operation ...
val elapsedNs: Long = Timing::elapsedNanos(start)      // Elapsed in nanoseconds
val elapsedMs: Double = Timing::elapsedMs(start)       // Elapsed in milliseconds (double, sub-ms precision)
val elapsedMillis: Long = Timing::elapsedMillis(start) // Elapsed in milliseconds since a Timing::millis() start
```

<!-- en: 8e9a6bc8b7 -->
### Форматирование времени

```onion
val nanos: Long = 1234567890L
val formatted: String = Timing::formatNanos(nanos)   // "1.23s"
// Output formats: "123ns", "45.67us", "12.34ms", "1.23s"

val millis: Long = 125000L
val formattedMs: String = Timing::formatMillis(millis)  // "2m5s"
// Output formats: "500ms", "1.23s", "2m30s"
```

<!-- en: 209b21562f -->
### Пауза

```onion
Timing::sleep(1000L)        // Sleep for 1000 milliseconds
Timing::sleepNanos(500000L) // Sleep for 500,000 nanoseconds
```

Нулевая или отрицательная длительность возвращает управление сразу, поэтому `Timing::sleep(deadline - Timing::millis())` безопасен и после наступления срока.

<!-- en: 21faf9bec4 -->
### Измерение времени работы функции

```onion
// Measure and print execution time, return result
val result: Int = Timing::measure { expensiveOperation() }
// Prints: "Elapsed: 123.45ms"
val result2: Int = Timing::measure("task") { expensiveOperation() }
// Prints: "task: 123.45ms"

// Same, but for a function that returns nothing
Timing::measureVoid { expensiveOperation() }
// Prints: "Elapsed: 123.45ms"
Timing::measureVoid("task") { expensiveOperation() }
// Prints: "task: 123.45ms"

// Get execution time in nanoseconds without printing
val timeNanos: Long = Timing::time { expensiveOperation() }
```

<!-- en: ce3d5cd8bf -->
## Модуль Log

Строки журнала в стандартном выводе ошибок, каждая со временем и уровнем (`onion.Log`).

```onion
Log::info("listening", ["port": 8080])
Log::warn("slow answer", ["ms": 1240, "path": path])
Log::error("could not save " + id, e)      // the stack trace follows
Log::debug("cache: " + cache)              // hidden unless asked for
```

```text
2026-12-22T09:25:23.120+09:00 INFO  listening port=8080
```

Каждый уровень принимает сообщение или сообщение и `Map` с полями. `warn` и `error` принимают также исключение; `error` принимает поля и исключение вместе.

Что показывать, задаёт окружение, поэтому программу менять не нужно:

| Переменная | Значения | По умолчанию |
|---|---|---|
| `ONION_LOG` | `debug`, `info`, `warn`, `error`, `off` | `info` |
| `ONION_LOG_FORMAT` | `text`, `json` (один объект на строку) | `text` |

- `Log::setLevel("debug")` и `Log::setFormat("json")` делают то же из программы и имеют приоритет.
- `Log::isEnabled("debug")` говорит, будет ли строка показана. С его помощью можно пропустить затратную работу.
- Перевод строки в сообщении или поле записывается как `\n`, поэтому текст извне не может подделать строку журнала.
- В JSON собственные ключи строки — `time`, `level`, `message` и `error`. Поле с одним из этих имён записывается как `field.<name>`.

<!-- en: ba6138c321 -->
## Модуль Strings

Функции для строк (`onion.Strings`, импортируется автоматически):

```onion
Strings::split("a,b,c", ",")          // List[String] ["a","b","c"]
"a, b;c".split(re"[,;]\s*")         // List[String] ["a","b","c"]: the parts between the matches
Strings::splitRegex("a1b2c", "[0-9]") // List[String] ["a","b","c"]
Strings::split("a,b,,", ",")          // ["a","b","",""]: trailing empty fields are kept
Strings::join(parts, "-")             // arrays or Lists
Strings::upper(s)
Strings::lower(s)
Strings::trim(s)
Strings::replace(s, "a", "b")
Strings::replaceRegex(s, "[0-9]+", "#")
Strings::startsWith(s, p)
Strings::endsWith(s, p)
Strings::contains(s, sub)      // sub may be one character
Strings::padLeft(s, 8, '0')
Strings::padRight(s, 8, ' ')
Strings::repeat(s, 3)
Strings::times("=", 40)     // the same as "=" * 40
```

Регистр и проверки:

```onion
Strings::capitalize("hello")             // "Hello"
Strings::decapitalize("Hello")           // "hello"
Strings::capitalizeWords("a b c")        // "A B C"
Strings::toCamelCase("user_name")        // "userName"; also from `user-name`, `user name`, `UserName`
Strings::toPascalCase("user_name")       // "UserName"
Strings::toSnakeCase("HTTPServerPort")   // "http_server_port"
Strings::toKebabCase("userName")         // "user-name"
Strings::equalsIgnoreCase(a, b)
Strings::containsIgnoreCase(s, sub)
Strings::count("banana", "a")            // 3
Strings::count("a1b2", (c) -> c.isDigit()) // 2, also `"a1b2".count { c -> c.isDigit() }`
Strings::filter("a1b2", (c) -> c.isDigit()) // "12"
Strings::map("ab", (c) -> c.toUpperCase()) // [A, B], a List
Strings::all("42", (c) -> c.isDigit())    // true: every character passes; also `any`
Strings::any("a1", (c) -> c.isDigit())    // true
Strings::isEmpty("")  // true
Strings::isBlank("   ")  // true
Strings::reverse("abc")                  // "cba"
Strings::lines("a\nb\r\nc")              // List[String] ["a","b","c"]
```

Четыре метода текста принимают литерал регулярного выражения:

```onion
Strings::matches("a1", re"\w+")                       // true: the whole text; also "a1".matches(re"\w+")
Strings::findAll("a1b22", re"\d+")                    // ["1", "22"]
Strings::replaceAll("a1b22", re"\d+", "#")            // "a#b#"; `$1` is the first group
Strings::replaceAll("a1b22", re"\d+", (m) -> "<" + m[0] + ">")   // "a<1>b<22>"
```

У символов есть собственные проверки: `c.isDigit()`, `c.isLetter()`, `c.isLetterOrDigit()`, `c.isWhitespace()`, `c.isUpperCase()`, `c.isLowerCase()`, `c.toUpperCase()`, `c.toLowerCase()` и `c.digit()`, который возвращает значение `'7'` как `Int` (-1, если это не цифра). `'a'.code()` равно 97.

Оформление и разбиение:

```onion
Strings::removePrefix("unhappy", "un")   // "happy"
Strings::substringBefore("a.tar.gz", ".")      // "a", also "a.tar.gz".substringBefore("."); the whole text when there is no separator
Strings::substringAfter("a.tar.gz", ".")       // "tar.gz"
Strings::substringBeforeLast("a.tar.gz", ".")  // "a.tar"
Strings::substringAfterLast("a.tar.gz", ".")   // "gz"
Strings::take("2026-12-24", 4)           // "2026", also "2026-12-24".take(4); n is clamped
Strings::drop("2026-12-24", 5)           // "12-24"
Strings::takeLast("2026-12-24", 2)       // "24"
Strings::dropLast("2026-12-24", 3)       // "2026-12"
Strings::takeWhile("12px", (c) -> c.isDigit()) // "12", also "12px".takeWhile { c -> c.isDigit() }
Strings::dropWhile("12px", (c) -> c.isDigit()) // "px"
Strings::toList("abc")                   // ['a', 'b', 'c'], a List[Char]
Strings::removeSuffix("running", "ing")  // "runn"
Strings::truncate("hello world", 8, "...")   // "hello..."
Strings::center("hi", 6, '*')            // "**hi**"
Strings::ifBlank("   ", "default")       // "default"
Strings::words("  a  b  c ")             // List[String] ["a","b","c"]
Strings::chars("abc")                    // List ["a","b","c"]
Strings::substring("hello", 1)  // "ello"
Strings::substring("hello", 1, 3)  // "el"
Strings::slice("hello", 1..3)            // "ell", what "hello"[1..3] calls; throws outside the string
Strings::indexOf("hello", "l")  // 2
Strings::lastIndexOf("hello", "l")  // 3
```

Преобразование, которое при неверном вводе бросает `NumberFormatException` (`"not an integer: \"abc\""`), по тем же правилам, что и null-безопасные формы ниже; можно писать и `"42".toInt()`:

```onion
Strings::toInt("42")
Strings::toLong("100")
Strings::toDouble("3.14")
```

Null-безопасное преобразование (возвращает `null` или запасное значение, а не бросает исключение):

```onion
Strings::toIntOrNull("42")               // 42, or null if not an int
Strings::toLongOrNull("100")
Strings::toDoubleOrNull("3.14")
Strings::toIntOr("nope", 0)              // 0
```

`toDoubleOrNull` принимает только обычную десятичную или экспоненциальную запись (`3.14`, `-2.5e10`); формы литералов Java, такие как `1d`, `0x1p3`, `NaN` и `Infinity`, дают `null`.

Большинство из них — также методы строки: `s.capitalize()`, `s.padLeft(8, '0')`. У `String` из Java есть несколько методов с теми же именами. Вызов на значении выполняет метод Java:

| Вызов на значении | Что он делает | Форма `Strings::` |
|---|---|---|
| `s.split(",")` | принимает регулярное выражение, даёт `String[]`, отбрасывает пустые поля в конце | принимает обычный текст, даёт `List`, сохраняет их |
| `s.substring(10)` за концом строки | бросает исключение | даёт `""` |
| `s.lines()`, `s.chars()` | дают поток Java | дают `List` |
| `s.repeat(-1)` | бросает исключение | даёт `""` |
| `s.isBlank()` | считает пустым любой пробел Unicode, например U+2003 | считает только то, что убирает `trim()` |
| `s.isEmpty()`, `s.trim()`, `s.contains(x)`, `s.startsWith(x)`, `s.endsWith(x)`, `s.indexOf(x)`, `s.lastIndexOf(x)`, `s.replace(a, b)`, `s.equalsIgnoreCase(x)` | бросают `NullPointerException`, если `s` пришла из Java и равна `null` | считают `null` пустым или отсутствующим текстом |

`parts.join("-")` записывает элемент `null` как `null`. `Strings::join(parts, "-")` в этом случае бросает `NullPointerException`.

<!-- en: ca51fe9223 -->
## Модуль Files

Чтение и запись файлов (`onion.Files`). Текст читается и записывается в UTF-8 на любом JDK и любой платформе; для другой кодировки `Files::readText(path, charset)` и `Files::writeText(path, content, charset)` принимают `java.nio.charset.Charset`:

```onion
Files::readText("path.txt")            // whole file as String
Files::readLines("path.txt")           // List[String]
Files::eachLine("big.log") { line -> count(line) }   // for a large file: one line in memory at a time
Files::writeText("out.txt", content)
Files::writeLines("out.txt", lines)    // List[String] -> one line per entry
Files::appendText("out.txt", content)  // appends, creating the file if needed
Files::readBytes(path) / Files::writeBytes(path, bytes)
Files::list("dir")                     // List of entry names
Files::listFiles("dir")                // List of java.io.File entries
Files::glob("dir", "*.on")             // glob-matched names
Files::walk("dir")                     // every file under dir, recursively: relative paths, sorted
Files::delete(path) / Files::exists(path)
Files::isFile(path) / Files::isDirectory(path)
Files::mkdirs(path)                    // creates dir + missing parents
Files::withTempDir { dir -> build(dir) } // a temporary directory for the block, deleted afterwards
Files::replaceText(path, text)         // replaces the file in one step: no reader sees half of it
Files::createTempDir("report")         // a new, empty temporary directory; returns its path
Files::deleteDir(path)                 // deletes the directory and everything in it
Files::size(path)                      // Long, size in bytes (0 if missing)
Files::lastModified(path)              // Long, epoch milliseconds for DateTime (0 if missing)
Files::copy(src, dst)                  // replaces dst if it exists
Files::move(src, dst)                  // rename; replaces dst if it exists
Files::copyDir(src, dst)               // recursive directory copy; rejects dst inside/equal to src
```

Функции для путей: имена файлов, родительский каталог, соединение и расширения:

```onion
Files::getFileName("a/b/c.txt")        // "c.txt"
Files::getParent("a/b/c.txt")          // "a/b"
Files::getAbsolutePath("a/b/c.txt")    // absolute path resolved against the cwd
Files::joinPath("a/b", "c.txt")        // "a/b/c.txt"
Files::ext("report.txt")               // "txt"   (extension, keyword-safe name)
Files::stem("report.txt")              // "report"
Files::withExtension("report.txt", "md")   // "report.md"
```

<!-- en: d6828b2a70 -->
### Наблюдение за файлами

`Files::watch(path)` сообщает, какие файлы меняются: в каталоге со всем его содержимым или один файл:

```onion
Files::watch("src") { changes ->       // runs for each group of changes, and does not return
  println("changed: " + changes)       // changed: [main.on, util/text.on]
}
```

Без действия он даёт `FileWatcher`, который ждёт, когда вы просите:

```onion
try (val watcher = Files::watch("src")) {
  val changes = watcher.next()         // waits; the changed files, sorted
  val more = watcher.next(1000L)       // an empty list when nothing changes in a second
}
```

- В списке добавленные, изменённые и удалённые файлы, названные так же, как их называет `Files::walk`.
- Файлы, сохранённые вместе, приходят одним списком.
- То, что начинается с точки, пропускается: `.git`, файлы подкачки редактора.
- `watcher.close()` завершает `next()` в другом потоке, и тот даёт пустой список.
- Работает на сетевом диске и в подключённом каталоге контейнера. Файлы проверяются примерно десять раз в секунду, а если их много, то реже.

<!-- en: 477fe20f4b -->
## Модуль Resources

Функции, на которых основаны строковые литералы Onion с префиксом (`onion.Resources`). Они входят в список статических импортов по умолчанию, поэтому все они вызываются без уточнения, как и соответствующий литерал:

```onion
Resources::file(path)                  // same as file"path" / file(path), a FileResource
Resources::http(url)                   // same as http"url" / http(url), an HttpResource
Resources::re(pattern)                 // same as re"pattern" / re(pattern), a compiled Pattern
Resources::duration(text)              // same as duration"text" / duration(text), a java.time.Duration
```

`file"x"` превращается в неуточнённый вызов `file("x")`; для динамического пути используйте саму функцию (`file(pathVariable)`). Литерал и функция полностью равнозначны. То же верно для `http"…"` / `http(url)` и `re"…"` / `re(pattern)`.

`duration"1h30m"` — это длительность, записанная с единицами `w`, `d`, `h`, `m`, `s` и `ms`. Литерал, который ею не является, — ошибка компиляции (E0131). Текст извне передавайте в `Format::parseDuration`: он даёт `null`, а не бросает исключение. Длительность принимают такие вызовы:

```onion
Timing::sleep(duration"1.5s")
val cleanup = Concurrent::every(duration"1m") { store.purge() }
Future::delay(duration"200ms")
f.timeout(duration"2s")
f.awaitTimeout(duration"2s")
Http::request("GET", url).timeout(duration"5s")
```

<!-- en: f6463ae8a4 -->
## FileResource

Объект, стоящий за литералом `file"…"` (динамическая форма — `file(path)`); его возвращает `onion.Resources::file`. Он объединяет путь и операции чтения и записи этого файла; вызванный метод определяет, как разбирать содержимое:

```onion
val f = file"data.csv"
f.path()                               // the underlying path string, "data.csv"
f.exists()                             // Boolean

f.text()                               // whole file as String (UTF-8)
f.lines()                              // List[String]
f.eachLine { line -> println(line) }   // each line, without loading the whole file
f.json()                               // parsed JSON value (see Json::parse)
f.csv()                                // List of List of String (see Csv::parse)
f.xml()                                // Xml::parseBytes of the file
f.toml()                               // Toml::parse of the text
f.yaml()                               // Yaml::parse of the text
f.csvRows()                            // List of Map, header -> value (see Csv::parseWithHeader)

f.write("new content")                 // replaces the file's contents
f.append("more\n")                     // appends, creating the file if needed
```

Методы выше читают файл только в нескольких заданных видах. `read(shape)` снимает это ограничение: способ разбора задаёт переданный `Shape[T]`, а ошибка чтения несёт путь этого файла в полученном `Defect` (так что видно, *какой это файл*):

```onion
val o: Outcome[Config] = file"app.json".read(shape)     // Outcome[T], not an exception
```

`readLossless(shape)` — вариант без потерь, читающая половина линзы для настроек. Вместе с `Lossless::edit`/`render` он переписывает одно значение на месте и сохраняет комментарии, пробелы и порядок ключей:

```onion
val lossless: Outcome[Lossless[Config]] = file"app.conf".readLossless(shape)
```

`eachLine(shape)` читает по одному значению из строки и сохраняет как прочитанные строки, так и `Defect` для остальных, каждый со своей строкой в файле:

```onion
val results: List[Outcome[Row]] = file"data.log".eachLine(shape)
```

<!-- en: 3c6d2b71f4 -->
## Модуль Json

Чтение и запись JSON (`onion.Json`). Промежуточное представление — обычные `Map`/`List`/скаляры Java (`String`/`Long`/`Double`/`Boolean`/`null`):

```onion
val obj = Json::parse("{\"name\": \"kota\"}")
Json::getString(obj, "name")           // a String?: null if absent; also getInt/getDouble/getBoolean
Json::stringify(obj)
Json::stringifyPretty(obj)

// Building a value to stringify
val m = Json::object()                 // empty Map
m.put("x", 1)
Json::stringify(m)                     // {"x":1}
val a = Json::array()                  // empty List, for JSON array values

// A non-finite Double/Float (NaN, +/-Infinity) stringifies as the JSON literal `null` --
// JSON has no token for one, and Json::parse can never produce one either
Json::stringify(0.0d / 0.0d)           // "null"

// A record serializes as a JSON object of its components, in declaration order,
// recursing into nested records/Lists/Maps the same way a Map's values already do.
record Point(x: Int, y: Int)
Json::stringify(new Point(1, 2))       // {"x":1,"y":2}

// A Set or a Java array is a JSON array too, in iteration order
Json::stringify(args.toList)           // ["a","b"]; Json::stringify(args) gives the same

// Navigable wrapper: index with [] and convert with as-methods
val v = Json::value(jsonText)
v["users"][0]["name"].asString()
```

`getString`/`getInt`/`getLong`/`getDouble`/`getFloat`/`getBoolean`/`getShort`/`getByte` возвращают упакованное (boxed) значение, которое равно `null`, если ключа нет или тип не подходит; прямое присваивание его примитиву бросает `NullPointerException`. `getStringOr`/`getIntOr`/`getLongOr`/`getDoubleOr`/`getFloatOr`/`getBooleanOr(obj, key, default)` возвращают примитив с явно заданным запасным значением:

```onion
val obj = Json::parse("{}")
Json::getIntOr(obj, "missing", 42)     // 42, no NPE
Json::getStringOr(obj, "name", "anon") // "anon"
```

У обёртки `Json::value` отсутствующий ключ или индекс за границами даёт `Value`, содержащий null, а не исключение. Поэтому цепочка вида `v["users"][99]["name"]` безопасна до самого преобразования: в конце `asString()`/`asInt()` и другие вернут `null`/`0`/`false`. `asInt()`/`asLong()` дают `0` и для дробного числа (`3.7`), и для числа вне диапазона типа, но никогда не дают усечённое или переполненное значение. У `Value` есть также `isNull()` (было ли внутреннее значение `null`), `size()` (число элементов массива или объекта, иначе `0`) и `raw()` (внутренний `Map`/`List`/скаляр/`null`).

`Json::parseOrNull(json)` работает как `Json::parse(json)`, но при некорректном вводе возвращает `null`, а не бросает `Json.JsonParseException`. Это удобно, когда неудачный разбор — просто ещё один случай отсутствия значения:

```onion
val obj = Json::parseOrNull("not json")   // null, no exception
```

Вложенность ограничена 512 уровнями. Более глубокий ввод — это `Json.JsonParseException` ("Nesting too deep"), поэтому `parseOrNull` возвращает для него `null`.

Если некорректный ввод нужно обработать, у `Json.JsonParseException`, кроме обычного `message()`, есть `getPosition()` — позиция символа, на котором разбор остановился:

```onion
try {
  Json::parse("{bad json")
} catch e: Json.JsonParseException {
  IO::println(e.message() + " at offset " + e.getPosition())
}
```

`Json::asObject(obj)` и `Json::asArray(obj)` — типобезопасные приведения для обычного представления из `Map`/`List`: они возвращают аргумент как `Map`/`List`, если тип во время выполнения подходит, иначе `null`. Они удобны, когда `Json::get`, `Json::parse` или `Json::parseOrNull` вернули `Object`, а вам нужно обойти его как Map или List:

```onion
val obj = Json::parse("{\"tags\": [\"a\", \"b\"]}")
val tags = Json::asArray(Json::get(obj, "tags"))   // List, or null if "tags" wasn't an array
```

<!-- en: 0e54a302f9 -->
## Модуль Yaml

Читает и записывает YAML 1.2 в том виде, в каком его используют файлы конфигурации (`onion.Yaml`). Значения те же, что у `Json`: отображение — это `LinkedHashMap`, последовательность — `ArrayList`, а скаляры становятся теми же типами Java. Целое число за пределами `Long` — это `BigInteger`.

| Читает | Пример |
|---|---|
| Вложенные отображения и последовательности | `services:` и под ним `web:`, `- name: a` |
| Коллекции в скобках, в том числе на нескольких строках | `[a, b]`, `{x: 1}`, а значит и JSON |
| Блочные тексты | `run: \|` сохраняет переводы строк, `>` соединяет строки; `-` и `+` после них работают |
| Якоря, псевдонимы и слияния | `&base`, `*base`, `<<: *base` |
| Несколько документов в одном потоке | `Yaml::parseAll` |

То, чего он не читает, — это ошибка с номером строки, а не потерянные данные: тег (`!!str 5`, `!Ref x`), якорь у ключа, отображение или последовательность в роли ключа, дважды записанный ключ и документ из одного скаляра.

<!-- en: 263ecad1bc -->
### Yaml::parse

```onion
val data = Yaml::parse("name: Alice\nage: 30\ntags: [admin, dev]\n") as Map[String, Object]
println(data["age"])                     // 30, a Long
println(data["tags"])                    // [admin, dev], an ArrayList
val text = Yaml::parse(Files::readText("compose.yaml"))
val same = file"compose.yaml".yaml()     // the same, shorter
```

`Yaml::parse` читает один документ; второй — это ошибка. Пустой текст даёт пустое отображение. `Yaml::parseAll(text)` читает все в `List` и пропускает документы без содержимого:

```onion
val manifests = Yaml::parseAll("kind: Service\n---\nkind: Deployment\n")   // two maps
```

| Значение | Тип |
|---|---|
| ничего, `null`, `~` | `null` |
| `true`, `false` | `Boolean` |
| `42`, `-7` | `Long` |
| `3.14`, `1e3` | `Double` |
| `"..."` | `String` с экранированием вроде `\n` и `\u00e9` |
| `'...'` | `String` как есть; `''` — это одна `'` |
| всё остальное | `String` |

- `#` после пробела начинает комментарий, но не внутри кавычек: `a: 1 # note` — это число 1, а `b: 'q # no'` — текст `q # no`.
- Ключ можно взять в кавычки теми же способами: у `'a: b': 1` ключ `a: b`.
- Текст, который не является YAML, бросает `Yaml.YamlParseException`; `getLine()` — номер строки, считая с 1. `Yaml::parseOrNull(text)` вместо этого даёт `null`.

```onion
try {
  Yaml::parse("no colon here")
} catch e: Yaml.YamlParseException {
  IO::println(e.message() + " at line " + e.getLine())
}
```

<!-- en: 395609b69d -->
### Yaml::stringify

Записывает `Map` или `List`. Вложенное сдвигается на два столбца, а пустое — это `{}` или `[]`:

```onion
val service: Map[String, Object] = ["image": "nginx", "ports": ["80:80"], "env": ["DEBUG": true]]
println(Yaml::stringify(service))
// image: nginx
// ports:
//   - "80:80"
// env:
//   DEBUG: true
```

Ключ или текст, который прочитался бы как что-то другое, берётся в кавычки: с `:` или `#`, похожий на число или логическое значение либо начинающийся с индикатора вроде `[` или `*`. Скаляр на верхнем уровне, `null`, NaN или бесконечность бросает `IllegalArgumentException`.

<!-- en: 658cbd029b -->
### Гарантия обратимости

`Yaml::parse(Yaml::stringify(m))` равно `m` для любого `Map` или `List`, который дал `Yaml::parse`. Для записи с `derive!(Yaml)` верно `fromYaml(toYaml(v)) == v`.

<!-- en: 420b91fc2a -->
### Использование с `derive!(Yaml)`

`derive!(Yaml)` даёт плоской записи `toYaml` и `fromYaml`, который возвращает `null` для неподходящего текста. См. [Записи — derive!](specification.md#derive-record-serde-derivation).

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val cfg = new ServerConfig("localhost", 8080, false)
val yaml = cfg.toYaml()
// "host: localhost\nport: 8080\ndebug: false\n"

val cfg2 = ServerConfig::fromYaml(yaml)   // ServerConfig? — null on parse/convert failure
```

- `fromYamlList(text)` читает список записей. Неподходящие элементы он пропускает.
- `derive!(Json, Yaml)` даёт оба формата:

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

val u = new User("ko", 3)
val viaJson = User::fromJson(u.toJson())   // == u
val viaYaml = User::fromYaml(u.toYaml())  // == u
```

<!-- en: b30db183f3 -->
## Модуль Toml

Читает и записывает TOML 1.0, формат `onion.toml`, `Cargo.toml` и `pyproject.toml` (`onion.Toml`). Читается и то, что добавил TOML 1.1, например встроенная таблица на нескольких строках.

| TOML | Onion |
|---|---|
| таблица, встроенная таблица | `LinkedHashMap[String, Object]` |
| список, `[[tables]]` | `ArrayList[Object]` |
| текст, целое, число с плавающей точкой, логическое значение | `String`, `Long`, `Double`, `Boolean` |
| дата, время, то и другое, то и другое со смещением | `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime` |

```onion
val data = Toml::parse("title = \"x\"\n[server]\nport = 8080\n")
val server = data["server"] as Map[String, Object]
println(server["port"])                     // 8080, a Long
val project = file"onion.toml".toml()       // reads a file
```

- Текст, который не является TOML, бросает `Toml.TomlParseException`; `getLine()` — номер строки. `Toml::parseOrNull(text)` вместо этого даёт `null`.
- Чтобы прочитать файл в записи и узнать обо всех ошибках, используйте [`shape doc = toml`](../guide/shapes.md).

`Toml::stringify(table)` записывает `Map`. Вложенные отображения становятся `[tables]`, а списки отображений — `[[tables]]`:

```onion
val table: Map[String, Object] = ["name": "x", "server": ["port": 8080], "jobs": [["id": 1], ["id": 2]]]
println(Toml::stringify(table))
// name = "x"
//
// [server]
// port = 8080
//
// [[jobs]]
// id = 1
//
// [[jobs]]
// id = 2
```

В TOML нет null. Элемент со значением `null` пропускается, а `null` в списке бросает `IllegalArgumentException`.

<!-- en: dc1c197032 -->
## Модуль Xml

Читает и записывает XML (`onion.Xml`), например ленту, счёт или `pom.xml`.

```onion
val feed = Xml::parse("<feed><item id=\"1\"><title>First</title></item></feed>")
foreach item in feed.all("item") {
  println("" + item.attribute("id") + ": " + item.textOf("title"))     // 1: First
}
val pom = file"pom.xml".xml()                   // reads a file, in the encoding it names
```

`Xml::parse` даёт корень, `Xml.Element`:

| Метод | Что даёт |
|---|---|
| `e.name()` | Имя с префиксом, как в `svg:rect` |
| `e.attribute(name)`, `e.attributes()` | Один атрибут (или `null`) либо `Map` всех |
| `e.child(name)` | Первый элемент с этим именем непосредственно внутри или `null` |
| `e.children()`, `e.children(name)` | Элементы непосредственно внутри, все или с этим именем |
| `e.all(name)` | Все элементы с этим именем внутри, на любой глубине |
| `e.text()` | Весь текст внутри |
| `e.textOf(name)` | Текст `child(name)` или `null` |
| `e.nodes()` | Элементы и тексты непосредственно внутри, по порядку |

Чтобы записать XML, постройте элементы. Атрибут или узел может быть любым значением; `&` и `<` экранируются:

```onion
val order = new Xml.Element("order", ["id": 7], [new Xml.Element("note", ["fast & safe"])])
println(Xml::stringify(order))      // <order id="7"><note>fast &amp; safe</note></order>
println(Xml::pretty(order))         // the same over several lines
```

- XML от незнакомца читать безопасно. `Xml::parse` никогда не открывает файл или адрес, который назван в тексте, и отвергает сущности, которые текст определяет.
- Текст, который не является XML, бросает `Xml.XmlParseException`; `getLine()` — номер строки. `Xml::parseOrNull(text)` вместо этого даёт `null`.
- `Xml::parseBytes(bytes)` читает байты в кодировке, которую называет документ, например Shift_JIS.
- `Xml::escape(text)` экранирует текст для XML, который программа собирает сама.
- Комментарии и инструкции обработки пропускаются.

<!-- en: 522157c278 -->
## Модуль Config

Читает настройки из JSON по путям с точками; переменные окружения могут их переопределять (`onion.Config`). Для YAML или TOML используйте [`Yaml`](#yaml-module) или [`Toml`](#toml-module):

```onion
val config = Config::loadJson("config.json")          // reads + parses a JSON file
val config2 = Config::parseJson("{\"port\": 8080}")   // parses a JSON string directly

Config::get(config, "database.host")                   // raw value, or null if not found
Config::getString(config, "database.host", "localhost")
Config::getInt(config, "database.port", 5432)         // the default if the number is a fraction or out of Int range
Config::getLong(config, "database.maxConnections", 10L)
Config::getDouble(config, "database.timeout", 30.0)
Config::getBoolean(config, "database.ssl", false)
```

Путь проходит через объекты и списки. Число в нём — индекс списка:

```onion
val config = Config::parseJson("{\"users\": [{\"name\": \"Alice\"}, {\"name\": \"Bob\"}]}")
Config::getString(config, "users.0.name", "unknown")   // "Alice"
```

Настройками могут быть любые `Map` и `List`, а не только разобранный JSON. Отображение из литерала или `HashMap` из Java работает так же.

Отсутствующий ключ, индекс за границами и значение другого типа дают значение по умолчанию. Числовые методы читают и число, записанное текстом. `hasPath` говорит, есть ли такой путь:

```onion
Config::hasPath(config, "database.host")   // true / false
```

`getEnv` читает переменную окружения. `getWithEnvOverride` читает путь, но заданная переменная имеет приоритет:

```onion
Config::getEnv("PORT", "3000")
Config::getWithEnvOverride(config, "database.host", "DB_HOST", "localhost")
```

`Config::env` читает несколько переменных в запись по её JSON shape:

```onion
record Settings(databaseUrl: String, workers: Int = 4) { shape doc = json }

val settings = Config::env(Settings::doc())   // DATABASE_URL and WORKERS
```

- Поле — это скаляр, дата, enum или `BigDecimal`, но не список и не запись. Пропустить можно только поле типа `T?` или поле со значением по умолчанию, а пустая переменная считается незаданной.
- `IllegalStateException` называет все переменные, которых нет или которые не подходят.
- `Config::env(shape, variables)` читает вместо этого отображение — для тестов.

<!-- en: 3779ad846f -->
## Модуль Csv

Чтение и запись CSV по RFC 4180 без внешних зависимостей (`onion.Csv`, импортируется автоматически). Поддерживаются поля в кавычках, запятые и переводы строк внутри поля и удвоенные кавычки. Незакрытое поле в кавычках бросает `IllegalArgumentException` с номером строки, где открыта кавычка, а не поглощает остаток ввода.

```onion
val rows = Csv::parse(text)                  // List of List of String
val recs = Csv::parseWithHeader(text)        // List of Map (header -> value)
                                             // a repeated header keeps its last column;
                                             // a different value in an earlier one throws

Csv::column(rows, 0)                          // one positional column
Csv::columnByName(recs, "age")                // one header-named column

val out  = Csv::stringify(rows)               // rows -> CSV text
val out2 = Csv::stringifyWithHeader(recs)     // records -> CSV (inverse of parseWithHeader)
```

<!-- en: 73c797b55d -->
## Модуль Hash

Криптографические хеши и контрольные суммы (`onion.Hash`). Каждая функция хеширует байты строки в UTF-8 и возвращает шестнадцатеричный хеш в нижнем регистре.

```onion
Hash::sha256("password")   // 64-char hex
Hash::sha512(text)         // 128-char hex
Hash::md5(text) / Hash::sha1(text)   // checksums / interop (not collision-safe)
Hash::crc32("123456789")   // "cbf43926", the checksum in a ZIP; it finds accidents, not forgeries
```

Чтобы хешировать байты как есть, например содержимое файла, используйте варианты `...Bytes`. Их результат совпадает с `sha256sum`, даже если файл — не текст в UTF-8:

```onion
Hash::sha256Bytes(Files::readBytes("photo.jpg"))   // 64-char hex
Hash::crc32Bytes(Files::readBytes("photo.jpg"))    // 8 hex digits
Hash::md5Bytes(bytes) / Hash::sha1Bytes(bytes) / Hash::sha512Bytes(bytes)
```

Для пароля используйте вместо этого две функции ниже. Они намеренно медленные и добавляют к каждому паролю соль:

```onion
val stored = Hash::password("open sesame")       // the text to keep
Hash::checkPassword("open sesame", stored)       // true; false when stored is null
```

Чтобы подписать сообщение общим ключом, как это делают вебхуки, используйте `Hash::hmacSha256(key, text)`. Сравнивайте подписи с помощью `Hash::same`: он тратит одинаковое время, где бы ни различались тексты:

```onion
def isFromPartner(body: String, signature: String, key: String): Boolean =
  Hash::same(Hash::hmacSha256(key, body), signature)
```

`Hash::hmacSha256Bytes(key, bytes)` подписывает байты ключом из байтов.

Каждая функция хеширования — также встроенный метод-расширение `String`, поэтому её можно писать цепочкой, а не статическим вызовом:

```onion
"password".sha256()        // same as Hash::sha256("password")
"x".base64Encode().sha256().substring(0, 8)   // chains with Codec below
```

`Hash::sha256(text)` и другие функции хеширования считают текст `null` пустым.

<!-- en: f990c6bc26 -->
## Модуль Codec

Кодирование и декодирование текста (`onion.Codec`): Base64, шестнадцатеричная форма и форма для URL (с процентами).

```onion
val enc = Codec::base64Encode("Hello")    // "SGVsbG8="
Codec::base64Decode(enc)                  // "Hello"
Codec::hexEncode("Hi")
Codec::hexDecode("4869")
Codec::urlEncode("a b&c")
Codec::urlDecode(s)
Codec::htmlEscape("<b>T&J</b>")           // "&lt;b&gt;T&amp;J&lt;/b&gt;"; for what a user wrote, shown in a page
Codec::base64UrlEncode("a?b>")            // "YT9iPg", as in a JWT; Codec::base64UrlDecode reads it
```

Для байтов, например байтов изображения, у каждой формы есть пара функций, имена которых оканчиваются на `Bytes`:

| Байты в текст | Текст в байты |
|---|---|
| `Codec::base64EncodeBytes(bytes)` | `Codec::base64DecodeBytes(text)` |
| `Codec::base64UrlEncodeBytes(bytes)` | `Codec::base64UrlDecodeBytes(text)` |
| `Codec::hexEncodeBytes(bytes)` | `Codec::hexDecodeBytes(text)` |

- `base64Decode` пропускает пробельные символы, поэтому завершающий перевод строки файла или строки по 76 столбцов от `base64` декодируются как есть. Метка порядка байтов в начале (файл, сохранённый как «UTF-8 с BOM») тоже пропускается.
- При неверном вводе декодер бросает `IllegalArgumentException` и называет проблему, например `invalid Base64 character '!' at index 10` (невидимый символ или символ не из ASCII показывается как `U+00A0`) или `invalid % escape at index 3 in "100%zz"`.

Они тоже являются встроенными методами-расширениями `String`:

```onion
"Hello".base64Encode().base64Decode()   // "Hello"
"Hi".hexEncode()
"4869".hexDecode()
"a b&c".urlEncode()
s.urlDecode()
```

<!-- en: 532ef96087 -->
## Модуль Url

Веб-адрес, разобранный на части и собранный без склеивания текстов (`onion.Url`).

```onion
val api = Url::of("https://api.example.com/v1")
val page = api.child("users").child("Ann Lee").withQuery("page", 2)
println(page)                    // https://api.example.com/v1/users/Ann%20Lee?page=2

page.host()                      // "api.example.com"
page.port()                      // 443, the scheme's own when none is written
page.segments()                  // ["v1", "users", "Ann Lee"]
page.query("page")               // "2", or null when it is absent
page.resolve("../groups")        // https://api.example.com/v1/groups
```

| Вызов | Результат |
|---|---|
| `Url::parse(text)` | Адрес или `null`, если текст не является адресом со схемой и хостом |
| `Url::of(text)` | То же, но бросает `IllegalArgumentException` |
| `u.scheme()`, `u.path()`, `u.fragment()` | Остальные части. `path` остаётся экранированным |
| `u.query()`, `u.queryAll(name)` | Запрос в виде `Map`; все значения повторяющегося имени |
| `u.child(name)` | На уровень ниже, без запроса. `/` в имени экранируется; `..` отклоняется |
| `u.withPath(path)`, `u.withFragment(text)` | Другой путь или фрагмент |
| `u.withQuery(name, value)`, `u.addQuery(name, value)`, `u.withoutQuery(name)` | Заменяет, добавляет или убирает значение запроса |
| `u.resolve(link)` | Куда ведёт ссылка на этой странице |

`Url` никогда не меняется: каждый из этих методов даёт другой. В `Http` передавайте его текстом: `Http::get(u.toString())`.

<!-- en: b5a6d5288a -->
## Модуль Crypt

Шифрует текст или байты ключом, который есть у обеих сторон (`onion.Crypt`, AES-256-GCM).

```onion
val key = Crypt::newKey()                       // make it once, keep it in the environment
val hidden = Crypt::encrypt(key, "4111-1111")   // "v1.l40MPCTK..."
Crypt::decrypt(key, hidden)                     // "4111-1111"
```

- `Crypt::decrypt` даёт `null`, если ключ другой или в тексте изменён хотя бы один символ.
- Каждый вызов `Crypt::encrypt` даёт другой текст, поэтому два одинаковых секрета не выглядят одинаково.
- В результате только буквы, цифры, `.`, `-` и `_`. Он подходит для cookie, URL или столбца таблицы.
- Для байтов используйте `Crypt::encryptBytes(key, bytes)` и `Crypt::decryptBytes(key, hidden)`.
- Текст, который не является ключом, бросает `IllegalArgumentException`.
- Для пароля, с которым человек входит в систему, используйте `Hash::password`. Его нельзя обратить.

<!-- en: 9c08332662 -->
## Модуль Stats

Расчёты по списку чисел (`onion.Stats`). `sum` точна для типа элементов; остальные расчёты принимают `List[Int]`, `List[Long]` или `List[Double]` и ведутся с двойной точностью.

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.sum()             // 100   (an Int; Stats::sum(xs) is the same call)
Stats::average(xs)   // 25.0       Stats::median(xs)   // 25.0
Stats::min(xs) / Stats::max(xs)    // 10.0 / 40.0
Stats::variance(xs) / Stats::stddev(xs)
Stats::percentile(xs, 95.0)          // 38.5, which 95 % of the numbers do not exceed; 50.0 is the median
Stats::mode(["a", "b", "b"])         // "b", the most frequent value; null for an empty list
Stats::correlation([1, 2, 3], [2.0, 4.0, 6.0])   // 1.0; -1.0 when one falls as the other grows
```

`sum` работает для списков из `Int`, `Long`, `Double`, `Float`, `BigInteger` и `BigDecimal` (через `onion.typeclass.Numeric`). `Int` и `Long` при переполнении бросают `ArithmeticException`, `BigDecimal` точен, а элемент `null` пропускается. Список с другим типом элементов (`Short`, `Number`) — это E0119; пишите `xs.sumBy { x -> x.doubleValue() }`. Чтобы получить сумму списка `Int` как `Double`, пишите `(xs.sum() as Double)`.

`xs.min()` и `xs.max()` — другие методы, собственные методы списка. Они дают тип элементов и бросают `NoSuchElementException` для пустого списка. `Stats::min` и `Stats::max` дают `Double`, а для пустого списка — `0.0`:

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.min()             // 10   (Int — the list's own min, not onion.Stats::min)
Stats::min(xs)       // 10.0 (Double, and 0.0 rather than a throw for [])
```

<!-- en: 09e6753e9f -->
## Модуль Format

Удобное для чтения форматирование, не зависящее от локали (`onion.Format`): разделение разрядов, десятичные знаки, размеры и длительности. Чтобы разделить разряды целого числа, используйте `Format::integer`; `Format::number` разделяет разряды `Double` и округляет его до заданного числа знаков.

```onion
Format::integer(1234567)          // "1,234,567"  (thousands separator / digit grouping)
Format::number(1234.5678, 2)      // "1,234.57"
Format::fixed(3.14159, 2)         // "3.14"
Format::percent(0.756, 1)         // "75.6%"; percent(0.756) is "76%"
Format::bytes(1536)               // "1.5 KB"  (1024-based)
Format::duration(3661)            // "1h 1m 1s"
Format::duration(java.time.Duration::ofMillis(2500))   // "2s 500ms"
Format::parseDuration("1h30m")    // a java.time.Duration; also "2d 4h", "1.5s", "250ms", "PT1H30M"; null for "90"
Format::ordinal(21)               // "21st"
Format::format(java.time.LocalDate::of(2026, 12, 24), "d MMM yyyy")   // "24 Dec 2026"; any java.time value; also date.format("...")
```

Внутри строки формат пишется после двоеточия. Он такой же, как у `printf`, но без `%`:

```onion
val price = 1234.5
val n = 42
println("#{price:.2f}")       // 1234.50
println("#{price:,.2f}")      // 1,234.50
println("#{price:,}")         // 1,234.5: the decimals stay as they are
println("#{n:05d}")           // 00042
println("#{n:x}")             // 2a
println("#{0.1256:.1%}")      // 12.6%
println("[#{price,12:.1f}]")  // [      1234.5]: 12 columns wide
```

| Буква | Для чего |
|---|---|
| `f`, `e`, `%` | любое число; `%` умножает на 100 |
| `d`, `x`, `X`, `o` | целые числа; для любого другого числа бросается `IllegalArgumentException` |

`Format::number(price, ",.2f")` делает то же с форматом из переменной. Десятичный разделитель всегда `.`, независимо от локали.

Каждая функция — также встроенный метод-расширение своего числового типа (`Long` для `integer`/`bytes`/`duration`/`ordinal`, `Double` для `number`/`fixed`/`percent`):

```onion
(1536L).bytes()                   // "1.5 KB"
(3661L).duration()                // "1h 1m 1s"
(21L).ordinal()                   // "21st"
(0.756).percent(1)                // "75.6%"
(3.14159).fixed(2)                // "3.14"
```

<!-- en: 9afda27306 -->
## Модуль Text

Вёрстка текста для консоли (`onion.Text`): перенос строк, отступы и выровненные таблицы.

```onion
Text::wrap("a long sentence ...", 40)   // List of wrapped lines
Text::indent("a\nb", "> ")              // "> a\n> b"
Text::dedent("    a\n    b")            // "a\nb"

Text::table([["Name", "Dept"], ["Alice", "Eng"], ["Bob", "Sales"]])
// Name   Dept
// Alice  Eng
// Bob    Sales

// With a header, cells may be of any type, and numbers line up on the right.
Text::table(["Item", "Qty"], [["Apple", 5], ["Melon", 12]])
// Item   Qty
// -----  ---
// Apple    5
// Melon   12
```

`wrap` и `table` измеряют ширину в столбцах терминала: полноширинный символ (японский, китайский, корейский) считается за два. `wrap` переносит по пробелам, а также между полноширинными символами, поэтому переносится и текст без пробелов:

```onion
Text::wrap("吾輩は猫である。名前はまだ無い。", 10)
// ["吾輩は猫で", "ある。名前", "はまだ無", "い。"]
```

Закрывающий знак (`。`, `」`) никогда не начинает строку, а открывающая скобка (`「`) никогда её не заканчивает. В корейском слова разделяются пробелами, поэтому корейское слово никогда не разрывается: `Text::wrap("나는 학교에 갑니다", 10)` — это `["나는", "학교에", "갑니다"]`.

Каждая функция — также встроенный метод-расширение своего получателя (`String` для `wrap`/`indent`/`dedent`, `List` для `table`):

```onion
"a long sentence ...".wrap(40)    // List of wrapped lines
"a\nb".indent("> ")                // "> a\n> b"
[["Name", "Dept"], ["Alice", "Eng"]].table()
```

<!-- en: 0033bf8ce0 -->
## Модуль Proc

Запуск процессов из скриптов (`onion.Proc`):

```onion
val r = Proc::capture("git", "status")  // r.status() / r.stdout() / r.stderr() / r.succeeded() / r.failed()
r.lines()                               // stdout as a List[String]
Proc::run("ls", "-la")                  // stdout as String (throws on failure)
Proc::exec("make", "build")             // exit code, output passes through
Proc::run(["git", "log"] + options)     // each of them also takes the command as a List
Proc::captureIn("/tmp", "ls")           // ...In variants set the working directory
Proc::runIn("/tmp", "ls")               // like run, but in the given working directory
Proc::execIn("/tmp", "make", "build")   // like exec, but in the given working directory
```

Каждая команда запускается напрямую, без оболочки: строка с каналами, перенаправлением или `&&` передаётся операционной системе как есть и не интерпретируется. Если нужен синтаксис оболочки, запустите её явно: `Proc::capture("sh", "-c", "ls | wc -l")`.

`Proc::command` собирает команду, которой нужны не только аргументы:

```onion
val sorted = Proc::command("sort", "-r")
  .input("b\na\n")              // its standard input; without it, the input is empty
  .env("LC_ALL", "C")           // on top of the inherited variables; null removes one
  .dir("/tmp")                  // working directory
  .timeoutSeconds(5)            // or timeoutMillis(n)
  .run()                        // or capture() or exec(), as above
```

- Каждый шаг возвращает новую команду, поэтому её можно сохранить и запустить снова.
- Команда, превысившая ограничение времени, останавливается вместе с процессами, которые она запустила. `run()` и `exec()` тогда бросают исключение, а `capture()` возвращает результат, у которого `timedOut()` равно true.

Ещё два способа запуска не ждут завершения:

```onion
val status = Proc::command("make", "test").eachLine { line -> println("> " + line) }

try (val api = Proc::command("node", "api.js").start()) {
  println(Http::get("http://localhost:3000/health"))
}                                       // stopped here
```

- `eachLine` выполняет блок для каждой строки стандартного вывода по мере её поступления и возвращает код завершения. Исключение из блока останавливает команду.
- `start()` возвращает `Proc.Running`: `isRunning()`, `pid()`, `await()` (код завершения), `stop()` и `timedOut()`. `stop()` завершает и процессы, которые запустила команда, а через пять секунд принудительно убивает оставшиеся.
- `start { line -> ... }` вдобавок выполняет блок для каждой строки стандартного вывода в другом потоке: там можно дождаться "listening" от сервера.
- Стандартный поток ошибок выводится в консоль, как и стандартный вывод `start()`.

<!-- en: a8fa4fa521 -->
## Модуль Args

Разбор аргументов командной строки (`onion.Args`):

```onion
val parsed = Args::parse(args)
parsed.flag("verbose")                  // --verbose
parsed.option("out", "a.out")           // --out path (with default)
parsed.option("out")                    // --out path, or null if absent
parsed.intOption("level", 3)              // default only when absent; "--level x" throws
parsed.positional()                     // List of non-option arguments
```

Вызывайте `flag`/`option` до `positional()`: `--name value` — это либо параметр со значением, либо флаг и позиционный аргумент, и решается это в момент запроса. В `positional()`, прочитанном раньше, этого значения нет.

<!-- en: 15efa2a1fc -->
## Модуль Cli

То, с помощью чего `def main(...)` верхнего уровня и `tool` читают свои аргументы (`onion.Cli`; см. [Инструменты (tool) и права](../guide/tools.md)). Чтобы читать аргументы самостоятельно, используйте `Args` выше. `Cli` нужен скрипту, которому требуются те же правила, что у сгенерированного кода:

```onion
import { onion.Cli; }

// spec entries: "name" (positional), "name=" (--name VALUE), "name?" (--name switch)
val args: String[] = Cli::parse(rawArgs, "path,top=,verbose?")

// "name*" takes every argument left, "name*=" is a flag that may be repeated
val more: String[] = Cli::parse(rawArgs, "files*,tag*=")
val files = Cli::listOf("<files>", "String", more[0])       // a List of its values
val levels = Cli::constants("tag", Level::class, Cli::listOf("tag", "String", more[1]))  // of an enum

Cli::parseInt("count", "5")             // typed conversion; exits with a usage
Cli::parseLong("size", "100")           // message (not an exception) on a bad value
Cli::parseDouble("ratio", "3.14")
Cli::parseBoolean("loud", "true")       // accepts true/false only, unlike Boolean::parseBoolean

Cli::rest(rawArgs, 2)                   // trailing positionals from index 2 on, for a String[] rest param
Cli::requireArgs(rawArgs, 1, "<name> [more...]")  // usage-and-exit if fewer than 1 argument given

Cli::kebab("makeSample")                // "make-sample": the flag spelling usage shows
```

Элемент флага совпадает и со своим именем, и с его записью в kebab-case, поэтому `"makeSample?"` принимает `--make-sample` и `--makeSample`.

`Cli::tryParse(args, specString)` возвращает `Outcome[String[]]`. Он ничего не выводит и не завершает программу.

<!-- en: 33da8b06c7 -->
## Методы коллекций

У списка, множества, отображения и массива есть эти методы без импорта:

```onion
xs.map { x -> x * 2 }.filter { x -> x > 0 }
people.sortedBy { p -> p.age() }        // a new List, youngest first
people.sortedBy { p -> [-p.age(), p.name()] }   // oldest first, then by name
```

List или `Pair` в роли ключа сравнивается по частям. Ключ null идёт первым.

Массив тоже возвращает `List`, в том числе `Int[]` и `Byte[]`: `bytes.map { b -> b & 0xff }` — это `List[Int]`.

<!-- en: c6b033e6dc -->
### Создание коллекции

| Чтобы создать | Напишите |
|---|---|
| список | `[1, 2, 3]` или `[]` с объявленным типом |
| отображение | `["a": 1]` или `[:]` с объявленным типом |
| множество | `[1, 2].toSet` или `new HashSet[Int]()` |
| последовательные целые числа | `0..<5` (для списка — `(0..<5).toList`) |
| целые числа с шагом | `(0..<10).step(2)`, то есть `[0, 2, 4, 6, 8]` |
| элемент отображения | `new AbstractMap.SimpleEntry[String, String]("name", "Alice")` |
| список из массива | `args.toList` |
| список, который нельзя изменить | `Collections::unmodifiableList(xs)` |

Класса `Colls::`, который можно вызвать, нет. `Colls::map(xs, f)` — это E0003: пишите `xs.map(f)`.

<!-- en: e802a289f3 -->
### Методы для списков, множеств и отображений

Все они соединяются в цепочку:

```onion
xs.concat(ys)                     // elements of xs followed by elements of ys
xs + ys                           // same as concat (also xs.plus(ys), xs += ys); a new List
xs.associateBy { x -> key(x) }    // Map key -> element; a later element wins a shared key
xs.associateWith { x -> f(x) }    // Map element -> f(element), in order
xs.toMap { x -> new Pair(k, v) }  // Map of the pairs, in order; the later one wins
xs.indexOfFirst { x -> x > 6 }    // index of the first match, or -1
xs.maxOrNull()  // like max()/min(), but null for an empty list
xs.minOrNull()
foreach (i, x) in xs.withIndex() { ... }   // withIndex(): ordered Map index -> element
xs.mapNotNull { x -> f(x) }       // map, without the nulls f gives
xs.filterIsInstance(Circle::class) // the elements that are a Circle, as a List[Circle]
xs.reversed()                     // from the last to the first; also (1..3).reversed()
xs.mapIndexed { i, x -> x + i }   // map with each element's index
xs.forEachIndexed { i, x -> ... } // forEach with each element's index
[[1, 2], [3, 4]].flatten()        // [1, 2, 3, 4] - one level of nesting removed
xs.flatMap { x -> [x, x] }        // maps each element to a list, a set or a range (`1..x`), then flattens one level
                                   // (bind is an alias, used by do[List] { x <- xs; ... })
xs.partition { x -> x > 1 }       // [matching, nonMatching] - two Lists
xs.zip(ys)                        // a List[Pair[A, B]]: `foreach (x, y) in xs.zip(ys)`
xs.zip(ys) { x, y -> x * y }      // the function of each pair
xs.toSet()                        // Set built from xs's elements
xs.distinct()                     // duplicates removed, first-seen order preserved
xs.slice(0, 2)                    // sublist [0, 2), clamped into range
xs.sorted()                       // new List, ascending (elements must be Comparable)
xs.sortedDescending()             // new List, descending
xs.sortedByDescending { x -> x }  // like sortedBy, but descending
xs.head()                         // first element, or null if empty (alias for first)
xs.first()                        // first element, or null if empty
xs.last()                         // last element, or null if empty
xs.tail()                         // all but the first element (throws on an empty list)
xs.take(2) / xs.drop(1)           // first n elements / all but the first n; n is clamped
xs.takeLast(2) / xs.dropLast(1)   // last n elements / all but the last n; n is clamped
xs.takeWhile { x -> x < 3 }       // longest leading run matching the predicate
xs.dropWhile { x -> x < 3 }       // xs with that leading run removed
xs.zip(ys)                        // Pair(x0, y0), Pair(x1, y1), ... - as many as the shorter list has
xs.zip(ys).toMap()                // Map x0 -> y0, ...: from a list of Pair or of Map.Entry; the later one wins
xs.groupBy { x -> x % 2 }         // Map from key to the List of elements with that key
xs.join(", ", "[", "]")           // "[1, 2, 3]" - with a prefix and a suffix
xs.mkString(", ")                 // "1, 2, 3" - joins elements into a String (join is an alias)
xs.isNotEmpty()                   // true - the negation of isEmpty
m.filterMap { k, v -> k == "name" }   // Map with only the matching entries
xs.any { x -> x > 1 }             // true if some element matches
xs.all { x -> x > 0 }             // true if every element matches
xs.none { x -> x > 5 }            // true if no element matches
xs.find { x -> x > 1 }            // first matching element, or null
xs.reduce { a, b -> a + b }       // combined from the left; null for an empty list
xs.forEach { x -> println(x) }    // runs an action per element, returns nothing
xs.count { x -> x > 1 }           // how many elements match
xs.scan(0) { acc, x -> acc + x }  // [0, x0, x0 + x1, ...] - fold that keeps every step
xs.reverse()                      // new List, elements in reverse order
xs.contains(2)                    // true if some element equals 2
xs.isEmpty()                      // true if xs has no elements
xs.size()                         // element count
m.get("key")                      // value for "key", or null if absent
m.containsKey("key")              // true if the map has a "key" entry
args.toList                       // a Java array (e.g. main's String[]) as a List
xs.toIntArray                     // a List[Int] as an Int[]; also toLongArray, toDoubleArray, toByteArray
```

`contains`, `isEmpty`, `size`, `get`, `containsKey` и `forEach` — собственные методы Java самой коллекции. Если список пришёл из Java и может быть `null`, пишите `xs?.forEach(action)`.

<!-- en: d7d4f5d98b -->
### Порции, окна и расчёты по выбранному значению

Они тоже соединяются в цепочку:

```onion
xs.chunked(3)                     // [[1,2,3],[4,5,6],[7]] - batches of at most 3, last may be smaller
xs.windowed(3)                    // [[1,2,3],[2,3,4],[3,4,5]] - sliding windows, one step at a time
ps.sumBy((p) -> p.age())          // Int - sum of the selector, typed by it as sum is (Long, Double, ...)
ps.averageBy((p) -> p.age())      // Double - average of the selector, 0.0 if empty
ps.maxBy((p) -> p.age())          // the element with the greatest key, null if empty
ps.minBy((p) -> p.born())         // the element with the smallest key: a number, a date, an amount, a string

xs.chunked(2).map { b -> (b as List).size() }   // chains like any other pipeline stage
```

<!-- en: 1895f1992e -->
## Http

Функции HTTP-клиента (используется HttpClient из Java 11+).

<!-- en: badaf40bdc -->
### Запросы GET

```
Http::get(url): String
Http::get(url, headers): String    // headers: ["Name1", "Value1", ...]
```

<!-- en: 65b7cc1e2b -->
### Запросы POST

```
Http::post(url, body): String
Http::postJson(url, jsonBody): String    // Sets Content-Type: application/json
Http::post(url, body, headers): String   // headers: as for get
```

<!-- en: 3cc72fd353 -->
### Объект Response

```
Http::getResponse(url): Response                  // status/body/headers, instead of just the body
Http::getResponse(url, headers): Response         // headers: as for get
Http::postResponse(url, body): Response
Http::postResponse(url, body, headers): Response
```

У `Response` есть методы доступа `status(): Int`, `body(): String` и `headers(): List` (`r.status` без скобок вызывает тот же метод), а также `isOk(): Boolean` (2xx), `isError(): Boolean` (4xx/5xx) и `header(name): String?` (первое значение этого заголовка, регистр не важен). Используйте их, когда важно не только тело, но и код состояния или заголовки.

<!-- en: 77893e94cb -->
### Построение запроса

Если нужны любой метод, свои заголовки, тело и ограничение времени, соберите запрос и отправьте его через `send()`. `send()` возвращает `Result[Http.Response, Http.HttpFailure]` (см. модуль Result выше), который различает два исхода:

- **`Ok(response)`**: сервер ответил, *каким бы ни был код состояния*. 404 или 500 — тоже `Ok`; проверяйте `status`, `isOk()` или `isError()` у `Response`.
- **`Err(failure)`**: ответ не пришёл. `Http.HttpFailure` говорит почему.

```
val r = Http::request("POST", "https://api.example.com/v1/messages")
  .header("content-type", "application/json")
  .header("x-api-key", key)
  .body(json)
  .timeoutSeconds(120)
  .send()                                  // Result[Http.Response, Http.HttpFailure]

if r.isOk() {
  val res = r.get()
  if res.isError() {
    IO::println("the API said no: #{res.status} #{res.body}")
  } else {
    IO::println(res.body)
  }
} else {
  val f = r.getError()
  f.kind() match {
    case "timeout" => IO::println("gave up after 120 s")
    case "connect" => IO::println("could not reach #{f.url()}: #{f.message()}")
    case _ => IO::println("connection broke: #{f.message()}")
  }
}
```

Оба исхода можно и сопоставлять по вариантам. Типы берутся из аргументов типа `Result`: `ok.value()` — это `Http.Response`, а `no.error()` — `Http.HttpFailure`, и `case _` в `match` не нужен:

```
Http::request("GET", url).send() match {
  case ok: Result.Ok => IO::println("HTTP #{ok.value().status}")
  case no: Result.Err => IO::println("no response (#{no.error().kind()})")
}
```

Работают обычные комбинаторы `Result`. `fold` сводит оба исхода к одному значению, `map` обрабатывает ответ, а `do[Result]` соединяет запросы и останавливается на первом, который не получил ответа:

```
val line = r.fold((f) -> "no response: #{f.kind()}", (res) -> "HTTP #{res.status}")
val body = r.map { res -> res.body }.getOrElse("")
val both = do[Result] {
  a <- Http::request("GET", urlA).send()
  b <- Http::request("GET", urlB).send()
  yield a.status + b.status
}
```

Если без ответа скрипт должен просто остановиться, используйте `sendOrThrow()`. Он возвращает `Response` и заново бросает исходное исключение: `java.net.http.HttpTimeoutException` или другое `java.io.IOException`. А `send().getOrThrow()` обернул бы текст ошибки в `RuntimeException`.

```
Http::request(method, url): Http.Request   // method sent as written: "GET", "PUT", "PATCH", ...
  .header(name, value)                     // adds a header (a repeated name is sent twice)
  .headers(pairs)                          // adds ["Name1", "Value1", ...]
  .body(text)                              // UTF-8 body; without one, no body is sent
  .bodyBytes(bytes)                        // a body that is not text
  .timeoutSeconds(n) / .timeoutMillis(n)   // per-request timeout (default: none)
  .send(): Result[Http.Response, Http.HttpFailure]
  .sendOrThrow(): Http.Response            // throws on no response
  .download(path): Long                    // writes the body to a file; its size

Http.HttpFailure                           // a value, never thrown
  .kind(): String                          // "timeout" | "connect" | "io"
  .isTimeout() / .isConnect(): Boolean
  .method() / .url() / .message(): String
  .cause(): Throwable                      // the underlying exception
```

- `kind` — одно из значений:
  - `"timeout"`: истекло ограничение времени запроса.
  - `"connect"`: соединение не установлено. Сюда относятся отказ, неизвестный или недоступный хост, 30-секундный предел на соединение и неудачное рукопожатие TLS.
  - `"io"`: соединение оборвалось при отправке или получении.
- На соединение отводится 30 секунд независимо от того, задано ли ограничение времени запроса.
- `Request` неизменяем: каждый шаг возвращает новый запрос, поэтому базовый запрос с заголовками аутентификации можно использовать совместно и дополнять.
- Ошибки программиста исходами не считаются. Они бросают `IllegalArgumentException` на том шаге, где допущены, а не в `send()`. Это:
  - неправильный URL или метод
  - имя или значение заголовка, равное null
  - заголовок, которым управляет сам клиент JDK (`Host`, `Content-Length`, ...)
  - ограничение времени, которое не является положительным
- URL, пришедший извне программы, например из ввода пользователя, — не ошибка программиста. Сначала проверьте его: `if !Http::isUrl(text) { ... }`. Проверяется только текст, поэтому хост всё ещё может находиться в вашей собственной сети.
- Эффекты: построение запроса чистое. `send()`/`sendOrThrow()` — это `net`, а `download` — `net` и `write`. `--plan` прослеживает шаги до литерального URL и показывает его хост (`net api.example.com`).

<!-- en: 8762da3d53 -->
### Двоичные тела и загрузка файлов

```
Http::getBytes(url): byte[]
Http::download(url, path): Long          // streams to disk; returns the size in bytes
response.bytes(): byte[]                 // on any Http.Response
```

- `getBytes` и `download` бросают `IOException`, если код состояния не 2xx. Страница с ошибкой никогда не сохраняется вместо файла.
- `download` никогда не держит всё тело в памяти. Файл появляется, только когда пришёл целиком, поэтому при обрыве соединения старый файл остаётся прежним.
- Для загрузки, которой нужен заголовок, соберите запрос: `Http::request("GET", url).header("Authorization", "Bearer t").download("report.pdf")`.
- `response.body()` декодирует в кодировке, которую указал сервер, а если он её не указал — в UTF-8.

<!-- en: 304bc77c80 -->
### Другие методы

```
Http::put(url, body): String
Http::delete(url): String
```

<!-- en: 4e94fc105a -->
### Клиент WebSocket

`Http::webSocket(url)` открывает соединение, в котором обе стороны отправляют, когда хотят:

```onion
import { onion.Http }

try (val socket = Http::webSocket("wss://example.com/feed", ["Authorization", "Bearer t"])) {
  socket.send("subscribe")
  socket.eachText { text -> println(text) }
}
```

| Метод | Действие |
|---|---|
| `send(text)`, `send(bytes)` | отправляет сообщение |
| `receive()` | ждёт следующее сообщение в виде текста; null, когда соединение закрыто |
| `receive(millis)` | сдаётся по истечении этого времени и даёт null; различить два случая помогает `isOpen()` |
| `receiveBytes()` | следующее сообщение в виде байтов |
| `eachText { text -> }` | выполняется для каждого сообщения, пока соединение не закроется |
| `close()`, `isOpen()`, `closeStatus()` | завершает его; открыто ли оно; статус, с которым его закрыла другая сторона |

- Заголовки необязательны: имена и значения чередуются.
- Если соединиться не удалось, это `IOException`, со статусом, когда отказал сервер (`the server answered 404`).
- Если соединение обрывается, `receive()` бросает `IOException`. Обычное завершение даёт null.
- Сообщения ждут по порядку, пока вы их не заберёте. Когда ждёт 1000 сообщений, отправителю тоже приходится ждать.

<!-- en: c27a663dfd -->
### Функции для URL

```
Http::isUrl(str): Boolean                // an absolute http or https URL
Http::encodeUrl(str): String
Http::decodeUrl(str): String            // same as Codec::urlDecode
Http::buildQuery(params): String        // params: alternating keys and values
Http::buildUrl(baseUrl, params): String // appends "?"/"&" + buildQuery(params)
```

<!-- en: 696d5ce6dd -->
### Пример

```
val response: String = Http::get("https://api.example.com/data");
val data: Object = Json::parse(response);

val postResponse: String = Http::postJson(
  "https://api.example.com/users",
  "{\"name\": \"Bob\"}"
);
```

<!-- en: 3cc1c0c1a1 -->
## HttpResource

Объект, стоящий за литералом `http"…"` (динамическая форма — `http(url)`); его возвращает `onion.Resources::http`. Он объединяет URL и методы запросов к этой конечной точке, поэтому получить и разобрать данные можно одним выражением:

```onion
val h = http"https://api.example.com/users"
h.url()                                // the underlying URL string

h.get()                                // GET, response body as String
h.get(["Authorization", "Bearer t"])   // GET with headers (alternating names/values)
h.getJson()                            // GET, body parsed as JSON (see Json::parse)
h.bytes()                              // GET, response body as byte[]; throws unless 2xx
h.download("users.zip")                // GET to a file, streamed; throws unless 2xx

h.post("body text")                    // POST, response body as String
h.postJson("{\"name\": \"Bob\"}")      // POST with Content-Type: application/json
h.put("body text")                     // PUT, response body as String
h.delete()                             // DELETE, response body as String
```

`read(shape)` отправляет GET и разбирает тело переданным `Shape[T]`. Ошибка передачи или разбора несёт этот URL в полученном `Defect` (так что видно, *какая это конечная точка*):

```onion
val o: Outcome[Config] = http"https://api.example.com/config".read(shape)   // Outcome[T], not an exception
```

`eachLine(shape)` отправляет GET и читает по одному значению из строки тела. Сохраняются и прочитанные строки, и `Defect` для остальных, каждый со своей строкой в ответе. Ошибка передачи — это один дефект, а не исключение:

```onion
val results: List[Outcome[Row]] = http"https://api.example.com/feed".eachLine(shape)
```

`request(method)` даёт полное построение `Http::request` с уже подставленным URL этого ресурса — для того, чего не могут методы выше: заголовка, ограничения времени, тела при любом методе или кода состояния ответа:

```onion
val res = http"https://api.example.com/x".request("GET")
  .header("Authorization", "Bearer t")
  .timeoutSeconds(5)
  .send()                                // Result[Http.Response, Http.HttpFailure]
```

---

<!-- en: 6d1a0c8fca -->
## DateTime

Функции для даты и времени в миллисекундах эпохи Unix.

<!-- en: 0a1db92965 -->
### Текущее время

```
DateTime::now(): Long              // Current epoch milliseconds
DateTime::nowString(): String      // ISO format (local timezone)
DateTime::nowString(pattern): String
```

<!-- en: b7a8ecfb8a -->
### Разбор

```
DateTime::parse(isoString): Long
DateTime::parse(dateTime, pattern): Long
```

`parse(isoString)` принимает `2026-11-11`, `2026-11-11T10:00[:00]` (местный часовой пояс) и значение с `Z` или смещением (`2026-11-11T10:00:00+09:00`), которое задаёт точный момент.

<!-- en: 86885d20b2 -->
### Форматирование

```
DateTime::format(epochMillis): String
DateTime::format(epochMillis, pattern): String
```

<!-- en: 2e46e64276 -->
### Составные части

```
DateTime::year(epochMillis): Int
DateTime::month(epochMillis): Int       // 1-12
DateTime::day(epochMillis): Int         // 1-31
DateTime::hour(epochMillis): Int        // 0-23
DateTime::minute(epochMillis): Int      // 0-59
DateTime::second(epochMillis): Int      // 0-59
DateTime::dayOfWeek(epochMillis): Int   // 1=Monday, 7=Sunday
DateTime::dayOfYear(epochMillis): Int   // 1-366
```

<!-- en: 7bb9322309 -->
### Арифметика

```
DateTime::addDays(epochMillis, days): Long
DateTime::addHours(epochMillis, hours): Long
DateTime::addMinutes(epochMillis, minutes): Long
DateTime::addSeconds(epochMillis, seconds): Long
DateTime::addMonths(epochMillis, months): Long
DateTime::addYears(epochMillis, years): Long
```

`addDays`, `addMonths` и `addYears` сдвигают календарную дату и сохраняют местное время, даже при переходе на летнее время и обратно. `addHours`, `addMinutes` и `addSeconds` прибавляют прошедшее время.

<!-- en: 453bd32ab3 -->
### Сравнение

```
DateTime::diff(time1, time2): Long        // Difference in milliseconds
DateTime::diffDays(time1, time2): Int
DateTime::diffHours(time1, time2): Long   // whole hours / minutes / seconds
DateTime::diffMinutes(time1, time2): Long
DateTime::diffSeconds(time1, time2): Long
DateTime::isBefore(time1, time2): Boolean
DateTime::isAfter(time1, time2): Boolean
DateTime::dayName(epochMillis): String    // "Friday"  (English, locale-independent)
DateTime::monthName(epochMillis): String  // "March"
```

<!-- en: 8e0293152e -->
### Создание

```
DateTime::of(year, month, day): Long
DateTime::of(year, month, day, hour, minute, second): Long
DateTime::today(): Long                 // = startOfDay(now())
DateTime::startOfDay(epochMillis): Long
DateTime::endOfDay(epochMillis): Long
```

<!-- en: d7fed8272b -->
### Пример

```
val now: Long = DateTime::now();
IO::println("Today: " + DateTime::format(now, "yyyy-MM-dd"));

val tomorrow: Long = DateTime::addDays(now, 1);
IO::println("Tomorrow: " + DateTime::format(tomorrow));

val birthday: Long = DateTime::of(1990, 5, 15);
val age: Int = DateTime::diffDays(now, birthday) / 365;
```

---

<!-- en: 37ba999a73 -->
## Net

TCP-сокеты. `Http` отправляет запросы, а этот модуль работает с любым протоколом и принимает соединения.

<!-- en: 76959cd1ea -->
### Net::connect

```onion
val conn = Net::connect("example.com", 80)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

`Net::connect(host, port, timeoutMillis)` сдаётся по истечении этого времени, а не ждёт предела операционной системы, который при потере пакета может превышать минуту.

Соединение читает через `readLine()` (null в конце потока), `readAll()` (UTF-8, пока другая сторона не закроет соединение) и `readBytes()`; пишет через `write(text)`, `writeLine(text)` (добавляет CRLF, как ожидают построчные протоколы) и `writeBytes(bytes)`. Каждая запись отправляется сразу, ничего не задерживается в буфере. `timeout(millis)` ограничивает ожидание при чтении, `closeWrite()` закрывает только запись, чтобы сообщить о конце, но продолжать читать, `close()` можно вызывать несколько раз, а `conn.isClosed()` говорит, закрыто ли соединение.

<!-- en: 9b6c3e30e0 -->
### Net::listen

```onion
val listener = Net::listen("localhost", 0, 4)   // 0 asks the OS for a free port
IO::println("listening on " + listener.port())

val peer = listener.accept()
peer.writeLine("hello " + peer.remoteAddress())
peer.close()
listener.close()
```

Порт 0 просит у операционной системы свободный порт, а `port()` сообщает, какой она выбрала; так сервер можно тестировать, не угадывая номер. С `"localhost"` он недоступен из сети; с `null` вместо хоста слушает все локальные адреса. Чтобы освободить поток, ожидающий в `accept()`, закройте слушатель; `listener.isClosed()` говорит, закрыт ли он.

`Net::listen(port)` — краткая форма последнего случая: слушает все локальные адреса с очередью на 50 соединений, как `Net::listen(null, port, 50)`.

Ошибка содержит адрес, с которым она связана, поэтому `catch` в Onion называет хост, а не просто сообщает «connection refused».

---

<!-- en: 1568392534 -->
## Server

Сервер HTTP/1.1 и WebSocket, написанный на Onion и без зависимостей.

<!-- en: 1151ded1ef -->
### Server::start

```onion
val server = Server::start("localhost", 8080)
server.get("/hello/:name") { req -> Server::text("hi " + req.param("name")) }
server.await()
```

`Server::start(port)` слушает все локальные адреса, `Server::start(host, port)` — один. Порт 0 просит у операционной системы свободный порт, который затем сообщает `port()`. `await()` ждёт завершения процесса. `stop()` останавливает сервер; см. [Остановка](#stopping).

<!-- en: 728911f4e7 -->
### Маршруты

Маршрут — это метод и путь. Сегмент вида `:name` соответствует любому сегменту, а `req.param("name")` возвращает его в декодированном виде:

```onion
server
  .get("/todos/:id") { req -> Server::text("todo " + req.param("id")) }
  .post("/todos") { req -> Server::text(req.body()).withStatus(201) }
  .delete("/todos/:id") { req -> Server::status(204, "") }
```

| Метод | Обслуживает |
|---|---|
| `get`, `post`, `put`, `delete`, `patch` | этот метод HTTP; `get` отвечает и на HEAD |
| `route(method, path, handler)` | любой другой метод, например `"OPTIONS"` |
| `handle(path, handler)` | все методы |
| `files(prefix, directory)` | файлы из каталога (см. ниже) |
| `spa(directory)` | одностраничное приложение: его файлы и `index.html` для адресов, которые оно обрабатывает само |
| `handleAll(handler)` | всё, чему больше ничего не подошло |

- **Побеждает более буквальный маршрут.** `/todos/new` выбирается раньше `/todos/:id`, в каком бы порядке их ни добавили.
- **Без `handleAll`** известный путь с другим методом даёт 405 с заголовком `Allow`, а неизвестный путь — 404.
- **Обработчик, бросивший исключение**, даёт 500. Сервер продолжает работать.

В `handleAll` можно и выбирать через `match`, когда путям нужен шаблон:

```onion
server.handleAll((req) -> req.path() match {
  case re"/users/(\d+)" (id) => Server::json("{\"id\":" + id + "}")
  case "/health" => Server::text("ok")
  case _ => Server::notFound()
})
```

<!-- en: 30ab5ba745 -->
### Статические файлы

```onion
server.files("/assets", "public")      // GET /assets/app.css is public/app.css
```

- Тип содержимого определяется по расширению.
- Каталог отвечает своим `index.html`.
- Файлы отправляются с диска, поэтому большой файл не заполняет память.
- Ничего за пределами каталога не отдаётся: ни через `..`, ни через символическую ссылку.
- Имя, которое начинается с точки, например `.env`, даёт 404. Исключение — `.well-known`.

`files`, `spa` и `Server::file` отправляют не больше, чем нужно клиенту:

| Клиент | Получает |
|---|---|
| уже имеет этот файл (`If-None-Match`, `If-Modified-Since`) | 304 без содержимого |
| просит часть (`Range`), как видеоплеер или `curl -C -` | 206 с этой частью или 416, если её нет |
| просит несколько частей сразу | файл целиком |

- Файл несёт `ETag` и `Last-Modified`, составленные из его времени и размера.
- Он отправляется с `Cache-Control: no-cache`: браузер хранит его, но каждый раз спрашивает, не изменился ли он.
- Файл с датой раньше 1981 года ничего этого не получает. Воспроизводимые сборки ставят такую дату всем файлам, поэтому о версии она ничего не говорит.

Для файлов, имя которых меняется вместе с содержимым, как в сборке Vite, можно обойтись и без вопроса:

```onion
server.use { req, next ->
  val answer = next.handle(req)
  if req.path().startsWith("/assets/") && answer.status() == 200 {
    answer.withHeader("Cache-Control", "public, max-age=31536000, immutable")
  } else { answer }
}
```

<!-- en: 12063746ae -->
### Сжатие

Текст, JSON, скрипты, SVG и WebAssembly уходят в gzip клиентам, которые его принимают. Это верно и для файлов, и для обработчиков, и для `WebApi`. Ответы меньше 1 КиБ отправляются как есть.

- `server.compress(false)` отключает его.
- `withHeader("Cache-Control", "no-transform")` оставляет один ответ как есть. Делайте так, если в одном ответе есть и секрет, и текст, который может выбрать посторонний: длина в сжатом виде кое-что сообщает о секрете.
- Обработчик, который задаёт `ETag` или `Last-Modified` для ответа 200, тоже получает 304.

<!-- en: 08b380d1cc -->
### Запрос

| Метод | Возвращает |
|---|---|
| `method()`, `path()` | путь без строки запроса |
| `param(name)` | то, чему соответствовал `:name`; ошибка, если такого имени в маршруте нет |
| `longParam(name)` | то же как `Long`; всё, кроме целого числа, даёт 404 |
| `params(shape)` | параметры запроса в виде записи по её shape `json`; то, что не подходит, даёт 422 |
| `params()`, `query()` | параметры запроса в виде `Map`; необработанная строка запроса, `""`, если её нет |
| `body()`, `bytes()` | тело как текст UTF-8 или в том виде, как его отправили |
| `header(name)`, `headers()` | один заголовок или null; все в виде `Map` |
| `cookie(name)`, `cookies()` | одна cookie или null; все в виде `Map` |

Тело читается целиком до запуска обработчика. Тело больше 10 МиБ даёт 413 и не доходит ни до одного обработчика. `server.maxBodySize(bytes)` меняет предел, а `server.maxBodySize("/videos", bytes)` — предел для одного пути.

<!-- en: 9b7ca06022 -->
### Формы и загрузка файлов

```onion
server.maxBodySize("/photos", 100L * 1024L * 1024L)
server.post("/photos") { req ->
  val form = req.form()
  val photo = form.file("photo")
  if photo == null { throw Server::failure(422, "no photo") }
  photo.saveTo("photos/" + newId() + ".jpg")
  Server::text("saved " + (form.value("title") ?: "it")).withStatus(201)
}
```

| Метод | Возвращает |
|---|---|
| `form.value(name)`, `form.values(name)`, `form.names()` | первый текст поля или null; все; имена полей |
| `form.file(name)`, `form.files(name)` | первый файл поля или null; все |
| `upload.saveTo(path)` | ничего; записывает новый файл |
| `upload.open()`, `upload.bytes()`, `upload.size()` | содержимое в виде потока или в памяти; его длина |
| `upload.fileName()`, `upload.contentType()` | то, что сообщает клиент. Не доверяйте ни тому, ни другому |

- `req.form()` читает `multipart/form-data` и `application/x-www-form-urlencoded`. Всё остальное даёт 415.
- **Длинное тело не заполняет память.** Если оно больше 1 МиБ, оно ждёт во временном файле, который удаляется после ответа на запрос. Файлы всех запросов занимают не более половины свободного места на диске.
- `req.open()` читает любое тело как поток, а `req.size()` — его длина.
- Сохраняйте загруженный файл под именем, которое выбрали сами. Имя от клиента может быть каким угодно.

<!-- en: 311acb82b8 -->
### Длинные ответы

`Server::stream` пишет тело понемногу, поэтому ему никогда не нужно помещаться в память:

```onion
server.get("/numbers.csv") { req ->
  Server::stream("text/csv") { out ->
    foreach i in 1..1000000 { out.write((i + "\n").getBytes("UTF-8")) }
  }
}
```

- Оно пишется после возврата из обработчика, поэтому медленный клиент не занимает место обработчика.
- Если блок бросает исключение, соединение обрывается. Так клиент узнаёт, что тело неполное.
- `out.flush()` отправляет то, что есть к этому моменту.

<!-- en: e9a6bab46e -->
### Остановка

`stop()` перестаёт принимать соединения, ждёт текущие запросы, а затем закрывает остальное. Ленты событий и WebSocket закрываются первыми.

- Он ждёт не более 5 секунд; `server.graceSeconds(n)` меняет это. То, что к этому времени не завершилось, обрывается.
- Сервер в `await()` останавливается так же, когда процесс получает SIGTERM или Ctrl-C.
- `server.onStop { db.close() }` выполняется, когда всё это сделано. Несколько действий выполняются в порядке добавления; если одно бросает исключение, оно записывается в журнал и не задерживает другие.
- Держите это время меньше того, что система даёт до принудительного завершения процесса: 10 секунд в Docker, 30 в Kubernetes.

<!-- en: 4ce277ea2e -->
### HTTPS

```onion
val server = Server::startHttps(443, Server::certificate("fullchain.pem", "privkey.pem"))
server.redirectHttp(80)          // sends plain HTTP to HTTPS
server.strictTransport(300L)     // tells browsers to use HTTPS only
```

- Файлы — в формате PEM, как их пишут certbot, acme.sh и mkcert. Ключ с парольной фразой отклоняется.
- **Обновлённый сертификат не требует перезапуска.** Файлы проверяются каждую минуту. Пока новые не читаются, остаётся старый сертификат, а в журнале указана причина.
- Поддерживаются TLS 1.3 и TLS 1.2 с шифрами, у которых есть прямая секретность.
- **Браузеры сами используют HTTP/2**, и для ваших обработчиков ничего не меняется. Одно соединение несёт до 100 запросов одновременно. `server.http2(false)` отключает его. WebSocket и обычный HTTP остаются на HTTP/1.1.
- `redirectHttp` возвращает слушатель другого порта, который останавливается вместе с сервером.
- `strictTransport(seconds)` нельзя отменить, пока не истечёт это время. Начните с короткого.
- `req.isSecure()` говорит, использовал ли клиент HTTPS; в этом случае `Sessions` помечает свою cookie как `Secure`.
- В `metrics()` есть `tls_certificate_expires_timestamp_seconds`, чтобы вас предупредили до окончания срока.
- Несколько имён: `Server::certificate(...) + Server::certificate(...)`. Каждый клиент получает сертификат для запрошенного имени, а если такого нет — первый.

<!-- en: b4bbf416fb -->
### Сертификаты Let's Encrypt

```onion
val server = Server::startHttps(443, Server::letsEncrypt("you@example.com", ["example.com"], "certificates"))
server.redirectHttp(80)          // needed: Let's Encrypt looks here for the proof
```

Сервер сам получает сертификат и обновляет его, когда остаётся треть срока.

- Имена уже должны указывать на эту машину, а порт 80 должен быть открыт из интернета.
- Пока нет первого сертификата, обычно несколько секунд, соединения HTTPS отклоняются.
- **Сохраняйте каталог**, здесь `certificates`, от одного развёртывания к другому. В нём ключ учётной записи и сертификат, а Let's Encrypt ограничивает, сколько их выдаётся на одни и те же имена за неделю.
- При неудаче в журнале указана причина. Повторная попытка — через 15 минут, затем всё реже.
- Имя со звёздочкой (`*.example.com`) отклоняется: через порт 80 его не подтвердить.
- Этот вызов означает согласие с условиями Let's Encrypt.
- `Server::acme(directoryUrl, email, names, directory)` использует другой центр сертификации. Сначала попробуйте тестовый центр Let's Encrypt, `https://acme-staging-v02.api.letsencrypt.org/directory`.
- Если за одним именем стоит несколько серверов, получите сертификат в другом месте и используйте `Server::certificate`.

<!-- en: 025b4bf048 -->
### Журнал доступа

`server.accessLog()` пишет через [`Log`](#log-module) строку для каждого запроса после ответа на него:

```text
2026-12-22T09:25:23.120+09:00 INFO  request id=5f0c2a91b3d4e687 method=GET path=/todos/7 status=200 ms=3 bytes=41 client=127.0.0.1
```

- `ONION_LOG_FORMAT=json` превращает каждую строку в объект JSON — для сборщика журналов.
- Код состояния 500 и выше — предупреждение, поэтому `ONION_LOG=warn` показывает только такие строки.
- Исключение из обработчика — это строка ошибки с трассировкой стека и тем же `id`.
- `req.id()` даёт этот `id`, чтобы ставить его в свои строки: `Log::info("paid", ["id": req.id()])`. После `server.behindProxy(true)` это `X-Request-Id` прокси, если он есть.
- `cut=true` означает, что клиент ушёл до окончания ответа. Строка `refused` — это соединение, которое не прислало правильного запроса.
- Строка запроса, заголовки и cookie не пишутся, так как в них могут быть секреты.

<!-- en: ef024d7ddd -->
### Метрики

`server.metrics()` возвращает счётчики и длительности в тексте, который читает Prometheus. Отдавайте его там, куда попадёт только ваш мониторинг, например со второго сервера на `localhost`:

```onion
Server::start("localhost", 9100).get("/metrics") { req -> Server::text(server.metrics()) }
```

| Метрика | Что показывает |
|---|---|
| `http_requests_total` | ответы по `method`, `route` и `status` |
| `http_request_duration_seconds` | гистограмма их длительности по `method` и `route` |
| `http_requests_refused_total`, `http_requests_cut_total` | неправильные или медленные запросы; клиенты, ушедшие слишком рано |
| `http_requests_in_flight`, `http_requests_waiting` | текущие запросы; те, что ждут `maxConcurrent` |
| `http_connections_open`, `http_websockets_open` | текущие соединения |
| `jvm_heap_used_bytes`, `jvm_heap_max_bytes` | память |

`route` — это шаблон маршрута, например `/todos/:id`, поэтому рядов никогда не больше, чем маршрутов. Файлы — это `(file)`, страницы `spa` — `(app)`, `handleAll` — `(other)`, всё остальное — `(none)`.

<!-- en: f7dd44497a -->
### Ограничения

| Ограничение | Что происходит при превышении |
|---|---|
| 64 обработчика одновременно; `server.maxConcurrent(n)` меняет это | остальные запросы ждут своей очереди |
| 10 000 открытых соединений | новое закрывается |
| из них 2500 на одного клиента; `server.maxConnectionsPerClient(n)` меняет это | новое закрывается |
| число запросов не ограничено; `server.limitRequests(600, 60L)` разрешает клиенту 600 в минуту | 429 с `Retry-After` |
| 64 КиБ на строку запроса и заголовки | 431 |
| 10 с на рукопожатие TLS | соединение закрывается |
| 30 с на заголовки и между запросами в одном соединении | 408, или соединение закрывается |
| тело, которое приходит медленнее 1000 байт в секунду после минуты отсрочки | 408 |
| принимаемые тела запросов заполнили четверть кучи | 503 |
| клиент, который за минуту принимает меньше 64 КиБ более длинного ответа | соединение закрывается |

- Увеличьте `maxConcurrent`, если обработчики в основном ждут базу данных или другой сервис.
- Медленный клиент занимает соединение, но никогда не занимает место обработчика.
- **На Java 24 и новее тысячи одновременных соединений обходятся дёшево:** они получают виртуальные потоки.
  - Короткие обработчики тоже выполняются на них. Хотя бы один процессор всегда свободен от обработчиков, поэтому долгое вычисление никого не задерживает.
  - Когда вычисления в другом месте, например в `Future::async`, занимают все процессоры, сервер примерно за полсекунды добавляет потоки.
  - `ONION_JAVA_OPTS=-Donion.server.virtualThreads=false` отключает их. На Java 21–23 `=true` включает их, но тогда вычисления в `Future::async` могут задерживать сервер.
- Клиент — это адрес IPv4 или сеть IPv6 /64. У офиса или мобильной сети может быть один общий адрес, поэтому оставляйте запас.
- После `server.behindProxy(true)` соединения не считаются по клиентам, а `limitRequests` ориентируется на `X-Forwarded-For`.
- Ограничение на соединения не касается самой этой машины, если вы не задали его сами.

<!-- en: 5a48f7bf29 -->
### Ответ

| Функция | Ответ |
|---|---|
| `Server::text`, `Server::json`, `Server::html` | 200 с текстом этого типа |
| `Server::bytes(content, contentType)` | 200 с байтами |
| `Server::file(path)` | 200 с одним файлом, отправляемым с диска |
| `Server::notFound()` | 404 |
| `Server::status(code, body)` | всё остальное |
| `throw Server::failure(code, message)` | ошибка с любой глубины внутри обработчика в виде problem JSON |

`Server::file` отдаёт ровно тот путь, который получил. Чтобы файл выбирал клиент, используйте `files`.

Ответы неизменяемы, поэтому `withStatus`, `withHeader` и `withCookie` возвращают новый:

```onion
val r = Server::json("{\"a\":1}").withStatus(201).withHeader("X-Test", "yes")
```

Построение ответа не затрагивает сокеты, поэтому обработчик можно тестировать отдельно: читайте ответ через `status()`, `body()`, `bytes()` и `header(name)`.

<!-- en: fbaa30d251 -->
### Cookie

```onion
val signedIn = Server::text("hi").withCookie("sid", token)
val forAnHour = Server::text("hi").withCookie(Server::cookie("sid", token).maxAgeSeconds(3600).secure(true))
val signedOut = Server::text("bye").withoutCookie("sid")
```

- По умолчанию cookie живёт до закрытия браузера, действует для всех путей и имеет `HttpOnly` и `SameSite=Lax`.
- `Server::cookie` возвращает `Server.Cookie`. Его шаги — `maxAgeSeconds`, `path`, `domain`, `secure`, `httpOnly` и `sameSite`.
- `req.setCookie(cookie)` задаёт cookie из обработчика, который не возвращает `Response`.
- Значением может быть любой текст. То, чего cookie содержать не может, кодируется процентами, а `req.cookie` это декодирует.

<!-- en: f1042f4b6c -->
### WebSocket

`server.webSocket(path) { socket -> ... }` задаёт маршрут для соединения, в котором обе стороны отправляют когда угодно:

```onion
server.webSocket("/rooms/:id") { socket ->
  if !rooms.contains(socket.param("id")) { throw Server::failure(404, "no such room") }
  socket.send("welcome")
  socket.onText { text -> socket.send("you said " + text) }
  socket.onClose { println("gone") }
}
```

| Метод | Действие |
|---|---|
| `send(text)`, `send(bytes)` | отправляет сообщение и сразу возвращается; слишком медленный клиент отключается |
| `onText { text -> }`, `onBytes { bytes -> }` | выполняется для каждого сообщения, по одному |
| `onClose { }` | выполняется один раз, как бы ни закончилось соединение |
| `close()`, `isOpen()` | завершает его; принимает ли оно ещё сообщения |
| `request()`, `param(name)` | запрос, который его открыл |

- Обработчик выполняется до открытия соединения и может отказать, бросив `Server::failure`.
- Страница другого источника получает отказ 403, поскольку её браузер отправил бы и cookie пользователя.
- Длина сообщения не больше, чем разрешает `maxBodySize`.
- Чтобы отправлять странице типизированные значения, используйте `events` из `WebApi`: он делает всё это за вас.

<!-- en: ce1baec548 -->
### Фильтры

`server.use { req, next -> ... next.handle(req) ... }` выполняется вокруг каждого запроса. Добавленный первым — самый внешний. Фильтр может ответить сам или изменить ответ `next`.

<!-- en: f798451c45 -->
### WebApi

`server.api("/api")` возвращает `WebApi` — JSON API, обработчики которого работают с записями:

```onion
val api = server.api("/api")
api.get("/todos").returns(Todo::doc().list()) { req -> store.all() }
api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> store.add(draft) }
api.delete("/todos/:id").runs { req -> store.remove(req.longParam("id")) }
```

| Метод | Действие |
|---|---|
| `get`, `post`, `put`, `patch`, `delete` | начинает маршрут; `takes`, `returns` и `runs` завершают его |
| `query(shape)` | после `get(path)` и подобных: передаёт обработчику параметры запроса в виде записи |
| `events(path, shape)` | лента событий; `send(value)` отправляет всем слушающим страницам, `listeners()` считает их. Завершающий `{ req -> ... }` может отказать слушателю, бросив исключение |
| `events(path, shape, query)` | то же для страниц, которые отправляют типизированные параметры запроса; проверка — `{ req, query -> ... }` |
| `feed.send(value) { page -> ... }` | отправляет только страницам, которые выбрало условие, например по `page.param("id")` |
| `feed.onOpen { page -> ... }`, `feed.onClose { page -> ... }` | выполняется, когда страница начинает слушать и когда она ушла; `page.send(value)` отправляет только этой странице, `page.request()` — её запрос |
| `typescript()`, `javascript()` | клиент для браузера, с типами и без них |
| `allowOrigin(origin)` | позволяет приложению с другого источника вызывать API |

Клиент также отдаётся как `client.js` под этим префиксом. Руководство — [Веб-приложения](../guide/web-apps.md).

<!-- en: 9937bd624b -->
### Sessions

`Sessions[T]` с помощью cookie помнит, кто вошёл в систему. `T` — то, что хранит сессия, например идентификатор пользователя:

```onion
val logins = new Sessions[String]()
logins.start(req, "ali")                 // signs in, and sets the cookie
val name: String? = logins.find(req)     // null when nobody is signed in
val sure: String = logins.require(req)   // or answers 401
logins.end(req)                          // signs out
```

| Метод | Задаёт |
|---|---|
| `lifetimeSeconds(n)` | сколько живёт неиспользуемая сессия; если не задано — две недели |
| `cookieName(name)` | имя cookie; если не задано — `sid` |
| `secure(true)` | `Secure` для cookie всегда, а не только за HTTPS |

Сессии хранятся в памяти, если не указано хранилище:

- `new Sessions[String](Sessions::database(db))` хранит их в базе данных, поэтому они переживают перезапуск.
- `Sessions::database(db, shape)` хранит запись; третий аргумент задаёт имя таблицы.
- Собственный `Sessions.Store` хранит их где угодно ещё.

<!-- en: 45b6797439 -->
### RateLimit

`new RateLimit(times, seconds)` ограничивает, как часто можно что-то пробовать, считая отдельно для каждого ключа:

| Метод | Действие |
|---|---|
| `take(key)` | засчитывает попытку; лишняя даёт 429 с `Retry-After` |
| `tryTake(key)` | то же, но возвращает `false` |
| `clear(key)` | начинает счёт для ключа заново |

`req.clientAddress()` — хороший ключ. После `server.behindProxy(true)` это адрес, который сообщил прокси, а не его собственный.

---

<!-- en: b4431a7a99 -->
## Archive

Zip и gzip (`onion.Archive`). Tar не поддерживается.

```onion
Archive::zip("out.zip", ["a.txt", "b.txt"])
Archive::zipDir("site.zip", "site")          // keeps paths relative to "site"
val names = Archive::entries("out.zip")      // without extracting
val written = Archive::unzip("out.zip", "extracted")

Archive::gzipFile("big.log", "big.log.gz")   // streams, rather than reading it all in
Archive::gunzipFile("big.log.gz", "big.log") // and the reverse
val bytes = Archive::gunzip(Archive::gzip(text.getBytes()))
```

- **`unzip` ничего не пишет за пределами целевого каталога.** Элемент с именем `../../.ssh/authorized_keys` (атака «zip slip») бросает исключение, и сообщение называет этот элемент.
- `unzip` возвращает абсолютные пути, даже если `targetDir` относительный.
- Время элементов фиксировано, поэтому из одних и тех же файлов всегда получаются одни и те же байты. Для архива можно вычислить контрольную сумму и хранить его в кеше.

---

<!-- en: c0aaf2d667 -->
## Concurrent

Потоки и всё, что им нужно, чтобы безопасно делить работу (`onion.Concurrent`).

В пуле фиксированное число обычных потоков: используйте его, чтобы ограничить, сколько работы выполняется одновременно. Для множества задач, которые в основном ждут, используйте [`Future::async`](#future-module).

<!-- en: 711b488ebb -->
### Несколько элементов одновременно

`parallelMap` — это `map`, который обрабатывает несколько элементов одновременно:

```onion
val thumbs = files.parallelMap { f -> resize(f) }          // one for each processor
val pages = urls.parallelMap(16) { u -> Http::get(u) }     // at most 16; good for work that waits
```

- Результаты идут в порядке списка.
- Если функция бросает исключение, новые элементы больше не начинаются, и это исключение доходит до вызывающего кода.

<!-- en: defc5db665 -->
### Pool

```onion
val pool = Concurrent::pool(4)                     // or Concurrent::pool() for one per CPU
val bodies = pool.mapAll(urls, (u) -> Http::get(u))
pool.close()
```

- `mapAll` возвращает результаты **в порядке входных данных**, какой бы ни был готов первым. Если элемент завершился ошибкой, он дожидается остальных и затем бросает исключение.
- Закрывайте пул, когда он больше не нужен. Забытый пул не удерживает программу от завершения.

Полный API:

- `Concurrent::cpus()`: число доступных процессоров на этой машине (такой размер выбирает `Concurrent::pool()` без аргумента)
- `pool.size()`: сколько потоков в этом пуле
- `pool.submit(f)`: выполняет `f` в потоке пула и возвращает `Future`
- `pool.mapAll(items, f)`: см. выше
- `pool.close()`: больше не принимает работу и прерывает текущую
- `pool.awaitClose(timeoutMillis)`: больше не принимает работу и ждёт текущую; возвращает, всё ли завершилось за отведённое время

<!-- en: 93c890d766 -->
### Повторяющаяся работа

```onion
val cleanup = Concurrent::every(60000L) { store.purge() }   // now, then a minute after each run ends
cleanup.close()                                             // waits for the run in progress
```

- Все запуски идут в одном потоке, поэтому два никогда не пересекаются.
- Запуск, бросивший исключение, записывается в журнал как ошибка, а следующий всё равно состоится.
- `close()` никогда не прерывает запуск. `awaitClose(timeoutMillis)` ждёт не дольше заданного времени и возвращает, завершилась ли работа.
- Блок может сам вызвать `close()`: тогда этот запуск последний.
- `isClosed()` говорит, закрыта ли работа. Поток — демон и не удерживает программу от завершения.

<!-- en: c7f51a8fe6 -->
### Counter, Lock, Channel

```onion
val hits = Concurrent::counter()
hits.increment()

val lock = Concurrent::lock()
lock.withLock { /* … */ }         // releases even if the body throws

val chan: Concurrent.Channel[String] = Concurrent::channel(16)   // bounded on purpose
chan.send("work")                   // chan.send(42) is a compile error
val item = chan.receiveTimeout(1000) // a String?, null rather than blocking forever
```

- Предпочитайте `withLock` паре `acquire` и `release`. Если код между ними бросит исключение, блокировка останется занятой, и другие потоки будут ждать вечно.
- У канала всегда есть предел, поэтому быстрый отправитель не может заполнить память. Он не принимает `null`, который означает «ничего не пришло».

Полный API:

- `Concurrent::counter()` / `Concurrent::counter(initial)`
- `counter.get()` / `counter.increment()` / `counter.decrement()` / `counter.add(delta)` / `counter.set(next)`
- `counter.compareAndSet(expected, next)`: задаёт значение, только если оно всё ещё равно `expected`
- `Concurrent::lock()`
- `lock.withLock(body)`: см. выше
- `lock.acquire()` / `lock.release()`: вручную занимает и освобождает блокировку
- `lock.tryAcquire()`: занимает блокировку, только если она свободна; возвращает, удалось ли это
- `lock.isHeld()`: занята ли блокировка сейчас
- `Concurrent::channel(capacity)`: `Channel[T]`; укажите `T` объявленным типом (`val c: Concurrent.Channel[String] = ...`) или через `Concurrent::channel[String](capacity)`. Без этого канал принимает любое значение, а `receive()` даёт `Object`
- `chan.send(item)` / `chan.trySend(item)`: если канал полон, первый ждёт, второй возвращает false
- `chan.receive()` / `chan.receiveTimeout(timeoutMillis)`: первый ждёт, пока что-то придёт (null, если канал закрыт и пуст); второй возвращает null по истечении времени
- `chan.size()` / `chan.isEmpty()`
- `chan.close()` / `chan.isClosed()`: отклоняет дальнейшие отправки, в том числе ту, что ждёт места; то, что уже в очереди, ещё можно получить, после чего `receive()` возвращает null
- `chan.drain()`: всё, что сейчас в очереди; канал остаётся пустым

---

<!-- en: 6094fc3998 -->
## Retry

Повторяет то, что иногда не удаётся, например вызов по сети (`onion.Retry`).

```onion
val page = new Retry(3).run { download(url) }        // three tries at most
```

- Если не удалась и последняя попытка, бросается её исключение.
- Перед второй попыткой он ждёт 200 мс, затем каждый раз вдвое дольше, но не более 30 секунд.
- Каждое ожидание случайно сокращается, самое большее наполовину, поэтому множество программ не возвращается в один и тот же момент.
- `new Retry(5, 100L)` начинает со 100 мс. `new Retry(5, 100L, 2000L)` ждёт не более двух секунд.

`onlyIf` определяет, при каких исключениях стоит пробовать снова. Любое другое бросается сразу:

```onion
val text = new Retry(3).onlyIf((e) -> e is java.io.IOException).run { download(url) }
```

`runUntil` — для вызова, который возвращает свою неудачу. После последней попытки он даёт то, что вернулось:

```onion
val reply = new Retry(3).runUntil(() -> Http::request("GET", url).send()) { r -> r.isOk() }
```

Повторяйте только то, что безопасно выполнить дважды. Заказ мог дойти, даже если ответ на него не пришёл.

<!-- en: 83ca616e75 -->
## Cache

Хранит результаты, которые долго получать (`onion.Cache`): до заданного числа элементов и ограниченное время.

```onion
val users = new Cache[Long, String](1000, 60000L)    // 1000 entries, each for a minute
val name = users.get(42L) { loadName(42L) }          // loads it only when it is not there
```

- Потоки могут пользоваться одним кешем. Если несколько одновременно запросили отсутствующий ключ, один загружает его, а остальные ждут его результата.
- Когда кеш полон, уходит элемент, который дольше всех не использовался.
- `new Cache[K, V](1000)`, без времени, хранит элемент, пока его не вытеснят.
- Если загрузка бросила исключение, результат не сохраняется, поэтому следующий `get` попробует снова.

| Метод | Что он делает |
|---|---|
| `cache.get(key) { ... }` | Значение; если его нет или оно устарело, оно загружается |
| `cache.find(key)` | Значение или `null`, если его нет |
| `cache.put(key, value)` | Сохраняет значение |
| `cache.remove(key)`, `cache.clear()` | Забывает один ключ или все |
| `cache.size` | Сколько элементов он хранит |

<!-- en: 01a17a5ecd -->
## Db

SQL через JDBC. Драйвер в комплект не входит: это тот, который объявил проект:

```toml
[dependencies]
"org.postgresql:postgresql" = "42.7.3"
```

```onion
val db = Db::connect("jdbc:postgresql://localhost/app", "user", "secret")

val rows = db.query("SELECT id, name FROM users WHERE age > ?", 18)
val one  = db.queryOne("SELECT * FROM users WHERE id = ?", 7)   // Map[String, Object]?: null when nothing matches
val n    = db.queryValue("SELECT COUNT(*) FROM users")          // Object?: first column of first row, null when none or SQL NULL
db.update("INSERT INTO users VALUES (?, ?)", 8, "ada")
val id   = db.insert("INSERT INTO notes(title) VALUES (?)", "x") // the generated key, a Long

db.transaction((conn) -> {
  conn.update("UPDATE accounts SET balance = balance - ? WHERE id = ?", 100, 1)
  conn.update("UPDATE accounts SET balance = balance + ? WHERE id = ?", 100, 2)
})

db.isClosed()   // false until db.close() is called
db.close()
```

У `Db::connect(url)` есть и форма с одним аргументом, без учётных данных, для баз, которым они не нужны (SQLite, H2): `Db::connect("jdbc:sqlite:local.db")` — это `Db::connect(url, null, null)`.

Значения всегда **привязываются** и никогда не вставляются в SQL, поэтому `WHERE name = ?` безопасен с любым именем и собрать строку случайно невозможно.

- List заполняет `in (?)`: `db.query("... WHERE id IN (?)", ids)` превращается в `IN (?, ?, ?)`. Пустой List не совпадает ни с одной строкой. Пустой List для `not in (?)` и List в любом другом месте — ошибка.
- Константа enum записывается по имени, и `queryAs` читает её так же.

Транзакция фиксируется, когда блок завершается, и откатывается, когда он бросает исключение, которое затем бросается снова. Она возвращает то, что вернул блок: `val id = db.transaction { t -> t.insert("...") }`. Блок, который возвращает `Result.Err`, тоже откатывается, и вызов возвращает этот `Err`. Нет пары `begin`/`commit`, о которой можно забыть: если код между ними бросит исключение, у соединения останется открытая транзакция, и в неё попадёт следующая, никак не связанная инструкция.

Строка — это `Map` от метки столбца к значению в порядке выборки. Именно метка, поэтому `SELECT x AS y` даёт `y`. Два столбца с одной меткой — ошибка, а не тихая потеря одного из них; дайте одному псевдоним через `AS`. Столбец находится без учёта регистра: H2 сообщает `ID` для `select id`, а `row["id"]` всё равно его читает.

<!-- en: dfe5e761c4 -->
### Строки как записи

`queryAs` читает каждую строку в запись, а `queryOneAs` читает первую или возвращает null:

```onion
record User(id: Long, name: String, age: Int?, createdAt: java.time.LocalDate)

val users: List[User] = db.queryAs(User::class, "SELECT * FROM users")
val one: User?        = db.queryOneAs(User::class, "SELECT * FROM users WHERE id = ?", 7)
```

- Компонент читает столбец с тем же именем без учёта регистра и `_`: `createdAt` читает `created_at`. Другие столбцы игнорируются.
- Компонент без столбца получает значение по умолчанию: `tags: List[String] = []`.
- Следующие ошибки называют столбец и компонент: нет ни такого столбца, ни значения по умолчанию; NULL для компонента, который не `T?`; значение, которое не помещается в тип (3000000000 для `Int`).
- Компонентом может быть число, `String`, `Boolean` (годятся и 0 и 1 — для SQLite), перечисление, читаемое по имени, `LocalDate`, `LocalDateTime`, `Instant` или собственный тип драйвера.

<!-- en: 406eb23575 -->
### Пулы соединений

`Conn` принадлежит одному потоку. Для сервера или любого кода в нескольких потоках используйте пул:

```onion
val db = Db::pool("jdbc:postgresql://localhost/app", "user", "secret", 20)   // at most 20 connections

db.query("SELECT * FROM users")                    // borrows a connection for this call
db.transaction { conn -> conn.update("...") }      // one connection for the whole body
val n = db.withConnection { conn -> conn.queryValue("SELECT 1") }
db.close()
```

- Внутри блока `transaction` или `withConnection` используйте переданное соединение. Вызов пула там берёт второе соединение, вне транзакции.
- Если все соединения заняты в течение 30 секунд, вызов завершается ошибкой.
- Без размера `Db::pool(url)` и `Db::pool(url, user, password)` держат не более 10.

<!-- en: 87d5b6dded -->
### Миграции схемы

Миграция — это класс, который расширяет `Migration`. Проект хранит по одной в каждом файле `db/migrate`, а [`onion db:migrate`](../tools/project-cli.md#onion-generate-migration-onion-db) выполняет их. [Руководство по базам данных](../guide/database.md#change-the-schema) объясняет всё с самого начала.

```onion
class CreateOrders extends Migration {
public:
  override def change(): void {
    createTable("orders") { t ->
      t.string("code", limit = 20, nullable = false, unique = true)
      t.decimal("total", precision = 12, scale = 2, default = 0)
      t.references("user", foreignKey = true)
      t.timestamps()
    }
    addIndex("orders", ["user_id", "created_at"])
  }
}
```

`createTable` сам добавляет ключевой столбец `id`. `createTableWithoutId` — нет.

| В блоке `createTable` | Столбец |
|---|---|
| `string` (`limit`, по умолчанию 255), `text` | текст |
| `integer`, `bigint`, `float`, `decimal` (`precision`, `scale`) | числа |
| `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` | собственный тип базы данных для этого |
| `column(name, "tsvector")` | тип в записи самой базы данных |
| `references("user")` | `user_id` и индекс по нему; `foreignKey = true` проверяет, что пользователь существует |
| `timestamps()` | `created_at` и `updated_at`, задаются при вставке строки |
| `index(["a", "b"])` | индекс, а не столбец |
| `foreignKey("boss_id", "users")` | внешний ключ для столбца выше |
| `primaryKey(["a", "b"])` | ключ таблицы, созданной через `createTableWithoutId` |

- Любой столбец принимает `nullable = false`. Большинство принимает `default = ...`; `sql("...")` как значение по умолчанию — это SQL.
- `string`, `integer`, `bigint`, `uuid` и `column` принимают `unique = true`.

| В `change` | При откате |
|---|---|
| `createTable`, `createTableWithoutId` | удаляет таблицу |
| `renameTable`, `renameColumn` | возвращает старое имя |
| `addColumn(table, name, type, ...)`, `addTimestamps(table)` | удаляет столбец |
| `addIndex(table, columns)`, `addReference(table, name)`, `addForeignKey(table, toTable)` | удаляет его |
| `removeIndex`, `removeReference`, `removeForeignKey` | добавляет снова с указанными параметрами |
| `removeColumn(table, name, type, ...)`, `dropTable(table) { t -> ... }` | создаёт снова, без данных |
| `changeColumnNull(table, name, nullable)`, `changeColumnDefault(table, name, from, to)` | задаёт старое |
| `reversible { dir -> dir.up { ... }; dir.down { ... } }` | выполняет `down` |
| `removeColumn(table, name)`, `dropTable(table)`, `changeColumn`, `execute(sql)`, `db()` | ошибка до каких-либо изменений |

Для последней строки напишите `up` и `down` вместо `change` или используйте `reversible`. `db()` — соединение, чтобы читать или менять строки.

- **Каждая миграция — одна транзакция.** При неудаче PostgreSQL и SQLite отменяют её целиком. MySQL, MariaDB и H2 не могут отменить изменение схемы: там оставляйте в миграции одно изменение.
- **Инструкция, которая не допускает транзакции**, например `CREATE INDEX CONCURRENTLY` в PostgreSQL, помещается в отдельную миграцию с `override def transactional(): Boolean = false`.
- **В таблице `schema_migrations`** записаны выполненные версии. Миграция старше последней, пришедшая со слитой веткой, всё равно выполняется.
- **SQLite не может изменить столбец** или добавить внешний ключ в существующую таблицу. `changeColumn`, `changeColumnNull`, `changeColumnDefault` и `addForeignKey` там — ошибки. В MySQL нет `changeColumnNull`: используйте `changeColumn`.

Программа выполняет миграции, с которыми она собрана, или те, что содержит сама:

```onion
db.migrate()                                                    // the project's, on a Conn or a Pool
db.migrate(["20261223093000_create_orders": new CreateOrders()])

val migrations = new Migrations(conn)                           // or new Migrations(conn, [...])
migrations.onProgress { line -> Log::info(line) }
migrations.migrate()                                            // the names of what ran
migrations.rollback(2)
migrations.redo()
migrations.migrateTo("20261223093000")
migrations.status()                                             // up(), version() and name() of each
```

<!-- en: 5283c1715b -->
### Схема и начальные данные

`db/schema.on` содержит класс `DbSchema`, который расширяет `Schema`. `onion db:migrate`, `db:rollback` и `db:migrate:redo` записывают его по таблицам базы данных. `db/seeds.on` содержит ваш класс `DbSeeds`, который расширяет `Seeds`.

```onion
db.loadSchema()                            // the tables of db/schema.on, on a Conn or a Pool
db.migrate()                               // only what is newer than the schema
db.seed()                                  // db/seeds.on

new Migrations(conn).schema()              // the source of db/schema.on, from the tables now
```

- **`loadSchema` требует пустую базу данных.** Он никогда не удаляет таблицы.
- **Начальные данные — одна транзакция.** В `run` метод `db()` даёт соединение, а `insertOnce(table, key, others)` добавляет строку, если ещё нет строки со столбцами из `key`.
- **Что есть в схеме:** таблицы, столбцы, ключи, внешние ключи и индексы, в том числе с условием или выражением. В неё не входят представления, триггеры, проверки, вычисляемые столбцы, а также перечисления и расширения PostgreSQL. Если они нужны, проект вместо этого выполняет миграции: `onion db:migrate --no-dump`.
- **Загружайте её в базу данных того же вида, из которой она получена.** Тип, для которого у Onion нет имени, записан так, как его пишет эта база.

<!-- en: d4f8d0d53b -->
### Один тип для обоих

`Db.Session` — общий интерфейс `Conn` и `Pool`: принимайте `Db.Session` в классе, который только выполняет инструкции, и тест сможет передать одно соединение.

---

<!-- en: 089c53ed06 -->
## Regex

Функции для регулярных выражений.

<!-- en: 7d6132c571 -->
### Проверка совпадения

```
Regex::matches(input, pattern): Boolean   // Entire string matches
Regex::find(input, pattern): Boolean      // Pattern found anywhere
```

<!-- en: f854518a7e -->
### Извлечение

```
Regex::findAll(input, pattern): List[String]
Regex::findFirst(input, pattern): String
Regex::groups(input, pattern): List[String]   // First match groups
Regex::groupsAll(input, pattern): List[List[String]]  // All matches groups
```

<!-- en: c784f67561 -->
### Замена

```
Regex::replace(input, pattern, replacement): String
Regex::replaceFirst(input, pattern, replacement): String
```

`replacement` — не обычный текст: он следует синтаксису замены `java.util.regex.Matcher`. `$1`, `$2`, ... вставляют захваченные группы, а буквальный `$` должен дойти до Java как `\$`. В строковом литерале Onion саму обратную косую черту тоже нужно экранировать, поэтому пишите `\\$`. (Просто `"\$"` — ошибка компиляции: такой escape-последовательности `\$` нет.)

```
Regex::replace("2024-05", "(\\d+)-(\\d+)", "$2/$1")   // "05/2024"
Regex::replace("a.b", ".", "\\$")                      // "$$$"  -- literal dollar signs
```

Функция вычисляет каждую замену. Она получает группы совпадения, где индекс 0 — всё совпадение, а её результат вставляется как есть:

```
Regex::replace("a1b22", re"\d+") { g -> "<" + g[0].length() + ">" }        // "a<1>b<2>"
Regex::replace("x **b** y", re"\*\*(.+?)\*\*") { g -> "<b>" + g[1] + "</b>" }   // "x <b>b</b> y"
```

<!-- en: 202d2c88b3 -->
### Разбиение

```
Regex::split(input, pattern): List[String]   // trailing empty fields are kept: ("x;y;;", ";") is 4 fields
Regex::split(input, pattern, limit): List[String]
```

<!-- en: d4c4cdd840 -->
### Вспомогательные функции

```
Regex::quote(literal): String    // Escape special characters
Regex::isValid(pattern): Boolean
```

<!-- en: 6ace1c672b -->
### Вызовы на строке

`Regex` не добавляет строкам методов: пишите `Regex::findAll(s, p)`, а не `s.findAll(p)`. У `String` из Java есть четыре метода с теми же именами, что у функций здесь, и ведут они себя иначе:

| Вызов на значении | Что он делает | Форма `Regex::` |
|---|---|---|
| `s.replace(a, b)` | считает `a` обычным текстом | считает `a` регулярным выражением |
| `s.split(p)` | даёт `String[]`, отбрасывает пустые поля в конце | даёт `List`, сохраняет их |
| `s.matches(p)`, `s.replaceFirst(p, r)` | бросают `NullPointerException`, если `s` пришла из Java и равна `null` | дают `false` и `""` |

```
"a1b22c333".replace("\\d+", "-")          // "a1b22c333": there is no text \d+ in it
Regex::replace("a1b22c333", "\\d+", "-")  // "a-b-c-"
```

<!-- en: 46cc5f0e26 -->
### Полное совпадение

```
Regex::matchGroups(input, pattern): List[String]
```

Группы, если совпадает **весь** `input`, иначе `null`. Индекс 0 — это группа 1, а группа, не участвовавшая в совпадении, равна `""`. Эту функцию использует образец `case re"..." (a, b) =>`.

```
Regex::captureGroup(input, pattern, group): String?
```

Текст одной группы или `null`. У первой группы номер 1. Результат равен `null`, если ввод не совпал, а также если этой части образца нет, поэтому отсутствие отличается от пустоты. Эту функцию использует компонент `T?` в `record ... from re"..."`.

<!-- en: d0e52ee92d -->
### Перегрузки для литералов Pattern

Литерал `re"..."` — это `java.util.regex.Pattern`. Каждый метод выше принимает его вместо текста:

```
Regex::matches(input, pattern: Pattern): Boolean
Regex::find(input, pattern: Pattern): Boolean
Regex::findAll(input, pattern: Pattern): List[String]
Regex::findFirst(input, pattern: Pattern): String
Regex::groups(input, pattern: Pattern): List[String]
Regex::groupsAll(input, pattern: Pattern): List[List[String]]
Regex::replace(input, pattern: Pattern, replacement): String
Regex::replaceFirst(input, pattern: Pattern, replacement): String
Regex::split(input, pattern: Pattern): List[String]
Regex::split(input, pattern: Pattern, limit): List[String]
```

```
val p = re"[\w.]+@[\w.]+";
val emails: List[String] = Regex::findAll("alice@example.com", p);
```

<!-- en: a7547721c6 -->
### Пример

```
val text: String = "Email: alice@example.com, bob@test.org";
val emails: List[String] = Regex::findAll(text, "[\\w.]+@[\\w.]+");
// ["alice@example.com", "bob@test.org"]

val masked: String = Regex::replace(text, "@[\\w.]+", "@***");
// "Email: alice@***, bob@***"

if (Regex::matches("hello123", "[a-z]+\\d+")) {
  IO::println("Pattern matched!");
}
```

---

<!-- en: 909e920b00 -->
## Методы Map

Методы, которые есть у `Map` помимо собственных методов `java.util.Map`, и два метода `List`, которые строят отображение. Они написаны на Onion в прелюдии и не требуют импорта. Получатель не должен быть `null`. Они заменили класс `onion.Maps`: см. [Переход на 1.0](../migration/pre-1.0.md).

<!-- en: 325e0125f8 -->
### Создание

```onion
val m: Map[String, Int] = ["a": 1, "b": 2]   // a LinkedHashMap: insertion order, mutable
val empty: Map[String, Int] = [:]            // empty, mutable
```

<!-- en: 0877de1944 -->
### Доступ

| Вызов | Результат |
|------|--------|
| `m.getOrElse("x") { compute() }` | значение по ключу; блок выполняется, только если ключа нет |
| `m.getOrPut("x") { make() }` | значение по ключу; если его нет, блок выполняется, а его результат сохраняется. Блок может использовать само отображение, как это делает рекурсивная мемоизация |
| `m.keys()` | ключи в виде `List`, по порядку; копия, не связанная с отображением |
| `m.toList()` | элементы в виде `List[Map.Entry[K, V]]`, по порядку |
| `m.getOrDefault("x", 0)` | собственный метод `java.util.Map` |
| `m.values()` | собственный метод `java.util.Map`: живое представление отображения, а не копия |

<!-- en: 0dba842083 -->
### Преобразование

Полученное отображение сохраняет порядок обхода получателя.

```onion
m.mapValues((v: Int) -> v * 2)                 // same keys, new values; mutable
m.mapKeys((k: String) -> k.toUpperCase())      // new keys; mutable. Equal new keys: the later entry wins
m.filter((k: String, v: Int) -> v > 0)         // the accepted entries; mutable
m.filterKeys((k: String) -> k.startsWith("a")) // by key; mutable
m.filterValues((v: Int) -> v > 0)              // by value; mutable
m.invert()                                     // keys and values swapped; mutable
m.sortedByKey()                                // in the order of the keys; mutable
m.mapMap((e) -> new AbstractMap.SimpleEntry[Int, String](e.getValue(), e.getKey()))   // a new Map of what f makes of each entry; mutable
m.map((k: String, v: Int) -> k + "=" + v)      // one value per entry, as a mutable List
m.toList((k: String, v: Int) -> k + "=" + v)   // the same as map
m.forEach((k: String, v: Int) -> println(k))   // java.util.Map's own method
```

Завершающей лямбде не нужны типы параметров: `m.map { k, v -> k + "=" + v }`.

<!-- en: dd34263ba5 -->
### Запросы

```onion
m.count((k: String, v: Int) -> v > 0)          // how many entries are accepted
m.anyEntry((k: String, v: Int) -> v < 0)       // true if at least one is accepted
m.allEntries((k: String, v: Int) -> v >= 0)    // true if every one is accepted (true when empty)
m.any((k: String, v: Int) -> v < 0)            // `any`, `all` and `none`, as on a list
m.all((k: String, v: Int) -> v >= 0)
m.none((k: String, v: Int) -> v < 0)
m.contains("a")                                // true if the map has the key; also `"a" in m`
```

<!-- en: a02ae82f24 -->
### Построение из списков

```onion
xs.groupBy((x: Item) -> x.category())   // Map[K, List[Item]]; the map and its lists are mutable
xs.countBy((x: Item) -> x.category())   // Map[K, Int] of frequencies; mutable
xs.addFirst(item)                       // these four change xs itself
xs.addLast(item)
xs.removeFirst()                        // gives the element; NoSuchElementException when xs is empty
xs.removeLast()
xs.getOrNull(9)                         // null outside the list, where xs[9] throws
foreach i in xs.indices() { ... }       // the positions, 0..<xs.size
xs.lastIndex()                          // the last position; -1 for an empty list
```

Ключи идут в том порядке, в каком встретились впервые. Оба метода работают и для массива.

<!-- en: 52e528e4fd -->
### Объединение

Каждый метод возвращает новое изменяемое отображение и не меняет получателя.

```onion
m.merge(other)                                 // other's value wins for a key in both
m + other                                      // the same; also m.plus(other), and m += other for a var
m.mergeWith(other, (x: Int, y: Int) -> x + y)  // a key in both gets combine(m's, other's)
m.maxBy((k: String, v: Int) -> v)              // the entry with the greatest value; null for an empty map
m.minBy((k: String, v: Int) -> v)              // the entry with the smallest
m.sumBy((k: String, v: Int) -> v)              // the sum over the entries
m.sortedBy((k: String, v: Int) -> -v)          // a copy in that order; mutable
m.update("a", (v: Int) -> v + 1)               // one value replaced; a plain copy when the key is absent
```

`m.merge(key, value, f)` с тремя аргументами — собственный метод `java.util.Map`, который изменяет `m`.

---

<!-- en: a59d3c15c1 -->
## Методы Set

Методы, которые есть у `Set` помимо собственных методов `java.util.Set`. Они написаны на Onion в прелюдии и не требуют импорта. Получатель не должен быть `null`. Они заменили класс `onion.Sets`: см. [Переход на 1.0](../migration/pre-1.0.md).

<!-- en: 6b62b8521f -->
### Создание

```onion
val a = Set::of(1, 2, 3)               // unmodifiable (java.util.Set)
val b = new HashSet[Int]()             // empty, mutable
val c = [1, 1, 2, 3].toSet()           // distinct, first-seen order, mutable
a.toList()                             // back to a List: mutable, iteration order
```

<!-- en: e01a39acf5 -->
### Операции над множествами

Полученное множество сохраняет порядок обхода получателя.

| Вызов | Результат |
|------|--------|
| `a.union(b)`, `a + b`, `a.plus(b)` | все элементы любого из двух множеств; изменяемое |
| `a.intersection(b)` | элементы, которые есть в обоих; изменяемое |
| `a.difference(b)`, `a - b`, `a.minus(b)` | элементы `a`, которых нет в `b`; изменяемое |
| `a.symmetricDifference(b)` | элементы, которые есть ровно в одном из двух; изменяемое |
| `a.isSubsetOf(b)` | `true`, если каждый элемент `a` есть в `b` |
| `a.isSupersetOf(b)` | `true`, если каждый элемент `b` есть в `a` |
| `a.isDisjoint(b)` | `true`, если у множеств нет общих элементов |
| `a.containsAll(b)` | собственный метод `java.util.Set`; бросает `NullPointerException` при аргументе `null` |

<!-- en: ba79cbbc59 -->
### Функциональные операции

```onion
a.map((x: Int) -> x * 2)               // Set of the distinct results; mutable
a.filter((x: Int) -> x > 1)            // Set of the accepted elements; mutable
a.count((x: Int) -> x > 1)             // how many elements are accepted
a.any((x: Int) -> x > 2)               // true if at least one is accepted
a.all((x: Int) -> x > 0)               // true if every one is accepted (true when empty)
a.find((x: Int) -> x > 2)              // the first accepted element, or null
a.forEach((x: Int) -> println(x))      // java.lang.Iterable's own method
```

`map` и `filter` собирают результат в `LinkedHashSet`, поэтому он сохраняет порядок, в котором элементы появились впервые.

---

<!-- en: 24a9b9c84c -->
## Что дальше

- [Спецификация языка](specification.md): формальная спецификация
- [Архитектура компилятора](compiler-architecture.md): внутреннее устройство компилятора
- [Взаимодействие с Java](../guide/java-interop.md): использование библиотек Java
