<!-- en: 4e04d60125 -->
# CLI для проектов

Команда `onion` создаёт, собирает, запускает, тестирует и публикует проекты. Проект — это каталог с `onion.toml`, исходными файлами в `src/` и тестами в `tests/`. Больше настраивать ничего не нужно.

Одному файлу проект не нужен: `onion file.on` [запускает его](script-runner.md).

<!-- en: 3513672f8c -->
## Быстрый старт

```bash
onion new hello
cd hello
onion run
onion test
```

`onion new hello` создаёт:

```text
hello/
├── onion.toml
├── src/
│   └── main.on
└── tests/
    └── main_test.on
```

Всё созданное при сборке лежит в `hello/target/`, который удаляет `onion clean`. Репозиторий Git не создаётся, а существующий путь никогда не перезаписывается.

Созданный манифест:

```toml
[package]
name = "hello"
version = "0.1.0"
```

Созданная программа:

```onion
def main(): void {
  println("Hello, hello!")
}
```

Созданный тест:

```onion
import { onion.test.FunSuite }

class MainSuite extends FunSuite {
public:
  def this {
    test("addition") {
      assertEquals(2 + 2, 4)
    }
  }
}

new MainSuite().run()
```

<!-- en: a7ddca3b26 -->
## Команды

```text
onion help [<command>]
onion new [--web] <name>
onion init [--web] [<name>]
onion build [--verbose]
onion run [--verbose] [-- <arguments...>]
onion test [--verbose] [--coverage] [--report-xml <path>] [<name>...]
onion check [--format text|json|github] [--deny-warnings] [<path>...]
onion debug [--at <place>] [--trace <function>] [...] <source.on> | run | test
onion explain <code>
onion mcp [--read-only]
onion search [<word>...]
onion add [--test] <group:artifact[:version]>
onion add --path <dir>
onion add --git <url> [--tag <tag> | --rev <commit>]
onion remove <name>...
onion outdated
onion update [--major] [<name>...]
onion generate migration <Name> [<column>:<type>...]
onion generate seeds
onion db:migrate [--to <version>] [--no-dump] [--database <url>]
onion db:rollback [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:redo [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:status [--database <url>]
onion db:schema:load [--database <url>]
onion db:schema:dump [--database <url>]
onion db:seed [--database <url>]
onion db:setup [--database <url>]
onion package [--native] [-o <file>]
onion publish [--dry-run | --release]
onion clean
onion doc [-d <dir>] [<source.on>...]
onion fmt [--check] [<path>...]
onion migrate [--check] [-classpath <path>] <path>...
```

<!-- en: 2653884428 -->
### `onion help`

`onion help` перечисляет все команды, по строке на каждую. `onion help <command>` или `onion <command> --help` показывает, как её писать и что значат её параметры:

```text
$ onion help package
Write one jar that runs with java -jar, or one native program.

Usage:
  onion package [--native] [-o <file>]

Options:
  --native             Write a program that needs no Java and starts in milliseconds (needs GraalVM)
  -o <file>            Where to write it
```

На команду с опечаткой выдаётся подсказка, а код завершения — `2`:

```text
$ onion buidl
error: `buidl` is neither an onion command nor a file.
Did you mean `onion build`?
`onion help` lists the commands.
```

Всё после `--` принадлежит программе: `onion run -- --help` показывает справку самой программы.

<!-- en: 1f5f4633be -->
### `onion init`

Делает текущий каталог проектом:

```text
$ cd notes
$ onion init
Created /home/me/notes/src/main.on
Created /home/me/notes/tests/main_test.on
Created /home/me/notes/onion.toml
```

- **Имя** берётся от каталога, прочие символы превращаются в `-`. `onion init <name>` задаёт его.
- **Существующее не меняется.** `src/main.on` записывается, только если в `src/` нет файлов `.on`, а `tests/main_test.on` — только если в `tests/` нет тестов.
- **Файлы `.on` вне `src/`** перечисляются, но не перемещаются. Переместите те, что относятся к проекту.

<!-- en: 787cf7ca44 -->
### `onion new --web`

Создаёт вместо этого веб-приложение: типизированный JSON API, страницу, которая им пользуется, и тест. См. [Веб-приложения](../guide/web-apps.md).

- `onion init --web` создаёт его в текущем каталоге.
- Команда отказывается работать и ничего не пишет, если есть `src/`, `tests/` или `web/`.

<!-- en: 9b0bc14b4d -->
### Когда `onion run` завершается ошибкой

Для исключения, которое никто не перехватил, выводятся файл, строка и вызовы, которые к нему привели. Код завершения — `1`:

```text
$ onion run
src/ink.on:2: error: IllegalArgumentException: negative count: ink
  2 |   if n < 0 { throw new IllegalArgumentException("negative count: " + name) }
  called from src/main.on:2 (main)
  (onion run --verbose shows the full JVM trace)
```

`--verbose` добавляет трассировку стека Java.

<!-- en: 60fca02759 -->
### `onion test <name>...`

Запускает только тесты, в имени которых есть один из заданных текстов:

```text
$ onion test "adds two"
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
```

- **Поиск идёт** по имени, которое печатает `onion test`: `<file> / <suite> / <test>`. Регистр букв важен.
- **Путь к файлу** запускает весь файл: `onion test math_test`.
- **Файлы без набора тестов** запускаются, только если подходит их путь.
- **Отсутствие совпадений — ошибка** с кодом завершения `1`, поэтому имя с опечаткой не выглядит успехом.
- Все файлы тестов по-прежнему компилируются. О том, который не компилируется, лишь сообщается, если его путь не подходит.
- Файл, объявляющий набор, запускается, чтобы найти его тесты, поэтому выполняется и его собственный код верхнего уровня.

<!-- en: 3e48279e8b -->
### `onion test --report-xml`

Записывает результаты в формате JUnit XML, чтобы CI мог показать, какие тесты не прошли:

```bash
onion test --report-xml target/test-reports/junit.xml
```

Итог и код завершения не меняются. Если отчёт не удалось записать, это отдельная ошибка.

<!-- en: d5878a8ef2 -->
### `onion test --coverage`

Показывает, какие строки `src/` выполнили тесты:

```text
$ onion test --coverage
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
Line coverage: 83.3% (35 of 42 lines)
Wrote /home/me/calc/target/coverage/index.html and /home/me/calc/target/coverage/cobertura.xml
```

| Файл | Для кого |
|---|---|
| `target/coverage/index.html` | Для людей: доля каждого файла и его исходный код с отметками, какие строки выполнялись, а какие нет |
| `target/coverage/cobertura.xml` | Для CI: формат Cobertura, который читают GitLab, Jenkins, Azure DevOps и Codecov |

- **Считаются только строки с кодом.** Пустая строка, комментарий и закрывающая скобка не считаются.
- **Строка считается выполненной, если выполнялась любая часть её кода.** Однострочное `if a { b() } else { c() }` не говорит, какая ветвь выполнялась.
- **С именами тестов** отчёт охватывает только эти тесты. Каждый запуск заменяет отчёт.
- **Не измеряются** сами тесты, зависимости, инициализаторы полей и программы, которые тест запускает отдельным процессом.
- Код завершения по-прежнему говорит только о том, прошли ли тесты.

<!-- en: 44bb7890e0 -->
### `onion check`

Находит ошибки и предупреждения, ничего не запуская:

```text
$ onion check
src/main.on:3:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  3 | val x: Int = "s"
    |              ~~~
Checked 12 file(s): 1 error(s), 0 warning(s)
```

- **В проекте** проверяются все файлы в `src/` и `tests/`. `onion build` тесты не компилирует.
- **С путями** проверяются эти скрипты и каталоги. Файл проекта проверяется вместе со всем проектом, скрипт — сам по себе.
- **Ваш код не выполняется,** и в проект ничего не записывается. Предикаты контрактов, которые вычисляет сборка, тоже не вычисляются, поэтому `onion build` ещё может сообщить `E0113`. Исключение — другие проекты Onion, от которых этот зависит по пути или через git: они сначала собираются, как при обычной сборке.
- **Код завершения** равен `1`, если есть ошибка. С `--deny-warnings` он равен `1` и при предупреждении.
- **`--hook`** предназначен для агента-программиста после правки: [ИИ-агенты и Onion](ai-agents.md#checking-from-another-agent).

| `--format` | Для кого |
|---|---|
| `text` | Для людей. По умолчанию |
| `json` | Для программ: `diagnostics` содержит файл, позицию, важность, код и сообщение каждой записи |
| `github` | Для GitHub Actions, который показывает каждое сообщение на его строке в pull request |

<!-- en: bc6826affa -->
### `onion debug`

Запускает проект (`onion debug run`), его тесты (`onion debug test <name>`) или скрипт и сообщает значения переменных при исключениях, на строках и в функциях. См. [Отладка](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: 16ffc11f1b -->
### `onion explain`

Объясняет, что значит код ошибки или предупреждения, по документации установленной версии:

```text
$ onion explain E0066
`E0066` — Raw generic type not allowed

A generic type was used without type arguments. ...
```

Сеть не нужна. При японской локали текст на японском.

<!-- en: 600cb420d4 -->
### `onion mcp`

Запускает сервер Model Context Protocol, чтобы ИИ-агент мог проверять и выполнять код Onion и искать сведения. См. [ИИ-агенты и Onion](ai-agents.md).

<!-- en: 996cf12e09 -->
### `onion search`

Находит библиотеки Onion в открытом списке и печатает команду, которая добавляет каждую:

```text
$ onion search claude
onion-llm - Calls Claude and reads the answer back as a typed record
  https://github.com/onion-lang/onion
  onion add org.onion-lang:onion-llm
```

- **Каждое слово должно встретиться** в имени, описании или адресе. Регистр букв не важен. Без слов печатается весь список.
- **В списке только библиотеки Onion.** Библиотеки Java ищите на [central.sonatype.com](https://central.sonatype.com).
- **Чтобы добавить свою библиотеку**, откройте pull request, который дописывает несколько строк в [libraries.toml](https://github.com/onion-lang/onion/blob/main/libraries.toml). Она должна быть в Maven Central или в репозитории git с тегом версии. Попадание в список не означает, что код проверен.

<!-- en: 43cd83827d -->
### `onion add`

Добавляет зависимость в `onion.toml`:

```text
$ onion add com.google.code.gson:gson
Resolving com.google.code.gson:gson:2.15.0
Added "com.google.code.gson:gson" = "2.15.0"
$ onion add --path ../greeter
Added greeter = { path = "../greeter" }
```

- **Без версии** берётся самая новая, не считая предварительных, из репозиториев проекта, а затем из Maven Central. `group:artifact:version` задаёт версию.
- **Сначала проверка.** Библиотека, которую не удаётся разрешить, ничего не меняет.
- **Уже имеющаяся библиотека** получает новую версию на том же месте.
- **`--test`** добавляет её [только для тестов](#test-dependencies).
- **`--path <dir>`** добавляет [другой проект Onion](#another-project-by-path) под его собственным именем.
- **`--git <url>`** добавляет [проект Onion из репозитория git](#a-project-from-git) под его собственным именем. Берётся самый новый тег версии, например `v1.2.0`; `--tag` и `--rev` задают его явно.
- **Остальная часть файла не меняется**, включая комментарии.

`onion.lock` обновится при следующем `build`, `run` или `test`.

<!-- en: 3205442b29 -->
### `onion outdated`, `onion update`

`outdated` перечисляет зависимости, у которых есть версия новее. `update` берёт те, что не должны сломать ваш код:

```text
$ onion outdated
Library                    Now       Compatible  Newest
com.google.code.gson:gson  2.10.1    2.15.0      2.15.0
com.google.guava:guava     31.1-jre  -           33.8.0-jre
$ onion update
Changed com.google.code.gson:gson from 2.10.1 to 2.15.0
com.google.guava:guava 33.8.0-jre may break your code. To take it: onion update --major com.google.guava:guava
```

- **Совместимая (Compatible)** означает то же первое число: с 2.10 на 2.15. До 1.0 — те же первые два числа: с 0.4.1 на 0.4.9. Это лишь соглашение, и библиотека может его нарушить, поэтому запускайте тесты.
- **`--major`** берёт самую новую версию независимо от номера.
- **Имена** ограничивают обновление: `onion update gson`. Пишите `group:artifact`, если у двух библиотек одинаковое короткое имя.
- **Всё или ничего.** Если новые версии нельзя разрешить вместе, `onion.toml` остаётся прежним.
- **Зависимость git** переходит на более новый тег версии. Зависимости с `rev` и с `path` не трогаются.
- **Предварительные версии пропускаются**, если только вы уже не используете такую. Вариант сохраняется: `-jre` никогда не станет `-android`.

<!-- en: 2a9c845e1d -->
### `onion remove`

Убирает зависимости из `onion.toml`:

```text
$ onion remove gson
Removed "com.google.code.gson:gson" = "2.15.0"
```

<!-- en: 74f9f7421d -->
### `onion generate migration`, `onion db:`

Меняют таблицы базы данных шаг за шагом. Как ими пользоваться, показывает [руководство по базам данных](../guide/database.md#change-the-schema), а что можно написать в миграции — [справочник](../reference/stdlib.md#schema-migrations).

```text
$ onion generate migration AddEmailToUsers email:string:uniq
Created db/migrate/20261223093000_add_email_to_users.on
$ onion db:migrate --database jdbc:sqlite:app.db
```

- **Имя говорит, что писать.** `Create<Table>`, `Add<What>To<Table>` и `Remove<What>From<Table>` используют столбцы. Любое другое имя даёт пустой `change`.
- **Столбец** — это `<name>:<type>`. `!` после типа запрещает NULL. `:index` или `:uniq` в конце добавляет индекс. Типы: `string`, `text`, `integer`, `bigint`, `float`, `decimal`, `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` и `references`.
- **Имя файла** состоит из времени в UTC и имени класса. Сборка завершается ошибкой, если класс назван иначе.
- **База данных** задаётся через `--database <url>`, а иначе через `DATABASE_URL`. Оба принимают адрес JDBC, `postgres://user:password@host/name`, `mysql://...`, `mariadb://...` или `sqlite:<file>`. Её драйвер должен быть в `[dependencies]`.
- `db:migrate --to <version>` переходит вперёд или назад к версии. `--to 0` отменяет всё.
- `db:rollback` и `db:migrate:redo` принимают `--steps <n>`.
- **`db/schema.on`** записывается после каждой из этих трёх команд, если таблицы изменились. `--no-dump` его не трогает: это для сервера, где нет исходников. `db:schema:dump` записывает его в любой момент.
- `db:schema:load` создаёт таблицы из `db/schema.on` в пустой базе. `db:seed` выполняет `db/seeds.on`, который создаёт `onion generate seeds`. `db:setup` делает и то и другое.
- `--verbose` добавляет к ошибке трассировку стека Java.

<!-- en: 6ad80e04ef -->
### `onion package`

Записывает проект в один jar, который запускается с одной лишь Java версии 17 или новее. Onion там устанавливать не нужно:

```text
$ onion package
Packaged /home/me/hello/target/hello-0.1.0.jar
$ java -jar target/hello-0.1.0.jar
Hello, hello!
```

- **Файл** — `target/<name>-<version>.jar`. `-o <file.jar>` записывает его в другое место относительно текущего каталога.
- **В jar входят** классы проекта, его разрешённые зависимости и библиотека времени выполнения Onion. Компилятор не включается.
- **Он запускает то же, что и `onion run`**, поэтому у проекта должна быть ровно одна [точка входа](#entrypoint-convention). Аргументы идут прямо программе: `java -jar app.jar --help`.
- **Код завершения** равен `1`, если `main` возвращает ненулевое число или выбрасывает исключение. Для неперехваченного исключения печатается трассировка стека Java.
- **Одинаковые входные данные дают одинаковые байты.** Время и порядок записей фиксированы.

Jar-файлы зависимостей объединяются в этот один jar:

| Есть в нескольких jar | Что происходит |
|---|---|
| `META-INF/services/*` | Списки поставщиков объединяются |
| Любой другой файл | Берётся первый в порядке classpath |
| Подпись, манифест или `module-info.class` jar-файла | Не включается |

<!-- en: bfd8c085e9 -->
#### Нативная программа

`onion package --native` записывает один исполняемый файл, которому не нужна Java и который запускается за миллисекунды:

```text
$ onion package --native
Building hello with native-image. This takes a minute or two.
Packaged /home/me/hello/target/hello
$ ./target/hello
Hello, hello!
```

Нужен `native-image` из [GraalVM](https://www.graalvm.org/downloads/) для JDK 21 или новее. Onion ищет его в `GRAALVM_HOME`, затем в `JAVA_HOME`, затем в `PATH`.

|  | `onion package` | `onion package --native` |
|---|---|---|
| Где работает | В любой системе с Java 17 | В той системе и на том процессоре, где собрана |
| Запуск | Около 0,1 секунды или больше | Несколько миллисекунд |
| Долгие вычисления | Быстрее: JVM оптимизирует по ходу работы | Часто медленнее |
| Подходит для | Серверов, обработки данных | Инструментов командной строки, небольших контейнеров |

**Библиотека, которая ищет классы по имени, может дать сбой при выполнении.** Многие библиотеки содержат списки, нужные `native-image`. Если их нет, см. [его руководство](https://www.graalvm.org/latest/reference-manual/native-image/metadata/). Собственной библиотеке Onion, записям и JSON ничего не нужно.

<!-- en: f17562d822 -->
### `onion publish`

Помещает библиотеку в Maven Central, откуда её может добавить каждый командой `onion add group:name`. Чтобы поделиться без учётной записи, достаточно [репозитория git](#a-project-from-git).

**Один раз:**

1. Войдите на [central.sonatype.com](https://central.sonatype.com) и подтвердите пространство имён. Вход через GitHub даёт вам `io.github.<user>`.
2. Создайте токен пользователя на [central.sonatype.com/usertoken](https://central.sonatype.com/usertoken). Запишите две его половины в `CENTRAL_USERNAME` и `CENTRAL_PASSWORD`.
3. Создайте ключ GPG командой `gpg --gen-key` и отправьте его открытую часть на сервер ключей: `gpg --keyserver keyserver.ubuntu.com --send-keys <key id>`. `gpg` спрашивает парольную фразу; там, где он не может спросить, например в CI, задайте `PGP_PASSPHRASE`.
4. Опишите библиотеку в `onion.toml`. Обязательны все ключи:

```toml
[publish]
group = "io.github.someone"
description = "Greets people"
license = "MIT"                      # an SPDX name; "MIT OR Apache-2.0" for a choice
repository = "https://github.com/someone/greeter"
developer = "Some One"
```

**Для каждой версии:**

```text
$ onion publish --dry-run
Checked io.github.someone:greeter:1.0.0. Nothing was signed or uploaded:
  target/publish/io/github/someone/greeter/1.0.0/greeter-1.0.0.jar
  ...
$ onion publish
Uploaded io.github.someone:greeter:1.0.0 as deployment 2f6c...
Maven Central accepted io.github.someone:greeter:1.0.0. Press Publish to release it, for good: https://central.sonatype.com/publishing/deployments
```

- **Публикация навсегда.** Её нельзя ни изменить, ни удалить. Поэтому `onion publish` останавливается перед последним шагом, и вы нажимаете Publish на странице. `--release` выполняет и этот шаг.
- **`--dry-run`** не требует ни учётной записи, ни ключа. `target/publish` тогда служит репозиторием Maven: укажите его URL `file:` в [`[[repositories]]`](#repositories) другого проекта, чтобы попробовать библиотеку.
- **Что публикуется:** классы, POM с зависимостями, исходники и страницы, которые создаёт `onion doc`. Пользователи могут вызывать функции верхнего уровня библиотеки по имени.
- **Каждому файлу нужен `module`.** Без него класс может совпасть с классом другой библиотеки.
- **Собственная программа проекта не включается:** это файл, который запускает `onion run`. Библиотека не должна его использовать.
- **Зависимости тоже должны быть опубликованы.** Зависимости `path` и `git` и версии snapshot отклоняются.

<!-- en: db99ae7e8c -->
### `onion fmt`

Приводит в порядок пробелы. В проекте форматируется всё в `src/` и `tests/`:

```bash
onion fmt
```

С путями форматируются эти файлы и каталоги, в том числе вне проекта:

```bash
onion fmt scripts/
```

`--check` ничего не записывает, перечисляет файлы, которые изменились бы, и завершается с `1`, если такие есть. Используйте его в CI:

```bash
onion fmt --check
```

| Что меняется | До | После |
|---|---|---|
| Пробел перед запятой или точкой | `f(a , b)` | `f(a, b)` |
| Пробел после знака минус | `f(- 1)` | `f(-1)` |
| Нет перевода строки в конце файла |  | добавляется |

Всё остальное сохраняется байт в байт:

- **Отступы.** Строка может продолжать предыдущую без всякой скобки, поэтому по фигурным скобкам нельзя узнать правильный отступ.
- **Переводы строк.** Перевод строки может завершать инструкцию, и его перенос мог бы изменить программу.
- **Пробелы вокруг скобок.** Ими часто выравнивают столбцы.

Перед записью файла проверяется, что токены и комментарии нового текста те же, что и у старого. Если нет, файл остаётся прежним, а команда сообщает об ошибке в самом форматировании.

<!-- en: c649cc5f66 -->
### `onion migrate`

Переписывает код, который принимал более старый Onion, чтобы он компилировался сегодня. Файлы меняются на месте, и печатается каждое изменение:

```bash
onion migrate scripts/
```

```text
scripts/old.on:5:3: ret -> yield
Migrated 1 of 4 file(s)
```

| Что | До | После |
|---|---|---|
| Сопоставление с образцом | `select n { case 1, 2: a() else: b() }` | `n match { case 1 \| 2 => a() case _ => b() }` |
| Сам объект | `self` | `this` |
| Функциональный тип | `Function1[Int, Int]` | `Int -> Int` |
| Итоговое значение блока `do` | `ret a + b` | `yield a + b` |
| Случайное целое число | `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)` |
| `law` у записи | `law rt(p: Pt) { e }` | `public: static def rt(p: Pt): Boolean ensures result = e` |
| `example` | `example { e }` | `static def example1(): Boolean ensures result = e` |

- **Указывайте файлы одной программы вместе:** `onion migrate src/ tests/`. Не связанные между собой скрипты переносите по одному. В каталоге ищутся файлы `.on`.
- **`--check`** ничего не записывает, печатает, что изменилось бы, и завершается с `1`, если что-то изменилось бы.
- **Меняется только код.** Строки, комментарии и пробелы остаются как есть. Код внутри `#{...}` в строке тоже меняется.
- **Решает компилятор.** Если старое слово вроде `ret` или `self` может быть вашим именем, файл меняется, только если он не компилируется как есть и компилируется после замены.
- **Догадок нет.** То, что решить нельзя, печатается со строкой и ошибкой компилятора, а файл остаётся прежним. Код завершения тогда `1`. Исправьте эту ошибку или измените строку вручную.
- **`-classpath <path>`** указывает классы из других мест, например jar библиотеки.

[Переход на 1.0](../migration/pre-1.0.md) объясняет каждое изменение, в том числе те, что нельзя переписать автоматически.

<!-- en: 535f6fe38b -->
### `onion doc`

Записывает документацию API в HTML. В проекте документация для `src/` попадает в `target/doc`:

```bash
onion doc
```

`-d <dir>` записывает в другое место. С исходными файлами работает и вне проекта:

```bash
onion doc -d api src/main.on src/util.on
```

На страницах показаны комментарии `/** … */` у классов, интерфейсов, записей, перечислений и методов.

<!-- en: 41bb212611 -->
### Где работают команды и коды завершения

Команды проекта ищут `onion.toml` в текущем каталоге, а затем в каждом каталоге выше. Поэтому они работают и из `src/`, и из любого другого каталога проекта.

| Код завершения | Значение |
|---|---|
| `0` | Всё получилось |
| `1` | Ошибка в проекте, манифесте, сборке, тесте или программе |
| `2` | Командная строка неверна |

<!-- en: 7cea14741c -->
## Манифест

В `onion.toml` нужна таблица `[package]` с двумя ключами:

- `name`: буква, затем буквы, цифры, `_` и `-`.
- `version`: версия по [SemVer 2.0](https://semver.org/spec/v2.0.0.html), например `0.1.0`.

Ключ или таблица, которых Onion не знает, — это ошибка, поэтому опечатка не останется незамеченной.

<!-- en: 08007a2308 -->
### `[dependencies]`

Библиотеки из Maven, по одной на строку, в виде `"group:artifact" = "version"`:

```toml
[package]
name = "report"
version = "0.1.0"

[dependencies]
"org.postgresql:postgresql" = "42.7.3"
"com.fasterxml.jackson.core:jackson-databind" = "2.17.0"
```

- **Берите имя в кавычки,** потому что в нём есть двоеточие.
- **Версии точные.** Диапазон (`[1.0,2.0)`), `1.+`, `LATEST`, `RELEASE` и `latest.*` — ошибки. Версия `-SNAPSHOT` допускается.
- **Библиотеки, которые нужны библиотеке,** подключаются вместе с ней, и при компиляции, и при выполнении.
- **Библиотека, которую не удалось найти,** приводит к ошибке сборки с сообщением, где она названа.

Отдельный скрипт вместо этого пишет в начале `//> using dep "group:artifact:version"`: см. [Запуск скриптов](script-runner.md).

<!-- en: 8ac4858a26 -->
### `[test-dependencies]`

Библиотеки, которые нужны только тестам; записываются как в `[dependencies]`:

```toml
[test-dependencies]
"com.h2database:h2" = "2.3.232"
```

`onion add --test com.h2database:h2` запишет строку за вас.

- **`onion test` и `onion check`** используют их для файлов в `tests/`, как и редактор.
- **`build`, `run`, `package` и `publish`** их игнорируют. Они не загружаются, не входят в собранный jar и не требуются пользователям вашей библиотеки.
- **Побеждают версии программы.** Если библиотека нужна обоим, тесты выполняются с той версией, с которой работает программа. Если это не та, что вы написали, первый запуск сообщит об этом.
- **`onion.lock` закрепляет их** в отдельной части `[test]`. Изменение `[dependencies]` убирает эту часть, поэтому запустите `onion test`, прежде чем фиксировать файл в репозитории.
- Библиотека в обеих таблицах — ошибка. Проект по пути или через git тоже: пишите его в `[dependencies]`.

<!-- en: bc5451d4ac -->
### Другой проект по пути

`[dependencies]` может назвать и другой проект Onion по его каталогу:

```toml
[dependencies]
greeter = { path = "../greeter" }
```

Ключ — это `name` из `onion.toml` того проекта. Путь указывается относительно `onion.toml` этого проекта.

```onion
// greeter/src/greet.on
def shout(s: String): String = s.toUpperCase()

// app/src/main.on
println(shout("hello"))
```

- **Что можно использовать:** его классы и, по имени, функции верхнего уровня. Функции его собственной программы (файла, который запустил бы `onion run`) не входят.
- **Когда он собирается:** `build`, `run`, `test` и `package` сначала собирают его, как это сделал бы `onion build` в его каталоге. Изменение там приводит и к пересборке этого проекта.
- **Его собственные зависимости подключаются вместе с ним**, и пути, и координаты Maven. `onion.lock` этого проекта записывает те, что из Maven. Если два проекта просят разные версии библиотеки, берётся более новая.
- **Имена классов должны различаться.** Класс, который есть в обоих проектах, — ошибка, и она его называет. Код верхнего уровня файла считается классом: `util.on` в обоих проектах конфликтует как `utilMain`. Переименуйте один или начните его с `module <name>`. Две программы `src/main.on` допустимы, если программу библиотеки больше никто не использует.
- Проекты, которые зависят друг от друга по кругу, — ошибка.

<!-- en: 78750e408d -->
### Проект из git

Проект Onion в репозитории git тоже может быть зависимостью. Публиковать его нигде не нужно:

```toml
[dependencies]
greeter = { git = "https://github.com/someone/greeter", tag = "v1.0.0" }
```

```text
$ onion run
Fetching https://github.com/someone/greeter v1.0.0
Hello, app
```

Используется он так же, как [проект, указанный по пути](#another-project-by-path). Чтобы поделиться библиотекой таким образом, отправьте её в репозиторий с `onion.toml` на верхнем уровне и поставьте тег на коммит.

- **`tag` или `rev`:** укажите что-то одно. `rev` — полный коммит, 40 шестнадцатеричных цифр. Ветка не принимается, потому что она движется.
- **URL** — это `https://`, `ssh://`, `git@host:path` или `file://`. Закрытые репозитории работают с вашими ключами ssh и помощником учётных данных git. Пароль в URL отклоняется.
- **`onion.lock` записывает коммит** каждого тега. Если тег потом передвинут, ничего не изменится, пока вы не удалите `onion.lock`.
- **Должна быть установлена команда `git`.** Она вызывается только ради коммита, которого на этой машине ещё нет. Файлы хранятся в каталоге кеша Onion, поэтому после `onion clean` они не загружаются снова.
- **Две библиотеки, которые просят разные версии** третьей, — ошибка. Добавьте нужную в свои `[dependencies]`: ваша запись побеждает. Это может быть и `path`, чтобы попробовать собственную правку.
- Библиотека может называть другие проекты по пути только внутри своего репозитория. Подмодули git не загружаются, а символические ссылки не отслеживаются.

<!-- en: 60f921ed58 -->
### `[[repositories]]`

Дополнительные репозитории Maven. Они просматриваются в порядке записи, **раньше** Maven Central:

```toml
[[repositories]]
url = "https://nexus.example.com/repository/maven-public"
```

URL должен быть абсолютным и начинаться с `http`, `https` или `file`. Для каждого пишите отдельный `[[repositories]]`.

<!-- en: 8794df4ab6 -->
### Где хранятся библиотеки

Загруженные библиотеки хранятся в `ivy/` внутри каталога кеша Onion, и ими пользуются все проекты. `ONION_CACHE_DIR` задаёт другой каталог. Библиотека из репозитория `file` используется там, где лежит.

<!-- en: 59a8163c6b -->
### `onion.lock`

Сборка записывает `onion.lock` рядом с `onion.toml`. **Храните его в репозитории**, и все будут собирать проект с одними и теми же библиотеками.

- **В нём записаны** версия и SHA-256 каждой библиотеки, включая те, что нужны вашим библиотекам.
- **Он переписывается,** когда вы меняете версию в `[dependencies]` или репозиторий. Изменение порядка строк не считается.
- **Для [зависимости git](#a-project-from-git)** он хранит коммит, на который указывал тег.
- **`onion clean` его не трогает.**
- **Сеть не нужна** после того, как сборка нашла библиотеки, пока не изменится `onion.lock`, не пропадёт файл библиотеки или вы не выполните `onion clean`.

Сборка останавливается, если содержимое файла не то, что записано в `onion.lock`:

```text
error: Resolved dependencies do not match onion.lock:
different bytes for the same file:
  postgresql-42.7.3.jar
    locked 8f3a...
    found  1c90...
A published version's bytes should never change. Check the repository, or delete onion.lock
to accept what it is serving now.
```

Она останавливается и тогда, когда различаются версии:

```text
error: Resolved dependencies do not match onion.lock:
not in the lock: lib-2.0.0.jar
missing: lib-1.0.0.jar
resolved versions differ from the lock:
  com.example:lib  locked 1.0.0  resolved 2.0.0
The artifacts resolved differently from the ones the lock records; no file's bytes changed.
Delete onion.lock to resolve again and record the new answer.
```

<!-- en: a698bd8575 -->
## Расположение исходных файлов

| Файлы | Что это |
|---|---|
| `src/**/*.on` | Программа. Нужен хотя бы один |
| `db/migrate/`, `db/schema.on`, `db/seeds.on` | Тоже часть программы: [база данных](../guide/database.md) |
| `tests/**/*_test.on` | Тесты. Может не быть ни одного |

Символические ссылки не отслеживаются.

<!-- en: d647ebb9d6 -->
## Кеш сборки

`onion build` компилирует проект один раз и хранит результат в `target/`. Им пользуются и `run`, и `test`:

```text
$ onion build
Built hello (1 classes)
$ onion build
Built hello (cached)
```

- **Всё компилируется заново,** когда меняется исходный файл, `onion.toml`, библиотека, версия Java или сам Onion. `onion clean` для этого никогда не нужен.
- **Неудачная сборка** сохраняет классы последней удачной.

<!-- en: 11ca4b4626 -->
## Правила точки входа

`onion run` запускает единственный файл в `src/`, который является программой:

1. `src/main.on`, если в нём есть инструкция верхнего уровня, например `println("hi")` или `val n = 1`.
2. Файл, который объявляет функцию верхнего уровня `main`.
3. Файл, который объявляет `tool` верхнего уровня и не содержит ни `main`, ни инструкций верхнего уровня.

Если такого файла нет или их несколько, команда останавливается и говорит, что нашла.

Аргументы после `--` идут программе. [Инструмент](../guide/tools.md) тогда отвечает так же, как в скрипте:

```text
$ onion run -- --help
usage: meeting-summary <notes> <out>
  ...
$ onion run -- samples/notes.md out.json --plan
plan: `summarize` would
  read    derived from notes = samples/notes.md
  write   derived from out = out.json
  ...
```

В строке использования стоит имя проекта.

<!-- en: 58c0e45301 -->
## Тестирование

<!-- en: 4448331518 -->
### Именованные тесты на Onion

Сохраните это как `tests/math_test.on` и выполните `onion test`. В стандартной библиотеке есть `onion.test.FunSuite`. Внешний фреймворк для тестов не нужен.

```onion
import { onion.test.FunSuite }

class MathSuite extends FunSuite {
public:
  def this {
    test("adds two integers") {
      assertEquals(2 + 3, 5)
    }

    test("rejects invalid input") {
      val error = intercept(IllegalArgumentException::class) {
        throw new IllegalArgumentException("negative size")
      }
      assertEquals(error.getMessage(), "negative size")
    }
  }
}

new MathSuite().run()
```

Конструктор регистрирует тесты. `run()` выполняет их в порядке объявления. Неудачная проверка не мешает выполнить следующий тест. У каждого теста свой результат в терминале и в `--report-xml`. Вывод собирается по файлу целиком и показывается один раз, при неудаче или с `--verbose`.

- `assert(condition)` может принимать и сообщение. `fail(message)` сразу завершает тест неудачей.
- `assertEquals(actual, expected)` и `assertNotEquals(actual, expected)` сравнивают значения, включая массивы.
- `intercept(ExceptionType::class) { ... }` возвращает подходящее исключение. Если исключение другое или его нет, тест не проходит.
- Для подготовки и очистки переопределите `beforeAll()`, `beforeEach()`, `afterEach()` или `afterAll()`. Очистка выполняется и при неудаче.
- `evaluate()` возвращает отдельные результаты, ничего не печатая. В командной строке используйте `run()`.
- Отдельный файл запускайте командой `onion tests/math_test.on`. Первая неудача выбрасывается после выполнения всех тестов.
- При неудаче показываются сообщение и строка вашего кода. Передайте `onion` параметр `--stacktrace`, чтобы увидеть полную трассировку JVM.

<!-- en: 893f229005 -->
### Тесты в виде файлов

Файлу теста не обязателен набор. Он проходит, если выполнился до конца:

```onion
// src/main.on
def twice(n: Int): Int = n * 2

// tests/main_test.on
Assert::equals(42, twice(21))
```

Тест вызывает классы и функции верхнего уровня проекта по имени:

- Функция, объявленная в файле теста, важнее функции проекта.
- Если подходящую функцию объявляют два файла проекта, вызов даёт E0005.
- Инструкции верхнего уровня проекта в тесте не выполняются. Поэтому вызванная функция, которая читает `var` верхнего уровня, получает `0`, `false` или `null`. То же с `val`, если его значение не константа вроде `val limit = 10`.
- Тест не видит функций из другого файла теста.

Файлы выполняются один за другим, в порядке имён. Неудача одного не останавливает остальные. То, что печатает тест, показывается при неудаче или с `--verbose`. При неудаче указывается строка:

```text
$ onion test
test tests/summary_test.on ... FAILED

1 tests, 0 passed, 1 failed
error: tests/summary_test.on:4: AssertionError: Expected true but was false
  4 | Assert::isTrue(words.size == 4)
```

<!-- en: 47585c308f -->
## Очистка

`onion clean` удаляет каталог `target/` проекта и ничего больше:

```text
$ onion clean
Cleaned target
```

Команда отказывается работать, если `target` — символическая ссылка.

<!-- en: de49c232a8 -->
## Совместимость со скриптами и REPL

Имя команды действует только как первый аргумент и только в точном написании. `onion build.on` запускает скрипт `build.on`, а `onion repl` запускает [REPL](repl.md).

<!-- en: 281edc49a2 -->
## Пока не поддерживается

Проект пока не умеет:

- содержать несколько модулей или рабочую область; используйте вместо этого [путь](#another-project-by-path)
- использовать другие каталоги вместо `src/` и `tests/`
- компилировать только изменённые файлы
- запускаться заново при каждом изменении файла; скрипт это умеет: `onion --watch`
- держать скрипты или хуки в `onion.toml`

<!-- en: 1c65830e39 -->
## Что дальше

- [Запуск скриптов (onion)](script-runner.md) - Запустить один файл Onion напрямую
- [Компилятор (onionc)](compiler.md) - Компиляция в файлы классов
- [REPL](repl.md) - Интерактивное программирование
