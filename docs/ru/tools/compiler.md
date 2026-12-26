<!-- en: 2c45f0b593 -->
# Компилятор (onionc)

Команда `onionc` компилирует исходные файлы Onion в файлы классов JVM.

<!-- en: 27f0dd6101 -->
## Использование

```bash
onionc [options] source files...
```

<!-- en: d3ad6f781e -->
## Параметры

<!-- en: 9c709abea3 -->
### `-classpath <classpath>`

Задаёт classpath для компиляции. Нужен, когда ваш код обращается к внешним библиотекам Java или к другим скомпилированным классам Onion.

```bash
onionc -classpath lib/mylib.jar:lib/other.jar MyProgram.on
```

<!-- en: fd3f230e4a -->
### `-encoding <encoding>`

Задаёт кодировку исходных файлов. По умолчанию UTF-8 на любой платформе и любом JDK (включая JDK 17, где в японской Windows кодировка по умолчанию MS932).

```bash
onionc -encoding UTF-8 MyProgram.on
```

<!-- en: 807e35d023 -->
### `-d <output directory>`

Задаёт выходной каталог для файлов классов. Если он не указан, классы записываются в текущий каталог.

```bash
onionc -d build/classes MyProgram.on
```

Файлы классов раскладываются по имени модуля:
- Unix-подобные системы: `org/onion_lang/MyClass.class`
- Windows: `org\onion_lang\MyClass.class`

<!-- en: d78d211caf -->
### `-maxErrorReport <count>`

Ограничивает число показываемых ошибок компиляции. Полезно в больших проектах с множеством ошибок.

```bash
onionc -maxErrorReport 10 MyProgram.on
```

<!-- en: f3aebf03d5 -->
### `-super <super class>`

Задаёт класс, который расширяет синтезированный класс скрипта верхнего уровня. Имеет смысл, только если файл не объявляет ни одного класса.

```bash
onionc -super java.lang.Object MyScript.on
```

<!-- en: 5c30ebce3c -->
### `--verbose`

Показывает время каждой фазы компиляции (разбор, переписывание, проверка типов, генерация кода) по ходу работы.

```bash
onionc --verbose MyProgram.on
```

<!-- en: 90b350455c -->
### `--dump-ast`

Выводит разобранное AST в stderr. Полезно при отладке синтаксиса и разбора.

```bash
onionc --dump-ast MyProgram.on
```

<!-- en: c919c4df01 -->
### `--dump-typed-ast`

Выводит в stderr сводку типизированного AST (классы, поля, методы).

```bash
onionc --dump-typed-ast MyProgram.on
```

<!-- en: 42853dd708 -->
### `--profile-compile`

Выдаёт профиль компиляции: время по фазам, число исходных файлов, размер classpath и число созданных классов.

```bash
onionc --profile-compile MyProgram.on
```

<!-- en: 4640442a00 -->
### `--profile-format <text|json>`

Выбирает формат профиля компиляции.

```bash
onionc --profile-compile --profile-format json MyProgram.on
```

<!-- en: 3bc02f59e2 -->
### `--profile-output <target>`

Записывает профиль компиляции в `stderr`, в `stdout` или в файл.

```bash
onionc --profile-compile --profile-format json \
       --profile-output target/profile.json \
       MyProgram.on
```

<!-- en: 80d3dabfcc -->
### `--warn <off|on|error>`

Управляет предупреждениями. `error` считает предупреждения ошибками компиляции.

```bash
onionc --warn error MyProgram.on
```

<!-- en: 5cc26906b7 -->
### `--Wno <codes>`

Отключает отдельные виды предупреждений по коду или по имени.

```bash
onionc --Wno W0001,unused-parameter MyProgram.on
```

Каждый код можно указать в виде `W####` или именем для `--Wno` из таблицы ниже. Описание с пометкой **(зарезервировано)** относится к коду, который компилятор здесь принимает, но никогда не выдаёт: пока ни один проход его не обнаруживает, поэтому отключение ни на что не влияет.

| Код | Имя | Описание |
|------|------|--------------|
| `W0001` | `unused-variable` | Неиспользуемая переменная |
| `W0002` | `unused-import` | Неиспользуемый импорт (зарезервировано) |
| `W0003` | `unreachable-code` | Недостижимый код |
| `W0004` | `deprecated`, `deprecated-feature` | Устаревшая возможность (зарезервировано) |
| `W0005` | `shadowed-variable` | Затенённая переменная |
| `W0006` | `unused-parameter` | Неиспользуемый параметр |
| `W0007` | `empty-block` | Пустой блок (зарезервировано) |
| `W0008` | `redundant-cast` | Избыточное приведение (зарезервировано) |
| `W0009` | `possible-null-deref`, `null-deref` | Возможное обращение к null (зарезервировано) |
| `W0010` | `unnecessary-conversion` | Ненужное преобразование (зарезервировано) |
| `W0011` | `unchecked-cast` | Непроверяемое приведение: проверка при выполнении не может проверить его аргументы типа |
| `W0012` | `null-to-non-nullable` | null присвоен типу, не допускающему null |
| `W0013` | `suspicious-interpolation` | Подозрительный синтаксис интерполяции строк |
| `W0014` | `discarded-toplevel` | Инструкции верхнего уровня пропущены, потому что определён main |
| `W0015` | `platform-unboxing` | Упакованное значение платформы неявно распаковано в примитив, не допускающий null |
| `W0016` | `ineffective-tail-recursive` | Аннотация `@TailRecursive` есть, но метод или его группу взаимной рекурсии не удалось оптимизировать |
| `W0017` | `malformed-effect-table` | Таблица эффектов в jar библиотеки повреждена и пропущена |
| `W0018` | `foreign-effect-entry` | Таблица эффектов в jar библиотеки называет классы вне этого jar; такие записи пропущены |
| `W0019` | `discarded-builder-result` | Результат метода неизменяемого построителя или изменённая копия, как у `xs.sort()` или `s.trim()`, отбрасывается, поэтому вызов ничего не делает |
| `W0020` | `extension-method-shadowed` | Имя и число параметров метода расширения точно совпадают с существующим членом, поэтому расширение никогда не вызывается |
| `W0021` | `history-not-proved` | Метод может нарушить history; решатель нашёл контрпример |
| `W0022` | `shape-not-sampled` | Контракт Shape не проверен: для его типа значения нельзя создать образцы |
| `W0023` | `predicate-not-run` | Предикат контракта или проверка Shape туда и обратно не выполнялись при сборке: они обращаются к внешнему миру или не завершились вовремя |
| `W0024` | `history-not-checked` | Метод пишет в поле, названное в history, и ни одна проверка не решила, выполняется ли history по-прежнему |
| `W0025` | `override-breaks-contract` | Переопределение может нарушить унаследованный контракт; решатель нашёл контрпример |
| `W0026` | `contract-not-enforced` | Условие контракта не проверяется во время выполнения при `--contracts runtime` |
| `W0028` | `ensures-not-proved` | Метод может нарушить своё `ensures`; решатель нашёл контрпример |
| `W0030` | `unmarked-nullable-overload` | Метод без `override` отличается от унаследованного только `?` или упаковкой, поэтому это перегрузка, а не переопределение |
| `W0031` | `unknown-import-package` | Импорт со звёздочкой называет пакет, в котором нет ни одного класса |
| `W0032` | `top-level-val-other-entry` | Больше не выдаётся: класс, читающий `val` верхнего уровня, находит его инициализированным |
| `W0033` | `function-type-spelling` | Функциональный тип записан как `Function1[A, B]`; пишите `A -> B` (`onion migrate` перепишет) |
| `W0034` | `split-by-pattern` | `split(".")` читает `.` как регулярное выражение; пишите `split(re"\.")` |
| `W0027` | `contract-trusted` | Контракт принят на веру без проверки (`@Trusted`) |

<!-- en: e6b545160f -->
### `--contract-seed <n>` / `--contract-samples <n>`

Управляет тем, как создаются образцы для предиката с параметрами (`static def` с условием `ensures result`). Для неудачного образца сообщаются настройки, при которых он получен, поэтому запуск можно точно повторить; большее число образцов расширяет поиск.

```bash
onionc --contract-samples 500 MyProgram.on
onionc --contract-seed 7 MyProgram.on
```

<!-- en: a118d76069 -->
### `--contracts <off|check|runtime>`

Принимает условия контрактов (`requires` и `ensures` у метода, `invariant` и `history` в классе) и проверяет их статически. Это предварительная возможность (RFC #2557). По умолчанию `check`. При `--contracts off` условие становится ошибкой, которая называет этот параметр, поэтому контракт никогда не пропускается молча.

`check` проверяет типы условий и выполняет статические проверки. **При выполнении программы ничего не проверяется.** `runtime` делает то же и вдобавок сохраняет проверку для каждого условия `requires`: если оно ложно, метод до выполнения своего тела выбрасывает `onion.ContractViolation` (это `AssertionError`) с условием и методом в сообщении. Проверок для `ensures`, `invariant` и `history` пока нет. `verify` (доказательства) — зарезервированное имя: командная строка отклоняет его, пока оно ничего не проверяет.

```bash
onionc --contracts check MyProgram.on
```

<!-- en: f1e7ca0739 -->
### `--effects`

Выводит в stderr выведенный набор эффектов каждого скомпилированного метода (`read write net exec env clock rand console unknown`; пустой набор означает чистый метод).

```bash
onionc --effects MyProgram.on
```

<!-- en: 773f227052 -->
### `-g:none`

Не записывает имена локальных переменных в файлы классов, чтобы они были меньше. Отладчик по-прежнему может идти по коду шагами, но переменных не показывает.

```bash
onionc -g:none MyProgram.on
```

<!-- en: ce5269c1b7 -->
### `--print-classpath`

Печатает classpath, с которым нужно запускать скомпилированные классы, и завершается, ничего не компилируя. Строка выводится в stdout, с разделителем путей платформы (`:`, в Windows `;`), и содержит в таком порядке, каждую запись по одному разу:

1. выходной каталог: значение `-d` или `.`, если оно не задано, ведь именно туда `onionc` пишет классы;
2. записи `-classpath`, если он указан;
3. jar-файлы, которые дают директивы `//> using dep` указанных файлов, включая транзитивные (см. «Зависимости» ниже).

Директивы разрешаются точно так же, как при компиляции, и с тем же кешем, поэтому такой запрос потом ничего не добавляет ко времени. Ход загрузки и ошибки идут в stderr; при неверной директиве или нечитаемом файле код завершения ненулевой, а classpath не печатается.

```bash
onionc -d out Main.on
java -cp "$(onionc --print-classpath -d out Main.on)" Main
```

<!-- en: 214334d3e4 -->
## Зависимости (`//> using dep`)

`onionc` читает директивы `//> using dep` и `//> using repository` в компилируемых файлах точно так же, как [запуск скриптов](script-runner.md): тот же разбор, то же правило точных версий, то же разрешение и тот же кеш classpath. Полученные jar-файлы, включая транзитивные, добавляются в classpath компиляции после записей `-classpath`.

```onion
//> using dep "com.google.code.gson:gson:2.11.0"

import { com.google.gson.Gson }

class ToJson {
public:
  static def of(value: Object): String { return new Gson().toJson(value) }
}
```

```bash
onionc -d out ToJson.on
```

Когда несколько файлов компилируются вместе, их директивы **объединяются**: библиотека, объявленная в любом из них, попадает в classpath для всех, а репозитории опрашиваются в том порядке, в котором их называют файлы и строки. Один модуль в двух версиях — это ошибка, стоят ли оба объявления в одном файле или в двух, и ошибка называет оба файла. Ошибка в директиве останавливает `onionc` до начала компиляции.

`onionc` только компилирует: чтобы запустить классы, те же jar-файлы должны быть в classpath у `java`. [`--print-classpath`](#--print-classpath) печатает этот classpath; [проект](project-cli.md) (`onion run`) или запуск скриптов делает это за вас.

<!-- en: 0d19ab4631 -->
## Примеры

<!-- en: 05cbdf832f -->
### Простая компиляция

Скомпилировать один файл:

```bash
onionc Hello.on
```

Файл класса записывается в текущий каталог. Файл, объявляющий `class Hello`, даёт `Hello.class`. Файл с собственными инструкциями даёт `HelloMain.class`.

<!-- en: e97095ba33 -->
### Несколько файлов

Скомпилировать несколько исходных файлов:

```bash
onionc Person.on Employee.on Manager.on
```

<!-- en: 9d0fb69d31 -->
### С выходным каталогом

Упорядочить результат:

```bash
onionc -d out/classes src/Main.on src/Utils.on
```

Файлы классов появятся в `out/classes/`.

<!-- en: d481e44220 -->
### С classpath

Использовать внешние библиотеки:

```bash
onionc -classpath lib/gson-2.8.jar:lib/commons-lang.jar \
       src/JsonParser.on
```

<!-- en: 769828c3cc -->
### Полный пример

```bash
onionc \
  -d build/classes \
  -classpath lib/external.jar \
  -encoding UTF-8 \
  -maxErrorReport 20 \
  src/*.on
```

<!-- en: 32e8559e3a -->
## Запуск скомпилированных программ

После компиляции запускайте с помощью Java. Программе нужен `onion.jar`; он лежит в каталоге, куда установлен Onion. В Windows пишите `;` вместо `:`.

```bash
# Compile
onionc -d build Main.on

# Run with Java
java -cp "/path/to/onion.jar:build" Main
```

Чтобы поставлять один JAR, который запускается через `java -jar`, создайте [проект](project-cli.md) и используйте `onion package`. Он помещает в JAR библиотеки и среду выполнения Onion.

<!-- en: b44dc46271 -->
## Организация по модулям

Onion использует имена модулей (пакетов) так же, как Java:

**MyClass.on:**
```onion
module com.example.myapp

class MyClass {
  public:
    static def main(args: String[]): void {
      println("Hello")
    }
}
```

Скомпилировать:
```bash
onionc -d build MyClass.on
```

Вывод:
```
build/com/example/myapp/MyClass.class
```

Запустить:
```bash
java -cp "/path/to/onion.jar:build" com.example.myapp.MyClass
```

<!-- en: 83f09968e4 -->
## Ошибки компиляции

Каждая ошибка называет файл, строку и столбец, свой код и строку программы. Часто есть и подсказка:

```text
$ onionc BadProgram.on
BadProgram.on:5:18: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  5 |     val n: Int = "a"
    |                  ~~~
BadProgram.on:6:13: [E0002] local variable count is not found.
  hint: `count` is a function. Call it with its arguments, or use it where a function type is written: `val f: A -> B = count`, `xs.map(count)`.
  6 |     println(count)
    |             ~~~~~
BadProgram.on:7:13: [E0005] a method applicable for P.getValue() is not found. Check spelling and argument types.
  7 |     new P().getValue()
    |             ~~~~~~~~~~
3 errors. Start with the first one.
```

`onion explain E0000` объясняет код на примере. См. также [коды ошибок](../reference/error-codes.md).

<!-- en: 6ee4e3b64f -->
## Инкрементальная компиляция

`onionc` каждый раз компилирует все указанные файлы. Для больших проектов есть варианты:

1. Сделать из него [проект](project-cli.md): `onion build` сам находит исходные файлы и библиотеки
2. Компилировать части отдельно, как [описано ниже](#separate-compilation-and-linking)

<!-- en: 872cba92fc -->
## Интеграция с инструментами сборки

<!-- en: 3d5bf82102 -->
### Пример Makefile

```makefile
SRC_DIR = src
OUT_DIR = build/classes
SOURCES = $(wildcard $(SRC_DIR)/*.on)

all: compile

compile:
	mkdir -p $(OUT_DIR)
	onionc -d $(OUT_DIR) $(SOURCES)

clean:
	rm -rf $(OUT_DIR)

run: compile
	java -cp "/path/to/onion.jar:$(OUT_DIR)" Main
```

<!-- en: de0889b17a -->
### Пример shell-скрипта

```bash
#!/bin/bash

SRC_DIR="src"
OUT_DIR="build/classes"
LIBRARY="lib/gson-2.11.0.jar"
ONION_JAR="/path/to/onion.jar"

mkdir -p "$OUT_DIR"

echo "Compiling Onion sources..."
onionc -d "$OUT_DIR" -classpath "$LIBRARY" "$SRC_DIR"/*.on

if [ $? -eq 0 ]; then
    echo "Compilation successful"
    echo "Running program..."
    java -cp "$ONION_JAR:$OUT_DIR:$LIBRARY" Main
else
    echo "Compilation failed"
    exit 1
fi
```

<!-- en: fded8ae9ad -->
## Вывод компилятора

<!-- en: 90080937b7 -->
### Успешная компиляция

Отсутствие вывода обычно означает успех:

```bash
$ onionc Hello.on
$ ls
HelloMain.class  Hello.on
```

<!-- en: def7f6bd54 -->
### Ошибки компиляции

Ошибки и предупреждения выводятся в стандартный поток ошибок, а код завершения не равен 0. При ошибке ни один файл класса не записывается.

<!-- en: c7a3b6f9d1 -->
## Раздельная компиляция и связывание

Единицы Onion можно компилировать независимо и связывать при загрузке через classpath: не обязательно передавать все исходные файлы одному вызову `onionc`. Скомпилируйте библиотеку, а затем её клиентов по созданным файлам `.class`.

Сначала скомпилируйте библиотеку:

```onion
// greeter/Greeter.on
class Greeter {
public:
  def this {}
  def greet(name: String): String = "Hello, " + name
}
```

```bash
onionc -d out/lib greeter/Greeter.on
```

Затем скомпилируйте клиента, добавив результат библиотеки в classpath:

```onion
// app/Main.on
class Main {
public:
  static def main(args: String[]): void {
    IO::println((new Greeter()).greet("Onion"))
  }
}
```

```bash
onionc -d out/app -classpath out/lib app/Main.on
```

Связывание выполняет JVM: запускайте со всеми выходными каталогами (и `onion.jar` как средой выполнения) в classpath:

```bash
java -cp onion.jar:out/lib:out/app Main   # prints: Hello, Onion
```

Классы, интерфейсы, записи, перечисления, наследование, статические члены **и обобщённые типы** работают через границы единиц. Обобщённый тип сохраняет свои параметры типа, потому что `onionc` пишет в файл `.class` обобщённые сигнатуры JVM:

```bash
onionc -d out/lib Container.on            # class Container[T]
onionc -d out/app -classpath out/lib App.on   # new Container[String](x) resolves
```

Компилируйте единицы в порядке зависимостей (единица должна компилироваться после тех, на которые ссылается). Кеша инкрементальной компиляции нет: перекомпилируйте зависимые единицы, когда меняется чей-то публичный API.

<!-- en: 5ad690b57d -->
## Что дальше

- [Запуск скриптов](script-runner.md) - Запускать скрипты Onion напрямую
- [REPL](repl.md) - Интерактивное программирование
- [Сборка из исходников](../contributing/building.md) - Собрать компилятор
