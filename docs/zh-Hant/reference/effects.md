<!-- en: 58942a6267 -->
# 效果

效果是呼叫可能對程式以外的世界做的事，例如讀取檔案或使用網路。編譯器會算出每個方法的效果，`--effects` 則會印出它們：

```bash
$ onionc --effects Report.on
Report#main(java.lang.String[]): console,read
Report#readCfg(java.lang.String): read
Report#<init>(): pure
```

`onionc --effects` 會編譯並印出。`onion --effects` 會印出，然後執行腳本。

本頁列出各種效果，說明它們從何而來，以及這項分析保證什麼、不保證什麼。`tool` 用它們來宣告自己可以做什麼：請參閱[工具指南](../guide/tools.md)。

<!-- en: a3866f3c85 -->
## 效果的種類

方法有一組效果。空的集合會印成 `pure`。

| 效果 | 呼叫可以做什麼 |
|---|---|
| `read` | 讀取檔案系統 |
| `write` | 寫入檔案系統。`Files::copy` 同時具有 `read` 和 `write` |
| `net` | 使用網路，不論方向 |
| `exec` | 啟動、取代或結束行程：`Proc::run`，`System::exit` 也是 |
| `env` | 讀取行程的環境：環境變數、系統屬性、工作目錄、JVM 統計資料 |
| `clock` | 讀取時鐘或等待：`DateTime::now`、`Timing::sleep` |
| `rand` | 從亂數來源取值 |
| `console` | 使用 stdin、stdout 或 stderr |
| `unknown` | 任何事：編譯器對這個呼叫沒有任何資訊 |

沒有人分類過的 Java 方法是 `unknown`，不是 `pure`。做這種呼叫的 `tool` 必須明確允許 `unknown`。

還有一種效果 `mutate` 是內部使用的。它表示呼叫會寫入比呼叫本身活得更久的記憶體：欄位、陣列元素、集合、`StringBuilder`。它關乎程式自己的狀態，所以 `tool` 絕不宣告它（`requires { mutate }` 是 E0079）。[契約](specification.md)的運算式不能有它。

```
$ onionc --effects Counter.on
Counter#set(int): mutate
Counter#get(): pure
Counter#<init>(int): pure
```

填入自己 `this` 的建構子不算改變任何東西，因為還沒有其他人持有那個物件。所以 `new Counter(1)` 是 `pure`。

<!-- en: 69fa931ead -->
## 資訊從何而來

編譯器附有一張表 `onion/effect-table.txt`。每一行分類一個方法，或用 `*` 分類整個類別。針對單一方法的行優先於針對其類別的行：

```
onion.DateTime#*=pure
onion.DateTime#now=clock
onion.Files#copy=read,write
onion.Cli#parse=console,exec
```

這張表涵蓋：

- **全部的標準函式庫。**有效果的類別是 `Files`、`FileWatcher`、`FileResource`、`Proc`、`Http`、`HttpResource`、`Config`、`IO`、`Terminal`、`Cli`、`DateTime`、`Timing`、`Rand`、`OnionMath`、`Archive`、`Db`、`Migration`、`Migrations`、`Schema`、`Seeds`、`Net`、`Server`、`WebApi`、`Sessions`、`RateLimit`、`Hash`、`Crypt`、`Retry`、`Cache`、`Future`、`Concurrent`、`Log` 和 `ToolCli`。在內建的擴充方法中，`Map` 的 `getOrPut`（`onion.prelude.Extension$Map_K_V`）是 `mutate`。
- **常用的 JDK 值與集合**，以及 `java.time`，它的 `now` 方法是 `clock`。
- **JDK 的檔案存取**：`java.io` 中的檔案串流和 `File`，以及 `java.nio.file.Files`。像 `BufferedReader` 這樣的包裝類別仍是 `unknown`，因為它們包裝的可能是通訊端或 `System.in`。
- **廣為人知、具有效果的 JDK 呼叫**：`System::getenv`、`System::exit`、`Runtime::exec`、`Thread::sleep`，以及 `System::out` 的型別 `PrintStream`。

對於持有可變狀態的類別，例如 `List`、`Map`、`Set`、`StringBuilder`、`Iterator`、`Matcher` 和 `StringJoiner`，預設是 `mutate`。只有已知不會改動物件的方法才列為 `pure`，建構子也是。因此，日後 JDK 新增的方法絕不會被誤認為 `pure`。

這張表認識的是型別，不是物件。`PrintStream` 即使寫入檔案，也算作 `console`。如果這點很重要，請使用 `Files` 和 `IO`。

<!-- en: da175cbc5d -->
## 函式庫可以分類自己的呼叫

函式庫的 jar 可以附上自己的表，格式相同，位置在：

```text
META-INF/onion/effect-table.txt
```

編譯器會從編譯類別路徑上的每個 jar 讀取它：`-classpath`、腳本的 `//> using dep` 行，以及專案的 `[dependencies]`。這樣，呼叫函式庫的 `tool` 就能宣告真正的效果，例如 `requires { net, env }`，而不是 `unknown`。

效果可以指名固定的運算元，寫成 `effect:operand`：

```text
# Class#method=effect[:operand][,effect[:operand]...]   or   Class#method=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#claude=pure
```

- 運算元是從第一個 `:` 到下一個 `,` 之間的一切，不含兩側的空白。
- 它不能是空的，而且 `pure` 和 `unknown` 不接受運算元。
- 對那個方法的每次呼叫，`--plan` 都會顯示它，`--contract` 也會在 `staticOperands` 中列出它。它會加到從呼叫本身讀出的運算元之後（請參閱[原始碼中寫明的運算元](../guide/tools.md#operands-the-source-spells-out)）。

編譯器對函式庫的表有這些規則：

- **只限自己的類別。**只有類別檔在同一個 jar 中時，那一行才有效。其他行會被忽略，每個 jar 給一個警告 **W0018**。
- **對於 `onion.*` 和 `java.*`，以內建的表為準。**函式庫仍可以分類內建表沒有涵蓋的 `onion.*` 類別，例如 `onion.llm.Llm`。
- **類別路徑上的第一個 jar 擁有該類別。**兩個 jar 分類同一個類別時，只有第一個的行有效。
- **格式錯誤的表會整張忽略。**警告 **W0017** 會指出 jar 和行號。對那個 jar 的呼叫又會變成 `unknown`，所以使用它的 `tool` 會以 E0077 失敗。

編譯器只對宣告了 `tool` 的程式，或在使用 `--effects` 時讀取這些表。它不會查看類別路徑上的目錄。`--Wno W0017,W0018` 可以抑制這兩個警告。

<!-- en: 3b1b297eb1 -->
## 如何計算方法的集合

編譯器會查看主體中的每個呼叫，並合併它們的效果：

- 對函式庫的呼叫，從表中取得效果。
- 對您程式中的方法或建構子的呼叫，取得為它計算出的效果，不論經過多少層呼叫，也包括遞迴。
- 兩者都無法說明的呼叫是 `unknown`。

有兩種情況可能會讓您意外：

- **lambda** 算在建立它的方法上，而不是呼叫它的方法上。
- **預設引數**算在每個省略它的呼叫者上。對於 `def f(n: Long = System::currentTimeMillis())`，`f` 是 `pure`，而 `f()` 的呼叫者具有 `clock`。

結果說的是方法*可能*做什麼，而不是某次執行時會做什麼。從不執行的分支也算在內。問題是「執行它時，我允許了什麼？」，所以多出一個效果沒有害處，少了一個則不然。

<!-- en: 5e3e6e11ef -->
## 不保證的事

- **它不是沙箱。**沒有什麼會阻止程式執行。效果的存在，是為了讓您或 `tool` 能決定它是否應該執行。
- **不會追蹤反射、類別載入器和原生程式碼。**接觸到它們的呼叫是 `unknown`。
- **這張表描述的是隨附的標準函式庫。**如果您提供自己的 `onion.Files` 類別，仍然會以這張表來回答。
- **運算元並不完整。**`--plan` 也會顯示能從原始碼讀出的運算元：字面值 URL 的主機、`Proc` 命令、傳給 `System::getenv` 的名稱、字面值路徑。不是字面值的運算元會印成 `(operand not statically known)`，絕不猜測。
