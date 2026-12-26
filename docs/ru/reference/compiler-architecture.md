<!-- en: b887ec83ad -->
# Архитектура компилятора

Компилятор Onion превращает файлы `.on` в байт-код JVM за семь фаз. Он написан на Onion.

<!-- en: c2585966fd -->
## Обзор

```
.on files
    ↓
[1] Parsing                      → untyped AST
    ↓
[2] Rewriting                    → simpler untyped AST
    ↓
[3] Typing                       → typed AST
    ↓
[4] TailCallOptimization         → typed AST
    ↓
[5] MutualRecursionOptimization  → typed AST
    ↓
[6] BytecodeGeneration           → class files
    ↓
[7] ContractChecks
```

`pipeline/PipelineRunner.on` выполняет фазы по порядку. Фаза, нашедшая ошибки, останавливает компиляцию. Об аварийном сбое фазы сообщается как о `I0000` с именем фазы.

Чтобы увидеть время каждой фазы, компилируйте с `--profile-compile`.

<!-- en: 88821731d4 -->
## Где находятся исходники

Компилятор разделён на два дерева, потому что [сборка](../contributing/building.md#how-the-build-works) компилирует одно раньше другого:

| Дерево | Что в нём |
|---|---|
| `src/main/onion/onion/compiler/` | Сканер, оба синтаксических дерева, поиск классов, значения ошибок |
| `src/main/onion-late/onion/compiler/` | Сами фазы |

Пути ниже начинаются от `onion/compiler/` в одном из двух деревьев.

<!-- en: 9fd482972c -->
## Фаза 1: разбор

Парсер написан вручную методом рекурсивного спуска. Он читает токены из `parser/OnionScanner.on` и строит нетипизированное AST, определённое в `AST.on`.

Грамматика разделена между файлами в `parser/`:

| Файл | Что разбирает |
|---|---|
| `TypeParser.on` | Типы и параметры |
| `LiteralParser.on` | Числа и строки |
| `ExpressionParser.on` | Операторы, вызовы, лямбды |
| `StatementParser.on` | Блоки, управление потоком, образцы |
| `DeclarationParser.on` | Функции, типы, члены |
| `OnionFastParser.on` | Весь файл и его импорты |

Если парсер терпит неудачу, `OnionSourceParsing.on` запускает его снова в режиме восстановления. Этот проход собирает несколько синтаксических ошибок, а не только первую.

<!-- en: 9676dbb48f -->
## Фаза 2: переписывание

`rewrite/OnionRewriting.on` превращает удобный синтаксис в более простой, пока типы ещё неизвестны:

| Что написано | Где преобразуется |
|---|---|
| `main` с параметрами, `tool` | `CommandLineRewriting.on` |
| `from re"..."`, `derive!`, `shape` | `RecordRewriting.on` |
| `do[M] { ... }` | `DoRewriting.on` |
| Экземпляры трейтов | `TraitRewriting.on` |
| `enum` с `case` | `AdtEnumLowering.on` |

<!-- en: 5f9abc45ca -->
## Фаза 3: типизация

`typing/TypingRun.on` делает четыре прохода по всем файлам:

1. `OnionHeaderPass.on` регистрирует классы, интерфейсы, записи, перечисления и псевдонимы.
2. `OnionOutlinePass.on` разрешает члены, супертипы и параметры типов.
3. `TypingBodyPass.on` проверяет тела методов и конструкторов и выводит типы.
4. `OnionDuplicationPass.on` находит повторяющиеся члены и методы, которые становятся одинаковыми из-за стирания типов.

Затем проверяются эффекты и контракты. Результат — типизированное AST, определённое в `TypedAST.on`: у каждого выражения есть тип, а каждое имя указывает на то, что оно означает.

Файлы в `typing/`, которые стоит знать:

| Файл | Что делает |
|---|---|
| `OnionExpressionDispatch.on` | Направляет каждый вид выражения в код, который его типизирует |
| `OnionNameResolution.on` | Находит тип, который означает имя |
| `MethodResolution.on` | Выбирает между перегрузками |
| `GenericMethodTypeArguments.on` | Выводит аргументы типа для вызова |
| `OnionMethodCalls.on` | Типизирует вызовы методов |

Классы ищутся через `ClassTable.on`, локальные переменные — через `LocalContext.on`.

<!-- en: 67be83bc16 -->
## Фаза 4: оптимизация хвостовых вызовов

`optimization/OnionTailCallOptimization.on` превращает в цикл метод, который вызывает сам себя в хвостовой позиции. Это должен быть метод, который ничто не может переопределить: private, static, final или метод класса, который ничто не может расширить.

<!-- en: 2afd6b3975 -->
## Фаза 5: оптимизация взаимной рекурсии

`optimization/OnionMutualRecursionOptimization.on` превращает группу методов `@TailRecursive`, вызывающих друг друга, в один цикл. Если группа не подходит, выдаётся предупреждение `W0016`.

<!-- en: 1b7f753a7e -->
## Фаза 6: генерация кода

`backend/asm/OnionCodeGeneration.on` записывает файлы классов с помощью библиотеки [ASM](https://asm.ow2.io/). Они работают на Java 17 и новее.

| Файл в `backend/asm/` | Что делает |
|---|---|
| `OnionCodeVisitor.on` | Направляет каждый узел типизированного AST в код, который его выводит |
| `MethodEmitter.on` | Записывает метод |
| `OnionLocalSlots.on` | Выделяет слоты локальным переменным |
| `AsmUtil.on` | Сопоставляет типы Onion типам JVM |

<!-- en: 4a30e2176c -->
## Фаза 7: проверка контрактов

`verification/OnionContractChecks.on` выполняет части только что скомпилированной программы:

- контрпример к предложению `history`;
- предикат с `ensures result` на пробных значениях;
- каждую `Shape`: то, что она печатает, должно читаться обратно как то же значение.

Выполняется только код без внешних эффектов.

<!-- en: 162a4d4b9f -->
## Результаты и ошибки

`OnionCompiler.on` — вход для инструментов. `compile` возвращает `CompilationOutcome`:

- `Success(classes)`: файлы классов в памяти;
- `Failure(errors)`: список `CompileError`.

`compileDetailed` даёт ещё предупреждения, времена и деревья.

`CompilationReporter.on` печатает ошибку с её кодом, местом и часто с подсказкой:

```
Wrong.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "hello"
    |              ~~~~~~~
1 error to fix.
```

Страница [Коды ошибок](error-codes.md) объясняет каждый код.

<!-- en: dc785b21c2 -->
## Инструменты

Команды используют один и тот же компилятор. Их точки входа находятся в `src/main/onion-late/onion/tools/`:

| Команда | Файл |
|---|---|
| `onionc` | `OnionCompilerFrontend.on` |
| `onion` | `OnionShell.on`, который выполняет скрипт через `OnionScriptRunner.on` |
| `onion repl` | `Repl.on` |

`onion` держит классы скрипта в памяти и загружает их через `OnionClassLoader.on`.

<!-- en: dbdbc5822d -->
## Самокомпиляция

Компилятору, написанному на своём же языке, для запуска нужна более старая копия самого себя. Эта копия и есть начальный компилятор, `bootstrap/seed/onion-seed.jar`. `./build.on test-bootstrap` проверяет, что новый компилятор воспроизводит собственные файлы классов байт в байт.

<!-- en: 83ffe8871c -->
## Что дальше

- [Спецификация языка](specification.md) - Подробности о языке
- [Сборка из исходников](../contributing/building.md) - Как собрать компилятор
- [Руководство разработчика](../contributing/development.md) - Как изменить компилятор
