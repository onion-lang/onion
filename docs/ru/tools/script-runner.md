<!-- en: cb639ffce9 -->
# Запуск скриптов (onion)

Команда `onion` компилирует исходные файлы Onion прямо в памяти и запускает их, не создавая файлов `.class`.

<!-- en: 8129b272ec -->
## Использование

```bash
onion [options] source_file [program arguments]
```

<!-- en: d3ad6f781e -->
## Параметры

<!-- en: 6825b00600 -->
### `-classpath <classpath>`

Задаёт classpath для компиляции и выполнения.

```bash
onion -classpath lib/mylib.jar MyScript.on
```

<!-- en: e6054f2b3f -->
### `-encoding <encoding>`

Задаёт кодировку исходных файлов. По умолчанию UTF-8.

```bash
onion -encoding UTF-8 MyScript.on
```

<!-- en: 44d2ab6d1c -->
### `-maxErrorReport <count>`

Ограничивает число показываемых ошибок компиляции.

```bash
onion -maxErrorReport 10 MyScript.on
```

<!-- en: af606d3650 -->
### `-super <super class>`

Задаёт класс, который расширяет синтезированный класс скрипта верхнего уровня. Имеет смысл, только если файл не объявляет ни одного класса.

```bash
onion -super java.lang.Object MyScript.on
```

<!-- en: a4fef9621a -->
### `--verbose`

Показывает время каждой фазы компиляции (разбор, переписывание, проверка типов, генерация кода) перед запуском скрипта.

```bash
onion --verbose MyScript.on
```

<!-- en: 54431641ab -->
### `--dump-ast`

Выводит разобранное AST в stderr перед запуском скрипта.

```bash
onion --dump-ast MyScript.on
```

<!-- en: a28a04f91c -->
### `--dump-typed-ast`

Выводит в stderr сводку типизированного AST (классы, поля, методы) перед запуском скрипта.

```bash
onion --dump-typed-ast MyScript.on
```

<!-- en: 91664f11f1 -->
### `--profile-compile`

Выдаёт профиль компиляции перед запуском скрипта.

```bash
onion --profile-compile MyScript.on
```

<!-- en: fba10e21f5 -->
### `--profile-format <text|json>`

Выбирает вывод профиля в виде текста или JSON.

```bash
onion --profile-compile --profile-format json MyScript.on
```

<!-- en: 059a245730 -->
### `--profile-output <target>`

Записывает профиль компиляции в `stderr`, в `stdout` или в файл.

```bash
onion --profile-compile --profile-format json \
      --profile-output target/script-profile.json \
      MyScript.on
```

<!-- en: 64fc08097a -->
### `--warn <off|on|error>`

Управляет предупреждениями. `error` считает предупреждения ошибками компиляции.

```bash
onion --warn error MyScript.on
```

<!-- en: 5c09e574d1 -->
### `--Wno <codes>`

Отключает отдельные виды предупреждений по коду или по имени.

```bash
onion --Wno W0001,unused-parameter MyScript.on
```

<!-- en: 54583c1024 -->
### `--contract-seed <n>` / `--contract-samples <n>`

Управляет тем, как создаются образцы для предиката с параметрами (`static def` с условием `ensures result`). Для неудачного образца сообщаются настройки, при которых он получен, поэтому запуск можно точно повторить; большее число образцов расширяет поиск.

```bash
onion --contract-samples 500 MyScript.on
```

<!-- en: 6b57343456 -->
### `--contracts <off|check|runtime>`

Принимает условия контрактов (`requires` и `ensures` у метода, `invariant` и `history` в классе) и проверяет их статически. Это предварительная возможность (RFC #2557). По умолчанию `check`. При `--contracts off` условие становится ошибкой, которая называет этот параметр, поэтому контракт никогда не пропускается молча.

`check` проверяет типы условий и выполняет статические проверки. **При выполнении программы ничего не проверяется.** `runtime` делает то же и вдобавок сохраняет проверку для каждого условия `requires`: если оно ложно, метод до выполнения своего тела выбрасывает `onion.ContractViolation` (это `AssertionError`) с условием и методом в сообщении. Проверок для `ensures`, `invariant` и `history` пока нет. `verify` (доказательства) — зарезервированное имя: командная строка отклоняет его, пока оно ничего не проверяет.

```bash
onion --contracts check MyScript.on
```

<!-- en: 11520ca541 -->
### `--effects`

Выводит в stderr выведенный набор эффектов каждого скомпилированного метода (`read write net exec env clock rand console unknown`; пустой набор означает чистый метод).

```bash
onion --effects MyScript.on
```

<!-- en: 97bd1080ae -->
### `--stacktrace`

Для неперехваченной ошибки выполнения печатает исходную трассировку JVM вместо диагностического отчёта.

```bash
onion --stacktrace MyScript.on
```

<!-- en: b66d7dacbc -->
### `--watch`

Запускает скрипт, а затем автоматически перезапускает его при каждом изменении файла. Ошибки компиляции и исключения печатаются, не прерывая наблюдения; для остановки нажмите Ctrl-C.

```bash
onion --watch MyScript.on
```

<!-- en: f8f8c53976 -->
## Зависимости (`//> using dep`)

Скрипт объявляет нужные ему библиотеки Maven в собственном заголовке, в синтаксисе scala-cli, а не получает их через `-classpath`:

```onion
//> using dep "org.apache.poi:poi-ooxml:5.5.1"

import { org.apache.poi.xssf.usermodel.XSSFWorkbook }

tool book(dst: String): Int requires { write(dst), unknown } {
  val wb = new XSSFWorkbook()
  wb.createSheet("report").createRow(0).createCell(0).setCellValue("hello")
  val bytes = new java.io.ByteArrayOutputStream()
  wb.write(bytes)
  wb.close()
  Files::writeBytes(dst, bytes.toByteArray())   // the `write(dst)` the tool declares
  return 0
}
```

```bash
onion book.on report.xlsx --plan
```

Библиотеке, которой нет в Maven Central, нужен и её репозиторий:

```onion
//> using repository "https://nexus.example.com/repository/maven-public"   // optional
//> using dep "com.example.internal:ledger:2.3.0"
```

- `using dep` принимает одну или несколько координат `"group:artifact:version"`, а `using repository` — один или несколько абсолютных URL `http`, `https` или `file`. Значения можно писать в кавычках или без них, в конце допускается `// comment`. Принимаются и формы множественного числа `deps` и `repositories`.
- Репозитории опрашиваются **раньше** Maven Central, в порядке записи, точно так же, как `[[repositories]]` проекта. Для разрешения используется тот же Apache Ivy, что и в проекте.
- Полученные jar-файлы, включая транзитивные, находятся в classpath и при компиляции, и при выполнении, в том числе с `--effects`, `--plan`/`--help` для tool, `--watch` и `ONION_DAEMON=1` (фоновый процесс компилирует с теми же jar-файлами).
- Директивы читаются только из **начального блока комментариев**: необязательная строка `#!`, затем пустые строки и комментарии, до любого кода. Строка `//>` в этом месте должна быть правильной директивой, а строка `//> using` после кода — это ошибка, а не пропущенный комментарий. Для неверной директивы указываются скрипт, строка и столбец, и запуск останавливается до компиляции.
- Версии должны быть точными: диапазон (`[1.0,2.0)`), `latest.*`, `LATEST`, `RELEASE` или `1.+` отклоняется, как и один модуль в двух версиях. Это правило, которое применяет `[dependencies]` в `onion.toml`, тем же кодом, поэтому скрипт принимает те координаты, которые принимает проект. Форма Scala `group::artifact` не поддерживается; пишите полное имя артефакта.
- Ход загрузки печатается в stderr.
- `onionc` читает те же директивы в компилируемых файлах, с тем же разбором и тем же кешем (см. [компилятор](compiler.md)), а `onionc --print-classpath` печатает получившийся classpath.
- Языковой сервер тоже их читает: отдельный скрипт проверяется с jar-файлами, которые дают его директивы (см. [языковой сервер](language-server.md)).

**У скрипта нет файла блокировки.** Директивы закрепляют каждую прямую зависимость, но транзитивные версии выбирает разрешение в данный момент, поэтому две машины могут запустить один скрипт с разными транзитивными jar-файлами. Если это важно, сделайте из него [проект](project-cli.md): `[dependencies]` в `onion.toml` и `onion.lock` в репозитории.

Чтобы не разрешать зависимости повторно, Onion хранит classpath для каждого набора директив (хеш отсортированных зависимостей и репозиториев в их порядке) в `script-deps/` внутри каталога кеша Onion и использует его, пока существуют все перечисленные jar-файлы. Каталог кеша — `$ONION_CACHE_DIR` (или `-Donion.cache.dir`), если задан, иначе `%LOCALAPPDATA%\onion\cache` в Windows, `~/Library/Caches/onion` в macOS и `$XDG_CACHE_HOME/onion` (`~/.cache/onion`) в остальных системах. Удалять его всегда безопасно; следующий запуск разрешит зависимости заново.

<!-- en: 634634929b -->
## Аргументы программы

Аргументы после исходного файла передаются вашей программе:

```bash
onion MyScript.on arg1 arg2 arg3
```

Доступ к ним в коде:

```onion
class MyScript {
  public:
    static def main(args: String[]): void {
      foreach arg: String in args {
        println("Argument: " + arg)
      }
    }
}
```

<!-- en: a6d93a28d8 -->
## Точка входа

Точка входа определяется автоматически:

<!-- en: 0fee08590f -->
### 1. Явный метод main

Если у класса есть метод `main`, он и становится точкой входа:

```onion
class MyProgram {
  public:
    static def main(args: String[]): void {
      println("Hello from main method")
    }
}
```

<!-- en: b2b4fb5fbc -->
### 2. Первый класс с main

Если методы `main` есть у нескольких классов, берётся первый:

```onion
class First {
  public:
    static def main(args: String[]): void {
      println("This will run")
    }
}

class Second {
  public:
    static def main(args: String[]): void {
      println("This won't run")
    }
}
```

<!-- en: 22b76fffc3 -->
### 3. Объявления и выражения верхнего уровня

Если явного метода `main` нет, точкой входа служит первое объявление или выражение верхнего уровня:

```onion
println("Hello, World!")

val x: Int = 10
println("x = " + x)

// These block elements execute immediately
```

<!-- en: 0d19ab4631 -->
## Примеры

<!-- en: 7625fa73c2 -->
### Простой скрипт

**hello.on:**
```onion
println("Hello, World!")
```

Запустить:
```bash
$ onion hello.on
Hello, World!
```

<!-- en: a9d9a864ee -->
### С аргументами

**greet.on:**
```onion
class Greeter {
  public:
    static def main(args: String[]): void {
      if args.length > 0 {
        println("Hello, " + args[0] + "!")
      } else {
        println("Hello, stranger!")
      }
    }
}
```

Запустить:
```bash
$ onion greet.on Alice
Hello, Alice!

$ onion greet.on
Hello, stranger!
```

<!-- en: 76b5802a43 -->
### Быстрые вычисления

**calc.on:**
```onion
val a: Int = 10
val b: Int = 20
println("Sum: " + (a + b))
println("Product: " + (a * b))
```

Запустить:
```bash
$ onion calc.on
Sum: 30
Product: 200
```

<!-- en: dbf454e581 -->
### Обработка файлов

**count_lines.on:**
```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

class LineCounter {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        println("Usage: onion count_lines.on <filename>")
        return
      }

      val filename: String = args[0]
      val reader: BufferedReader = new BufferedReader(
        new FileReader(filename)
      )

      var count: Int = 0
      var line: String? = null
      while (line = reader.readLine()) != null {
        count = count + 1
      }

      reader.close()
      println("Lines: " + count)
    }
}
```

Запустить:
```bash
$ onion count_lines.on data.txt
Lines: 42
```

<!-- en: 1a2005bf4e -->
## Компиляция в памяти

Команда `onion`:

1. Компилирует исходные файлы в байт-код
2. Загружает классы в память
3. Выполняет точку входа
4. Не создаёт файлов `.class`

Это идеально подходит для:
- Быстрых скриптов
- Проверки фрагментов кода
- Задач автоматизации
- Одноразовых программ

<!-- en: 18d4e59b02 -->
### Второй запуск не компилирует

`onion` хранит скомпилированные классы скрипта в `scripts/` внутри [каталога кеша Onion](#dependencies-using-dep). Неизменённый скрипт запускается из них примерно вдвое быстрее.

- Скрипт компилируется заново, когда меняется его текст, параметры, Onion, JDK либо используемый им jar или файл класса.
- Предупреждения печатаются при каждом запуске, с компиляцией или без неё.
- Контракт, например `static def` с условием `ensures result`, проверяется при компиляции скрипта, а значит, не при запуске, который использует готовые классы.
- `--verbose` и параметры, которые печатают что-то о компиляции, компилируют всегда.
- `ONION_SCRIPT_CACHE=off` отключает это. Удалять каталог всегда безопасно.

<!-- en: 607dcb0e59 -->
## Несколько исходных файлов

`onion` запускает один файл; всё, что после него, передаётся программе. Сначала скомпилируйте остальные файлы и добавьте их классы в classpath:

```bash
onionc -d classes Utils.on Helper.on
onion -classpath classes Main.on
```

Если файлов больше нескольких, создайте [проект](project-cli.md): `onion run` компилирует их вместе.

<!-- en: 660ef21289 -->
## Обработка ошибок

<!-- en: 1e391359c0 -->
### Ошибки компиляции

```text
$ onion bad_syntax.on
bad_syntax.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "a"
    |              ~~~
1 error to fix.
```

<!-- en: fde959d9ec -->
### Ошибки выполнения

```text
$ onion runtime_error.on
runtime_error.on:1: error: division by zero
  1 | def f(n: Int): Int = 10 / n
  (run with --stacktrace for the full JVM trace)
```

[`onion debug`](../guide/debugging.md) запускает скрипт и показывает переменные в месте сбоя.

<!-- en: 7ef9265f9f -->
## Отладка с точками останова

Это может сделать за вас редактор: см. [Отладка](language-server.md#debugging). В этом разделе используется `jdb`.

Любой отладчик JVM может остановить скрипт, пройти его по шагам и показать переменные. Запустите скрипт так, чтобы он ждал отладчик на порту 5005:

```bash
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005" \
  onion script.on
```

Затем подключитесь из другого терминала. `jdb` входит в JDK:

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at scriptMain:5
main[1] run
Breakpoint hit: "thread=main", scriptMain.total(), line=5 bci=56
main[1] locals
xs = instance of java.util.ArrayList(id=1438)
sum = 0.0
part = 1.5
main[1] next
```

- Класс — это имя файла плюс `Main`: `script.on` становится `scriptMain`.
- Код лямбды находится в отдельном классе, например `scriptMain$Closure1`.
- Не задавайте `ONION_DAEMON` во время отладки.

<!-- en: 8887b6ee99 -->
## Сравнение с onionc

| Возможность | onion | onionc |
|---------|-------|--------|
| Создаёт файлы .class | Нет | Да |
| Выполнение | Сразу | Нужна команда `java` |
| Применение | Скрипты, пробы | Рабочая эксплуатация, библиотеки |
| Скорость | Быстро для небольших программ | После первого запуска такая же |
| Распространение | Нужен исходный код | Можно распространять .class/.jar |

<!-- en: f36216fd38 -->
## Рекомендации для скриптов

<!-- en: 10122aff01 -->
### Строка shebang (Unix-подобные системы)

Сделайте скрипты исполняемыми:

**hello.on:**
```onion
#!/usr/bin/env onion
println("Hello from script!")
```

Выдать право на выполнение:
```bash
chmod +x hello.on
./hello.on
```

<!-- en: 10c1c14871 -->
### Сообщения об ошибках

Давайте полезные сообщения об ошибках:

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length < 2 {
        println("Error: Missing arguments")
        println("Usage: onion script.on <input> <output>")
        return
      }

      // Process arguments...
    }
}
```

<!-- en: cb32a268aa -->
### Коды завершения

Возвращайте подходящие коды завершения:

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        System::exit(1)  // Error
      }

      // Success
      System::exit(0)
    }
}
```

<!-- en: 53810067c8 -->
## Что дальше

- [Компилятор (onionc)](compiler.md) - Компиляция в файлы классов
- [REPL](repl.md) - Интерактивное программирование
- [Примеры](../examples/basic.md) - Примеры скриптов
