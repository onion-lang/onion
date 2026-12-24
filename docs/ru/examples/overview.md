<!-- en: 69d107ead3 -->
# Обзор примеров

В этой главе собраны практические примеры программ на Onion, которые показывают разные возможности языка и приёмы программирования.

<!-- en: 2a2ceffcb7 -->
## Примеры программ

Все примеры находятся в каталоге `run/` репозитория Onion.

<!-- en: 19d2911712 -->
### Простые программы

- [Hello World](basic.md#hello-world) - простой вывод
- [Массивы](basic.md#arrays) - работа с массивами
- [Ввод пользователя](basic.md#user-input) - чтение ввода

<!-- en: 08d4ee40f5 -->
### Объектно-ориентированные примеры

- [Классы и объекты](oop.md#classes-and-objects) - основы ООП
- [Наследование](oop.md#inheritance) - расширение классов
- [Интерфейсы](oop.md#interfaces) - реализация интерфейсов

<!-- en: 84f18d4ab0 -->
### Функциональное программирование

- [Лямбда-выражения](functional.md#lambda-expressions) - анонимные функции
- [Замыкания](functional.md#closures) - захват переменных
- [Рекурсия](functional.md#recursion) - рекурсивные алгоритмы

<!-- en: 27c761c8b3 -->
### Практические задачи

- [Скрипты и командная строка](scripting.md) - аргументы, запуск процессов, чтение и запись файлов
- [JSON и HTTP](json-http.md) - разбор JSON/YAML, основы HTTP-клиента
- [Асинхронность и параллелизм](async.md) - Future, асинхронная композиция, do-нотация
- [Обработка ошибок](error-handling.md) - Option, Result, приёмы проверки данных

<!-- en: cc749e2e5d -->
## Запуск примеров

<!-- en: 428f5d09ae -->
### С помощью запуска скриптов

```bash
cd run
onion Hello.on
```

<!-- en: 17daae6b3b -->
### Компиляция и запуск

```bash
onionc Hello.on
java -cp "/path/to/onion.jar:." HelloMain
```

Инструкции из `Hello.on` становятся классом `HelloMain`. `onion.jar` лежит в каталоге, куда установлен Onion. В Windows пишите `;` вместо `:`.

<!-- en: 1a6edeabfd -->
## Указатель примеров

| Файл | Описание | Темы |
|------|-------------|----------------|
| `Hello.on` | Hello World | Простейший ввод-вывод |
| `Array.on` | Операции с массивами | Массивы, циклы |
| `StringCat.on` | Конкатенация строк | Строки, массивы |
| `ReadLine.on` | Ввод пользователя | Ввод-вывод, строки |
| `List.on` | Динамические списки | ArrayList, оператор `<<` |
| `Foreach.on` | Цикл foreach | Перебор, коллекции |
| `Match.on` | Сопоставление с образцом | Выражение `match` |
| `LineFilter.on` | Фильтрация с помощью лямбд | Лямбды, замыкания |
| `LineCounter.on` | Обработка файлов | Рекурсия, ввод-вывод |
| `Factorial.on` | Рекурсия | Рекурсивные функции |
| `Primes.on` | Решето Эратосфена и разложение на множители | Логические массивы, циклы for/while |
| `Delegation.on` | Шаблон делегирования | Интерфейсы, forward |
| `Calculator.on` | Калькулятор с графическим интерфейсом | Swing, обработка событий |
| `Bean.on` | Шаблон JavaBean | Сериализация, геттеры и сеттеры |
| `OrderReport.on` | Конвейер данных побольше | Записи, перечисления, цепочки операций над коллекциями |
| `DeptReport.on` | Группировка и агрегирование CSV | Csv, записи, `groupBy`, Stats |
| `ExprEval.on` | Вычислитель выражений | Интерфейсы, полиморфизм |
| `AdtExpr.on` | Вычислитель выражений на ADT-перечислении | `case` в `enum`, `match`, полнота разбора |
| `StatsApp.on` | Статистическая обработка | Дженерики, методы расширения |
| `TodoManager.on` | Менеджер задач | Записи, перечисления, методы расширения |
| `ShapeProcessor.on` | Геометрические фигуры | Наследование, методы расширения |
| `TextAnalyzer.on` | Статистика текста | Методы расширения String/List |
| `WordStats.on` | Статистика частоты слов | Строки, `countBy`, записи |
| `LogSummary.on` | Анализ журнала, начиная с shape | `record ... from re"..."`, `countBy` |
| `ConfigApp.on` | Командная строка и файл конфигурации | Args, YAML, `derive!(Yaml)` |
| `JsonApiClient.on` | Клиент JSON и HTTP | Http, Json, записи |
| `AsyncDownloader.on` | Параллельные Future | Future, do-нотация |
| `ShellPipeline.on` | Конвейер процессов оболочки | Proc, чтение и запись файлов |
| `ResultValidation.on` | Проверка данных с ошибками | Option, Result |
| `StaticImports.on` | Импорт статических методов | `import { Class::method }` |
| `UnitConverter.on` | Конвертер единиц для командной строки | Методы расширения, Args |
| `SetOperations.on` | Операции над множествами | Методы `Set` (объединение, пересечение, разность) |
| `PrimitivePredicate.on` | Фильтрация предикатом над примитивным типом | `java.util.function.Predicate[Int]`, `removeIf` |
| `PrimitiveFunctionalInterfaces.on` | Функциональные интерфейсы Java с примитивными типами | `Predicate`, `Supplier`, `Function` с примитивными аргументами типа |
| `SortWithPrimitiveComparator.on` | Сортировка компаратором над примитивным типом | `java.util.Comparator[Int]`, мост для примитивных лямбд |
| `CollectionUtilities.on` | Утилиты для словарей и списков | Методы `Map` (`mapValues`), своя сортировка |
| `FizzBuzz.on` | Классический FizzBuzz | Циклы, остаток от деления, условия |
| `Fibonacci.on` | Числа Фибоначчи: рекурсия и цикл | Рекурсия, циклы, `Timing` |
| `DataClass.on` | Демонстрация `equals`/`hashCode`/`copy` у записей | Записи, `toString`, `copy` |
| `Bidirectional.on` | Одна запись, все направления | `from re"..."`, `derive!(Json, Yaml)`, `ensures result` |
| `CsvProcessor.on` | Чтение заголовков CSV и агрегирование | `Csv::parseWithHeader` |
| `CliArgsDemo.on` | Ручной разбор аргументов | `onion.Args` |
| `FileWordCounter.on` | Подсчёт слов в файле | Чтение файлов, `BufferedReader` |
| `Generics.on` | Обобщённый класс Box | Обобщённые классы, параметры типа |
| `PairSample.on` | Обобщённый класс Pair | Обобщённые классы, несколько параметров типа |
| `Extension.on` | Методы расширения для встроенного типа | Блоки `extension` |
| `NullSafety.on` | Nullable-типы и безопасный доступ | `T?`, оператор безопасного вызова `?.` |
| `ValVarInference.on` | Вывод типов с `val`/`var` | Локальный вывод типов, изменяемое и неизменяемое |
| `PrimitivePrint.on` | Вывод примитивных значений | `IO::println`/`IO::print` |
| `FunctionTypesSample.on` | Параметры функционального типа | Функциональные типы, лямбды |
| `JavaCollectionsSample.on` | Работа с коллекциями Java | `java.util.ArrayList`, `Collections` |
| `JavaGenerics.on` | Работа с дженериками Java | `java.util.ArrayList[String]` |
| `GuessNumber.on` | Игра «угадай число» | `BufferedReader`, управление потоком выполнения |
| `TodoApp.on` | Интерактивный список дел в терминале | `ArrayList`, консольный ввод-вывод |
| `HttpJsonClient.on` | Клиент HTTP и JSON | `onion.Http` |
| `RegexLogParser.on` | Разбор строк журнала | Образцы с регулярными выражениями `re"..."` в `match` |
| `RecordLaws.on` | Правила записи, проверяемые при компиляции | `ensures result` у `static def` |
| `SchemePrefix.on` | Свои литералы с префиксом | Необрабатываемые строковые литералы `prefix"..."` |
| `ShapeFirst.on` | Обзор скриптов, построенных от shape | `re"..."`, конвейер, do-нотация, автоматическая командная строка |
| `FixedWidthDemo.on` | Собственная реализация `Shape` | `onion.Shape`, Outcome/Defect, `printable` |
| `JsonYamlShapeDemo.on` | Именованный shape JSON/YAML у записи | `shape name = json`/`yaml` |
| `ConfigEditDemo.on` | Правка конфигурации без потерь | Lens, `Residue`, сохранение комментариев и порядка |
| `BrokenLogDemo.on` | Разбор журнала с частичными ошибками | `onion.Shape`, `Outcome::values`/`defects` |
| `ToolDemo.on` | Программа командной строки из объявления `tool` | `tool`, права, `--help`/`--contract`/`--plan` |
| `ArchiveDemo.on` | Упаковка и распаковка zip, gzip туда и обратно | `onion.Archive` |

<!-- en: 64374b13fb -->
## Порядок изучения

<!-- en: 352073fab0 -->
### Начальный уровень

1. Начните с `Hello.on` - базовый синтаксис
2. Попробуйте `Array.on` - структуры данных
3. Изучите `Foreach.on` - перебор

<!-- en: 339f59edb9 -->
### Средний уровень

1. Разберите `Factorial.on` - рекурсия
2. Учитесь на `LineFilter.on` - лямбды
3. Прочитайте `Bean.on` - приёмы ООП
4. Попробуйте `UnitConverter.on` - методы расширения и аргументы

<!-- en: 750008ab2d -->
### Продвинутый уровень

1. Проанализируйте `Calculator.on` - графический интерфейс
2. Разберитесь в `Delegation.on` - шаблоны проектирования
3. Изучите `LineCounter.on` - обработка файлов

<!-- en: 5c60492c7e -->
### Практика

1. `ConfigApp.on` - загрузчик конфигурации с управлением из командной строки
2. `JsonApiClient.on` - разбор JSON и вызов HTTP API
3. `AsyncDownloader.on` - параллельное выполнение задач
4. `ShellPipeline.on` - управление командами оболочки
5. `ResultValidation.on` - функциональная обработка ошибок

<!-- en: f428f63719 -->
## Что дальше

- [Простые программы](basic.md) - небольшие программы для начала
- [Объектно-ориентированные примеры](oop.md) - объектно-ориентированный код
- [Функциональное программирование](functional.md) - функциональное программирование
- [Скрипты и командная строка](scripting.md) - командная строка и автоматизация процессов
- [JSON и HTTP](json-http.md) - сеть и форматы данных
- [Асинхронность и параллелизм](async.md) - параллельное программирование
- [Обработка ошибок](error-handling.md) - проверка данных и ошибки
