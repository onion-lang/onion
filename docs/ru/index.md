<!-- en: 1466db9c49 -->
# Язык программирования Onion

![Build Status](https://github.com/onion-lang/onion/actions/workflows/build.yml/badge.svg?branch=main)

**Скрипты, которые вырастают в программы.** Onion — язык со статической типизацией. Он работает на JVM и напрямую вызывает Java.

- **Начните с одного файла.** `onion hello.on` проверяет типы и запускает его. Типизированный `main` — это уже программа командной строки с `--help`.
- **Вырастите из него проект.** `onion init` добавляет манифест и тесты, а `onion add` подключает библиотеки Maven. Язык остаётся тем же.
- **Передайте готовое.** [`onion package`](tools/project-cli.md#onion-package) собирает один jar, которому нужна только Java.

<!-- en: 31c2a15e2b -->
## Главные возможности

- **Статическая типизация** - Ошибки видны при компиляции, типы локальных переменных выводятся
- **Безопасность null** - Типы, допускающие null (`T?`), безопасные вызовы (`?.`) и безопасный доступ по индексу (`?[]`), оператор Элвис (`?:`), утверждение «не null» (`!!`), умные приведения и обобщения, которые учитывают null
- **Типы данных** - Записи (обобщённые, с деструктуризацией), enum с данными и сопоставление с образцом, полнота которого проверяется для закрытых иерархий
- **Двусторонние записи** - Одно объявление `record ... from re"..." derive!(Json, Yaml)` даёт чтение и запись, в том числе JSON и YAML, в *обе* стороны
- **Спецификации при компиляции** - Компилятор выполняет предикаты `ensures result` во время сборки, поэтому инварианты вроде `parse∘format == id` проверяет машина
- **Краткие классы** - Первичные конструкторы: `class Point(val x: Int, val y: Int)`
- **Классы типов** - `trait` / `instance` с передачей словарей для ограниченных обобщений (`sum[T: Numeric]`)
- **Объектная ориентация** - Классы, наследование, интерфейсы и перегрузка методов
- **Функциональные элементы** - Лямбда-выражения, замыкания и функции как значения
- **Монадическая композиция** - Нотация do для типов Option, Result и Future
- **Асинхронное программирование** - Встроенный тип Future с функциональными комбинаторами
- **Взаимодействие с Java** - Прямой доступ к библиотекам и фреймворкам Java
- **Цель — JVM** - Компиляция в эффективный байт-код JVM
- **Краткий синтаксис** - Чистый, понятный код с завершающими лямбдами

<!-- en: a82f5f74c7 -->
## Короткий пример

```onion
// Hello World
println("Hello, World!")

// Class definition with inheritance
class Calculator extends JFrame conforms ActionListener {
  var result: Long

  public:
    def this {
      // Constructor logic
      this.result = 0L;
    }

    def calculate(x: Long, y: Long): Long {
      return x + y;
    }
}

// Lambda expressions
val filter: String -> Boolean = (line: String) -> {
  return line.startsWith("ERROR");
}

// Pattern matching with match
val value = 3
value match {
  case 0 | 1 | 2 =>
    println("Low")
  case 3 | 4 | 5 =>
    println("Medium")
  case _ =>
    println("High")
}

// Do notation for monadic composition
val result: Option[Int] = do[Option] {
  x <- parseNumber("42")
  y <- parseNumber("10")
  yield x + y
}

// Async programming with Future
val future: Future[String] = Future::async { fetchData() }
future.map { data -> processData(data) }
      .onSuccess { result -> println(result) }

// Null safety with safe call operator
val name: String? = getUserName()  // Nullable type
val upper: Object? = name?.toUpperCase()  // Safe call - returns null if name is null
val display: String = name ?: "unknown"  // Elvis operator for default value
```

<!-- en: 8db648a689 -->
## Начало работы

- [Установка](getting-started/installation.md) - Как установить Onion на вашу систему
- [Урок Hello World](getting-started/hello-world.md) - Ваша первая программа на Onion
- [Быстрый старт](getting-started/quick-start.md) - Самое важное о языке
- Если вы пришли из [Java](guide/from-java.md), [Kotlin](guide/from-kotlin.md) или [Python](guide/from-python.md) - Что пишется иначе

<!-- en: 19d98fe2b1 -->
## Руководство по языку

- [Обзор](guide/overview.md) - Философия и устройство языка
- [Базовый синтаксис](guide/basic-syntax.md) - Переменные, операторы и выражения
- [Переменные и типы](guide/variables-and-types.md) - Система типов и аннотации типов
- [Безопасность null](guide/null-safety.md) - Типы, допускающие null (`T?`), и оператор безопасного вызова (`?.`)
- [Управление потоком](guide/control-flow.md) - if, while, for, foreach, match и нотация do
- [Функции](guide/functions.md) - Определение функций и лямбда-выражения
- [Лямбда-выражения](guide/lambda-expressions.md) - Замыкания и завершающие лямбды
- [Классы и объекты](guide/classes-and-objects.md) - Объектно-ориентированное программирование
- [Наследование](guide/inheritance.md) - Подклассы и реализация интерфейсов
- [Коллекции](guide/collections.md) - Списки, словари и встроенные цепочки обработки
- [Классы типов](guide/type-classes.md) - `trait`, `instance` и ограниченные обобщения
- [Взаимодействие с Java](guide/java-interop.md) - Использование библиотек Java
- [Shape](guide/shapes.md) - Именованные границы: чтение, запись и все причины неудачного чтения
- [Скрипты](guide/scripting.md) - Литералы re""/file"", derive!, проверки при сборке, конвейеры и автоматическая командная строка

<!-- en: 88af174a84 -->
## Работа с Onion

- [Тестирование](guide/testing.md) - Тесты, заглушки, серверы и правила, проверяемые при сборке
- [Отладка](guide/debugging.md) - Отчёты об ошибках, точки останова и зависшая программа
- [Базы данных](guide/database.md) - Записи из SQL, транзакции, пулы и тесты
- [Работа в продакшене](guide/production.md) - Docker, настройки, журналы, метрики, проверки состояния и аккуратная остановка
- [Стиль кода](guide/style.md) - Имена, оформление и какую форму записи выбрать

<!-- en: 43798aeac5 -->
## Примеры

- [Обзор](examples/overview.md) - Собрание примеров программ
- [Простые программы](examples/basic.md) - Hello World, массивы, циклы, ввод и вывод
- [Объектно-ориентированные примеры](examples/oop.md) - Классы, наследование, интерфейсы, делегирование
- [Функциональное программирование](examples/functional.md) - Лямбды, замыкания, рекурсия, нотация do, Future
- [Скрипты и командная строка](examples/scripting.md) - Аргументы, запуск процессов, файлы
- [JSON и HTTP](examples/json-http.md) - Чтение JSON/YAML, основы HTTP-клиента
- [Асинхронность и параллелизм](examples/async.md) - Future, асинхронная композиция, нотация do
- [Обработка ошибок](examples/error-handling.md) - Option, Result и приёмы валидации

<!-- en: e584aa913b -->
## Инструменты

- [Компилятор (onionc)](tools/compiler.md) - Компилирует исходные файлы Onion в файлы .class
- [Запуск скриптов (onion)](tools/script-runner.md) - Запускает скрипты Onion напрямую (компиляция и выполнение)
- [CLI для проектов (onion new/build/run/test/clean)](tools/project-cli.md) - Проекты из многих файлов, где соглашения важнее настроек
- [REPL](tools/repl.md) - Интерактивная среда для экспериментов
- [Непрерывная интеграция](tools/github-actions.md) - Установка Onion в GitHub Actions и проверка каждого push

<!-- en: 7fb9521d8b -->
## Справочник

- [Спецификация языка](reference/specification.md) - Полная спецификация Onion
- [Стандартная библиотека](reference/stdlib.md) - IO, Option, Result, Future и другое
- [Архитектура компилятора](reference/compiler-architecture.md) - Как работает компилятор
- [Коды ошибок](reference/error-codes.md) - Частые ошибки компиляции и способы их исправить
- [Эффекты](reference/effects.md) - Словарь эффектов, их таблица и `--effects`
- [Внутри компилятора](compiler/tail-call-optimization.md) - Оптимизация хвостовых вызовов

<!-- en: f6a55f6c84 -->
## Участие в проекте

- [Руководство разработчика](contributing/development.md) - Как внести вклад в Onion
- [Сборка из исходников](contributing/building.md) - Как собрать компилятор из исходного кода
- [Выпуск версий](RELEASING.md) - Порядок выпуска

<!-- en: bc9b663c75 -->
## Заметки о дизайне

- [Классы типов](design/type-classes.md) - `trait`/`instance`, согласованность и передача словарей
- [Устройство обобщений](GENERICS_DESIGN.md) - Обобщения на основе стирания типов
- [Планка качества](quality-bar.md) - Измеримые показатели практического качества

<!-- en: 8aff2b2923 -->
## История проекта

Onion появился в 2005 году и был написан на Java. Сегодня компилятор, инструменты, тесты и сборка написаны на Onion, и компилятор компилирует собственный исходный код. Библиотека времени выполнения тоже написана на Onion.

1. **Разбор** - Написанный вручную парсер Onion строит нетипизированное AST.
2. **Переписывание** - Нормализация и преобразование AST
3. **Проверка типов** - Вывод типов, разрешение имён и перегрузок, построение типизированного AST
4. **Оптимизация хвостовых вызовов** - Превращает прямую рекурсию в циклы
5. **Оптимизация взаимной рекурсии** - Превращает группы `@TailRecursive` в конечные автоматы
6. **Генерация кода** - Создаёт байт-код прямо из типизированного AST с помощью ASM
7. **Проверка контрактов** - Выполняет проверки, например предикаты на выборке значений, над созданными классами

<!-- en: dbec3506a8 -->
## Сообщество

- [Репозиторий на GitHub](https://github.com/onion-lang/onion)
- [Список задач](https://github.com/onion-lang/onion/issues)
- [Как участвовать](contributing/development.md)

<!-- en: 37b54a9e16 -->
## Лицензия

Onion — программа с открытым исходным кодом. Подробности — в файле [LICENSE](https://github.com/onion-lang/onion/blob/main/LICENSE).

Эта программа включает программное обеспечение, разработанное [Apache Software Foundation](http://www.apache.org/).
