<!-- en: 3e830ef17f -->
# Руководство разработчика

Как изменить компилятор, библиотеку или документацию и как проверить изменение.

<!-- en: c6144136c5 -->
## Начало работы

<!-- en: 7d19e7915b -->
### Что понадобится

- JDK 17 или новее
- Git
- Текстовый редактор. Расширение VS Code из `vscode-onion/` подсвечивает файлы `.on`

<!-- en: f915ecbf92 -->
### Клонирование репозитория

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

<!-- en: a8f178ac89 -->
### Сборка проекта

```bash
./build.on build
```

Команда скачивает зависимости и собирает компилятор в `target/standalone/dist`. В Windows выполните `java -jar bootstrap/seed/onion-seed.jar build.on build`. Все задачи перечислены на странице [Сборка из исходников](building.md).

<!-- en: 0beceb94d8 -->
## Структура проекта

```
onion/
├── build.on                 # The build, an Onion script
├── bootstrap/seed/          # The compiler that starts the build
├── src/
│   ├── main/
│   │   ├── onion/           # Trees, scanner, standard library and other early sources
│   │   └── onion-late/      # Compiler phases, CLI entry points and other late sources
│   └── test/
│       ├── onion/
│       │   ├── src/         # Shared test helpers
│       │   └── tests/       # Test suites, *_test.on
│       └── run/             # Programs the tests use
├── batteries/               # Optional libraries
├── tools/site/              # The documentation site generator
├── run/                     # Example Onion programs
└── docs/                    # Documentation
```

<!-- en: e6944ed08e -->
## Порядок работы

<!-- en: 36218d9ec0 -->
### 1. Создайте ветку

```bash
git checkout -b feature/my-new-feature
```

<!-- en: 4b9ec5e013 -->
### 2. Внесите изменения

Пишите изменения компилятора и тесты на Onion. Добавьте тест, который без вашего изменения не проходит.

<!-- en: febd6eea24 -->
### 3. Выполните сборку

```bash
./build.on build
```

<!-- en: 12e523e77c -->
### 4. Запустите тесты

Во время работы [запускайте затронутые наборы](building.md#one-suite). Перед открытием PR запустите всё:

```bash
./build.on test
```

<!-- en: 7077923d57 -->
### 5. Проверьте вручную

```bash
# Run a script
target/standalone/dist/bin/onion run/Hello.on

# Or compile it to class files
target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 6f791bd859 -->
### 6. Соблюдайте стиль

Следуйте окружающему коду: отступ в 2 пробела, строки не длиннее 120 символов.

<!-- en: 4a5fb4daa1 -->
### 7. Зафиксируйте изменения

```bash
git add .
git commit -m "fix(server): answer HEAD for a file"
```

<!-- en: ccaa147498 -->
### 8. Отправьте ветку и создайте PR

```bash
git push origin feature/my-new-feature
```

Затем создайте Pull Request на GitHub.

<!-- en: 93e0241dcd -->
## Частые задачи

<!-- en: 567ef6380b -->
### Изменение парсера

Измените файл с нужным правилом в `src/main/onion-late/onion/compiler/parser/`. Затем выполните сборку и запустите `FastPathParserParity_test.on` и `ErrorRecoveryParity_test.on`.

<!-- en: e15621b8b6 -->
### Добавление возможности языка

1. Измените в `parser/` файл с нужным правилом.
2. Измените `AST.on` и, если нужно, `TypedAST.on`.
3. Измените проверку типов в `Typing.on` и `typing/`.
4. Измените генерацию байт-кода в `backend/BytecodeGenerationPhase.on` и `backend/asm/`.
5. Добавьте тесты и выполните `./build.on test-bootstrap`.

Прежде чем использовать новый синтаксис в самом компиляторе, соберите компилятор, который его поддерживает, и обновите начальный компилятор командой `./build.on update-seed`.

<!-- en: 6a46ef35d0 -->
### Добавление теста

Создайте `src/test/onion/tests/MyFeature_test.on`. Сборка запускает все файлы `*_test.on` из этого каталога.

```onion
import { regression.ShellSuite }

class MyFeatureSpec extends ShellSuite {
public:
  def this {
    test("returns the result of main") {
      val source = """
class Answer {
public:
  static def main(args: String[]): Int = 42
}
"""
      assertSuccess(42, runScript(source, "Answer.on"))
    }

    test("rejects a String where an Int is expected") {
      val codes = errorCodes("val x: Int = \"hello\"", "Wrong.on", 10)
      assert(codes.contains("E0000"), codes.toString())
    }
  }
}

new MyFeatureSpec().run()
```

Соберите компилятор, затем запустите тест:

```bash
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/MyFeature_test.on
```

<!-- en: 9169eb11fc -->
### Отладка компилятора

Посмотрите, что выдала фаза:

| Команда | Что показывает |
|---|---|
| `onionc --dump-ast file.on` | Дерево после разбора |
| `onionc --dump-typed-ast file.on` | Краткий вид дерева после проверки типов |
| `onionc --profile-compile file.on` | Время каждой фазы |
| `javap -c -p Name.class` | Байт-код |

Ошибка с кодом `I0000` — это ошибка в самом компиляторе. В её сообщении названа фаза, на которой произошёл сбой.

Можно подключить и отладчик JVM. Эта команда ждёт его на порту 5005:

```bash
ONION_JAVA_OPTS=-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005 \
  target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 1079f1f0d1 -->
## Организация кода

Страница [Архитектура компилятора](../reference/compiler-architecture.md) разбирает фазы одну за другой и называет файлы каждой из них.

<!-- en: 966372983f -->
## Стратегия тестирования

Тесты — это классы Onion на основе `onion.test.FunSuite`. Её расширяют вспомогательные классы из `src/test/onion/src`:

| Что расширять | Что проверяется |
|---|---|
| `ShellSuite` | Что программа возвращает (`runScript`) или печатает (`captureScript`) |
| `CompilerSuite` | Диагностика: `errorCodes`, `errorMessages`, `errors` |
| `HintSuite` | Подсказка в английских и японских сообщениях |
| `CliSuite` | Инструмент командной строки |
| `CorpusSuite` | Файлы этого репозитория, например `run/` и `docs/` |

Сообщения об ошибках зависят от локали, и CI запускает тесты на английском и на японском. Проверяйте коды ошибок, такие как `E0000`, а не текст сообщения.

При полном запуске компилируются также примеры программ и примеры из документации.

<!-- en: 060d66a4f3 -->
## Документация

<!-- en: db6d50f783 -->
### Документация в коде

Снабжайте открытые API Onion документирующими комментариями.

```onion
/** Return generated classes or diagnostics for the given files. */
def compile(fileNames: String[]): CompilationOutcome = compileDetailed(fileNames).toOutcome()
```

<!-- en: 0c598335f6 -->
### Документация для пользователей

Меняйте страницу в `docs/` и японскую страницу в `docs/ja/` в одном PR. Приводите пример кода там, где он помогает; тесты его компилируют.

<!-- en: 966f6ea5e7 -->
### Переводы

Правьте английскую и японскую страницы, а остальные языки не трогайте. Они следуют за английским раздел за разделом:

- В каждом переведённом разделе указан английский текст, с которого он переведён: `<!-- en: 0123456789 -->`.
- Когда английский раздел меняется, сайт показывает на его месте новый английский текст.
- Поэтому перевод никогда не бывает устаревшим и никогда не задерживает ваш PR.

Один раз скомпилируйте инструмент сайта, затем используйте его команду `translate`:

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
alias site='java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main'
site translate                                # what is left to translate, by language
site translate es                             # put the new English text into the Spanish pages
site translate es guide/shapes.md             # start a new page
site build                                    # check and write the site
```

1. `translate` помечает каждый раздел, который нужно перевести, словом `todo`: `<!-- en: 0123456789 todo -->`.
2. Переведите текст под пометкой, затем удалите слово `todo`. Остальную часть пометки сохраните.
3. Код, ссылки и уровни заголовков оставляйте как есть. Комментарии в коде можно переводить. О любом другом отличии сообщит `site build`.

**Для нового языка** нужны три вещи: его код в `translations` в `docs/site.json`, файл `docs/<code>/language.json` с его названием, словами меню и заголовками страниц и файл `docs/<code>/index.md`.

<!-- en: 5eba3c031f -->
## Коммиты и Pull Request

В [CONTRIBUTING.md](https://github.com/onion-lang/onion/blob/main/CONTRIBUTING.md) сказано, как называть коммит, что нужно для Pull Request и что с ним происходит дальше. О проблеме безопасности сообщайте так, как описано в [SECURITY.md](https://github.com/onion-lang/onion/blob/main/SECURITY.md), и никогда не через issue.

<!-- en: fe87a5f758 -->
## Выпуск версии

Шаги перечислены в [RELEASING.md](../RELEASING.md).

<!-- en: 28b031ee7a -->
## Что дальше

- [Сборка из исходников](building.md) - Подробные указания по сборке
- [Архитектура компилятора](../reference/compiler-architecture.md) - Внутреннее устройство компилятора
- [Спецификация языка](../reference/specification.md) - Подробности о языке
