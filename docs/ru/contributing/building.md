<!-- en: 5688e59e83 -->
# Сборка из исходников

Вам нужны Git и JDK версии 17 или новее. Больше ничего устанавливать не нужно.

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
./build.on build
target/standalone/dist/bin/onion run/Hello.on
```

Сборка — это `build.on`, скрипт на Onion. Его запускает начальный компилятор, который хранится в репозитории: `bootstrap/seed/onion-seed.jar`.

В Windows запускайте её через Java:

```powershell
java -jar bootstrap/seed/onion-seed.jar build.on build
target\standalone\dist\bin\onion.bat run\Hello.on
```

<!-- en: bd7e1c7cac -->
## Задачи

Выполняйте `./build.on <task>` из корня репозитория.

| Задача | Что делает | Результат в `target/standalone/` |
|---|---|---|
| `build` | Собирает компилятор, библиотеку и инструменты | `dist/onion.jar`, `dist/lib/`, `dist/bin/` |
| `test` | Запускает `test-onion`, `test-llm` и `test-scripts` | `onion-tests.xml`, `llm-tests.xml` |
| `test-onion` | Проверяет компилятор, библиотеку и инструменты | `onion-tests.xml` |
| `test-bootstrap` | Проверяет только, что компилятор воспроизводит сам себя байт в байт. Входит в `test-onion` |  |
| `test-llm` | Собирает и проверяет [батарейку LLM](../batteries/llm.md) | `onion-llm.jar`, `llm-tests.xml` |
| `test-scripts` | Проверяет скрипты самого репозитория и собирает этот сайт |  |
| `assembly` | Упаковывает компилятор и его зависимости в один JAR | `onion-assembly.jar` |
| `dist` | Упаковывает дистрибутив | `onion-dist.zip` |
| `maven` | Готовит файлы, которые релиз публикует в Maven Central | `maven/` |
| `release` | Запускает вместе `test`, `assembly` и `dist` | всё перечисленное выше, кроме `maven/` |
| `update-seed` | Заменяет начальный компилятор только что собранным | `bootstrap/seed/onion-seed.jar` |

Сборка занимает около 15 секунд. Полный набор тестов на 4 ядрах занимает около 8 минут.

| Параметр | Значение |
|---|---|
| `--language en` или `--language ja` | Локаль, в которой выполняются тесты. По умолчанию — локаль машины |
| `--offline` | Завершиться с ошибкой, а не скачивать недостающую зависимость |
| `--with-maven` | Вместе с `test` делает и то, что делает `maven` |
| `--version X.Y.Z` | Версия, которую записывает `maven`; по умолчанию `0.0.0-local` |

Первая сборка скачивает зависимости из Maven Central. `project/dependencies.lock` закрепляет каждую из них контрольной суммой.

Каждая сборка начинается с исходников, поэтому очищать нечего. Удалите `target`, чтобы убрать все результаты вместе со скачанными зависимостями.

<!-- en: c7fed0a915 -->
## Как устроена сборка

1. Начальный компилятор компилирует `src/main/onion`.
2. Начальный компилятор компилирует `src/main/onion-late`, опираясь на эти классы.
3. Новый компилятор заново компилирует оба дерева. В результат входят только эти классы.

В обоих деревьях Onion можно использовать только тот синтаксис, который понимает начальный компилятор. Порядок объясняет [`src/main/onion/README.md`](https://github.com/onion-lang/onion/blob/main/src/main/onion/README.md).

<!-- en: df42b71eff -->
## Использование результата

`target/standalone/dist` — это полная готовая установка:

```bash
export PATH="$PWD/target/standalone/dist/bin:$PATH"
onion run/Hello.on           # run a script
onionc -d /tmp run/Hello.on  # compile to class files
onion repl                   # start the REPL
```

`onion-assembly.jar` работает сам по себе. `java -jar` запускает компилятор `onionc`. Чтобы выполнить скрипт, укажите точку входа:

```bash
./build.on assembly
java -jar target/standalone/onion-assembly.jar -d /tmp run/Hello.on
java -cp target/standalone/onion-assembly.jar onion.tools.OnionCli run/Hello.on
```

<!-- en: fc4b6fa5ef -->
## Запуск одного набора тестов {#one-suite}

Сначала выполните сборку. Затем один раз скомпилируйте общие вспомогательные классы и запускайте любой файл тестов как скрипт:

```bash
./build.on build
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/HelloWorld_test.on
```

- Запускайте его из `src/test/onion`: отсюда тесты находят репозиторий.
- После изменения компилятора снова выполните `./build.on build` из корня.
- Для японской локали задайте `ONION_JAVA_OPTS=-Duser.language=ja`.
- Для `Db_test.on` нужен ещё драйвер базы данных H2. Укажите в `CLASSPATH` файл `h2-*.jar` из `target/standalone/dependencies`, который скачивает `./build.on test-onion`.

<!-- en: 6e1d173384 -->
## Измерение производительности

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner
```

Отчёт записывается в `target/readiness/benchmark-v3.json`. Чтобы быстро проверить, что измерение работает, возьмите наименьшие настройки:

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner --warmups 0 --iterations 1
```

Измеряется:

- компиляция `run/Hello.on`, `run/TodoManager.on` и `run/StatsApp.on` в прогретой JVM;
- новый процесс `onion run/Hello.on` вместе с запуском и остановкой JVM;
- ввод в один сеанс REPL, который всё время растёт;
- совместная компиляция 20 файлов из `benchmarks/fixtures/automation-project/`.

Каждое измерение повторяется 25 раз с ограничением в 30 секунд. Для нового процесса выполняется 3 прогрева, для остальных — 8; `--warmups N` меняет все сразу. В отчёте остаются исходные времена, медиана и p95, а также настройки и машина, на которой проводилось измерение.

Эти пределы — первый практический рубеж:

| Измерение | Медиана | p95 |
|---|---:|---:|
| Новый процесс `onion Hello.on` | 1.5 s | 2.5 s |
| Компиляция `Hello.on` после прогрева | 150 ms | 300 ms |
| Компиляция `StatsApp.on` после прогрева | 750 ms | 1.2 s |
| Следующий ввод в REPL | 100 ms | 250 ms |
| Проект из 20 файлов, около 2000 строк | 2.0 s | 3.0 s |

Они обязательны только на эталонной машине: Ubuntu 24.04 x86-64, Eclipse Adoptium Temurin JDK 21, два процессора, 4 ГиБ памяти, куча не больше 2 ГиБ и G1. Там результат выше предела считается провалом. На других машинах в отчёте стоит `informational`.

Чтобы увидеть, на что уходит время одной компиляции, используйте `--profile-compile`:

```bash
target/standalone/dist/bin/onionc -d /tmp --profile-compile run/Hello.on
```

А `benchmarks/runtime/Idioms.on` измеряет сгенерированный код. Он сравнивает естественную запись с циклом, написанным вручную; отношение, близкое к 1, означает, что естественная запись ничего не стоит:

```bash
target/standalone/dist/bin/onion benchmarks/runtime/Idioms.on
```

У веб-сервера есть свои скрипты: для сравнения скорости с nginx и для многочасовой нагрузки. См. [benchmarks/server](https://github.com/onion-lang/onion/blob/main/benchmarks/server/README.md).

[benchmarks/languages](https://github.com/onion-lang/onion/blob/main/benchmarks/languages/README.md) сравнивает небольшие программы с такими же на Go и Rust.

<!-- en: b0d46fb087 -->
## Устранение неполадок

| Сообщение | Что делать |
|---|---|
| `run this from the root of the checkout` | Перейдите командой `cd` в каталог, где лежит `build.on` |
| `Missing offline dependency` | Запустите один раз без `--offline` |
| `HTTP 429 fetching ...` | Maven Central ограничивает ваш адрес; попробуйте позже |
| `Unexpected contents: ...` | Удалите указанный файл и выполните сборку снова |
| `UnsupportedClassVersionError` | `java -version` показывает JDK старше 17; в macOS выполните `export JAVA_HOME=$(/usr/libexec/java_home -v 17)` |

<!-- en: ec0a5212cc -->
## Что дальше

- [Руководство разработчика](development.md) - Как внести вклад в Onion
- [Архитектура компилятора](../reference/compiler-architecture.md) - Внутреннее устройство
- [Тестирование](development.md#testing-strategy) - Как писать тесты
