<!-- en: 3e830ef17f -->
# 開發指南

如何修改編譯器、函式庫或文件，以及如何檢查所做的修改。

<!-- en: c6144136c5 -->
## 開始之前

<!-- en: 7d19e7915b -->
### 必要條件

- JDK 17 或更新版本
- Git
- 文字編輯器。`vscode-onion/` 中的 VS Code 擴充功能可以為 `.on` 檔案上色

<!-- en: f915ecbf92 -->
### 複製儲存庫

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

<!-- en: a8f178ac89 -->
### 建置專案

```bash
./build.on build
```

這會下載相依套件，並把編譯器建置到 `target/standalone/dist`。在 Windows 上，請執行 `java -jar bootstrap/seed/onion-seed.jar build.on build`。[從原始碼建置](building.md)列出了所有任務。

<!-- en: 0beceb94d8 -->
## 專案結構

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
## 開發流程

<!-- en: 36218d9ec0 -->
### 1. 建立功能分支

```bash
git checkout -b feature/my-new-feature
```

<!-- en: 4b9ec5e013 -->
### 2. 進行修改

編譯器的修改和測試都用 Onion 撰寫。請加入一個沒有您的修改就會失敗的測試。

<!-- en: febd6eea24 -->
### 3. 建置

```bash
./build.on build
```

<!-- en: 12e523e77c -->
### 4. 執行測試

工作期間，只要[執行您動到的套件](building.md#one-suite)。在開啟 PR 之前，請執行全部測試：

```bash
./build.on test
```

<!-- en: 7077923d57 -->
### 5. 手動測試

```bash
# Run a script
target/standalone/dist/bin/onion run/Hello.on

# Or compile it to class files
target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 6f791bd859 -->
### 6. 保持風格一致

請與周圍的程式碼保持一致：縮排用 2 個空格，每行不超過 120 個字元。

<!-- en: 4a5fb4daa1 -->
### 7. 提交修改

```bash
git add .
git commit -m "fix(server): answer HEAD for a file"
```

<!-- en: ccaa147498 -->
### 8. 推送並建立 PR

```bash
git push origin feature/my-new-feature
```

接著在 GitHub 上建立 Pull Request。

<!-- en: 93e0241dcd -->
## 常見的開發工作

<!-- en: 567ef6380b -->
### 修改剖析器

在 `src/main/onion-late/onion/compiler/parser/` 中修改含有該規則的檔案。接著建置，並執行 `FastPathParserParity_test.on` 和 `ErrorRecoveryParity_test.on`。

<!-- en: e15621b8b6 -->
### 加入語言功能

1. 修改 `parser/` 中含有該規則的檔案。
2. 修改 `AST.on`，必要時也修改 `TypedAST.on`。
3. 修改 `Typing.on` 和 `typing/` 底下的型別檢查。
4. 修改 `backend/BytecodeGenerationPhase.on` 和 `backend/asm/` 中的位元組碼產生。
5. 加入測試，並執行 `./build.on test-bootstrap`。

若要在編譯器本身使用新語法，請先建置一個支援它的編譯器，再用 `./build.on update-seed` 更新種子。

<!-- en: 6a46ef35d0 -->
### 加入測試

建立 `src/test/onion/tests/MyFeature_test.on`。建置會執行該目錄下的每個 `*_test.on` 檔案。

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

先建置編譯器，再執行測試：

```bash
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/MyFeature_test.on
```

<!-- en: 9169eb11fc -->
### 為編譯器除錯

查看某個階段產生的結果：

| 指令 | 顯示的內容 |
|---|---|
| `onionc --dump-ast file.on` | 剖析後的語法樹 |
| `onionc --dump-typed-ast file.on` | 型別檢查後語法樹的摘要 |
| `onionc --profile-compile file.on` | 每個階段所花的時間 |
| `javap -c -p Name.class` | 位元組碼 |

代碼為 `I0000` 的錯誤是編譯器的臭蟲。訊息會指出失敗的階段。

您也可以連接 JVM 除錯器。以下指令會在連接埠 5005 等待連線：

```bash
ONION_JAVA_OPTS=-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005 \
  target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 1079f1f0d1 -->
## 程式碼的組織

[編譯器架構](../reference/compiler-architecture.md)逐一介紹各個階段，並列出每個階段的檔案。

<!-- en: 966372983f -->
## 測試策略

測試是以 `onion.test.FunSuite` 為基礎的 Onion 類別。`src/test/onion/src` 中的輔助類別擴充了它：

| 繼承的類別 | 用來測試 |
|---|---|
| `ShellSuite` | 程式的回傳值（`runScript`）或輸出（`captureScript`） |
| `CompilerSuite` | 診斷訊息：`errorCodes`、`errorMessages`、`errors` |
| `HintSuite` | 英語和日語訊息中的提示 |
| `CliSuite` | 命令列工具 |
| `CorpusSuite` | 本儲存庫中的檔案，例如 `run/` 和 `docs/` |

錯誤訊息會隨地區設定而改變，CI 會以英語和日語各執行一次測試。請檢查 `E0000` 這樣的錯誤代碼，不要檢查訊息文字。

完整執行時也會編譯範例程式和文件中的範例。

<!-- en: 060d66a4f3 -->
## 文件

<!-- en: db6d50f783 -->
### 程式碼文件

請為公開的 Onion API 撰寫文件註解。

```onion
/** Return generated classes or diagnostics for the given files. */
def compile(fileNames: String[]): CompilationOutcome = compileDetailed(fileNames).toOutcome()
```

<!-- en: 0c598335f6 -->
### 使用者文件

請在同一個 PR 中修改 `docs/` 的頁面和 `docs/ja/` 的日語頁面。在有幫助的地方提供程式碼範例；測試會編譯它們。

<!-- en: 966f6ea5e7 -->
### 翻譯

請只編輯英語和日語頁面，不要更動其他語言。其他語言會逐節跟隨英語版：

- 每個譯好的小節都標明它所依據的英語文字：`<!-- en: 0123456789 -->`。
- 英語小節改變後，網站會在該處顯示新的英語文字。
- 因此譯文永遠不會過時，也永遠不會擋住您的 PR。

把網站工具編譯一次，然後使用它的 `translate` 指令：

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
alias site='java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main'
site translate                                # what is left to translate, by language
site translate es                             # put the new English text into the Spanish pages
site translate es guide/shapes.md             # start a new page
site build                                    # check and write the site
```

1. `translate` 會用 `todo` 標記每個待翻譯的小節：`<!-- en: 0123456789 todo -->`。
2. 翻譯標記下方的文字，然後刪除 `todo` 這個詞。標記的其餘部分請保留。
3. 程式碼、連結和標題層級請保持原樣。程式碼中的註解可以翻譯。`site build` 會回報其他任何差異。

**新增一種語言**需要三樣東西：在 `docs/site.json` 的 `translations` 底下加入它的代碼，一個含有語言名稱、選單用語和頁面標題的 `docs/<code>/language.json`，以及一個 `docs/<code>/index.md`。

<!-- en: 5eba3c031f -->
## 提交與 Pull Request

[CONTRIBUTING.md](https://github.com/onion-lang/onion/blob/main/CONTRIBUTING.md) 說明如何為提交命名、Pull Request 需要什麼，以及之後的流程。安全性問題請依照 [SECURITY.md](https://github.com/onion-lang/onion/blob/main/SECURITY.md) 的說明回報，絕對不要寫在 issue 中。

<!-- en: fe87a5f758 -->
## 發行流程

步驟請見 [RELEASING.md](../RELEASING.md)。

<!-- en: 28b031ee7a -->
## 下一步

- [從原始碼建置](building.md) - 詳細的建置說明
- [編譯器架構](../reference/compiler-architecture.md) - 編譯器的內部結構
- [語言規格](../reference/specification.md) - 語言細節
