<!-- en: b887ec83ad -->
# 編譯器架構

Onion 編譯器分七個階段把 `.on` 檔案轉成 JVM 位元組碼。它本身就是用 Onion 寫成的。

<!-- en: c2585966fd -->
## 概觀

```
.on files
    ↓
[1] Parsing                      → untyped AST
    ↓
[2] Rewriting                    → simpler untyped AST
    ↓
[3] Typing                       → typed AST
    ↓
[4] TailCallOptimization         → typed AST
    ↓
[5] MutualRecursionOptimization  → typed AST
    ↓
[6] BytecodeGeneration           → class files
    ↓
[7] ContractChecks
```

`pipeline/PipelineRunner.on` 依序執行各個階段。某個階段發現錯誤時，編譯就此停止。某個階段當掉時，會回報為 `I0000`，並附上該階段的名稱。

若要查看每個階段花費的時間，請用 `--profile-compile` 編譯。

<!-- en: 88821731d4 -->
## 原始碼的位置

編譯器分在兩棵原始碼樹中，因為[建置](../contributing/building.md#how-the-build-works)會先編譯其中一棵：

| 原始碼樹 | 內容 |
|---|---|
| `src/main/onion/onion/compiler/` | 掃描器、兩種語法樹、類別的查找、錯誤值 |
| `src/main/onion-late/onion/compiler/` | 各個階段本身 |

以下路徑都從其中一棵樹的 `onion/compiler/` 開始。

<!-- en: 9fd482972c -->
## 階段 1：剖析

剖析器是手寫的遞迴下降剖析器。它讀取 `parser/OnionScanner.on` 產生的記號，並建立在 `AST.on` 中定義的無型別 AST。

文法分散在 `parser/` 的各個檔案中：

| 檔案 | 剖析的內容 |
|---|---|
| `TypeParser.on` | 型別和參數 |
| `LiteralParser.on` | 數字和字串 |
| `ExpressionParser.on` | 運算子、呼叫、lambda |
| `StatementParser.on` | 區塊、控制流程、模式 |
| `DeclarationParser.on` | 函式、型別、成員 |
| `OnionFastParser.on` | 整個檔案及其匯入 |

剖析失敗時，`OnionSourceParsing.on` 會以復原模式再執行一次剖析器。這一次會收集多個語法錯誤，而不只是第一個。

<!-- en: 9676dbb48f -->
## 階段 2：改寫

`rewrite/OnionRewriting.on` 在還不知道任何型別時，把便利的語法變成較簡單的語法：

| 寫法 | 改寫它的檔案 |
|---|---|
| 帶參數的 `main`、`tool` | `CommandLineRewriting.on` |
| `from re"..."`, `derive!`, `shape` | `RecordRewriting.on` |
| `do[M] { ... }` | `DoRewriting.on` |
| trait 實例 | `TraitRewriting.on` |
| 含有 `case` 的 `enum` | `AdtEnumLowering.on` |

<!-- en: 5f9abc45ca -->
## 階段 3：型別檢查

`typing/TypingRun.on` 對所有檔案執行四輪：

1. `OnionHeaderPass.on` 登記類別、介面、記錄、列舉和別名。
2. `OnionOutlinePass.on` 解析成員、超型別和型別參數。
3. `TypingBodyPass.on` 檢查方法和建構子的主體，並推斷型別。
4. `OnionDuplicationPass.on` 找出重複的成員，以及因型別抹除而變得相同的方法。

接著它會檢查效果和契約。結果是在 `TypedAST.on` 中定義的有型別 AST：每個運算式都有型別，每個名稱都指向它所代表的東西。

`typing/` 中值得認識的檔案：

| 檔案 | 作用 |
|---|---|
| `OnionExpressionDispatch.on` | 把每種運算式交給為它決定型別的程式碼 |
| `OnionNameResolution.on` | 找出一個名稱所代表的型別 |
| `MethodResolution.on` | 在多載之間做選擇 |
| `GenericMethodTypeArguments.on` | 推斷一次呼叫的型別引數 |
| `OnionMethodCalls.on` | 為方法呼叫決定型別 |

類別透過 `ClassTable.on` 查找，區域變數透過 `LocalContext.on` 查找。

<!-- en: 67be83bc16 -->
## 階段 4：尾端呼叫最佳化

`optimization/OnionTailCallOptimization.on` 把在尾端位置呼叫自己的方法變成迴圈。該方法必須是無法被覆寫的：private、static、final，或位於無法被擴充的類別中。

<!-- en: 2afd6b3975 -->
## 階段 5：相互遞迴最佳化

`optimization/OnionMutualRecursionOptimization.on` 把一組相互呼叫的 `@TailRecursive` 方法變成一個迴圈。某一組不符合條件時，它會發出警告 `W0016`。

<!-- en: 1b7f753a7e -->
## 階段 6：程式碼產生

`backend/asm/OnionCodeGeneration.on` 使用 [ASM](https://asm.ow2.io/) 函式庫寫出類別檔。它們可在 Java 17 或更新版本上執行。

| `backend/asm/` 中的檔案 | 作用 |
|---|---|
| `OnionCodeVisitor.on` | 把有型別 AST 的每個節點交給輸出它的程式碼 |
| `MethodEmitter.on` | 寫出一個方法 |
| `OnionLocalSlots.on` | 為區域變數分配槽位 |
| `AsmUtil.on` | 把 Onion 型別對應到 JVM 型別 |

<!-- en: 4a30e2176c -->
## 階段 7：契約檢查

`verification/OnionContractChecks.on` 會執行剛編譯好的程式的某些部分：

- `history` 子句的反例；
- 帶有 `ensures result` 的述詞，使用樣本值；
- 每個 `Shape`：它輸出的內容讀回來必須是同一個值。

只會執行沒有外部效果的程式碼。

<!-- en: 162a4d4b9f -->
## 結果與錯誤

`OnionCompiler.on` 是各工具使用編譯器的入口。`compile` 回傳 `CompilationOutcome`：

- `Success(classes)`：記憶體中的類別檔；
- `Failure(errors)`：`CompileError` 的清單。

`compileDetailed` 還會提供警告、所花時間和語法樹。

`CompilationReporter.on` 輸出錯誤時，會附上代碼、位置，通常還有提示：

```
Wrong.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "hello"
    |              ~~~~~~~
1 error to fix.
```

[錯誤代碼](error-codes.md)說明了每一個代碼。

<!-- en: dc785b21c2 -->
## 工具

各個指令共用同一個編譯器。它們的進入點在 `src/main/onion-late/onion/tools/` 中：

| 指令 | 檔案 |
|---|---|
| `onionc` | `OnionCompilerFrontend.on` |
| `onion` | `OnionShell.on`，它透過 `OnionScriptRunner.on` 執行腳本 |
| `onion repl` | `Repl.on` |

`onion` 把腳本的類別保存在記憶體中，並透過 `OnionClassLoader.on` 載入。

<!-- en: dbdbc5822d -->
## 自我編譯

用自己的語言寫成的編譯器，需要自己的一個舊副本才能啟動。這個副本就是種子 `bootstrap/seed/onion-seed.jar`。`./build.on test-bootstrap` 會檢查新的編譯器能否逐位元組重現自己的類別檔。

<!-- en: 83ffe8871c -->
## 下一步

- [語言規格](specification.md) - 語言細節
- [從原始碼建置](../contributing/building.md) - 建置編譯器
- [開發指南](../contributing/development.md) - 修改編譯器
