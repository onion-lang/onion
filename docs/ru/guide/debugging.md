<!-- en: 6e6b808c1d -->
# Отладка

Начните с того, что говорит отчёт об ошибке. Затем попробуйте печать, и только потом останавливайте программу отладчиком.

<!-- en: cd37de43b2 -->
## Прочитайте отчёт

Скрипт называет строку, на которой произошла ошибка, и показывает её. `onion run` делает то же самое и добавляет вызовы, которые к ней привели:

```console
$ onion cart.on
cart.on:6: error: IllegalArgumentException: negative count: ink
  6 |     if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
  (run with --stacktrace for the full JVM trace)
```

| Вы запустили | Чтобы увидеть полную трассировку |
|---|---|
| `onion script.on` | `onion --stacktrace script.on` |
| `onion run` | `onion run --verbose` |
| `onion test` | строка с ошибкой есть в отчёте; `--verbose` показывает и то, что напечатали тесты |
| `java -jar app.jar` | она печатается всегда |

В трассировке ищите собственные файлы:

```text
	at cartMain.total(cart.on:6)
	at mainMain.main(main.on:3)
```

Функции из `cart.on` находятся в классе `cartMain`. У кода лямбды есть свой класс, например `cartMain$Closure1`.

<!-- en: 55d5e50cdc -->
## Печать и журнал

- **`println(x)`** — самый быстрый способ. Записи, списки и словари показывают своё содержимое.
- **`Log::debug("cache", ["size": n])`** можно оставить в программе. Он печатает только при `ONION_LOG=debug`.

<!-- en: 1b3274d04f -->
## Спросите о типе

Если компилятор не согласен с вами насчёт типа, спросите его. `:type` в REPL не выполняет код:

```text
$ onion repl
onion> val x = [1, 2]
onion> :type x.map { y -> y * 2.0 }
x.map { y -> y * 2.0 }: List[Double]
```

Редактор с [языковым сервером](../tools/language-server.md) показывает тип, когда вы наводите указатель на имя.

<!-- en: 3df8af2856 -->
## Посмотреть переменные без пошагового выполнения

`onion debug` выполняет программу один раз и записывает отчёт. Сидеть за отладчиком никому не нужно, поэтому он подходит для ИИ-агента, для журнала и для спешки. Исключение сопровождается переменными каждого вызова:

```console
$ onion debug cart.on
[1] exception java.lang.IllegalArgumentException: negative count: ink  (not caught)
  at cart.on:6 in cartMain.total
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    sum: Int = 240
    i: Item = Item(name=ink, price=80, count=-1)
  at cart.on:11 in cartMain.start
    11 | println(total([new Item("pen", 120, 2), new Item("ink", 80, -1)]))
    args: String[] = []
exit code: 1
```

Чтобы увидеть, как получилось значение, проследите за функцией. Каждая строка показывает, что она изменила:

```console
$ onion debug --trace total cart.on
[1] trace of cartMain.total, called from cart.on:11
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    4 | var sum = 0    # sum = 0
    5 | foreach i in items {    # i = Item(name=pen, price=120, count=2)
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    7 | sum += i.price() * i.count()    # sum: 0 -> 240
    5 | foreach i in items {    # i = Item(name=ink, price=80, count=-1)
```

| Что нужно | Параметр |
|---|---|
| Переменные в строке или функции | `--at 7`, `--at cart.on:7`, `--at total`, `--at Cart.total` |
| Только интересное прохождение | `--at "7 if sum > 100"` |
| Несколько выражений вместо всех переменных | `--at 7 --show "i.name()" --show "sum / 2"` |
| Каждая строка функции | `--trace total` |
| Также исключения, которые программа перехватывает | `--caught` |
| Больше, чем первые 5 прохождений одного места | `--hits 50` |
| Ответ раньше, чем через 60 секунд | `--timeout 5` |

- **Работает** со скриптом, с проектом через `onion debug run -- <arguments>` и с его тестами через `onion debug test <name>`. Параметры пишутся перед этими словами.
- **Программа, которая не завершается,** останавливается по истечении лимита. Тогда отчёт сообщает, где находится каждый поток и каковы его переменные, а при взаимной блокировке — кто удерживает блокировку.
- **То, что печатает программа,** стоит на своём месте между остановками, после `out|` или `err|`. От длинного вывода остаются первые и последние строки.
- **При показе значения** выполняется его `toString()`. `--show` и `if` тоже могут вызывать методы программы.
- **Код завершения** равен `0`, если программу удалось запустить. Код самой программы указан в последней строке.

<!-- en: 10c394a06e -->
## Остановиться на строке

В VS Code с [расширением Onion](../tools/language-server.md#vscode-integration) щёлкните по полю рядом со строкой и нажмите F5. Программа остановится там и покажет свои переменные.

Другие редакторы с поддержкой Debug Adapter Protocol, например Neovim или Emacs, умеют то же самое. [Настройте их](../tools/language-server.md#debugging) с помощью `onion-lsp --debug-adapter`.

<!-- en: e2ddc75f1f -->
### С помощью jdb

Любой отладчик JVM может остановить программу на Onion и показать её переменные. Запустите программу так, чтобы она его ждала:

```bash
export ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005"
onion run                 # or: onion script.on
```

Подключитесь из другого терминала. `jdb` входит в JDK:

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at cartMain:7
main[1] run
Breakpoint hit: "thread=main", cartMain.total(), line=7 bci=83
main[1] locals
Method arguments:
items = instance of java.util.ArrayList(id=1237)
Local variables:
sum = 0
i = instance of Item(id=1238)
main[1] print i
 i = "Item(name=pen, price=120, count=2)"
main[1] where
  [1] cartMain.total (cart.on:7)
  [2] mainMain.main (main.on:3)
```

| Команда | Что делает |
|---|---|
| `stop at cartMain:7`, `stop in Item.name` | ставит точку останова по строке или по методу |
| `locals`, `print i` | показывает переменные или одно значение |
| `next`, `step`, `cont` | переходит к следующей строке, входит в вызов или продолжает выполнение |
| `catch java.lang.IllegalArgumentException` | останавливается там, где исключение выбрасывается |

- Для jar передайте тот же параметр Java: `java -agentlib:jdwp=... -jar app.jar`.
- Закончив, выполните `unset ONION_JAVA_OPTS`. Иначе каждая команда `onion` будет ждать отладчика.
- **Оставьте адрес `127.0.0.1`.** Любой, кому доступен этот порт, может выполнять код от вашего имени.

<!-- en: 6fdef30d5e -->
## Программа зависла или работает медленно

Инструменты JDK работают с запущенной программой на Onion:

```bash
jps -l                                   # the process id
jcmd <pid> Thread.print                  # what every thread is doing now
jcmd <pid> GC.class_histogram            # which objects fill the memory
```

`Thread.print` называет ваши функции и строки, как трассировка. Выполните его дважды с интервалом в несколько секунд: строка, которая есть оба раза, и есть место, где программа ждёт.

Чтобы увидеть, на что уходит время, запишите выполнение с помощью Flight Recorder и откройте файл в [JDK Mission Control](https://jdk.java.net/jmc/):

```bash
ONION_JAVA_OPTS="-XX:StartFlightRecording=filename=run.jfr" onion report.on
jfr summary run.jfr
```

Чтобы измерить время одной части, используйте `Timing::measure("load") { load() }`.

<!-- en: 488a45c01d -->
## Только в продакшене

- Пишите в журнал с полями, чтобы по ним можно было искать: `Log::error("could not save", ["id": id], e)`.
- `server.accessLog()` даёт каждому запросу `id`. В строке об исключении указан тот же самый.
- В разделе [Работа в продакшене](production.md) описаны журналы, метрики и проверки состояния.

<!-- en: e5c4aa8ce5 -->
## Ошибается компилятор

Если он аварийно завершается или программа делает не то, что написано в исходном коде, это ошибка в Onion. Сократите программу насколько возможно и [сообщите о ней](https://github.com/onion-lang/onion/issues/new?template=friction.md).

<!-- en: 9904d3f4ca -->
## Что дальше

- [Запуск скриптов](../tools/script-runner.md) - все параметры `onion`
- [Коды ошибок](../reference/error-codes.md) - что означает ошибка компиляции
