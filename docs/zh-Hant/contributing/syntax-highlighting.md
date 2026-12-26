<!-- en: ca492e4406 -->
# 語法突顯

有兩個工具為 Onion 程式碼上色。兩者都以編譯器的剖析器為準。

| 對象 | 檔案 | 關鍵字的來源 |
|---|---|---|
| **權威來源** | `TokenKinds.on` 和剖析器（`src/main/onion-late/onion/compiler/parser/`） | 編譯器 |
| 本文件網站 | `tools/site/src/Highlighter.on` | 硬關鍵字和字面值來自編譯器自己的詞法分析器；軟關鍵字由人工列出 |
| 供 VS Code 和其他編輯器使用的 TextMate 文法 | `vscode-onion/syntaxes/onion.tmLanguage.json` | 人工列出 |

- **硬關鍵字**是掃描器一律讀成關鍵字的詞，例如 `class`。
- **軟關鍵字**是只在某個位置才是關鍵字的詞，例如 `tool` 或 `shape`。在其他任何地方，它都是普通的名稱。

<!-- en: d0aca29e08 -->
## 加入關鍵字

1. 硬關鍵字加入 `TokenKinds.on`，軟關鍵字加入讀取它的剖析器檔案。
2. 把它加入 `vscode-onion/syntaxes/onion.tmLanguage.json`。
3. 軟關鍵字還要加入 `tools/site/src/Highlighter.on` 中的 `isSoftKeyword`。
4. 建置，然後[執行](building.md#one-suite) `SyntaxHighlightingDrift_test.on`。

只在剖析器接受軟關鍵字的位置為它上色：`val shape = 1` 必須保持原樣。在 TextMate 文法中，請使用 `\btool\b(?=\s+[a-zA-Z_]\w*\s*\()` 這樣的前瞻。

在 TextMate 文法中，關鍵字規則要放在帶前綴字串的規則之前。編譯器把 `return"x"` 讀成一個關鍵字和一個字串，而不是對 `return` 的呼叫。

網站使用種子中的詞法分析器。新的硬關鍵字要等下一次 `./build.on update-seed` 之後才會在網站上有顏色。

<!-- en: 459d8782f4 -->
## 偏差測試

`src/test/onion/tests/SyntaxHighlightingDrift_test.on` 從剖析器讀取關鍵字，並在以下情況失敗：

- TextMate 文法缺少某個關鍵字，或仍留有剖析器已移除的關鍵字；
- TextMate 文法缺少原始字串、`|>` 或以反引號括住的名稱；
- 網站缺少某個軟關鍵字。

<!-- en: 3f9c037110 -->
## 建置文件

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main build
```

這會把網站寫入 `site/`。若要預覽，請使用 JDK 18 或更新版本內建的網頁伺服器：

```bash
jwebserver -d "$PWD/site"
```

發現以下問題時，建置會失敗並指出檔案：

- 失效的連結；
- `docs/site.json` 的導覽中沒有的頁面；
- 編譯器的詞法分析器無法讀取的 `onion` 程式碼區塊；
- 語言名稱不明的程式碼區塊。

`./build.on test-scripts` 和 `.github/workflows/docs.yml` 會執行同樣的檢查。

<!-- en: d0a68d1d7a -->
## GitHub

`onion` 程式碼區塊在 github.com 上沒有顏色，本儲存庫無法改變這一點。GitHub 只為 [github-linguist](https://github.com/github-linguist/linguist) 中的語言上色，而它要求在許多儲存庫中至少有 2000 個檔案。

`.on` 檔案則有顏色。`.gitattributes` 告訴 GitHub 把它們顯示為語法相近的 Scala，並把它們排除在語言統計之外：

```
*.on linguist-language=Scala linguist-detectable=false
```

`def`、`val`、`class` 等共有的詞能正確上色。`conforms`、`foreach` 等 Onion 獨有的詞則沒有顏色。

程式碼區塊的標籤請保持為 `onion`。編譯文件範例的測試靠這個標籤找到它們。
