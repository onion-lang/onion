<!-- en: 4e04d60125 -->
# 專案 CLI

`onion` 命令可以建立、建置、執行、測試和分享專案。專案就是一個目錄，裡面有 `onion.toml`、放在 `src/` 的原始碼，以及放在 `tests/` 的測試。除此之外不需要任何設定。

單一檔案不需要專案：`onion file.on` 就會[執行它](script-runner.md)。

<!-- en: 3513672f8c -->
## 快速開始

```bash
onion new hello
cd hello
onion run
onion test
```

`onion new hello` 會建立：

```text
hello/
├── onion.toml
├── src/
│   └── main.on
└── tests/
    └── main_test.on
```

產生的輸出都放在 `hello/target/`，用 `onion clean` 就能刪除。它不會初始化 Git 儲存庫，也絕不會覆寫既有的路徑。

產生的專案設定檔：

```toml
[package]
name = "hello"
version = "0.1.0"
```

產生的程式：

```onion
def main(): void {
  println("Hello, hello!")
}
```

產生的測試：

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
## 命令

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

`onion help` 列出所有命令，每個命令附一行說明。`onion help <command>` 或 `onion <command> --help` 說明命令的寫法和各選項的意思：

```text
$ onion help package
Write one jar that runs with java -jar, or one native program.

Usage:
  onion package [--native] [-o <file>]

Options:
  --native             Write a program that needs no Java and starts in milliseconds (needs GraalVM)
  -o <file>            Where to write it
```

打錯命令時會得到建議，並以 `2` 結束：

```text
$ onion buidl
error: `buidl` is neither an onion command nor a file.
Did you mean `onion build`?
`onion help` lists the commands.
```

`--` 後面的內容屬於程式：`onion run -- --help` 顯示的是程式自己的說明。

<!-- en: 1f5f4633be -->
### `onion init`

把目前的目錄變成專案：

```text
$ cd notes
$ onion init
Created /home/me/notes/src/main.on
Created /home/me/notes/tests/main_test.on
Created /home/me/notes/onion.toml
```

- **名稱**就是目錄的名稱，其他字元會換成 `-`。也可以用 `onion init <name>` 指定。
- **既有的東西都不會改變。**只有在 `src/` 沒有 `.on` 檔案時才會寫入 `src/main.on`，只有在 `tests/` 沒有測試時才會寫入 `tests/main_test.on`。
- **`src/` 以外的 `.on` 檔案**只會列出，不會移動。請自行移動屬於這個專案的檔案。

<!-- en: 787cf7ca44 -->
### `onion new --web`

改為建立網頁應用程式：具有型別的 JSON API、使用它的網頁，以及一個測試。請參閱[網頁應用程式](../guide/web-apps.md)。

- `onion init --web` 在目前的目錄建立它。
- 如果 `src/`、`tests/` 或 `web/` 已經存在，它會拒絕執行，什麼也不寫入。

<!-- en: 9b0bc14b4d -->
### 當 `onion run` 失敗時

沒有被捕捉的例外會連同檔案、行號，以及通往那裡的呼叫一起回報。結束代碼是 `1`：

```text
$ onion run
src/ink.on:2: error: IllegalArgumentException: negative count: ink
  2 |   if n < 0 { throw new IllegalArgumentException("negative count: " + name) }
  called from src/main.on:2 (main)
  (onion run --verbose shows the full JVM trace)
```

`--verbose` 會加上 Java 的堆疊追蹤。

<!-- en: 60fca02759 -->
### `onion test <name>...`

只執行名稱包含指定文字之一的測試：

```text
$ onion test "adds two"
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
```

- **搜尋的對象**是 `onion test` 印出的名稱：`<file> / <suite> / <test>`。大小寫視為不同。
- **檔案的路徑**會執行整個檔案：`onion test math_test`。
- **沒有測試套件的檔案**只有在路徑相符時才會執行。
- **找不到相符的測試就是錯誤**，結束代碼為 `1`，所以打錯的名稱不會看起來像成功。
- 所有測試檔案仍然都會編譯。無法編譯的檔案只會提示一下，除非它的路徑相符。
- 宣告了測試套件的檔案會被啟動，以便找出其中的測試，所以它自己的頂層程式碼會執行。

<!-- en: 3e48279e8b -->
### `onion test --report-xml`

把結果寫成 JUnit XML，讓 CI 能顯示哪些測試失敗：

```bash
onion test --report-xml target/test-reports/junit.xml
```

摘要和結束代碼維持不變。無法寫入報告本身就是一個錯誤。

<!-- en: d5878a8ef2 -->
### `onion test --coverage`

顯示測試執行了 `src/` 的哪些行：

```text
$ onion test --coverage
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
Line coverage: 83.3% (35 of 42 lines)
Wrote /home/me/calc/target/coverage/index.html and /home/me/calc/target/coverage/cobertura.xml
```

| 檔案 | 對象 |
|---|---|
| `target/coverage/index.html` | 人：每個檔案的比例，以及標出哪些行執行過、哪些沒有的原始碼 |
| `target/coverage/cobertura.xml` | CI：Cobertura 格式，GitLab、Jenkins、Azure DevOps 和 Codecov 都能讀取 |

- **只計算有程式碼的行。**空白行、註解和右大括號都不算。
- **一行中只要有任何程式碼執行過，就算執行過。**寫在同一行的 `if a { b() } else { c() }` 不會說明執行了哪個分支。
- **指定測試名稱時**，報告只涵蓋那些測試。每次執行都會取代報告。
- **不測量的部分：**測試本身、相依套件、欄位的初始值，以及測試以另一個行程啟動的程式。
- 結束代碼仍然只表示測試是否通過。

<!-- en: 44bb7890e0 -->
### `onion check`

不執行任何東西，就找出錯誤和警告：

```text
$ onion check
src/main.on:3:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  3 | val x: Int = "s"
    |              ~~~
Checked 12 file(s): 1 error(s), 0 warning(s)
```

- **在專案中**，它會檢查 `src/` 和 `tests/` 下的所有檔案。`onion build` 不會編譯測試。
- **指定路徑時**，它會檢查那些腳本和目錄。專案的檔案會和整個專案一起檢查，腳本則單獨檢查。
- **您的程式碼不會執行，**也不會在專案中寫入任何東西。建置時會求值的契約述詞也不會求值：`onion build` 仍可能回報 `E0113`。以路徑或 git 相依的其他 Onion 專案是例外：它們會像建置時一樣先建置。
- 有錯誤時，**結束代碼**是 `1`。加上 `--deny-warnings`，有警告時也會是 `1`。
- **`--hook`** 供程式設計代理程式在編輯之後使用：[搭配 AI 代理程式使用 Onion](ai-agents.md#checking-from-another-agent)。

| `--format` | 對象 |
|---|---|
| `text` | 人。這是預設值 |
| `json` | 程式：`diagnostics` 包含每則訊息的檔案、位置、嚴重程度、代碼和內容 |
| `github` | GitHub Actions，它會把每則訊息顯示在 pull request 的對應行上 |

<!-- en: bc6826affa -->
### `onion debug`

執行專案（`onion debug run`）、它的測試（`onion debug test <name>`）或腳本，並在例外、指定的行和函式處回報變數。請參閱[除錯](../guide/debugging.md#see-the-variables-without-stepping)。

<!-- en: 16ffc11f1b -->
### `onion explain`

根據所安裝版本的文件，說明錯誤或警告代碼的意思：

```text
$ onion explain E0066
`E0066` — Raw generic type not allowed

A generic type was used without type arguments. ...
```

它不需要網路。在日文的地區設定下，文字會是日文。

<!-- en: 600cb420d4 -->
### `onion mcp`

啟動 Model Context Protocol 伺服器，讓 AI 代理程式可以檢查和執行 Onion 程式碼，並查詢資料。請參閱[搭配 AI 代理程式使用 Onion](ai-agents.md)。

<!-- en: 996cf12e09 -->
### `onion search`

在公開的清單中尋找 Onion 函式庫，並印出加入每個函式庫的命令：

```text
$ onion search claude
onion-llm - Calls Claude and reads the answer back as a typed record
  https://github.com/onion-lang/onion
  onion add org.onion-lang:onion-llm
```

- **每個字詞都必須符合**名稱、說明或位址。大小寫視為相同。沒有指定字詞時，會印出整份清單。
- **只列出 Onion 函式庫。**要找 Java 的函式庫，請到 [central.sonatype.com](https://central.sonatype.com) 搜尋。
- **要加入您的函式庫**，請開一個 pull request，在 [libraries.toml](https://github.com/onion-lang/onion/blob/main/libraries.toml) 加上幾行。它必須在 Maven Central 上，或在有版本標籤的 git 儲存庫中。列在清單上不代表程式碼經過審查。

<!-- en: 43cd83827d -->
### `onion add`

在 `onion.toml` 加入相依套件：

```text
$ onion add com.google.code.gson:gson
Resolving com.google.code.gson:gson:2.15.0
Added "com.google.code.gson:gson" = "2.15.0"
$ onion add --path ../greeter
Added greeter = { path = "../greeter" }
```

- **沒有指定版本時**，它會取用最新的非預先發行版本，先找專案的儲存庫，再找 Maven Central。`group:artifact:version` 可以指定版本。
- **它會先檢查。**無法解析的函式庫不會造成任何改變。
- **已經存在的函式庫**會在原處換成新版本。
- **`--test`** 把它加為[僅供測試使用](#test-dependencies)。
- **`--path <dir>`** 以[另一個 Onion 專案](#another-project-by-path)自己的名稱加入它。
- **`--git <url>`** 以 [git 儲存庫中 Onion 專案](#a-project-from-git)自己的名稱加入它。它會取用最新的版本標籤，例如 `v1.2.0`；用 `--tag` 和 `--rev` 可以指定。
- **檔案的其餘部分維持原樣**，包括註解。

下一次執行 `build`、`run` 或 `test` 時，`onion.lock` 會更新。

<!-- en: 3205442b29 -->
### `onion outdated`, `onion update`

`outdated` 列出有較新版本的相依套件。`update` 會取用其中不應該破壞您程式碼的版本：

```text
$ onion outdated
Library                    Now       Compatible  Newest
com.google.code.gson:gson  2.10.1    2.15.0      2.15.0
com.google.guava:guava     31.1-jre  -           33.8.0-jre
$ onion update
Changed com.google.code.gson:gson from 2.10.1 to 2.15.0
com.google.guava:guava 33.8.0-jre may break your code. To take it: onion update --major com.google.guava:guava
```

- **相容**是指第一個數字相同：2.10 到 2.15。在 1.0 之前，則是指前兩個數字相同：0.4.1 到 0.4.9。這只是慣例，函式庫不一定遵守，所以請執行您的測試。
- **`--major`** 不管數字為何，都取用最新的版本。
- **名稱**可以限制更新的範圍：`onion update gson`。兩個函式庫的短名稱相同時，請寫 `group:artifact`。
- **全有或全無。**如果新版本無法一起解析，`onion.toml` 會維持原樣。
- **git 相依套件**會移到較新的版本標籤。使用 `rev` 或 `path` 的則不會變動。
- **會跳過預先發行版本**，除非您正在使用。變體不會改變：`-jre` 絕不會變成 `-android`。

<!-- en: 2a9c845e1d -->
### `onion remove`

從 `onion.toml` 移除相依套件：

```text
$ onion remove gson
Removed "com.google.code.gson:gson" = "2.15.0"
```

<!-- en: 74f9f7421d -->
### `onion generate migration`, `onion db:`

一步一步地變更資料庫的資料表。[資料庫指南](../guide/database.md#change-the-schema)說明如何使用它們，[參考文件](../reference/stdlib.md#schema-migrations)則說明遷移中可以寫什麼。

```text
$ onion generate migration AddEmailToUsers email:string:uniq
Created db/migrate/20261223093000_add_email_to_users.on
$ onion db:migrate --database jdbc:sqlite:app.db
```

- **名稱決定寫入的內容。**`Create<Table>`、`Add<What>To<Table>` 和 `Remove<What>From<Table>` 會使用所給的欄位。其他名稱會得到空的 `change`。
- **欄位**寫成 `<name>:<type>`。型別後面的 `!` 表示禁止 NULL。最後加上 `:index` 或 `:uniq` 會加入索引。型別有 `string`、`text`、`integer`、`bigint`、`float`、`decimal`、`boolean`、`date`、`time`、`datetime`、`binary`、`json`、`uuid` 和 `references`。
- **檔案的名稱**由 UTC 時間和類別的名稱組成。類別使用其他名稱時，建置會失敗。
- **資料庫**由 `--database <url>` 指定，否則使用 `DATABASE_URL`。兩者都接受 JDBC 位址、`postgres://user:password@host/name`、`mysql://...`、`mariadb://...` 或 `sqlite:<file>`。它的驅動程式必須在 `[dependencies]` 中。
- `db:migrate --to <version>` 向前或向後移到某個版本。`--to 0` 會撤銷全部。
- `db:rollback` 和 `db:migrate:redo` 接受 `--steps <n>`。
- 這三個命令執行後，如果資料表有變更，就會寫入 **`db/schema.on`**。`--no-dump` 則不動它，適合沒有原始碼樹的伺服器。`db:schema:dump` 隨時都能寫入它。
- `db:schema:load` 在空的資料庫中建立 `db/schema.on` 的資料表。`db:seed` 執行 `db/seeds.on`，這個檔案由 `onion generate seeds` 建立。`db:setup` 兩者都做。
- `--verbose` 會在錯誤中加上 Java 的堆疊追蹤。

<!-- en: 6ad80e04ef -->
### `onion package`

把專案寫成一個只要有 Java 17 或更新版本就能執行的 jar。執行的地方不必安裝 Onion：

```text
$ onion package
Packaged /home/me/hello/target/hello-0.1.0.jar
$ java -jar target/hello-0.1.0.jar
Hello, hello!
```

- **檔案**是 `target/<name>-<version>.jar`。`-o <file.jar>` 會寫到別處，路徑相對於目前的目錄。
- **jar 中包含**專案的類別、解析後的相依套件，以及 Onion 的執行階段函式庫。不包含編譯器。
- **它啟動的就是 `onion run` 啟動的程式**，所以專案必須剛好有一個[進入點](#entrypoint-convention)。引數會直接傳給程式：`java -jar app.jar --help`。
- `main` 傳回非零的數字或拋出例外時，**結束代碼**是 `1`。沒有被捕捉的例外會印出 Java 的堆疊追蹤。
- **相同的輸入產生相同的位元組。**項目的時間和順序都是固定的。

相依套件的 jar 會合併到同一個 jar 中：

| 出現在多個 jar 中的項目 | 處理方式 |
|---|---|
| `META-INF/services/*` | 提供者清單會接在一起 |
| 其他檔案 | 依類別路徑的順序，第一個優先 |
| jar 的簽章、資訊清單或 `module-info.class` | 不包含 |

<!-- en: bfd8c085e9 -->
#### 原生程式

`onion package --native` 會寫出一個執行檔，它不需要 Java，幾毫秒內就能啟動：

```text
$ onion package --native
Building hello with native-image. This takes a minute or two.
Packaged /home/me/hello/target/hello
$ ./target/hello
Hello, hello!
```

它需要 JDK 21 或更新版本的 [GraalVM](https://www.graalvm.org/downloads/) 所附的 `native-image`。Onion 會依序在 `GRAALVM_HOME`、`JAVA_HOME` 和 `PATH` 中尋找。

|  | `onion package` | `onion package --native` |
|---|---|---|
| 執行環境 | 任何有 Java 17 的系統 | 與建置時相同的系統和處理器 |
| 啟動 | 約 0.1 秒以上 | 幾毫秒 |
| 長時間的計算 | 較快：JVM 會在執行時最佳化 | 通常較慢 |
| 適合 | 伺服器、資料處理工作 | 命令列工具、小型容器 |

**以名稱尋找類別的函式庫可能會在執行時失敗。**許多函式庫都附有 `native-image` 需要的清單。沒有附的，請參閱[它的指南](https://www.graalvm.org/latest/reference-manual/native-image/metadata/)。Onion 自己的函式庫、記錄和 JSON 不需要任何設定。

<!-- en: f17562d822 -->
### `onion publish`

把函式庫放到 Maven Central，任何人都能用 `onion add group:name` 加入它。如果想不用帳號就分享，[git 儲存庫](#a-project-from-git)就夠了。

**只需一次：**

1. 登入 [central.sonatype.com](https://central.sonatype.com) 並驗證一個命名空間。用 GitHub 登入會得到 `io.github.<user>`。
2. 在 [central.sonatype.com/usertoken](https://central.sonatype.com/usertoken) 建立使用者權杖。把它的兩個部分分別設給 `CENTRAL_USERNAME` 和 `CENTRAL_PASSWORD`。
3. 用 `gpg --gen-key` 產生 GPG 金鑰，並把公開的那一半送到金鑰伺服器：`gpg --keyserver keyserver.ubuntu.com --send-keys <key id>`。`gpg` 會詢問通行片語；在它無法詢問的地方（例如 CI），請設定 `PGP_PASSPHRASE`。
4. 在 `onion.toml` 中說明這個函式庫。每個鍵都是必要的：

```toml
[publish]
group = "io.github.someone"
description = "Greets people"
license = "MIT"                      # an SPDX name; "MIT OR Apache-2.0" for a choice
repository = "https://github.com/someone/greeter"
developer = "Some One"
```

**每個版本：**

```text
$ onion publish --dry-run
Checked io.github.someone:greeter:1.0.0. Nothing was signed or uploaded:
  target/publish/io/github/someone/greeter/1.0.0/greeter-1.0.0.jar
  ...
$ onion publish
Uploaded io.github.someone:greeter:1.0.0 as deployment 2f6c...
Maven Central accepted io.github.someone:greeter:1.0.0. Press Publish to release it, for good: https://central.sonatype.com/publishing/deployments
```

- **發行是永久的。**既不能修改也不能刪除。所以 `onion publish` 會停在最後一步之前，由您在網頁上按下 Publish。`--release` 會連這一步也一併完成。
- **`--dry-run`** 不需要帳號，也不需要金鑰。之後 `target/publish` 就是一個 Maven 儲存庫：在另一個專案的 [`[[repositories]]`](#repositories) 中寫上它的 `file:` URL，就能試用這個函式庫。
- **發佈的內容：**類別、包含相依套件的 POM、原始碼，以及 `onion doc` 產生的頁面。使用者可以用名稱呼叫函式庫的頂層函式。
- **每個檔案都需要 `module`。**沒有的話，類別可能會和其他函式庫的類別衝突。
- **不包含專案自己的程式：**也就是 `onion run` 啟動的檔案。函式庫不能使用它。
- **相依套件也必須已經發佈。**`path` 和 `git` 相依套件以及快照版本都會被拒絕。

<!-- en: db99ae7e8c -->
### `onion fmt`

整理空白。在專案中，它會格式化 `src/` 和 `tests/` 下的所有檔案：

```bash
onion fmt
```

指定路徑時，它會格式化那些檔案和目錄，在專案之外也可以：

```bash
onion fmt scripts/
```

`--check` 不寫入任何東西，只列出會改變的檔案，如果有的話就以 `1` 結束。可以在 CI 中使用：

```bash
onion fmt --check
```

| 它會改變 | 之前 | 之後 |
|---|---|---|
| 逗號或點前面的空白 | `f(a , b)` | `f(a, b)` |
| 負號後面的空白 | `f(- 1)` | `f(-1)` |
| 檔案結尾缺少的換行 |  | 加上 |

其他一切連一個位元組都不會改變：

- **縮排。**一行可能不靠括號就延續上一行，所以無法從大括號判斷正確的縮排。
- **換行。**換行可能結束一個陳述式，移動它可能會改變程式。
- **括號周圍的空白。**它們常用來對齊各欄。

寫入檔案之前，它會檢查新的文字和舊的文字具有相同的語彙單元和註解。如果不同，檔案會維持原樣，命令則回報一個錯誤。

<!-- en: c649cc5f66 -->
### `onion migrate`

改寫舊版 Onion 接受的程式碼，讓它在今天能夠編譯。它會直接修改檔案，並印出每項變更：

```bash
onion migrate scripts/
```

```text
scripts/old.on:5:3: ret -> yield
Migrated 1 of 4 file(s)
```

| 項目 | 之前 | 之後 |
|---|---|---|
| 模式比對 | `select n { case 1, 2: a() else: b() }` | `n match { case 1 \| 2 => a() case _ => b() }` |
| 物件本身 | `self` | `this` |
| 函式型別 | `Function1[Int, Int]` | `Int -> Int` |
| `do` 區塊的最後一個值 | `ret a + b` | `yield a + b` |
| 隨機整數 | `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)` |
| 記錄的 `law` | `law rt(p: Pt) { e }` | `public: static def rt(p: Pt): Boolean ensures result = e` |
| `example` | `example { e }` | `static def example1(): Boolean ensures result = e` |

- **請把同一個程式的檔案一起指定：**`onion migrate src/ tests/`。互不相關的腳本請一次遷移一個。指定目錄時會在其中尋找 `.on` 檔案。
- **`--check`** 不寫入任何東西，只印出會改變的內容，如果有的話就以 `1` 結束。
- **只改變程式碼。**字串、註解和空白維持原樣。字串中 `#{...}` 裡的程式碼也會改變。
- **由編譯器決定。**像 `ret` 或 `self` 這樣的舊字詞可能是您自己取的名稱，這時只有在檔案照原樣無法編譯、修改後可以編譯的情況下才會修改。
- **它不會猜測。**它無法決定的部分，會連同行號和編譯器的錯誤一起印出，檔案則維持原樣。這時結束代碼是 `1`。請修正那個錯誤，或手動修改那一行。
- **`-classpath <path>`** 指定來自別處的類別，例如函式庫的 jar。

[遷移到 1.0](../migration/pre-1.0.md) 說明每一項變更，包括無法自動改寫的部分。

<!-- en: 535f6fe38b -->
### `onion doc`

把 API 文件寫成 HTML。在專案中，它會把 `src/` 的文件寫到 `target/doc`：

```bash
onion doc
```

`-d <dir>` 會寫到別處。指定原始檔時，在專案之外也能使用：

```bash
onion doc -d api src/main.on src/util.on
```

頁面會顯示類別、介面、記錄、列舉和方法上的註解 `/** … */`。

<!-- en: 41bb212611 -->
### 命令可以在哪裡執行，以及結束代碼

專案命令會先在目前的目錄尋找 `onion.toml`，再逐層往上尋找。所以在 `src/` 或專案的任何其他目錄中也能使用。

| 結束代碼 | 意思 |
|---|---|
| `0` | 成功 |
| `1` | 專案、專案設定檔、建置、測試或程式失敗 |
| `2` | 命令列有誤 |

<!-- en: 7cea14741c -->
## 專案設定檔

`onion.toml` 需要 `[package]` 和兩個鍵：

- `name`：以字母開頭，後面接字母、數字、`_` 和 `-`。
- `version`：[SemVer 2.0](https://semver.org/spec/v2.0.0.html) 的版本，例如 `0.1.0`。

Onion 不認識的鍵或資料表是錯誤，所以打錯的名稱不會被忽略。

<!-- en: 08007a2308 -->
### `[dependencies]`

來自 Maven 的函式庫，每行一個，寫成 `"group:artifact" = "version"`：

```toml
[package]
name = "report"
version = "0.1.0"

[dependencies]
"org.postgresql:postgresql" = "42.7.3"
"com.fasterxml.jackson.core:jackson-databind" = "2.17.0"
```

- **名稱要加上引號，**因為其中有冒號。
- **版本必須精確。**範圍（`[1.0,2.0)`）、`1.+`、`LATEST`、`RELEASE` 和 `latest.*` 都是錯誤。可以使用 `-SNAPSHOT` 版本。
- **函式庫所需要的函式庫**在編譯和執行時都會一併加入。
- **找不到的函式庫**會讓建置失敗，並顯示指出其名稱的訊息。

單一腳本則在開頭寫 `//> using dep "group:artifact:version"`：請參閱[腳本執行器](script-runner.md)。

<!-- en: 8ac4858a26 -->
### `[test-dependencies]`

只有測試使用的函式庫，寫法與 `[dependencies]` 相同：

```toml
[test-dependencies]
"com.h2database:h2" = "2.3.232"
```

`onion add --test com.h2database:h2` 會幫您寫入這個項目。

- **`onion test` 和 `onion check`** 會將它們用於 `tests/` 中的檔案，編輯器也一樣。
- **`build`、`run`、`package` 和 `publish`** 會忽略它們。它們不會被下載，不會放進打包的 jar，也不會要求您的函式庫的使用者安裝。
- **以程式的版本為準。**兩者需要同一個函式庫時，測試會使用程式執行時的版本。如果那不是您寫的版本，第一次執行時會印出提示。
- **`onion.lock` 會固定它們**，放在自己的部分 `[test]` 中。`[dependencies]` 改變時會丟棄那個部分，所以提交檔案之前請執行 `onion test`。
- 同一個函式庫同時出現在兩個資料表是錯誤。以路徑或 git 指定的專案也是錯誤：請寫在 `[dependencies]` 中。

<!-- en: bc5451d4ac -->
### 以路徑指定另一個專案

`[dependencies]` 也可以用目錄指定另一個 Onion 專案：

```toml
[dependencies]
greeter = { path = "../greeter" }
```

鍵是那個專案的 `onion.toml` 中的 `name`。路徑相對於這個專案的 `onion.toml`。

```onion
// greeter/src/greet.on
def shout(s: String): String = s.toUpperCase()

// app/src/main.on
println(shout("hello"))
```

- **可以使用的東西：**它的類別，以及可以用名稱呼叫的頂層函式。不包含它自己的程式（`onion run` 會啟動的檔案）中的函式。
- **何時建置：**`build`、`run`、`test` 和 `package` 會先建置它，就像在它的目錄中執行 `onion build` 一樣。那裡有變更時，這個專案也會重新建置。
- **它自己的相依套件會一併加入**，包括路徑和 Maven 座標。Maven 的部分會記錄在這個專案的 `onion.lock` 中。兩個專案要求同一個函式庫的不同版本時，使用較新的版本。
- **類別名稱不能相同。**兩個專案中都有的類別是錯誤，訊息會指出它的名稱。檔案的頂層程式碼也算一個類別：兩個專案都有 `util.on` 時，會因 `utilMain` 而衝突。請改名，或在檔案開頭寫 `module <name>`。兩個 `src/main.on` 程式則沒問題，只要沒有其他東西使用函式庫的那一個。
- 專案互相循環相依是錯誤。

<!-- en: 78750e408d -->
### 來自 git 的專案

git 儲存庫中的 Onion 專案也可以作為相依套件。不需要有人把它發佈到任何地方：

```toml
[dependencies]
greeter = { git = "https://github.com/someone/greeter", tag = "v1.0.0" }
```

```text
$ onion run
Fetching https://github.com/someone/greeter v1.0.0
Hello, app
```

使用方式與[以路徑指定的專案](#another-project-by-path)相同。要以這種方式分享函式庫，請把它推送上去，讓 `onion.toml` 位於儲存庫的最上層，並為提交加上標籤。

- **`tag` 或 `rev`：**擇一指定。`rev` 是完整的提交，共 40 個十六進位數字。不接受分支，因為分支會移動。
- **URL** 是 `https://`、`ssh://`、`git@host:path` 或 `file://`。私人儲存庫可以搭配您自己的 ssh 金鑰和 git 憑證輔助程式使用。URL 中含有密碼時會被拒絕。
- **`onion.lock` 會記錄**每個標籤的提交。之後標籤被移動，在您刪除 `onion.lock` 之前也不會有任何改變。
- **必須安裝 `git` 命令。**只有在這台電腦還沒有某個提交時才會用到它。檔案保存在 Onion 的快取目錄中，所以 `onion clean` 之後不會重新擷取。
- **兩個函式庫要求第三個函式庫的不同版本**是錯誤。請把要使用的版本加到您自己的 `[dependencies]`，以您的項目為準。它也可以是 `path`，方便試用您自己的修改。
- 函式庫只能以路徑指定自己儲存庫內的其他專案。不會擷取 git 子模組，也不會跟隨符號連結。

<!-- en: 60f921ed58 -->
### `[[repositories]]`

更多 Maven 儲存庫。會依照所寫的順序搜尋，並且**先於** Maven Central：

```toml
[[repositories]]
url = "https://nexus.example.com/repository/maven-public"
```

URL 是絕對的，以 `http`、`https` 或 `file` 開頭。每個儲存庫寫一個 `[[repositories]]`。

<!-- en: 8794df4ab6 -->
### 函式庫保存在哪裡

下載的函式庫保存在 Onion 快取目錄下的 `ivy/`，所有專案共用。`ONION_CACHE_DIR` 可以更改那個目錄。來自 `file` 儲存庫的函式庫會直接在原處使用。

<!-- en: 59a8163c6b -->
### `onion.lock`

建置時會在 `onion.toml` 旁邊寫入 `onion.lock`。**請提交它**，這樣每個人都會用相同的函式庫建置。

- **它會記錄**每個函式庫的版本和 SHA-256，包括您的函式庫所需要的函式庫。
- 變更 `[dependencies]` 中的版本或儲存庫時，**它會重新寫入**。變更各行的順序則不算。
- **對於 [git 相依套件](#a-project-from-git)**，它會保存標籤當時所代表的提交。
- **`onion clean` 不會動它。**
- 建置找到函式庫之後，**就不需要網路**，直到鎖定檔改變、函式庫檔案遺失，或您執行 `onion clean`。

檔案的內容與鎖定檔所寫的不同時，建置會停止：

```text
error: Resolved dependencies do not match onion.lock:
different bytes for the same file:
  postgresql-42.7.3.jar
    locked 8f3a...
    found  1c90...
A published version's bytes should never change. Check the repository, or delete onion.lock
to accept what it is serving now.
```

版本不同時也會停止：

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
## 原始碼配置

| 檔案 | 內容 |
|---|---|
| `src/**/*.on` | 程式。至少需要一個 |
| `db/migrate/`, `db/schema.on`, `db/seeds.on` | 也是程式的一部分：[資料庫](../guide/database.md) |
| `tests/**/*_test.on` | 測試。沒有也可以 |

不會跟隨符號連結。

<!-- en: d647ebb9d6 -->
## 建置快取

`onion build` 會編譯專案一次，並把結果保存在 `target/`。`run` 和 `test` 也會使用它：

```text
$ onion build
Built hello (1 classes)
$ onion build
Built hello (cached)
```

- 原始碼、`onion.toml`、函式庫、Java 版本或 Onion 本身改變時，**會重新編譯全部**。不需要為此執行 `onion clean`。
- **失敗的建置**會保留上一次成功時的類別。

<!-- en: 11ca4b4626 -->
## 進入點慣例

`onion run` 會啟動 `src/` 中唯一一個作為程式的檔案：

1. `src/main.on`，如果它的頂層有陳述式，例如 `println("hi")` 或 `val n = 1`。
2. 宣告了頂層函式 `main` 的檔案。
3. 宣告了頂層 `tool`，而且頂層既沒有 `main` 也沒有陳述式的檔案。

沒有這樣的檔案，或有不只一個時，它會停止並說明找到了什麼。

`--` 後面的引數會傳給程式。這時 [tool](../guide/tools.md) 的回應方式和在腳本中一樣：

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

用法那一行會顯示專案的名稱。

<!-- en: 58c0e45301 -->
## 測試

<!-- en: 4448331518 -->
### 在 Onion 中撰寫具名的測試

把這段存成 `tests/math_test.on`，然後執行 `onion test`。標準函式庫包含 `onion.test.FunSuite`，不需要外部的測試框架。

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

建構子會登記測試案例，`run()` 會依宣告的順序執行它們。判斷提示失敗不會妨礙下一個案例執行。每個案例在終端機和 `--report-xml` 中都有自己的結果。整個檔案共用一份擷取的輸出，在失敗或使用 `--verbose` 時顯示一次。

- `assert(condition)` 可以加上選用的訊息。`fail(message)` 會立即失敗。
- `assertEquals(actual, expected)` 和 `assertNotEquals(actual, expected)` 會比較值，包括陣列。
- `intercept(ExceptionType::class) { ... }` 會傳回符合的例外。出現不同的例外或沒有例外時，測試就會失敗。
- 需要準備和清理時，請覆寫 `beforeAll()`、`beforeEach()`、`afterEach()` 或 `afterAll()`。即使失敗也會執行清理。
- `evaluate()` 會傳回各個結果而不印出。在 CLI 中請使用 `run()`。
- 單獨的檔案可以用 `onion tests/math_test.on` 執行。所有案例執行完之後，它會拋出第一個失敗。
- 失敗時會顯示訊息和原始碼中的行。對 `onion` 加上 `--stacktrace` 可以得到完整的 JVM 追蹤。

<!-- en: 893f229005 -->
### 以檔案為單位的測試

測試檔案不一定要有測試套件。執行到結尾就算通過：

```onion
// src/main.on
def twice(n: Int): Int = n * 2

// tests/main_test.on
Assert::equals(42, twice(21))
```

測試可以用名稱呼叫專案的類別和頂層函式：

- 測試檔案自己宣告的函式優先於專案的函式。
- 專案中有兩個檔案都宣告了適用的函式時，呼叫會是 E0005。
- 專案的頂層陳述式不會在測試中執行。因此，被呼叫的函式讀取頂層的 `var` 時，會得到 `0`、`false` 或 `null`。讀取 `val` 時也一樣，除非它的值是常數，例如 `val limit = 10`。
- 測試看不到其他測試檔案的函式。

檔案會依名稱的順序一個接一個執行。一個失敗不會讓其他的停止。測試印出的內容會在失敗時或使用 `--verbose` 時顯示。失敗會指出行號：

```text
$ onion test
test tests/summary_test.on ... FAILED

1 tests, 0 passed, 1 failed
error: tests/summary_test.on:4: AssertionError: Expected true but was false
  4 | Assert::isTrue(words.size == 4)
```

<!-- en: 47585c308f -->
## 清除

`onion clean` 只刪除專案的 `target/` 目錄，不會刪除其他東西：

```text
$ onion clean
Cleaned target
```

`target` 是符號連結時，它會拒絕執行。

<!-- en: de49c232a8 -->
## 與腳本和 REPL 的相容性

命令的名稱只有作為第一個引數，而且寫得完全相同時才算數。`onion build.on` 會執行腳本 `build.on`，`onion repl` 會啟動 [REPL](repl.md)。

<!-- en: 281edc49a2 -->
## 尚未支援

專案目前還不能做到這些：

- 在一個專案中有多個模組或工作區；請改用[路徑](#another-project-by-path)
- 使用 `src/` 和 `tests/` 以外的目錄
- 只編譯有變更的檔案
- 檔案變更時自動重新執行；腳本可以用 `onion --watch` 做到
- 在 `onion.toml` 中寫腳本或掛鉤

<!-- en: 1c65830e39 -->
## 下一步

- [腳本執行器（onion）](script-runner.md) - 直接執行單一 Onion 檔案
- [編譯器（onionc）](compiler.md) - 編譯成類別檔
- [REPL 殼層](repl.md) - 互動式程式設計
