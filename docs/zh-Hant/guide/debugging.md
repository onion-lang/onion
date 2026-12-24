<!-- en: 6e6b808c1d -->
# 除錯

先看錯誤報告說了什麼，再列印內容，最後才用除錯器停住程式。

<!-- en: cd37de43b2 -->
## 閱讀報告

腳本會指出並顯示失敗的那一行。`onion run` 也一樣，並會附上到達該處的呼叫：

```console
$ onion cart.on
cart.on:6: error: IllegalArgumentException: negative count: ink
  6 |     if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
  (run with --stacktrace for the full JVM trace)
```

| 您執行的是 | 取得完整追蹤 |
|---|---|
| `onion script.on` | `onion --stacktrace script.on` |
| `onion run` | `onion run --verbose` |
| `onion test` | 報告中有失敗的那一行；`--verbose` 還會顯示測試印出的內容 |
| `java -jar app.jar` | 一律會印出 |

在追蹤中，請尋找您自己的檔案：

```text
	at cartMain.total(cart.on:6)
	at mainMain.main(main.on:3)
```

`cart.on` 的函式位於類別 `cartMain` 中。Lambda 的程式碼有自己的類別，例如 `cartMain$Closure1`。

<!-- en: 55d5e50cdc -->
## 列印與記錄

- **`println(x)`** 很快速。記錄、清單與 map 會顯示其內容。
- **`Log::debug("cache", ["size": n])`** 可以留在程式中。只有設定 `ONION_LOG=debug` 時才會印出。

<!-- en: 1b3274d04f -->
## 詢問型別

當編譯器對型別的看法與您不同時，就問它。REPL 中的 `:type` 不會執行程式碼：

```text
$ onion repl
onion> val x = [1, 2]
onion> :type x.map { y -> y * 2.0 }
x.map { y -> y * 2.0 }: List[Double]
```

具備[語言伺服器](../tools/language-server.md)的編輯器，會在您指向名稱時顯示型別。

<!-- en: 3df8af2856 -->
## 不逐步執行也能查看變數

`onion debug` 會執行程式一次並寫出報告。不需要有人守在除錯器前，因此適合 AI 代理程式、日誌以及趕時間的時候。發生例外時，會附上每個呼叫的變數：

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

若要了解某個值是怎麼來的，請追蹤函式。每一行都會顯示它改變了什麼：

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

| 您想要 | 選項 |
|---|---|
| 某一行或某個函式中的變數 | `--at 7`, `--at cart.on:7`, `--at total`, `--at Cart.total` |
| 只看感興趣的那一次 | `--at "7 if sum > 100"` |
| 只看某些運算式，而不是所有變數 | `--at 7 --show "i.name()" --show "sum / 2"` |
| 函式的每一行 | `--trace total` |
| 也包含程式捕捉到的例外 | `--caught` |
| 同一處超過前 5 次的到訪 | `--hits 50` |
| 不到 60 秒就得到答案 | `--timeout 5` |

- **適用於**腳本、使用 `onion debug run -- <arguments>` 的專案，以及使用 `onion debug test <name>` 的專案測試。選項要寫在這些字詞之前。
- **不會結束的程式**會在到達上限時停止。報告會說明每個執行緒停在哪裡及其變數；若是死結，還會說明誰持有鎖。
- **程式印出的內容**會依其位置出現在各次停止之間，前面標有 `out|` 或 `err|`。輸出很長時，會保留開頭與結尾的行。
- **顯示值**時會執行它的 `toString()`。`--show` 或 `if` 也可以呼叫程式的方法。
- **結束代碼**在程式能夠執行時為 `0`。程式自己的結束代碼在最後一行。

<!-- en: 10c394a06e -->
## 停在某一行

在安裝了 [Onion 擴充功能](../tools/language-server.md#vscode-integration)的 VS Code 中，點擊該行旁的邊界，然後按 F5。程式會停在那裡並顯示變數。

其他支援 Debug Adapter Protocol 的編輯器，例如 Neovim 或 Emacs，也能做到。請以 `onion-lsp --debug-adapter` [進行設定](../tools/language-server.md#debugging)。

<!-- en: e2ddc75f1f -->
### 使用 jdb

任何 JVM 除錯器都能停住 Onion 程式並顯示變數。啟動程式時讓它等待除錯器：

```bash
export ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005"
onion run                 # or: onion script.on
```

從另一個終端機連接。`jdb` 隨 JDK 提供：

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

| 命令 | 作用 |
|---|---|
| `stop at cartMain:7`, `stop in Item.name` | 依行號或方法設定中斷點 |
| `locals`, `print i` | 顯示變數，或單一個值 |
| `next`, `step`, `cont` | 前往下一行、進入呼叫，或繼續執行 |
| `catch java.lang.IllegalArgumentException` | 停在擲出例外的地方 |

- 對於 jar，請把相同的選項傳給 Java：`java -agentlib:jdwp=... -jar app.jar`。
- 完成後請執行 `unset ONION_JAVA_OPTS`。否則每個 `onion` 命令都會等待除錯器。
- **請保留位址 `127.0.0.1`。**能連到該連接埠的人，都能以您的身分執行程式碼。

<!-- en: 6fdef30d5e -->
## 停住不動或緩慢的程式

JDK 的工具可以用在執行中的 Onion 程式上：

```bash
jps -l                                   # the process id
jcmd <pid> Thread.print                  # what every thread is doing now
jcmd <pid> GC.class_histogram            # which objects fill the memory
```

`Thread.print` 會像追蹤一樣指出您的函式與行號。請隔幾秒執行兩次：兩次都出現的那一行，就是程式正在等待的地方。

若要了解時間花在哪裡，請用 Flight Recorder 記錄，再以 [JDK Mission Control](https://jdk.java.net/jmc/) 開啟檔案：

```bash
ONION_JAVA_OPTS="-XX:StartFlightRecording=filename=run.jfr" onion report.on
jfr summary run.jfr
```

若要測量某一部分的時間，請使用 `Timing::measure("load") { load() }`。

<!-- en: 488a45c01d -->
## 只在正式環境發生

- 記錄時加上欄位，以便搜尋：`Log::error("could not save", ["id": id], e)`。
- `server.accessLog()` 會給每個請求一個 `id`。例外的那一行也有相同的 id。
- [在正式環境執行](production.md)介紹日誌、指標與健康檢查。

<!-- en: e5c4aa8ce5 -->
## 編譯器出錯了

如果編譯器當掉，或程式的行為與原始碼所說的不同，那就是 Onion 的錯誤。請把程式縮到最短，並[回報](https://github.com/onion-lang/onion/issues/new?template=friction.md)。

<!-- en: 9904d3f4ca -->
## 下一步

- [腳本執行器](../tools/script-runner.md) - `onion` 的所有選項
- [錯誤代碼](../reference/error-codes.md) - 編譯錯誤的意義
