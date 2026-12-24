<!-- en: 1e31a587ce -->
# Стандартная библиотека

Стандартная библиотека Onion состоит из встроенных модулей и интерфейсов для типичных задач.

<!-- en: 6d70a9d8c0 -->
## Модули вкратце

| Область | Модули |
|------|---------|
| **Ввод-вывод и система** | `IO` (консоль), `Files` (файлы и пути), `FileResource` (литерал `file"…"`), `Resources` (литералы `file"…"`/`http"…"`/`re"…"` в виде обычных функций), `System`, `Proc` (подпроцессы), `Args` (командная строка), `Cli` (поддержка автоматического CLI во время выполнения) |
| **Сеть** | `Http` (HTTP-клиент), `Url` (адреса по частям), `HttpResource` (литерал `http"…"`), `Net` (TCP-сокеты), `Server` (HTTP-сервер), `WebApi` (типизированный JSON API для одностраничного приложения), `Sessions` (кто вошёл в систему), `RateLimit` (как часто можно что-то пробовать) |
| **Хранение данных** | `Db` (SQL через JDBC) |
| **Архивы** | `Archive` (zip, gzip) |
| **Параллельность** | `Future`, `Concurrent` (пулы, повторяющаяся работа, счётчики, блокировки, каналы) |
| **Коллекции** | [методы коллекций](#collection-methods) (map/filter/fold, chunked/windowed, sumBy/maxBy), [методы `Iterable`](#iterable-methods), [методы `Map`](#map-methods), [методы `Set`](#set-methods), `Range` (тип литералов `a..b`/`a..<b`), `Pair` (два значения, каждое со своим типом) |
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

<!-- en: 4512678e15 -->
## Методы чисел {: #number-methods }

У `Int`, `Long` и `Double` обычная арифметика есть и в виде методов, поэтому её можно писать цепочкой.

```onion
(-3).abs()              // 3
10.max(3)               // 10, also min
120.clamp(0, 100)       // 100, the nearest value of the range
2.pow(10)               // 1024, an Int
255.toRadix(16)         // "ff"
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

<!-- en: 2902c252b1 todo -->
## Origin

Where a value came from, in the text it was read out of — the runtime counterpart to the compiler's own source locations. A parser that knows it failed on line 12 can say so, instead of returning a bare `null`.

`source` is free-form: a file path, a URL, `"<stdin>"`, `"<literal>"`. Line and column are 1-based. A column of `0` means the position is known only to the line, which is what a line-oriented parser can honestly report.

```onion
import { onion.Origin; }

val o = Origin::at("access.log", 12, 5)
println(o.describe())          // access.log:12:5

val lineOnly = Origin::atLine("data.json", 4)
println(lineOnly.describe())   // data.json:4
println(lineOnly.hasColumn())  // false
```

<!-- en: b882656f32 todo -->
### Origin::at / Origin::atLine / Origin::spanning

`at(source, line, column)` spans a single character; `atLine(source, line)` records a line with no column; `spanning(source, line, column, span)` covers `span` characters.

<!-- en: 3380ebb6b3 todo -->
### origin.onLine / origin.inSource

Parsing a document line by line means each sub-parse reports positions relative to its own line. `onLine` lifts one back into the whole document; `inSource` retargets it.

```onion
Origin::at("log.txt", 1, 3).onLine(40).describe()   // log.txt:40:3
```

<!-- en: c4a7bd078d todo -->
### origin.describe

`file:line:column`, or `file:line` when only the line is known — the form every compiler and editor already knows how to parse. `toString` returns the same.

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

<!-- en: 9db94cb914 todo -->
## Outcome and Defect

The result of reading external data: either a value, or **every** reason it could not be read. `Defect` is one thing that was wrong; `Outcome[T]` is a value or a list of them. `isOk()`/`isBad()` say which case it is.

A `Defect` answers three questions a caller actually has — where in the text (`origin`, which may be absent), where in the value (`path`), and what was expected against what was found. `hasOrigin()` says whether a position is known at all, before `origin()` is read.

```onion
import { onion.Outcome; onion.Defect; onion.Origin; }

val d = Defect::at(Origin::atLine("config.json", 4), "port", "Int", "\"http\"")
println(d.describe())     // config.json:4: port: expected Int, found "http"
println(d.hasOrigin())    // true -- it knows where in config.json

val missing = Defect::of("name", "String", "absent")
println(missing.describe())     // name: expected String, found absent
println(missing.hasOrigin())    // false -- a missing key has no position to point at
```

<!-- en: a36b02bfc6 todo -->
### Why not Result?

Because of `zip`. `Result` is monadic: `bind` short-circuits, so the first bad field hides the rest. A record with three malformed fields should report three defects in one pass.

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

`bind` still short-circuits, because it must — the second computation may depend on the first's value. Both are available, and `do[Outcome]` uses `bind`.

<!-- en: 08e88dbb0d todo -->
### Reading many values

`all` is all-or-nothing and accumulates every defect. When a partial result is still worth having — a log file where the good lines matter — `values` and `defects` keep both.

```onion
val os: List[Outcome[JInteger]] =
  [Outcome::ok(1), Outcome::bad(Defect::of("a", "Int", "x")), Outcome::ok(3)]

println(Outcome::values(os).size)    // 2
println(Outcome::defects(os).size)   // 1
println(Outcome::all(os).isOk())     // false
```

<!-- en: aeb6d47b07 todo -->
### Positioning a nested or per-line read

`under` prefixes every defect's path; `onLine` lifts positions reported relative to one line back into the whole document.

```onion
o.under("address")     // "city" becomes "address.city"
o.onLine(40)           // a defect at line 1 of a fragment becomes line 40 of the file
```

<!-- en: 1799bb1174 todo -->
## Shape

A partial, potentially bidirectional correspondence between external text and a typed value. `Shape[T]` reads text into a `T` and — when the correspondence is invertible — renders one back.

```onion
import { onion.Shape; onion.Shapes; onion.Outcome; }

val r = pointShape.parse("3,4")
if r.isOk() { println(r.get()) }
println(pointShape.print(pt))
```

<!-- en: 13bc7d3630 todo -->
### Two laws, deliberately kept apart

```
L1  round-trip      parse(print(v)) == Ok(v)     guaranteed wherever print exists
L2  normalization   print(parse(t)) == t         false in general
```

L2 fails for ordinary reasons — `"007"` is a perfectly good `Int` that prints back as `"7"`. A shape satisfying L2 as well is *lossless*, which is rare and is what a lens needs. Most shapes are L1-only, and saying which is the difference between a reversible language and one that claims to be.

<!-- en: 9ff4141b6b todo -->
### canPrint

Not every shape can render. A regex with a `\s+` separator has no unique rendering, so the shape is read-only and `canPrint()` says so before `print` is called — rather than the method silently not existing.

<!-- en: 11eab25cc6 todo -->
### printable

`printable(v)` says whether a value is one the shape can print and read back. The round-trip L1 holds on this domain, not on every value of `T`: a fixed-width shape cannot print a name longer than its column. The default admits every value; override it to state a narrower domain. The build samples values and checks `parse(print(v)) == Ok(v)` for each one `printable` admits; a value that does not come back is **E0114**.

<!-- en: 8acdae80fc todo -->
### describe

`describe()` names what a shape reads, for use in diagnostics — `re"\d+-\d+"` for a regex shape, for instance. It is what an `UnsupportedOperationException` from `print` or `printLossless` quotes to say *which* shape refused, since "this shape is not invertible" is useless on its own.

<!-- en: fd5971dd59 todo -->
### Component failures accumulate

Reading two `Int` components out of `"abc,def"` reports **two** defects, not the first one. That is what `Outcome`'s accumulating `zip` is for.

<!-- en: f11ebf51f7 todo -->
### Lossless shapes and lenses

A shape that also satisfies L2 is *lossless* — `isLossless()` says so, and `parseLossless(text[, origin])` reads a `Lossless[T]` instead of a plain `T`: the value plus the `Residue` of everything around it (comments, spacing, key order, original value spellings). `printLossless(value, residue)` renders back through that residue — unchanged parts reproduce byte for byte, and only deliberately changed values re-render. `Residue` is opaque; hand it back only to the shape that produced it.

`file(p).readLossless(shape)` gives the shape the text without a leading byte order mark (BOM), as `read(shape)` does. `render()` puts the mark back, so the round trip stays byte for byte for every lossless shape, yours included.

`Lossless[T]` is the lens itself: `value()`/`residue()` read the pair, `withValue(v)` swaps the value while keeping the residue, and `edit { v -> ... }` focuses an update. `render()` reassembles the text:

```onion
val r   = file"app.conf".readLossless(configShape).get()
val out = r.edit { v -> v.copy(port = 9090) }.render()
// diff app.conf out  ->  one changed line
```

`Shapes::regex` and `Shapes::json` build the shapes behind `shape name = re"..."` / `shape name = json`, and `Shapes::config` and `Shapes::yaml` build the lossless shapes behind `shape name = config` / `shape name = yaml` -- all four for when you want the `Shape[T]` value directly instead of the sugar.

A `config` text has one `key = value` a line:

- The first `=` splits the line. Spacing around it is free, and a blank line is ignored.
- A line that starts with `#` is a comment. There is no comment after a value: `host = a.com  # main` reads `host` as `"a.com  # main"`.
- A value is trimmed. Double quotes keep the spaces: `name = "  padded  "`. Inside them only `\"` and `\\` are escapes, so `\n` stays two characters.
- `print` puts quotes around a text only when it is padded or starts with `"`.
- A quoted value with no closing `"`, or with a bare `"` inside, is a `Defect`.

<!-- en: c3d6aab479 todo -->
### Structured JSON and JSON Schema

A json shape's components may also be an enum, a `java.time` value, `BigDecimal`, `BigInteger`, `UUID`, `URI`, a nested record that declares a json shape, `List[T]` and `Map[String, T]` of these, and `T?` of any of these (the key may be absent or `null`); a defect inside a structure carries its path (`actions[2].owner`). `Shapes::json(names, tags, nested, build, explode)` is the overload behind that: the tags take `List[K]`, `Map[K]`, `Nested`, a trailing `?` and, for a component with a default, a trailing `=` (see `Shapes::isMissing(part)`), and `nested` holds a `Function0` returning the nested shape for each `Nested` component (`null` for the others). `Shapes::ofClass(type)` is that shape for a class: the one it declares, or a built-in one for an enum, a date and the like.

`hasJsonSchema()` answers whether a shape can describe what it reads as a JSON Schema — true only for a json shape. `jsonSchema()` returns that schema as JSON text: an `object` with one property per component, `required` listing every non-nullable one without a default, and `additionalProperties: false`, recursing into arrays and nested objects — the form an LLM's structured-output mode takes:

```onion
val schema = Json::parse(summaryShape.jsonSchema())   // embed in a request body
```

Any other shape's `jsonSchema()` throws `UnsupportedOperationException`, as does a recursive record's, which has no finite inline schema.

`describe(component, text)` returns a shape whose JSON Schema carries `text` as `component`'s `"description"`; parsing, printing and every other component are unchanged, and calls chain (`s.describe("owner", "...").describe("task", "...")`). It throws the same `UnsupportedOperationException` as `jsonSchema()` when `hasJsonSchema()` is false, and `IllegalArgumentException` for a component the shape does not have (RFC #1960, option 3).

<!-- en: c960135633 todo -->
### Combinators

- `eachLine(text[, origin])` — one `Outcome[T]` per line, keeping both the lines that read and the defects of the ones that didn't (`Outcome::values`/`Outcome::defects` split them apart). Use this over `lines()` when a partial result is meaningful, as in a log file where most lines parse.
- `lines()` — a `Shape[List[T]]` reading one value per line, all or nothing.
- `sepBy(separator)` — a `Shape[List[T]]` split on a literal separator, all or nothing.
- `list()` — a `Shape[List[T]]` over a JSON array, for a JSON shape only.
- `xmap(forward, backward)` — transports a shape along an isomorphism; both directions are required so `print` isn't silently destroyed.
- `orElse(other)` — this shape, or `other` when it doesn't read; reports both shapes' defects when neither does. Prints with this shape.

<!-- en: 97d4cc3915 todo -->
## Scalars Module

Strict scalar parsing for boundary derivations, used by `record ... from re"..."`/`shape` generated code (and callable directly) wherever the JDK's own parser is too lenient to serve as one.

<!-- en: 61ef91f83b todo -->
### Why not `Boolean::parseBoolean`?

Every `java.lang.X.parseX` rejects malformed input by throwing — except `Boolean::parseBoolean`, which maps everything that isn't `"true"` to `false`. That is the one failure mode a parser must never have: `"maybe"`, `"yes"` and `"1"` would all silently become `false` with nothing to indicate the data was wrong.

```onion
Scalars::toBoolean("TRUE")     // true
Scalars::toBoolean("false")    // false
Scalars::toBoolean("yes")      // throws IllegalArgumentException
Scalars::isBoolean("yes")      // false -- check before you call toBoolean
```

`toBoolean` throws `IllegalArgumentException`, the supertype of the `NumberFormatException` the numeric parsers throw, so a derivation catches both the same way.

<!-- en: 09dd7f2719 todo -->
### Scalars::read

Reads `text` as the scalar kind named by `tag` (one of `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`), reporting a positioned `Defect` rather than throwing.

```onion
import { onion.Scalars; onion.Outcome; }

val port: Outcome[Object] = Scalars::read("Int", "8080", null, "port")
println(port.get())                                    // 8080

val bad: Outcome[Object] = Scalars::read("Int", "http", null, "port")
println(bad.defects().get(0).describe())                // port: expected Int, found http
```

`origin` (an `Origin` or `null`) positions the defect in the source text; `path` names where in the value being built this field belongs.

<!-- en: d617987b85 todo -->
### Scalars::coerce

Coerces an already-parsed document value (from `Json`/`Yaml`/...) to the scalar kind named by `tag`. Unlike `read`, the value arrives typed — a JSON number is already a `Number`, so this narrows rather than parses; a value of the wrong shape entirely (a string where an `Int` was required) is a defect, not a silent `null`.

```onion
Scalars::coerce("Int", 8080, null, "port")        // Outcome::ok(8080)
Scalars::coerce("Int", "8080", null, "port")      // Outcome::ok(8080) -- numeric string still parses
Scalars::coerce("Int", [1, 2], null, "port")      // a defect: expected Int, found an array
```

Both `read` and `coerce` speak the same tag vocabulary as the compiler's own scalar conversion table, so a `shape`/`from re"..."` derivation and hand-written code using `Scalars` directly report defects the same way.

<!-- en: fb4e7c0cc6 todo -->
### Scalars::isStrictDecimal and Scalars::integral

The two checks `read` and `coerce` are built on.

```onion
Scalars::isStrictDecimal("1.5e3")   // true: sign, digits, fraction, exponent
Scalars::isStrictDecimal("NaN")     // false, like "Infinity", "1.5f" and "0x1p3"
Scalars::integral(42, 0L, 255L)     // 42
Scalars::integral(42.5, 0L, 255L)   // null: not a whole number
Scalars::integral(300, 0L, 255L)    // null: outside the range
```

- `isStrictDecimal(text)`: true for a plain decimal or scientific-notation number. `null` is false.
- `integral(n, min, max)`: `n` as a `Long` when it is a whole number within `[min, max]`, else `null`. A number never wraps or truncates into a different one.

<!-- en: 799dd66e80 todo -->
## Function Interfaces

Built-in function types for lambdas and closures. Write them as arrows: `Int -> Int`, `(Int, Int) -> Int`, `() -> Int`, and `(Int -> Int)?` for a nullable one. They are the interfaces `onion.Function0` to `Function10` that Java sees. You can call a value with `f(args)` as a shorthand for `f.call(args)`.

<!-- en: 4f105d636d todo -->
### Function0

Function with no parameters:

```onion
val func: () -> Int = () -> { return 42; }
val result: Int = func()
```

<!-- en: c262a3065c todo -->
### Function1

Function with one parameter:

```onion
val double: Int -> Int = (x: Int) -> { return x * 2; }
val result: Int = double(5)
```

<!-- en: cfe8a39d0b todo -->
### Function2

Function with two parameters:

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val result: Int = add(3, 7)
```

<!-- en: ca6227d2c9 todo -->
### Function3 through Function10

Functions with 3 to 10 parameters follow the same pattern.

<!-- en: 2ca7db7426 todo -->
## Wrapper Classes

Java wrapper classes for primitives (accessed with `J` prefix in some contexts).

<!-- en: 59ee7071bd todo -->
### JInteger

Integer operations:

```onion
val i: Int = JInteger::parseInt("42")
val s: String = JInteger::toString(42)
val max: Int = JInteger::MAX_VALUE
val min: Int = JInteger::MIN_VALUE
```

<!-- en: 2b119dbffa todo -->
### JLong

Long operations:

```onion
val l: Long = JLong::parseLong("1234567890")
val s: String = JLong::toString(1234567890L)
```

<!-- en: 0ac454b1e9 todo -->
### JDouble

Double operations:

```onion
val d: Double = JDouble::parseDouble("3.14")
val s: String = JDouble::toString(3.14)
```

<!-- en: 99c111638e todo -->
### JBoolean

Boolean operations:

```onion
val b: Boolean = JBoolean::parseBoolean("true")
val s: String = JBoolean::toString(true)
```

<!-- en: 019b45d330 todo -->
## Common Java Classes

Frequently used Java standard library classes.

<!-- en: cd55abbab6 todo -->
### String

String operations (automatically available):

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

<!-- en: d88112b478 todo -->
### StringBuilder

Efficient string building:

```onion
import { java.lang.StringBuilder; }

val builder: StringBuilder = new StringBuilder()
builder.append("Hello")
builder.append(" ")
builder.append("World")
val result: String = builder.toString()
```

<!-- en: 58f7c59c99 todo -->
### ArrayList

Dynamic arrays:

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

<!-- en: 7a23a7504c todo -->
### HashMap

Key-value maps:

```onion
import { java.util.HashMap; }

val map: HashMap[String, String] = new HashMap[String, String]
map.put("key1", "value1")
map.put("key2", "value2")
val value: Object = map.get("key1")
val has: Boolean = map.containsKey("key1")
val size: Int = map.size()
```

<!-- en: f4f635fdd3 todo -->
### File

File operations:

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

<!-- en: 327916afe8 todo -->
### BufferedReader

Reading text:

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

<!-- en: 4ececc4c8f todo -->
### BufferedWriter

Writing text:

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

<!-- en: 10fbc0d545 -->
### Группировка, упорядочивание и остальное

Они делают то же, что одноимённый метод `List`. Получатель не меняется.

```onion
val r = 1..5
r.groupBy(x -> x % 2)                               // {1=[1, 3, 5], 0=[2, 4]}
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
r.zip(["a", "b"]).size                              // 2 pairs: Pair(1, a), Pair(2, b)
r.zip(["a", "b"], (n, s) -> s + n)                  // [a1, b2]
r.withIndex()                                       // {0=1, 1=2, ...}
r.mapIndexed((i, x) -> i * x)                       // [0, 2, 6, 12, 20]
r.forEachIndexed((i, x) -> println(i + ": " + x))
r.indexOfFirst(x -> x > 3)                          // 3
r.reverse()                                         // [5, 4, 3, 2, 1]
r.reversed()                                        // the same; works on Java 17 too
r.filterIsInstance(Circle::class)                   // the elements that are a Circle, as a List[Circle]
r.distinct()                                        // [1, 2, 3, 4, 5]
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
r.average()             // 3.0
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

<!-- en: b644eb2294 -->
## Модуль Result

Предоставляется `onion.Result`.

- `Result::ok(value)` / `Result::err(error)`
- `Result::ofNullable(value, errorIfNull)` / `Result::trying(operation)`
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

<!-- en: aa8c88ab94 -->
### Запросы состояния

```onion
f.isCompleted()  // true if done (success or failure)
f.isSuccess()    // true if completed successfully
f.isFailure()    // true if completed with error
```

Они **не блокируют**: они сообщают *текущее* состояние future, поэтому для ещё выполняющегося future и `isSuccess()`, и `isFailure()` равны `false`. Чтобы дождаться результата, используйте `await()`/`getOrElse()` (или `onSuccess`/`onFailure`/`recover`), а не опрашивайте `isFailure()` в цикле.

<!-- en: 26d48025a3 -->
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
Future::first(f1, f2, f3)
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

<!-- en: f6c4bafab7 -->
### Rand::sample

Выбирает из списка `n` разных случайных элементов без возвращения:

```onion
val deck: List[String] = ["A", "B", "C", "D", "E"]
val hand: List[String] = Rand::sample(deck, 3)   // 3 distinct cards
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

<!-- en: 603c8474b5 -->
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
Strings::contains(s, sub)
Strings::padLeft(s, 8, '0')
Strings::padRight(s, 8, ' ')
Strings::repeat(s, 3)
```

Регистр и проверки:

```onion
Strings::capitalize("hello")             // "Hello"
Strings::decapitalize("Hello")           // "hello"
Strings::capitalizeWords("a b c")        // "A B C"
Strings::equalsIgnoreCase(a, b)
Strings::containsIgnoreCase(s, sub)
Strings::count("banana", "a")            // 3
Strings::count("a1b2", (c) -> c.isDigit()) // 2, also `"a1b2".count { c -> c.isDigit() }`
Strings::filter("a1b2", (c) -> c.isDigit()) // "12"
Strings::all("42", (c) -> c.isDigit())    // true: every character passes; also `any`
Strings::any("a1", (c) -> c.isDigit())    // true
Strings::isEmpty("")  // true
Strings::isBlank("   ")  // true
Strings::reverse("abc")                  // "cba"
Strings::lines("a\nb\r\nc")              // List[String] ["a","b","c"]
```

У символов есть собственные проверки: `c.isDigit()`, `c.isLetter()`, `c.isLetterOrDigit()`, `c.isWhitespace()`, `c.isUpperCase()`, `c.isLowerCase()`, `c.toUpperCase()`, `c.toLowerCase()` и `c.digit()`, который возвращает значение `'7'` как `Int` (-1, если это не цифра).

Оформление и разбиение:

```onion
Strings::removePrefix("unhappy", "un")   // "happy"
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

<!-- en: 9ea39eaaa2 -->
## Модуль Resources

Функции, на которых основаны строковые литералы Onion с префиксом (`onion.Resources`). Они входят в список статических импортов по умолчанию, поэтому все три вызываются без уточнения, как и соответствующий литерал:

```onion
Resources::file(path)                  // same as file"path" / file(path), a FileResource
Resources::http(url)                   // same as http"url" / http(url), an HttpResource
Resources::re(pattern)                 // same as re"pattern" / re(pattern), a compiled Pattern
```

`file"x"` превращается в неуточнённый вызов `file("x")`; для динамического пути используйте саму функцию (`file(pathVariable)`). Литерал и функция полностью равнозначны. То же верно для `http"…"` / `http(url)` и `re"…"` / `re(pattern)`.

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

<!-- en: 136aa54834 todo -->
## Yaml Module

Reads and writes YAML 1.2 as configuration files use it (`onion.Yaml`). The values are those of `Json`: a mapping is a `LinkedHashMap`, a sequence an `ArrayList`, and scalars map to the same Java types.

| It reads | Example |
|---|---|
| Nested mappings and sequences | `services:` with `web:` below it, `- name: a` |
| Collections in brackets, over several lines too | `[a, b]`, `{x: 1}`, and so JSON |
| Block texts | `run: \|` keeps line breaks, `>` joins lines; `-` and `+` after them work |
| Anchors, aliases and merges | `&base`, `*base`, `<<: *base` |
| Several documents in one stream | `Yaml::parseAll` |

What it does not read is an error with its line, never lost data: a tag (`!!str 5`, `!Ref x`), an anchor on a key, a mapping or a sequence as a key, a key written twice, and a document that is one scalar.

<!-- en: 3da172a88b todo -->
### Yaml::parse

```onion
val data = Yaml::parse("name: Alice\nage: 30\ntags: [admin, dev]\n") as Map[String, Object]
println(data["age"])                     // 30, a Long
println(data["tags"])                    // [admin, dev], an ArrayList
val text = Yaml::parse(Files::readText("compose.yaml"))
val same = file"compose.yaml".yaml()     // the same, shorter
```

`Yaml::parse` reads one document; a second one is an error. An empty text gives an empty map. `Yaml::parseAll(text)` reads them all into a `List`, and leaves out a document with nothing in it:

```onion
val manifests = Yaml::parseAll("kind: Service\n---\nkind: Deployment\n")   // two maps
```

Scalar type inference rules (identical to `Json`, plus two YAML-only cases):
- `""`, `null`, or `~` → `null`
- `true` / `false` → `Boolean`
- Bare integer (matches `-?\d+`) → `Long`
- Floating-point pattern or number containing `.`/`e`/`E` → `Double`
- Double-quoted `"..."` → `String` (YAML 1.2 escapes such as `\n`, `\xe9` and `\u00e9` are read, no further coercion)
- Single-quoted `'...'` → `String` (`''` is a literal `'`, no backslash escapes, no further coercion)
- Anything else → `String`

A trailing ` #...` comment (a `#` at the start of the value, or preceded by whitespace) is stripped before this inference runs, unless it is inside a `"..."` or `'...'` quoted value: `a: 1 # note` parses `a` as the `Long` `1`, and `b: 'q # no'` keeps the `#` as part of the string `q # no`.

A key may be quoted the same two ways, and is unquoted by the same rules: `'k': 1` and `"k": 1` both give the key `k`, and `'a: b': 1` gives the key `a: b`.

Throws `Yaml.YamlParseException` on malformed input; `derive!(Yaml)`'s `fromYaml` catches this and returns `null` instead.

`Yaml::parseOrNull(text)` behaves like `Yaml::parse(text)` but returns `null` on malformed input instead of throwing `Yaml.YamlParseException` — the same "absent" convenience `Json::parseOrNull` gives JSON, and what `fromYamlList` (below) uses internally.

When you do want to handle a malformed-input failure, `Yaml.YamlParseException` carries `getLine()` — the 1-based line number where parsing gave up — in addition to the usual `message()`:

```onion
try {
  Yaml::parse("no colon here")
} catch e: Yaml.YamlParseException {
  IO::println(e.message() + " at line " + e.getLine())
}
```

<!-- en: 395609b69d todo -->
### Yaml::stringify

Write a `Map` or a `List`. A nested one goes two columns deeper, and an empty one is `{}` or `[]`:

```onion
val service: Map[String, Object] = ["image": "nginx", "ports": ["80:80"], "env": ["DEBUG": true]]
println(Yaml::stringify(service))
// image: nginx
// ports:
//   - "80:80"
// env:
//   DEBUG: true
```

A key or a text that would read back as something else is quoted: one with a `:` or a `#`, one that looks like a number or a boolean, one that starts with an indicator such as `[` or `*`. A top-level scalar, `null`, a NaN or an infinity throws `IllegalArgumentException`.

<!-- en: 26f6938d29 todo -->
### Round-trip guarantee

For any `Map` or `List` produced by `Yaml::parse`, `Yaml::parse(Yaml::stringify(m))` returns an equal value. Equivalently, for any record annotated with `derive!(Yaml)`, `fromYaml(toYaml(v)) == v` holds for all scalar-component values.

<!-- en: dcf94ce29f todo -->
### Usage with `derive!(Yaml)`

`derive!(Yaml)` synthesizes `fromYaml` and `toYaml` on any scalar-component record, plus `fromYamlList(s: String): List[R]` reading a top-level YAML sequence the same way `derive!(Json)`'s `fromJsonList` reads a JSON array — skipping (not failing on) any element that isn't a mapping or doesn't convert, with malformed input or a non-sequence top level yielding an empty list; see [Records — derive!](specification.md#derive-record-serde-derivation) for the full contract.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val cfg = new ServerConfig("localhost", 8080, false)
val yaml = cfg.toYaml()
// "host: localhost\nport: 8080\ndebug: false\n"

val cfg2 = ServerConfig::fromYaml(yaml)   // ServerConfig? — null on parse/convert failure
```

`derive!(Json, Yaml)` is also valid; both formats share the internal `toMap` / `fromMap` core, so there is no duplication:

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

val u = new User("ko", 3)
val viaJson = User::fromJson(u.toJson())   // == u
val viaYaml = User::fromYaml(u.toYaml())  // == u
```

<!-- en: b30db183f3 todo -->
## Toml Module

Reads and writes TOML 1.0, the format of `onion.toml`, `Cargo.toml` and `pyproject.toml` (`onion.Toml`). What TOML 1.1 adds is read too, such as an inline table over several lines.

| TOML | Onion |
|---|---|
| table, inline table | `LinkedHashMap[String, Object]` |
| list, `[[tables]]` | `ArrayList[Object]` |
| text, integer, float, boolean | `String`, `Long`, `Double`, `Boolean` |
| date, time, both, both with an offset | `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime` |

```onion
val data = Toml::parse("title = \"x\"\n[server]\nport = 8080\n")
val server = data["server"] as Map[String, Object]
println(server["port"])                     // 8080, a Long
val project = file"onion.toml".toml()       // reads a file
```

- A text that is not TOML throws `Toml.TomlParseException`; `getLine()` is the line. `Toml::parseOrNull(text)` gives `null` instead.
- To read a file into records, with every mistake reported, use [`shape doc = toml`](../guide/shapes.md).

`Toml::stringify(table)` writes a `Map`. Nested maps become `[tables]`, and lists of maps `[[tables]]`:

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

TOML has no null. An entry whose value is `null` is left out, and a `null` in a list throws `IllegalArgumentException`.

<!-- en: dc1c197032 todo -->
## Xml Module

Reads and writes XML (`onion.Xml`), such as a feed, an invoice or a `pom.xml`.

```onion
val feed = Xml::parse("<feed><item id=\"1\"><title>First</title></item></feed>")
foreach item in feed.all("item") {
  println("" + item.attribute("id") + ": " + item.textOf("title"))     // 1: First
}
val pom = file"pom.xml".xml()                   // reads a file, in the encoding it names
```

`Xml::parse` gives the root, an `Xml.Element`:

| Method | What it gives |
|---|---|
| `e.name()` | The name, with its prefix, as in `svg:rect` |
| `e.attribute(name)`, `e.attributes()` | One attribute (or `null`), or a `Map` of all |
| `e.child(name)` | The first element directly inside with this name, or `null` |
| `e.children()`, `e.children(name)` | The elements directly inside, all or with this name |
| `e.all(name)` | Every element with this name inside, however deep |
| `e.text()` | All the text inside |
| `e.textOf(name)` | The text of `child(name)`, or `null` |
| `e.nodes()` | Elements and texts directly inside, in order |

To write XML, build elements. An attribute or a node may be any value; `&` and `<` are escaped:

```onion
val order = new Xml.Element("order", ["id": 7], [new Xml.Element("note", ["fast & safe"])])
println(Xml::stringify(order))      // <order id="7"><note>fast &amp; safe</note></order>
println(Xml::pretty(order))         // the same over several lines
```

- XML from a stranger is safe to read. `Xml::parse` never opens a file or an address that the text names, and refuses entities that the text defines.
- A text that is not XML throws `Xml.XmlParseException`; `getLine()` is the line. `Xml::parseOrNull(text)` gives `null` instead.
- `Xml::parseBytes(bytes)` reads bytes in the encoding that the document names, such as Shift_JIS.
- `Xml::escape(text)` escapes a text for XML that a program puts together itself.
- Comments and processing instructions are left out.

<!-- en: 3820af7481 -->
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

- Поля записи — скаляры. Пропустить можно только поле типа `T?` или поле со значением по умолчанию, а пустая переменная считается незаданной.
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

<!-- en: 0b59d9f643 -->
## Модуль Hash

Криптографические хеши и контрольные суммы (`onion.Hash`). Каждая функция хеширует байты строки в UTF-8 и возвращает шестнадцатеричный хеш в нижнем регистре.

```onion
Hash::sha256("password")   // 64-char hex
Hash::sha512(text)         // 128-char hex
Hash::md5(text) / Hash::sha1(text)   // checksums / interop (not collision-safe)
```

Чтобы хешировать байты как есть, например содержимое файла, используйте варианты `...Bytes`. Их результат совпадает с `sha256sum`, даже если файл — не текст в UTF-8:

```onion
Hash::sha256Bytes(Files::readBytes("photo.jpg"))   // 64-char hex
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

<!-- en: 9a4294e10d -->
## Модуль Codec

Кодирование и декодирование текста (`onion.Codec`): Base64, шестнадцатеричная форма и форма для URL (с процентами).

```onion
val enc = Codec::base64Encode("Hello")    // "SGVsbG8="
Codec::base64Decode(enc)                  // "Hello"
Codec::hexEncode("Hi")
Codec::hexDecode("4869")
Codec::urlEncode("a b&c")
Codec::urlDecode(s)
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

<!-- en: 6dd386f006 -->
## Модуль Stats

Расчёты по списку чисел (`onion.Stats`). `sum` точна для типа элементов; остальные расчёты принимают `List[Int]`, `List[Long]` или `List[Double]` и ведутся с двойной точностью.

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.sum()             // 100   (an Int; Stats::sum(xs) is the same call)
Stats::average(xs)   // 25.0       Stats::median(xs)   // 25.0
Stats::min(xs) / Stats::max(xs)    // 10.0 / 40.0
Stats::variance(xs) / Stats::stddev(xs)
```

`sum` работает для списков из `Int`, `Long`, `Double`, `Float`, `BigInteger` и `BigDecimal` (через `onion.typeclass.Numeric`). `Int` и `Long` при переполнении бросают `ArithmeticException`, `BigDecimal` точен, а элемент `null` пропускается. Список с другим типом элементов (`Short`, `Number`) — это E0119; пишите `xs.sumBy { x -> x.doubleValue() }`. Чтобы получить сумму списка `Int` как `Double`, пишите `(xs.sum() as Double)`.

`xs.min()` и `xs.max()` — другие методы, собственные методы списка. Они дают тип элементов и бросают `NoSuchElementException` для пустого списка. `Stats::min` и `Stats::max` дают `Double`, а для пустого списка — `0.0`:

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.min()             // 10   (Int — the list's own min, not onion.Stats::min)
Stats::min(xs)       // 10.0 (Double, and 0.0 rather than a throw for [])
```

<!-- en: 486932eeff -->
## Модуль Format

Удобное для чтения форматирование, не зависящее от локали (`onion.Format`): разделение разрядов, десятичные знаки, размеры и длительности. Чтобы разделить разряды целого числа, используйте `Format::integer`; `Format::number` разделяет разряды `Double` и округляет его до заданного числа знаков.

```onion
Format::integer(1234567)          // "1,234,567"  (thousands separator / digit grouping)
Format::number(1234.5678, 2)      // "1,234.57"
Format::fixed(3.14159, 2)         // "3.14"
Format::percent(0.756, 1)         // "75.6%"
Format::bytes(1536)               // "1.5 KB"  (1024-based)
Format::duration(3661)            // "1h 1m 1s"
Format::duration(java.time.Duration::ofMillis(2500))   // "2s 500ms"
Format::parseDuration("1h30m")    // a java.time.Duration; also "2d 4h", "1.5s", "250ms", "PT1H30M"; null for "90"
Format::ordinal(21)               // "21st"
Format::format(java.time.LocalDate::of(2026, 12, 24), "d MMM yyyy")   // "24 Dec 2026"; any java.time value; also date.format("...")
```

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

<!-- en: f1900b0b6f -->
## Модуль Proc

Запуск процессов из скриптов (`onion.Proc`):

```onion
val r = Proc::capture("git", "status")  // r.status() / r.stdout() / r.stderr() / r.succeeded() / r.failed()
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

<!-- en: f40ef2d932 -->
## Модуль Cli

То, с помощью чего `def main(...)` верхнего уровня и `tool` читают свои аргументы (`onion.Cli`; см. [Инструменты (tool) и права](../guide/tools.md)). Чтобы читать аргументы самостоятельно, используйте `Args` выше. `Cli` нужен скрипту, которому требуются те же правила, что у сгенерированного кода:

```onion
import { onion.Cli; }

// spec entries: "name" (positional), "name=" (--name VALUE), "name?" (--name switch)
val args: String[] = Cli::parse(rawArgs, "path,top=,verbose?")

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

<!-- en: 1c2b7da04e -->
## Методы коллекций

У списка, множества, отображения и массива есть эти методы без импорта:

```onion
xs.map { x -> x * 2 }.filter { x -> x > 0 }
people.sortedBy { p -> p.age() }        // a new List, youngest first
```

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

<!-- en: 1667c5b038 -->
### Методы для списков, множеств и отображений

Все они соединяются в цепочку:

```onion
xs.concat(ys)                     // elements of xs followed by elements of ys
xs + ys                           // same as concat (also xs.plus(ys), xs += ys); a new List
xs.associateBy { x -> key(x) }    // Map key -> element; a later element wins a shared key
xs.associateWith { x -> f(x) }    // Map element -> f(element), in order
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
xs.flatMap { x -> [x, x] }        // maps each element to a list, then flattens one level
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

<!-- en: 1568392534 todo -->
## Server

An HTTP/1.1 and WebSocket server, written in Onion — no dependency.

<!-- en: 1151ded1ef todo -->
### Server::start

```onion
val server = Server::start("localhost", 8080)
server.get("/hello/:name") { req -> Server::text("hi " + req.param("name")) }
server.await()
```

`Server::start(port)` binds every local address; `Server::start(host, port)` binds one. Port 0 asks the OS for a free port, which `port()` then reports. `await()` blocks until the process ends. `stop()` stops the server; see [Stopping](#stopping).

<!-- en: 728911f4e7 todo -->
### Routing

A route is a method and a path. A segment written `:name` matches any one segment, and `req.param("name")` returns it, decoded:

```onion
server
  .get("/todos/:id") { req -> Server::text("todo " + req.param("id")) }
  .post("/todos") { req -> Server::text(req.body()).withStatus(201) }
  .delete("/todos/:id") { req -> Server::status(204, "") }
```

| Method | Routes |
|---|---|
| `get`, `post`, `put`, `delete`, `patch` | that HTTP method; `get` also answers HEAD |
| `route(method, path, handler)` | any other method, such as `"OPTIONS"` |
| `handle(path, handler)` | every method |
| `files(prefix, directory)` | the files under a directory (see below) |
| `spa(directory)` | a single-page app: its files, and `index.html` for the addresses it routes itself |
| `handleAll(handler)` | whatever nothing else matched |

- **The more literal route wins.** `/todos/new` is chosen over `/todos/:id`, in whatever order they were added.
- **Without `handleAll`**, a known path with another method is a 405 with an `Allow` header, and an unknown path is a 404.
- **A handler that throws** is a 500. The server keeps running.

`handleAll` is also the place to route with `match`, when paths need a pattern:

```onion
server.handleAll((req) -> req.path() match {
  case re"/users/(\d+)" (id) => Server::json("{\"id\":" + id + "}")
  case "/health" => Server::text("ok")
  case _ => Server::notFound()
})
```

<!-- en: 30ab5ba745 todo -->
### Static files

```onion
server.files("/assets", "public")      // GET /assets/app.css is public/app.css
```

- The content type comes from the extension.
- A directory answers with its `index.html`.
- Files are sent from disk, so a large one does not fill the memory.
- Nothing outside the directory is served: not through `..`, and not through a symbolic link.
- A name that starts with a dot, such as `.env`, is a 404. `.well-known` is the exception.

`files`, `spa` and `Server::file` send no more than the client needs:

| The client | Gets |
|---|---|
| has the file already (`If-None-Match`, `If-Modified-Since`) | a 304 without the content |
| asks for a part (`Range`), as a video player or `curl -C -` does | a 206 with that part, or a 416 if there is none |
| asks for several parts at once | the whole file |

- A file carries an `ETag` and `Last-Modified`, made from its time and size.
- It is sent with `Cache-Control: no-cache`: a browser keeps it, but asks each time whether it changed.
- A file dated before 1981 gets none of these. Repeatable builds give every file such a date, so it says nothing about the version.

For files whose name changes with their content, as in a Vite build, save even the question:

```onion
server.use { req, next ->
  val answer = next.handle(req)
  if req.path().startsWith("/assets/") && answer.status() == 200 {
    answer.withHeader("Cache-Control", "public, max-age=31536000, immutable")
  } else { answer }
}
```

<!-- en: 12063746ae todo -->
### Compression

Text, JSON, scripts, SVG and WebAssembly go out as gzip to clients that take it. That holds for files, handlers and a `WebApi` alike. Answers under 1 KiB are sent as they are.

- `server.compress(false)` turns it off.
- `withHeader("Cache-Control", "no-transform")` leaves one answer as it is. Do that where one answer holds both a secret and text that a stranger can choose: its compressed length tells something about the secret.
- A handler that sets `ETag` or `Last-Modified` on a 200 gets the 304 as well.

<!-- en: 08b380d1cc todo -->
### Request

| Method | Returns |
|---|---|
| `method()`, `path()` | the path is without the query string |
| `param(name)` | what `:name` matched; an error if the route has no such name |
| `longParam(name)` | the same as a `Long`; anything but a whole number is a 404 |
| `params(shape)` | the query parameters as a record, by its `json` shape; what does not fit is a 422 |
| `params()`, `query()` | the query parameters as a `Map`; the raw query string, `""` when absent |
| `body()`, `bytes()` | the body as UTF-8 text, or as it was sent |
| `header(name)`, `headers()` | one header or null; all of them as a `Map` |
| `cookie(name)`, `cookies()` | one cookie or null; all of them as a `Map` |

The body is read in full before the handler runs. A body over 10 MiB is a 413 and reaches no handler. `server.maxBodySize(bytes)` changes the limit, and `server.maxBodySize("/videos", bytes)` that of one path.

<!-- en: 9b7ca06022 todo -->
### Forms and uploads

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

| Method | Returns |
|---|---|
| `form.value(name)`, `form.values(name)`, `form.names()` | the first text of a field or null; all of them; the fields' names |
| `form.file(name)`, `form.files(name)` | the first file of a field or null; all of them |
| `upload.saveTo(path)` | nothing; writes a new file |
| `upload.open()`, `upload.bytes()`, `upload.size()` | the content as a stream or in memory; its length |
| `upload.fileName()`, `upload.contentType()` | what the client says. Do not trust either |

- `req.form()` reads `multipart/form-data` and `application/x-www-form-urlencoded`. Anything else is a 415.
- **A long body does not fill the memory.** Over 1 MiB it waits in a temporary file, which is deleted once the request is answered. The files of all requests take at most half of the free disk space.
- `req.open()` reads any body as a stream, and `req.size()` is its length.
- Save an upload under a name you chose. The client's name may be anything.

<!-- en: 311acb82b8 todo -->
### Long answers

`Server::stream` writes a body bit by bit, so it never has to fit in memory:

```onion
server.get("/numbers.csv") { req ->
  Server::stream("text/csv") { out ->
    foreach i in 1..1000000 { out.write((i + "\n").getBytes("UTF-8")) }
  }
}
```

- It is written after the handler returned, so a slow client takes no handler's turn.
- If it throws, the connection is cut. The client can then tell that the body is not whole.
- `out.flush()` sends what there is so far.

<!-- en: e9a6bab46e todo -->
### Stopping

`stop()` accepts no more connections, waits for the requests in flight, and then closes the rest. Feeds and WebSockets are closed first.

- It waits at most 5 seconds. `server.graceSeconds(n)` changes that. What is not done by then is cut off.
- A server in `await()` stops the same way when the process gets SIGTERM or Ctrl-C.
- `server.onStop { db.close() }` runs once that is done. Several actions run in the order they were added, and one that throws is logged and does not hold up the others.
- Keep the time below what the system allows before it kills the process: 10 seconds under Docker, 30 under Kubernetes.

<!-- en: 4ce277ea2e todo -->
### HTTPS

```onion
val server = Server::startHttps(443, Server::certificate("fullchain.pem", "privkey.pem"))
server.redirectHttp(80)          // sends plain HTTP to HTTPS
server.strictTransport(300L)     // tells browsers to use HTTPS only
```

- The files are PEM, as certbot, acme.sh and mkcert write them. A key with a passphrase is refused.
- **A renewed certificate needs no restart.** The files are looked at every minute. While the new ones cannot be read, the old certificate stays, and the log says why.
- It speaks TLS 1.3, and TLS 1.2 with ciphers that have forward secrecy.
- **Browsers use HTTP/2 by themselves**, and nothing changes for your handlers. One connection carries up to 100 requests at once. `server.http2(false)` turns it off. WebSockets, and plain HTTP, stay on HTTP/1.1.
- `redirectHttp` returns the listener on the other port, which stops with the server.
- `strictTransport(seconds)` cannot be taken back until the time is over. Start with a short one.
- `req.isSecure()` tells whether the client used HTTPS, and `Sessions` then marks its cookie `Secure`.
- `metrics()` has `tls_certificate_expires_timestamp_seconds`, to be warned before it ends.
- Several names: `Server::certificate(...) + Server::certificate(...)`. Each client gets the certificate for the name it asks for, and the first one if there is none.

<!-- en: b4bbf416fb todo -->
### Certificates from Let's Encrypt

```onion
val server = Server::startHttps(443, Server::letsEncrypt("you@example.com", ["example.com"], "certificates"))
server.redirectHttp(80)          // needed: Let's Encrypt looks here for the proof
```

The server gets the certificate by itself, and renews it when a third of its time is left.

- The names must already lead to this machine, and port 80 must be open to the internet.
- Until the first certificate is there, some seconds as a rule, HTTPS connections are refused.
- **Keep the directory**, here `certificates`, from one deployment to the next. It holds the account's key and the certificate, and Let's Encrypt limits how many it gives for the same names in a week.
- When it fails, the log says why. It tries again after 15 minutes, then less and less often.
- A name with a star (`*.example.com`) is refused: port 80 cannot prove it.
- Calling this accepts the terms of Let's Encrypt.
- `Server::acme(directoryUrl, email, names, directory)` uses another authority. Try yours first with Let's Encrypt's staging one, `https://acme-staging-v02.api.letsencrypt.org/directory`.
- With several servers behind one name, get the certificate elsewhere, and use `Server::certificate`.

<!-- en: 025b4bf048 todo -->
### Access log

`server.accessLog()` writes a line through [`Log`](#log-module) for every request, once it is answered:

```text
2026-12-22T09:25:23.120+09:00 INFO  request id=5f0c2a91b3d4e687 method=GET path=/todos/7 status=200 ms=3 bytes=41 client=127.0.0.1
```

- `ONION_LOG_FORMAT=json` makes each line a JSON object, for a log collector.
- A status of 500 or more is a warning, so `ONION_LOG=warn` shows only those.
- An exception from a handler is an error line with its stack trace and the same `id`.
- `req.id()` gives the `id`, to put on your own lines: `Log::info("paid", ["id": req.id()])`. After `server.behindProxy(true)` it is the proxy's `X-Request-Id`, if there is one.
- `cut=true` means that the client was gone before the answer was out. A `refused` line is a connection that sent no valid request.
- The query, the headers and the cookies are left out, since they may hold secrets.

<!-- en: ef024d7ddd todo -->
### Metrics

`server.metrics()` returns counts and timings as the text Prometheus reads. Serve it where only your monitoring can reach it, such as a second server on `localhost`:

```onion
Server::start("localhost", 9100).get("/metrics") { req -> Server::text(server.metrics()) }
```

| Metric | Says |
|---|---|
| `http_requests_total` | answers, by `method`, `route` and `status` |
| `http_request_duration_seconds` | a histogram of how long they took, by `method` and `route` |
| `http_requests_refused_total`, `http_requests_cut_total` | malformed or slow requests; clients gone too early |
| `http_requests_in_flight`, `http_requests_waiting` | requests now; those waiting for `maxConcurrent` |
| `http_connections_open`, `http_websockets_open` | connections now |
| `jvm_heap_used_bytes`, `jvm_heap_max_bytes` | memory |

`route` is the route's pattern, such as `/todos/:id`, so there are never more series than routes. Files are `(file)`, the pages of `spa` `(app)`, `handleAll` `(other)`, and everything else `(none)`.

<!-- en: 3f8d9e45c5 todo -->
### Limits

| Limit | What happens past it |
|---|---|
| 64 handlers at once; `server.maxConcurrent(n)` changes it | further requests wait their turn |
| 10,000 open connections | a new one is closed |
| 2500 of them for one client; `server.maxConnectionsPerClient(n)` changes it | a new one is closed |
| no limit on requests; `server.limitRequests(600, 60L)` allows a client 600 a minute | 429 with `Retry-After` |
| 64 KiB of request line and headers | 431 |
| 10 s for the TLS handshake | the connection is closed |
| 30 s for the headers, and between requests on one connection | 408, or the connection is closed |
| a body that arrives slower than 1000 bytes a second, after a minute's grace | 408 |
| request bodies being received that fill a quarter of the heap | 503 |
| a client that takes less than 64 KiB of a longer answer in a minute | the connection is closed |

- Raise `maxConcurrent` when handlers mostly wait for a database or another service.
- A slow client holds a connection, but never a handler's turn.
- **On Java 24 or later, thousands of connections at once cost little:** they get virtual threads.
  - Short handlers run on them too. At least one processor is always kept free of handlers, so a long calculation holds up nobody.
  - When calculations elsewhere, such as in `Future::async`, take all processors, the server adds threads within about half a second.
  - `ONION_JAVA_OPTS=-Donion.server.virtualThreads=false` turns them off. On Java 21 to 23, `=true` turns them on, which helps with hundreds of busy connections; calculations in `Future::async` can then hold up the server.
- A client is an IPv4 address, or an IPv6 /64 network. An office or a phone network may share one address, so leave some room.
- After `server.behindProxy(true)`, connections are not counted by client, and `limitRequests` goes by `X-Forwarded-For`.
- The limit on connections spares this machine itself, unless you set it.

<!-- en: 5a48f7bf29 todo -->
### Response

| Function | Response |
|---|---|
| `Server::text`, `Server::json`, `Server::html` | 200 with text of that type |
| `Server::bytes(content, contentType)` | 200 with bytes |
| `Server::file(path)` | 200 with one file, sent from disk |
| `Server::notFound()` | 404 |
| `Server::status(code, body)` | anything else |
| `throw Server::failure(code, message)` | an error, from however deep in a handler, as problem JSON |

`Server::file` serves exactly the path it is given. To let a client choose the file, use `files`.

Responses are immutable, so `withStatus`, `withHeader` and `withCookie` hand back a new one:

```onion
val r = Server::json("{\"a\":1}").withStatus(201).withHeader("X-Test", "yes")
```

Building a response touches no socket, so a handler can be tested on its own: read the answer back with `status()`, `body()`, `bytes()` and `header(name)`.

<!-- en: fbaa30d251 todo -->
### Cookies

```onion
val signedIn = Server::text("hi").withCookie("sid", token)
val forAnHour = Server::text("hi").withCookie(Server::cookie("sid", token).maxAgeSeconds(3600).secure(true))
val signedOut = Server::text("bye").withoutCookie("sid")
```

- By default a cookie lasts until the browser closes, covers every path, and is `HttpOnly` and `SameSite=Lax`.
- `Server::cookie` returns a `Server.Cookie`. Its steps are `maxAgeSeconds`, `path`, `domain`, `secure`, `httpOnly` and `sameSite`.
- `req.setCookie(cookie)` sets one from a handler that returns no `Response`.
- The value may be any text. What a cookie cannot hold is percent-encoded, and `req.cookie` decodes it.

<!-- en: f1042f4b6c todo -->
### WebSocket

`server.webSocket(path) { socket -> ... }` routes a connection on which both sides send whenever they like:

```onion
server.webSocket("/rooms/:id") { socket ->
  if !rooms.contains(socket.param("id")) { throw Server::failure(404, "no such room") }
  socket.send("welcome")
  socket.onText { text -> socket.send("you said " + text) }
  socket.onClose { println("gone") }
}
```

| Method | Does |
|---|---|
| `send(text)`, `send(bytes)` | sends a message and returns at once; a client too slow to keep up is disconnected |
| `onText { text -> }`, `onBytes { bytes -> }` | runs for each message, one after another |
| `onClose { }` | runs once, however the connection ended |
| `close()`, `isOpen()` | ends it; whether it still takes messages |
| `request()`, `param(name)` | the request that opened it |

- The handler runs before the connection opens, and may refuse it by throwing `Server::failure`.
- A page of another origin is refused with 403, since its browser would send the user's cookies along.
- A message is at most as long as `maxBodySize` allows.
- To push typed values to a page, use `events` of `WebApi`, which does all this for you.

<!-- en: ce1baec548 todo -->
### Filters

`server.use { req, next -> ... next.handle(req) ... }` runs around every request. The first one added is the outermost. A filter may answer by itself, or change what `next` answered.

<!-- en: f798451c45 todo -->
### WebApi

`server.api("/api")` returns a `WebApi`, a JSON API whose handlers deal in records:

```onion
val api = server.api("/api")
api.get("/todos").returns(Todo::doc().list()) { req -> store.all() }
api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> store.add(draft) }
api.delete("/todos/:id").runs { req -> store.remove(req.longParam("id")) }
```

| Method | Does |
|---|---|
| `get`, `post`, `put`, `patch`, `delete` | starts a route; `takes`, `returns` and `runs` finish it |
| `query(shape)` | after `get(path)` and the like: hands the query parameters to the handler as a record |
| `events(path, shape)` | a feed; `send(value)` pushes to every page listening, `listeners()` counts them. A trailing `{ req -> ... }` may refuse a listener by throwing |
| `events(path, shape, query)` | the same, for pages that send typed query parameters; the check is `{ req, query -> ... }` |
| `feed.send(value) { page -> ... }` | pushes only to the pages the condition picks, by `page.param("id")` for one |
| `feed.onOpen { page -> ... }`, `feed.onClose { page -> ... }` | runs when a page starts to listen, and once it is gone; `page.send(value)` sends to that page only, `page.request()` is its request |
| `typescript()`, `javascript()` | the browser's client, with and without types |
| `allowOrigin(origin)` | lets an app served from another origin call the API |

The client is also served as `client.js` under the prefix. The guide is [Web Apps](../guide/web-apps.md).

<!-- en: 9937bd624b todo -->
### Sessions

`Sessions[T]` remembers who is signed in, by a cookie. `T` is what a session holds, such as a user's id:

```onion
val logins = new Sessions[String]()
logins.start(req, "ali")                 // signs in, and sets the cookie
val name: String? = logins.find(req)     // null when nobody is signed in
val sure: String = logins.require(req)   // or answers 401
logins.end(req)                          // signs out
```

| Method | Sets |
|---|---|
| `lifetimeSeconds(n)` | how long an unused session lasts; two weeks unless set |
| `cookieName(name)` | the cookie's name; `sid` unless set |
| `secure(true)` | `Secure` on the cookie always, not only behind HTTPS |

Sessions are kept in memory unless a store is given:

- `new Sessions[String](Sessions::database(db))` keeps them in a database, so they outlive a restart.
- `Sessions::database(db, shape)` keeps a record; a third argument names the table.
- A `Sessions.Store` of your own keeps them anywhere else.

<!-- en: 45b6797439 todo -->
### RateLimit

`new RateLimit(times, seconds)` limits how often something may be tried, counted for each key:

| Method | Does |
|---|---|
| `take(key)` | counts a try; one too many is a 429 with `Retry-After` |
| `tryTake(key)` | the same, returning `false` instead |
| `clear(key)` | starts the key over |

`req.clientAddress()` makes a good key. After `server.behindProxy(true)` it is the address the proxy reports, not the proxy's own.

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

<!-- en: 76ba666012 todo -->
## Db

SQL over JDBC. The driver is not bundled — it is whatever the project declares:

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

`Db::connect(url)` also has a credential-less, one-argument form for databases that need none (SQLite, H2): `Db::connect("jdbc:sqlite:local.db")` is `Db::connect(url, null, null)`.

Values are always **bound**, never pasted into the SQL, so `WHERE name = ?` is safe with any name and there is no way to build the string by accident.

A transaction commits when the body returns and rolls back when it throws, then rethrows. It returns what the body returns: `val id = db.transaction { t -> t.insert("...") }`. There is no `begin`/`commit` pair to forget: a body that throws between a manual pair leaves the connection holding an open transaction, and the next unrelated statement joins it.

A row is a `Map` from column label to value, in the order selected — the label, so `SELECT x AS y` gives `y`. Two columns sharing a label is refused rather than silently losing one; alias one with `AS`. A column is found by name in any case: H2 reports `ID` for `select id`, and `row["id"]` still reads it.

<!-- en: 103a72ecc8 todo -->
### Rows as records

`queryAs` reads each row into a record, and `queryOneAs` reads the first one or returns null:

```onion
record User(id: Long, name: String, age: Int?, createdAt: java.time.LocalDate)

val users: List[User] = db.queryAs(User::class, "SELECT * FROM users")
val one: User?        = db.queryOneAs(User::class, "SELECT * FROM users WHERE id = ?", 7)
```

- A component reads the column of the same name, ignoring case and `_`: `createdAt` reads `created_at`. Other columns are ignored.
- These are errors that name the column and the component: no such column, a NULL for a component that is not `T?`, and a value that does not fit the type (3000000000 for an `Int`).
- A component may be a number, `String`, `Boolean` (0 and 1 count, for SQLite), an enum read by name, `LocalDate`, `LocalDateTime`, `Instant`, or the driver's own type.

<!-- en: 406eb23575 todo -->
### Connection pools

A `Conn` belongs to one thread. For a server, or any code on several threads, use a pool:

```onion
val db = Db::pool("jdbc:postgresql://localhost/app", "user", "secret", 20)   // at most 20 connections

db.query("SELECT * FROM users")                    // borrows a connection for this call
db.transaction { conn -> conn.update("...") }      // one connection for the whole body
val n = db.withConnection { conn -> conn.queryValue("SELECT 1") }
db.close()
```

- Inside a `transaction` or `withConnection` body, use the connection it is given. A call on the pool there takes a second connection, outside the transaction.
- When every connection stays in use for 30 seconds, the call fails.
- Without a size, `Db::pool(url)` and `Db::pool(url, user, password)` hold at most 10.

<!-- en: 87d5b6dded todo -->
### Schema migrations

A migration is a class that extends `Migration`. A project keeps one in each file of `db/migrate`, and [`onion db:migrate`](../tools/project-cli.md#onion-generate-migration-onion-db) runs them. The [database guide](../guide/database.md#change-the-schema) starts from the beginning.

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

`createTable` adds the key column `id` itself. `createTableWithoutId` does not.

| In the block of `createTable` | Column |
|---|---|
| `string` (`limit`, 255 by default), `text` | text |
| `integer`, `bigint`, `float`, `decimal` (`precision`, `scale`) | numbers |
| `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` | the database's own type for it |
| `column(name, "tsvector")` | a type written as the database spells it |
| `references("user")` | `user_id` and an index on it; `foreignKey = true` checks that the user exists |
| `timestamps()` | `created_at` and `updated_at`, set when the row is inserted |
| `index(["a", "b"])` | an index, not a column |
| `foreignKey("boss_id", "users")` | a foreign key of a column above |
| `primaryKey(["a", "b"])` | the key of a table made with `createTableWithoutId` |

- Every column takes `nullable = false`. Most take `default = ...`; `sql("...")` as a default is SQL.
- `string`, `integer`, `bigint`, `uuid` and `column` take `unique = true`.

| In `change` | A rollback |
|---|---|
| `createTable`, `createTableWithoutId` | drops the table |
| `renameTable`, `renameColumn` | gives the old name back |
| `addColumn(table, name, type, ...)`, `addTimestamps(table)` | removes the column |
| `addIndex(table, columns)`, `addReference(table, name)`, `addForeignKey(table, toTable)` | removes it |
| `removeIndex`, `removeReference`, `removeForeignKey` | adds it again, with the options given |
| `removeColumn(table, name, type, ...)`, `dropTable(table) { t -> ... }` | makes it again, without its data |
| `changeColumnNull(table, name, nullable)`, `changeColumnDefault(table, name, from, to)` | sets the old one |
| `reversible { dir -> dir.up { ... }; dir.down { ... } }` | runs `down` |
| `removeColumn(table, name)`, `dropTable(table)`, `changeColumn`, `execute(sql)`, `db()` | is an error, before anything changes |

For the last row, write `up` and `down` in place of `change`, or use `reversible`. `db()` is the connection, to read or change rows.

- **Each migration is one transaction.** When it fails, PostgreSQL and SQLite undo all of it. MySQL, MariaDB and H2 cannot undo a schema change: keep one change in a migration there.
- **A statement that refuses a transaction**, such as PostgreSQL's `CREATE INDEX CONCURRENTLY`, goes into a migration of its own with `override def transactional(): Boolean = false`.
- **The table `schema_migrations`** has the versions that ran. A migration older than the last one, which arrives with a merged branch, still runs.
- **SQLite cannot change a column** or add a foreign key to a table that exists. `changeColumn`, `changeColumnNull`, `changeColumnDefault` and `addForeignKey` are errors there. MySQL has no `changeColumnNull`: use `changeColumn`.

A program runs the migrations it was built with, or ones it holds itself:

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

<!-- en: 5283c1715b todo -->
### Schema and seeds

`db/schema.on` holds the class `DbSchema`, which extends `Schema`. `onion db:migrate`, `db:rollback` and `db:migrate:redo` write it from the tables of the database. `db/seeds.on` holds your class `DbSeeds`, which extends `Seeds`.

```onion
db.loadSchema()                            // the tables of db/schema.on, on a Conn or a Pool
db.migrate()                               // only what is newer than the schema
db.seed()                                  // db/seeds.on

new Migrations(conn).schema()              // the source of db/schema.on, from the tables now
```

- **`loadSchema` wants an empty database.** It never drops a table.
- **The seeds are one transaction.** In `run`, `db()` is the connection and `insertOnce(table, key, others)` adds a row unless one with the columns of `key` is there.
- **What the schema has:** tables, columns, keys, foreign keys and indexes, also those with a condition or an expression. It leaves out views, triggers, checks, computed columns, and the enums and extensions of PostgreSQL. A project that needs them runs its migrations instead: `onion db:migrate --no-dump`.
- **Load it into the kind of database it came from.** A type that Onion has no name for is written as that database spells it.

<!-- en: d4f8d0d53b todo -->
### One type for both

`Db.Session` is the interface of both `Conn` and `Pool`: take a `Db.Session` in a class that only runs statements, and a test can pass a single connection.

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

<!-- en: 32a5d5582d -->
### Преобразование

Полученное отображение сохраняет порядок обхода получателя.

```onion
m.mapValues((v: Int) -> v * 2)                 // same keys, new values; mutable
m.mapKeys((k: String) -> k.toUpperCase())      // new keys; mutable. Equal new keys: the later entry wins
m.filter((k: String, v: Int) -> v > 0)         // the accepted entries; mutable
m.filterKeys((k: String) -> k.startsWith("a")) // by key; mutable
m.filterValues((v: Int) -> v > 0)              // by value; mutable
m.invert()                                     // keys and values swapped; mutable
m.mapMap((e) -> new AbstractMap.SimpleEntry[Int, String](e.getValue(), e.getKey()))   // a new Map of what f makes of each entry; mutable
m.map((k: String, v: Int) -> k + "=" + v)      // one value per entry, as a mutable List
m.toList((k: String, v: Int) -> k + "=" + v)   // the same as map
m.forEach((k: String, v: Int) -> println(k))   // java.util.Map's own method
```

Завершающей лямбде не нужны типы параметров: `m.map { k, v -> k + "=" + v }`.

<!-- en: 4aa4b8ba7c -->
### Запросы

```onion
m.count((k: String, v: Int) -> v > 0)          // how many entries are accepted
m.anyEntry((k: String, v: Int) -> v < 0)       // true if at least one is accepted
m.allEntries((k: String, v: Int) -> v >= 0)    // true if every one is accepted (true when empty)
```

<!-- en: d8d1db003a -->
### Построение из списков

```onion
xs.groupBy((x: Item) -> x.category())   // Map[K, List[Item]]; the map and its lists are mutable
xs.countBy((x: Item) -> x.category())   // Map[K, Int] of frequencies; mutable
xs.addFirst(item)                       // these four change xs itself
xs.addLast(item)
xs.removeFirst()                        // gives the element; NoSuchElementException when xs is empty
xs.removeLast()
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
