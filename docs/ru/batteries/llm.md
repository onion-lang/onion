<!-- en: 8520e57242 -->
# Батарейка LLM (`onion-llm`)

`onion-llm` — первая *батарейка* Onion: необязательная библиотека, которая публикуется отдельным артефактом Maven рядом с `onion.jar`, а не внутри него. Она обращается к Claude через Messages API от Anthropic и читает ответ как типизированную запись с помощью того же `Shape`, который уже читает ваши файлы JSON:

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
import { onion.llm.Llm; onion.llm.LlmError }

record Action(owner: String, task: String) { shape doc = json }
record Summary(title: String, actions: List[Action], risk: Int?) { shape doc = json }

val claude = Llm::claude().effort("low").system("You summarize meetings.")
val r: Result[Summary, LlmError] = claude.ask(Summary::doc(), "Summarize: " + notes)
r match {
  case ok: Result.Ok => println(ok.value().title())
  case err: Result.Err =>
    err.error() match {
      case e: LlmError.Refusal => println("declined: " + e.category())
      case e: LlmError.Invalid => foreach d: Defect in e.defects() { println(d.describe()) }
      case e: LlmError.Truncated => println("output cut at max_tokens")
      case e: LlmError.Api => println("api " + e.status() + ": " + e.message())
      case e: LlmError.Transport => println("network: " + e.message())
    }
}

val t: Result[String, LlmError] = claude.text("Say hi in Japanese")
```

Запись — единственное описание ответа. `Summary::doc().jsonSchema()` отправляется как формат структурированного вывода, поэтому модель ограничена этой формой. `Summary::doc().parse(...)` читает ответ, поэтому всё, что всё-таки не подошло, возвращается в виде дефектов с путями вроде `actions[1].owner`, а не в виде исключения.

<!-- en: 7f2ba5e6dd -->
## Установка

Выпуски публикуются в Maven Central как `org.onion-lang:onion-llm`, с тем же номером версии, что и сам Onion. Скрипту нужна только строка `//> using dep` (см. [запуск скриптов](../tools/script-runner.md)):

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
```

Проект указывает её в `onion.toml`:

```toml
[dependencies]
"org.onion-lang:onion-llm" = "<version>"
```

| | |
|---|---|
| Координаты | `org.onion-lang:onion-llm:<version>` |
| Пакет | `onion.llm` (`Llm`, `Claude`, `LlmError`) |
| Зависит от | `com.anthropic:anthropic-java` 2.68.0 (официальный Java SDK) |
| Среда выполнения Onion | `org.onion-lang:onion`, `provided`: скрипты и так выполняются с `onion.jar`, поэтому батарейка не приносит вторую копию |

Среда выполнения Onion намеренно указана как `provided`. `//> using dep` и `[dependencies]` помещают в classpath все транзитивные зависимости, поэтому обычная зависимость загрузила бы второй компилятор (с его ASM, JLine и LSP4J), возможно другой версии, рядом с тем, который выполняет скрипт. Программа на Java или Kotlin, которая использует батарейку напрямую, сама объявляет `org.onion-lang:onion` той же версии.

<!-- en: 7ed3376294 -->
### Ещё не выпущенная сборка

Чтобы попробовать ещё не выпущенную батарейку, соберите репозиторий Maven из рабочей копии Onion:

```bash
./build.on maven --version 0.135.0-local
```

При этом выполняются и тесты батарейки. Репозиторий находится в рабочей копии, в `target/standalone/maven`, и содержит только указанную вами версию.

Затем укажите этот репозиторий рядом с зависимостью в виде абсолютного URL `file:`. В скрипте используйте `//> using repository`, а в `onion.toml` — `[[repositories]]`:

```onion
//> using dep "org.onion-lang:onion-llm:0.135.0-local"
//> using repository "file:///home/you/onion/target/standalone/maven"
```

```toml
[dependencies]
"org.onion-lang:onion-llm" = "0.135.0-local"

[[repositories]]
url = "file:///home/you/onion/target/standalone/maven"
```

В Windows URL выглядит так: `file:///C:/Users/you/onion/target/standalone/maven`.

Сам `onion.jar` не меняется: батарейка и SDK попадают в classpath только тех скриптов и проектов, которые их запросили.

<!-- en: 3ce6432584 -->
## API

`Llm::claude()` возвращает `Claude` — неизменяемое описание клиента. Каждый шаг построителя возвращает новый `Claude` и оставляет прежний как был, поэтому базовый клиент можно использовать совместно и уточнять. Построение не имеет эффектов; API вызывают только `ask` и `text`.

| Метод | Значение |
|---|---|
| `Llm::claude()` | Значения по умолчанию, указанные ниже |
| `Llm::claude(model)` | Значения по умолчанию с другой моделью |
| `.model(id)` | Идентификатор модели, например `"claude-sonnet-5-5"` |
| `.effort(level)` | `output_config.effort`: `"low"`, `"medium"`, `"high"`, `"xhigh"`, `"max"` |
| `.maxTokens(n)` | `max_tokens`, предел размера вывода |
| `.system(text)` | Системный промпт (`null` убирает его) |
| `.fallbacks(on)` | Запасная модель на сервере при отказе, по умолчанию включена |
| `.baseUrl(url)` | Отправлять запросы в другое место: на шлюз, прокси или локальный сервер-заглушку в тестах |
| `.apiKey(key)` | Использовать этот ключ, а не искать его в окружении |
| `.ask(shape, prompt)` | `Result[T, LlmError]`: ответ, прочитанный через shape `json` |
| `.text(prompt)` | `Result[String, LlmError]`: ответ свободным текстом |

Шаг построителя с неверным значением (`effort("extreme")`, `maxTokens(0)`, относительный `baseUrl`) бросает `IllegalArgumentException` там, где он написан. Так же поступает `ask`, если у shape нет JSON Schema: она есть только у shape вида `shape name = json` (`Shape.hasJsonSchema()`), а передать shape регулярного выражения или config — это ошибка программиста, о которой не следует узнавать из ответа. Построитель `Http::request` следует тем же правилам.

<!-- en: bd992bc019 -->
### Значения по умолчанию

| Настройка | По умолчанию | Как изменить |
|---|---|---|
| Модель | `claude-opus-5-5` | `.model(...)` |
| Усилие (effort) | `"medium"` | `.effort(...)` |
| `max_tokens` | 16000 | `.maxTokens(...)` |
| Запасная модель при отказе | **включена**: `fallbacks: "default"` с бета-заголовком `server-side-fallback-2026-07-01` | `.fallbacks(false)` |
| Учётные данные | `ANTHROPIC_API_KEY` или профиль `ant auth login` | `.apiKey(...)` |
| Повторы | как в SDK: 2 повтора с растущими паузами при 429, 5xx и сбоях соединения | — |

Запасная модель при отказе включена по умолчанию. Когда классификатор безопасности отклоняет запрос, API повторяет его на сервере с запасной моделью, которую Anthropic рекомендует для этой категории, вместо того чтобы вернуть отказ вам. `LlmError.Refusal` вы увидите, только если отказали все модели в цепочке. `.fallbacks(false)` не отправляет ни поле `fallbacks`, ни бета-заголовок, поэтому отклонённый запрос сразу возвращается как отказ.

Батарейка никогда не отправляет параметр `thinking`. Claude Opus 5.5 размышляет всегда и отвечает кодом 400 и на `thinking: {type: "disabled"}`, и на бюджет токенов. Управлять нужно через effort: чем меньше усилие, тем меньше размышлений. Запросы не используют потоковую передачу.

Учётные данные ищутся так же, как в `fromEnv()` из SDK: `ANTHROPIC_API_KEY` (или `ANTHROPIC_AUTH_TOKEN`), иначе профиль `ant auth login`. `ANTHROPIC_BASE_URL` учитывается, но `.baseUrl(...)` важнее. Если учётных данных нет совсем, запрос всё равно отправляется без аутентификации и возвращается как `LlmError.Api` 401 `authentication_error`.

<!-- en: f4a5c69ac9 -->
### Как читается ответ

Каждый вызов проверяет ответ в определённом порядке:

1. `stop_reason: "refusal"` становится `LlmError.Refusal` с категорией и объяснением из `stop_details`, если API их прислал. Отказ приходит с кодом HTTP 200, поэтому он проверяется до чтения содержимого.
2. `stop_reason: "max_tokens"` (или `"model_context_window_exceeded"`) становится `LlmError.Truncated`, где сохраняется частичный текст.
3. В остальных случаях ответ — это текст текстовых блоков; блоки размышлений пропускаются. `text` возвращает его. `ask` читает его через `shape.parse`, а `Outcome.Bad` становится `LlmError.Invalid` со всеми дефектами и исходным текстом.

<!-- en: 411b743897 -->
## Ошибки

`LlmError` — запечатанный интерфейс с пятью вложенными записями. В образце вложенный тип пишется через точку, а `match` по запечатанному типу проверяется на полноту. Поэтому `match` в начале этой страницы не нуждается в `case _`, а пропущенный случай — это ошибка компиляции (E0042).

| Случай | Компоненты | Когда |
|---|---|---|
| `LlmError.Transport` | `message()`, `cause()` | Нет ответа HTTP: соединение не удалось или прервалось, ответ не удалось прочитать либо не удалось получить учётные данные из настроенного источника |
| `LlmError.Api` | `status()`, `errorType()`, `message()`, `retryable()` | API ответил кодом ошибки. `errorType()` — тип ошибки API (`"invalid_request_error"`, `"rate_limit_error"`, `"overloaded_error"`, ...). `retryable()` равно true для 429 и 5xx; SDK уже повторил такие запросы |
| `LlmError.Refusal` | `category()`, `explanation()` | `stop_reason: "refusal"`. Оба компонента могут быть null |
| `LlmError.Truncated` | `stopReason()`, `partialText()` | Вывод достиг `max_tokens`: увеличьте `.maxTokens(...)` |
| `LlmError.Invalid` | `defects()`, `rawText()` | Ответ не читается через shape |

У каждого случая есть также `describe()` — его описание в одну строку.

Тип ошибки API — это `errorType()`, а не `type()`: `type` — зарезервированное слово в Onion, поэтому `e.type()` не разбирается.

Ошибки — это значения: `ask` и `text` возвращают их в `Err` и никогда не бросают. Исключения составляют описанные выше ошибки программиста (`IllegalArgumentException`) и прерванный поток.

<!-- en: 90ba1f8fa3 -->
## Эффекты и `--plan`

В jar батарейки есть таблица эффектов, `META-INF/onion/effect-table.txt`:

```
onion.llm.Llm#*=pure
onion.llm.Claude#*=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Claude#text=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.LlmError#*=pure
```

Построение клиента — `pure`. `ask` и `text` — это `net` (к `api.anthropic.com`) и `env` (они читают `ANTHROPIC_API_KEY`). Значения ошибок — `pure`.

Компилятор читает эту таблицу из jar в classpath (см. [справочник по эффектам](../reference/effects.md)). Поэтому `tool`, который вызывает Claude, объявляет настоящие эффекты, а пропущенный `net` или `env` — это ошибка (E0077):

```onion
tool summarize(notes: String, out: String): Int
  requires { read(notes), write(out), net, env, console } {
  Llm::claude().ask(Summary::doc(), Files::readText(notes)) match {
    case Result.Ok(s) => Files::writeText(out, s.title()); return 0
    case Result.Err(e) => println(e.describe()); return 1
  }
}
```

`--plan` показывает, что затронул бы этот tool, не вызывая API:

```
$ onion summarize.on --plan notes.txt summary.txt
plan: `summarize` would
  read    derived from notes = notes.txt
  write   derived from out = summary.txt
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
```

<!-- en: 43b81c73e9 -->
## Тестирование без ключа API

Направьте клиент на локальный сервер, который отвечает как Messages API. Для этого и существуют `baseUrl` и `apiKey`. Тест, который никогда не должен выходить в сеть, может запустить `onion.Server`, отдать заготовленный ответ и затем остановить сервер:

```onion
import { onion.llm.Llm; onion.llm.Claude; onion.llm.LlmError }

def summarizeAgainst(fixture: String): Result[Summary, LlmError] {
  val body = Files::readText("tests/fixtures/" + fixture)
  val server = Server::start("127.0.0.1", 0).handleAll { req ->
    Server::status(200, body).withHeader("Content-Type", "application/json")
  }
  try {
    val claude: Claude = Llm::claude().baseUrl("http://127.0.0.1:" + server.port()).apiKey("test-key")
    return claude.ask(Summary::doc(), "notes")
  } finally {
    server.stop()
  }
}
```

Заготовленный ответ имеет форму Messages API: `content` с блоком размышлений и следующим за ним текстовым блоком, а также `stop_reason`. При отказе `content` пуст, `stop_reason` равен `"refusal"`, а `stop_details` содержит `category` и `explanation`.

<!-- en: 9bbc546767 -->
## Сборка батарейки

Батарейка находится в `batteries/llm`. Она никогда не входит в `onion.jar`. Одна задача собирает и тестирует её:

```bash
./build.on test-llm   # writes target/standalone/onion-llm.jar
```

Тесты никогда не выходят в сеть. Они направляют клиент на локальный `com.sun.net.httpserver.HttpServer`, который возвращает заготовленный JSON в формате Messages API и записывает каждый запрос. Поэтому они могут проверить, что было отправлено: модель, `output_config.effort`, JSON Schema этого shape в `output_config.format`, `fallbacks: "default"` и бета-заголовок.
