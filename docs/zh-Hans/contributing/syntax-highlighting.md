<!-- en: ca492e4406 -->
# 语法高亮

有两个高亮器为 Onion 代码着色。两者都以编译器的解析器为准。

| 对象 | 文件 | 关键字的来源 |
|---|---|---|
| **权威来源** | `TokenKinds.on` 和解析器（`src/main/onion-late/onion/compiler/parser/`） | 编译器 |
| 本文档站点 | `tools/site/src/Highlighter.on` | 硬关键字和字面量来自编译器自己的词法分析器；软关键字由人工列出 |
| 供 VS Code 和其他编辑器使用的 TextMate 语法 | `vscode-onion/syntaxes/onion.tmLanguage.json` | 人工列出 |

- **硬关键字**是扫描器总是读作关键字的词，例如 `class`。
- **软关键字**是只在某个位置上才是关键字的词，例如 `tool` 或 `shape`。在其他任何地方，它都是普通的名字。

<!-- en: d0aca29e08 -->
## 添加关键字

1. 硬关键字加入 `TokenKinds.on`，软关键字加入读取它的解析器文件。
2. 把它加入 `vscode-onion/syntaxes/onion.tmLanguage.json`。
3. 软关键字还要加入 `tools/site/src/Highlighter.on` 中的 `isSoftKeyword`。
4. 构建，然后[运行](building.md#one-suite) `SyntaxHighlightingDrift_test.on`。

只在解析器接受软关键字的位置为它着色：`val shape = 1` 必须保持原样。在 TextMate 语法中，使用 `\btool\b(?=\s+[a-zA-Z_]\w*\s*\()` 这样的前瞻。

在 TextMate 语法中，关键字规则要放在带前缀字符串的规则之前。编译器把 `return"x"` 读作一个关键字和一个字符串，而不是对 `return` 的调用。

站点使用种子中的词法分析器。新的硬关键字要等下一次 `./build.on update-seed` 之后才会在站点上着色。

<!-- en: 459d8782f4 -->
## 偏差测试

`src/test/onion/tests/SyntaxHighlightingDrift_test.on` 从解析器读取关键字，在以下情况下失败：

- TextMate 语法缺少某个关键字，或仍保留着解析器已移除的关键字；
- TextMate 语法缺少原始字符串、`|>` 或反引号括起的名字；
- 站点缺少某个软关键字。

<!-- en: 3f9c037110 -->
## 构建文档

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main build
```

这会把站点写入 `site/`。要预览它，请使用 JDK 18 或更高版本自带的 Web 服务器：

```bash
jwebserver -d "$PWD/site"
```

发现以下问题时，构建会失败并指出文件：

- 失效的链接；
- `docs/site.json` 的导航中没有的页面；
- 编译器的词法分析器无法读取的 `onion` 代码块；
- 语言名称未知的代码块。

`./build.on test-scripts` 和 `.github/workflows/docs.yml` 运行同样的检查。

<!-- en: d0a68d1d7a -->
## GitHub

`onion` 代码块在 github.com 上没有颜色，本仓库无法改变这一点。GitHub 只高亮 [github-linguist](https://github.com/github-linguist/linguist) 中的语言，而它要求在许多仓库中至少有 2000 个文件。

`.on` 文件则有颜色。`.gitattributes` 告诉 GitHub 把它们显示为语法相近的 Scala，并把它们排除在语言统计之外：

```
*.on linguist-language=Scala linguist-detectable=false
```

`def`、`val`、`class` 等共有的词能正确着色。`conforms`、`foreach` 等 Onion 独有的词则没有颜色。

代码块的标签请保持为 `onion`。编译文档示例的测试靠这个标签找到它们。
