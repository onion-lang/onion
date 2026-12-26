<!-- en: 2d351b7931 -->
# REPL

Onion REPL 由 `onion.tools.Repl` 實作，是這個語言主要的互動式 shell。

<!-- en: 38da79ee72 -->
## 啟動 REPL

使用以下任一進入點：

```bash
onion repl
onion-repl

# From a source checkout, after ./build.on build
target/standalone/dist/bin/onion repl
```

<!-- en: c2fe6172ca -->
## 核心功能

- 多行輸入，帶有續行提示
- 在工作階段內有效的 `module`、`import`、`val`、`var`、`def` 與類別宣告
- 為求值過的運算式保留 `resN` 繫結
- 透過 JLine 3 提供歷史記錄與語法突顯
- 工作階段編譯快取，用於重複檢視相同的原始碼快照

<!-- en: 49cf5652ad -->
## 命令

```text
:help                 Show help
:quit / :exit / :q    Exit the REPL
:clear                Clear the terminal
:history              Show input history
:imports              Show current module/imports
:type <expr>          Show the inferred type of an expression
:ast <expr>           Dump the parsed AST for an expression
:typed <expr>         Dump the typed AST summary for an expression
:bytecode <expr>      Dump generated JVM bytecode for an expression
:load <file>          Load a file into the current session
:time [on|off]        Toggle compile/eval timing
:classpath            Show the active classpath
:reset                Reset the session
:paste                Enter paste mode
```

<!-- en: 0d19ab4631 -->
## 範例

<!-- en: 9f780d41e4 -->
### 結果與 `resN`

```text
onion> 2 + 2
res0: Int = 4

onion> res0 * 10
res1: Int = 40
```

<!-- en: 34aa1e2dd4 -->
### 多行定義

```text
onion> def factorial(n: Int): Int {
     |   if n <= 1 {
     |     return 1;
     |   } else {
     |     return n * factorial(n - 1);
     |   }
     | }
```

<!-- en: d2dc29c166 -->
### 檢視型別與位元組碼

```text
onion> :type Math::max(1, 2)
Math::max(1, 2): Int

onion> :bytecode 1 + 2
== <generated class> ==
...
```

<!-- en: b514895d24 -->
### 載入檔案

```text
onion> :load run/Hello.on
Hello
```

<!-- en: 41181e0b1e -->
## 備註

- `onion repl` 與 `onion-repl` 啟動相同的實作。
- 在改進編譯器效能時，`:time` 可用來比較 REPL 的編譯與求值延遲。
- `:bytecode` 以 ASM 追蹤呈現類別輸出，因此輔助類別與閉包類別可能會出現在主要產生的類別旁邊。
