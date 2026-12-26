<!-- en: 046cef0142 -->
# Установка

Это руководство поможет установить и настроить язык программирования Onion на вашей системе.

<!-- en: baa24277b8 -->
## Установить

Достаточно одной команды. Ей не нужны ни Java, ни права администратора, и она работает даже на чистой машине.

**Linux и macOS**

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh
```

**Windows** (PowerShell)

```powershell
irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex
```

Откройте новый терминал и попробуйте:

```bash
onion repl          # type Onion, see the result
onion new hello     # start a project
```

Что делает установщик:

- **Onion:** скачивает последний выпуск и сверяет его с контрольными суммами. Вы получаете `onion`, `onionc`, `onion-repl` и `onion-lsp` для редакторов.
- **Java:** использует ваш JDK 17 или новее. Если его нет, скачивает JDK ([Eclipse Temurin](https://adoptium.net/)), которым пользуется только Onion. Ваша собственная Java остаётся без изменений.
- **PATH:** добавляет команды в `PATH` — в файле запуска оболочки или в пользовательских настройках Windows.

|  | Linux и macOS | Windows |
|---|---|---|
| Куда устанавливается | `~/.local` | `%LOCALAPPDATA%\Onion` |
| Обновить | Запустите команду ещё раз | Запустите команду ещё раз |
| Другое место | `ONION_INSTALL_DIR` | `ONION_INSTALL_DIR` |
| Определённый выпуск | `--version=0.170.0` | `-Version 0.170.0` |
| Не скачивать JDK | `--no-jdk` | `-NoJdk` |
| Добавить расширение VS Code | `--vscode` | `-VSCode` |
| Не менять `PATH` | `--no-modify-path` | `-NoModifyPath` |
| Удалить Onion | `--uninstall` | `-Uninstall` |

Параметры пишутся в конце:

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --uninstall
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -Uninstall
```

<!-- en: 87d4071324 -->
## Другие способы установки

<!-- en: 8dae5e9d9c -->
### Скачать ZIP

Нужен JDK 17 или новее.

1. Скачайте `onion-dist-<version>.zip` со [страницы выпусков](https://github.com/onion-lang/onion/releases).
2. Распакуйте архив:
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   chmod +x onion-dist/bin/*    # Linux and macOS
   ```
3. Добавьте его каталог `bin` в `PATH`.

<!-- en: d096ce56f4 -->
### Сборка из исходников

Нужен JDK 17 или новее, и больше ничего.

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

<!-- en: ee2d96d297 -->
## Время запуска и параметры JVM

При каждом запуске Onion запускает JVM, и значительная часть этого времени уходит на загрузку компилятора. Onion хранит эти классы в архиве запуска ([совместное использование данных классов](https://docs.oracle.com/en/java/javase/21/vm/class-data-sharing.html)), благодаря чему `run/Hello.on` выполняется примерно за 0,15 с вместо 0,32 с (JDK 21).

Делать для этого ничего не нужно:

- При первом запуске архив создаётся в фоне. Это занимает около двух секунд.
- После обновления Onion или JDK следующий запуск создаёт новый архив.
- Это файл `lib/onion.jsa` (около 20 МБ) рядом с `onion.jar`. Если записать туда нельзя, архив попадает в каталог кэша Onion (`$ONION_CACHE_DIR` или `~/.cache/onion` в Linux).

`ONION_CDS_ARCHIVE=<path>` помещает архив в другое место, а `ONION_CDS_ARCHIVE=off` отключает его.

Дополнительные параметры JVM задаются в `ONION_JAVA_OPTS`:

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

С `ONION_DEBUG_STARTUP=1` скрипт запуска перестаёт скрывать сообщения JVM об общих классах. Так можно узнать, почему архив не используется.

<!-- en: 994d935ab4 -->
### Кодировка консоли (Windows)

В Windows команды `onion`, `onionc`, `onion repl` и команды проекта пишут вывод и диагностику в UTF-8, если вывод идёт не в консоль Windows, а в канал, файл или терминал вроде Git Bash (mintty). Настоящая консоль (cmd.exe, PowerShell, Windows Terminal, терминал VS Code) сохраняет свою кодовую страницу, которую она и так показывает правильно. stdout и stderr оцениваются отдельно, поэтому `onion script.on > out.txt` пишет в файл UTF-8, а диагностика в консоли остаётся читаемой. На других платформах важно только отсутствие локали: в контейнере или под cron Java превратила бы каждую букву `é` в `?` в выводе, аргументах и именах файлов. Onion в этом случае использует UTF-8. Исходные файлы читаются как UTF-8, если `-encoding` не задаёт иное.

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

<!-- en: 0ea7605785 -->
### Visual Studio Code

Найдите «Onion Language» в панели расширений или откройте [страницу в Marketplace](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang). VSCodium, Cursor и Windsurf находят его в [Open VSX](https://open-vsx.org/extension/onion-lang/onion-lang). Откройте файл `.on`, и расширение предложит установить и сам Onion.

В терминале `--vscode` велит установщику добавить и расширение, в любом из этих редакторов.

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --vscode
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -VSCode
```

Откройте файл `.on`, щёлкните слева от номера строки, чтобы поставить точку останова, и нажмите F5. Вам доступны ошибки, автодополнение, ссылки и отладчик ([языковой сервер](../tools/language-server.md)).

- **Если Onion находится в другом месте,** задайте в `ONION_HOME` каталог, в котором лежит `bin`, или укажите в VS Code в параметре `onion.serverPath` путь к `onion-lsp`.
- **Чтобы добавить расширение вручную,** возьмите `editors/onion-lang.vsix` из дистрибутива и выполните `code --install-extension onion-lang.vsix`. В выпусках оно есть начиная с 0.171.0.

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
