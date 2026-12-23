# シンタックスハイライト

Onion のコードに色を付けるハイライタは2つあります。どちらもコンパイラのパーサーに従います。

| 対象 | ファイル | キーワードの出どころ |
|---|---|---|
| **正本** | `TokenKinds.on` とパーサー（`src/main/onion-late/onion/compiler/parser/`） | コンパイラ |
| このドキュメントサイト | `tools/site/src/Highlighter.on` | ハードキーワードとリテラルはコンパイラ自身の字句解析器、ソフトキーワードは手書きの一覧 |
| VS Code などのエディタ向けの TextMate 文法 | `vscode-onion/syntaxes/onion.tmLanguage.json` | 手書きの一覧 |

- **ハードキーワード**は、`class` のように、スキャナーが常にキーワードとして読む語です。
- **ソフトキーワード**は、`tool` や `shape` のように、特定の位置でだけキーワードになる語です。
  ほかの位置では普通の名前です。

## キーワードを追加する

1. ハードキーワードは `TokenKinds.on` に、ソフトキーワードはそれを読むパーサーのファイルに追加します。
2. `vscode-onion/syntaxes/onion.tmLanguage.json` に追加します。
3. ソフトキーワードは `tools/site/src/Highlighter.on` の `isSoftKeyword` にも追加します。
4. ビルドしてから、`SyntaxHighlightingDrift_test.on` を[実行](building.md#one-suite)します。

ソフトキーワードには、パーサーが受理する位置でだけ色を付けます。`val shape = 1` には色を付けません。
TextMate 文法では `\btool\b(?=\s+[a-zA-Z_]\w*\s*\()` のような先読みを使います。

TextMate 文法では、キーワードのルールを接頭辞付き文字列のルールより前に置きます。コンパイラは
`return"x"` を `return` の呼び出しではなく、キーワードと文字列として読みます。

サイトはシードに入っている字句解析器を使います。新しいハードキーワードに色が付くのは、次に
`./build.on update-seed` を実行した後です。

## ずれを検出するテスト

`src/test/onion/tests/SyntaxHighlightingDrift_test.on` は、パーサーからキーワードを読み取ります。
次の場合に失敗します。

- TextMate 文法にキーワードが足りない、またはパーサーから消えたキーワードが残っている
- TextMate 文法に生文字列、`|>`、バッククォート付きの名前のルールがない
- サイトにソフトキーワードが足りない

## ドキュメントをビルドする

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main build
```

サイトは `site/` に出力されます。プレビューには JDK 18 以降の Web サーバーを使います。

```bash
jwebserver -d "$PWD/site"
```

次の問題が見つかると、ビルドはファイル名を表示して失敗します。

- リンク切れ
- `docs/site.json` のナビゲーションに載っていないページ
- コンパイラの字句解析器が読めない `onion` コードブロック
- 言語名が不明なコードブロック

`./build.on test-scripts` と `.github/workflows/docs.yml` も同じ検査を実行します。

## GitHub

github.com では `onion` コードブロックに色が付きません。このリポジトリからは変えられません。
GitHub が色を付けるのは [github-linguist](https://github.com/github-linguist/linguist) にある
言語だけです。登録には、多くのリポジトリにまたがる2000件以上のファイルが必要です。

`.on` ファイルには色が付きます。`.gitattributes` で、構文が近い Scala として表示するよう GitHub に
指定しています。言語統計からは除外しています。

```
*.on linguist-language=Scala linguist-detectable=false
```

`def`、`val`、`class` など共通の語には正しく色が付きます。`conforms`、`foreach` など
Onion だけの語には付きません。

コードブロックのタグは `onion` のままにしてください。ドキュメントのコード例をコンパイルするテストは、
このタグで例を探します。
