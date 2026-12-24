<!-- en: 046cef0142 -->
# Установка

Это руководство поможет установить и настроить язык программирования Onion на вашей системе.

<!-- en: e5609ab74b -->
## Что потребуется

Onion работает на JVM, и ему нужен:

- **Java Development Kit (JDK) 17 или новее**

Для сборки из исходников больше ничего не требуется.

<!-- en: 6973cad77b -->
## Способы установки

<!-- en: 78980b4e37 -->
### Способ 1: скачать готовую сборку (рекомендуется)

1. Скачайте последнюю версию со [страницы выпусков на GitHub](https://github.com/onion-lang/onion/releases)
2. Распакуйте архив:
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   cd onion-dist
   chmod +x bin/*    # Linux and macOS
   ```
3. Добавьте каталог `bin` в PATH:
   ```bash
   export PATH=$PATH:/path/to/onion-dist/bin
   ```

<!-- en: f890ea157c -->
### Способ 2: собрать из исходников

1. Клонируйте репозиторий:
   ```bash
   git clone https://github.com/onion-lang/onion.git
   cd onion
   ```

2. Соберите дистрибутив. При первом запуске скачиваются зависимости с закреплёнными версиями.
   ```bash
   ./build.on dist
   ```

   В Windows вместо этого выполните `java -jar bootstrap/seed/onion-seed.jar build.on dist`.

   Готовый архив — `target/standalone/onion-dist.zip`. Можно и сразу добавить `target/standalone/dist/bin` в PATH.

3. Чтобы упаковать компилятор вместе с зависимостями в один JAR, выполните
   ```bash
   ./build.on assembly
   java -jar target/standalone/onion-assembly.jar --help
   ```

4. Если вам нужны команды в `~/.local/bin`, запустите локальный установщик:
   ```bash
   ./install.sh --from-source
   ```

<!-- en: cce4f303a1 -->
## Проверка установки

Проверьте, что Onion установлен правильно:

```bash
# If using the distribution
onionc --help
onion repl
onion-repl

# If using the JAR directly
java -jar onion.jar --help
```

<!-- en: 158625f527 -->
## Время запуска и параметры JVM

При каждом запуске Onion стартует JVM, и большая часть времени уходит на загрузку компилятора. Если сделать эти классы общими с помощью архива [AppCDS](https://openjdk.org/jeps/350), время сокращается примерно вдвое: на JDK 25 `onion run/Hello.on` выполняется за 0,38 с вместо 0,73 с.

Установщик `curl | sh` создаёт архив сам. Если вы ставили Onion из zip-дистрибутива, создайте архив один раз после распаковки:

```bash
ONION_GENERATE_CDS=1 onion run/Hello.on
```

Рядом с `onion.jar` появится `lib/onion.jsa` (около 15 МБ). Архив намеренно создаётся через скрипт запуска: он пригоден, только если classpath совпадает с тем, что был при создании. Создайте архив заново после обновления Onion или смены JDK. До этого JVM молча отвергает устаревший архив и работает как обычно, только без ускорения.

Дополнительные параметры JVM задаются в `ONION_JAVA_OPTS`:

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

С `ONION_DEBUG_STARTUP=1` скрипт запуска перестаёт скрывать сообщения JVM об общих классах. Так можно узнать, почему архив не используется.

<!-- en: d8a3ec02db -->
### Кодировка консоли (Windows)

В Windows команды `onion`, `onionc`, `onion repl` и команды проекта пишут вывод и диагностику в UTF-8, если вывод идёт не в консоль Windows, а в канал, файл или терминал вроде Git Bash (mintty). Настоящая консоль (cmd.exe, PowerShell, Windows Terminal, терминал VS Code) сохраняет свою кодовую страницу, которую она и так показывает правильно. stdout и stderr оцениваются отдельно, поэтому `onion script.on > out.txt` пишет в файл UTF-8, а диагностика в консоли остаётся читаемой. На других платформах ничего не меняется. Исходные файлы читаются как UTF-8, если `-encoding` не задаёт иное.

Стандартный ввод подчиняется тому же правилу: `IO::readLine` и другие методы чтения `IO` декодируют канал или файл как UTF-8 (`echo 日本語 | onion script.on`), а консоль Windows — в её кодовой странице, как на JDK 17, так и на JDK 18+. Другие платформы читают stdin как UTF-8, как это уже делал JDK 18+. `onion.Files` и `file"…"` всегда читают и пишут текст в UTF-8, какой бы ни была кодировка платформы; для любой другой передайте в `Files::readText`/`writeText` объект `java.nio.charset.Charset`.

`ONION_CONSOLE_ENCODING` меняет этот выбор:

```bash
ONION_CONSOLE_ENCODING=utf-8 onion script.on   # always UTF-8, consoles included (any OS)
ONION_CONSOLE_ENCODING=native onion script.on  # leave it to the JVM, as before
```

Если переменная не задана или равна `auto`, действует описанное выше поведение. Чтобы закрепить другую кодировку, используйте `native` вместе с собственным параметром JVM в `ONION_JAVA_OPTS`: `-Dstdout.encoding=...` и `-Dstderr.encoding=...` на JDK 19+, `-Dsun.stdout.encoding=...` и `-Dsun.stderr.encoding=...` на JDK 17 и 18. Стандартный ввод закрепляется параметром `-Donion.stdin.encoding=...`, который скрипты запуска не трогают; с `native` stdin, как и раньше, декодируется в кодировке JVM по умолчанию.

<!-- en: ba97e5b705 -->
### Демон компиляции

Каждый запуск `onionc` стартует JVM, загружает компилятор и компилирует его «на лету» и только потом доходит до вашего файла. С `ONION_DAEMON=1` команда `onionc` передаёт командную строку постоянно работающему процессу компилятора и возвращает его вывод и код завершения. Этот процесс запускается при первом обращении, по одному на пользователя, JDK и установку Onion. Демон держит компилятор прогретым между запусками, поэтому компиляция одного файла обычно занимает лишь малую часть прежнего времени:

```bash
export ONION_DAEMON=1
onionc Hello.on            # starts the daemon the first time, then reuses it
```

Демон сам останавливается после 30 минут простоя; вручную им управляет `java -cp onion.jar onion.tools.daemon.DaemonClient stop` (или `status`). Он слушает доменный сокет Unix в каталоге, доступном для чтения только вам (`$XDG_RUNTIME_DIR` или временный каталог; меняется через `ONION_DAEMON_SOCKET`), и для этого нужна Java 16 или новее. Если демон недоступен или не запускается, `onionc` просто компилирует в своём процессе, как раньше. `ONION_DAEMON_JAVA_OPTS` добавляет параметры JVM самому демону. `onion script.on` тоже использует его: демон компилирует и возвращает классы, а сама программа, как всегда, выполняется в вашем процессе.

<!-- en: 663008ccfa -->
## Настройка среды разработки

<!-- en: 2698772572 -->
### Visual Studio Code

Расширение Onion подсвечивает файлы `.on` и через [языковой сервер](../tools/language-server.md) показывает ошибки, автодополнение и ссылки. В Marketplace его нет. Соберите его один раз; для этого нужен [Node.js](https://nodejs.org/) 20 или новее:

```bash
git clone https://github.com/onion-lang/onion.git
cd onion/vscode-onion
npm ci
npm run package                                     # writes onion-lang-<version>.vsix
code --install-extension onion-lang-*.vsix
```

- **Языковой сервер** — это `bin/onion-lsp` из ZIP-дистрибутива или из сборки из исходников. Установщик `curl | sh` его не содержит. Без него будет только подсветка.
- **Чтобы расширение его нашло**, задайте в `ONION_HOME` каталог, в котором лежит `bin`, или укажите в VS Code в параметре `onion.serverPath` путь к `onion-lsp`.

<!-- en: 2d5c74c8b5 -->
### Другие редакторы

Запустить `onion-lsp` может любой редактор с поддержкой Language Server Protocol. Обмен идёт через стандартный ввод и вывод. Смотрите [Языковой сервер](../tools/language-server.md).

<!-- en: f37e3c5e46 -->
### IntelliJ IDEA

Для разработки самого компилятора Onion:

Откройте корень репозитория и настройте JDK. Выполните в терминале `./build.on test`: команда скачает зависимости, соберёт Onion и запустит его тесты.

<!-- en: 455dc78d44 -->
## Что дальше

- [Урок Hello World](hello-world.md) - Напишите свою первую программу на Onion
- [Быстрый старт](quick-start.md) - Самое важное о языке
- Если вы пришли из [Java](../guide/from-java.md), [Kotlin](../guide/from-kotlin.md) или [Python](../guide/from-python.md)
