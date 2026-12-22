# マクロ

Onion のマクロは**構文の定義**です。使うときの見た目、各部品の型、意味を書きます。
使う人は、何に展開されるかを知る必要がありません。

これはプレビュー機能です。書き方は変わることがあります。

```onion
// timing.on
module timing
import { java.time.Duration }

syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)

syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = {
  val start = System::nanoTime()
  val result: T = body
  if System::nanoTime() - start > limit.toNanos() { println("too slow") }
  result
}
```

```onion
// main.on
import syntax { timing.* }

val t = 1s
within!(t.plus(2s)) { println("working") }
```

2 つのファイルを一緒にコンパイルします: `onionc timing.on main.on`

## 定義の読み方

`syntax(名前)[T] パターン : 結果の型 = 雛形`

| 部分 | 意味 |
|---|---|
| `名前` | 構文の名前。`import syntax` と、ほかのパターンで使う |
| `[T]` | 型パラメータ。使うたびに決まる |
| `パターン` | 使うときの見た目そのもの |
| `結果の型` | 使った式の型 |
| `雛形` | その構文が表す式 |

パターンの中では、`名前:種類` が変数で、`"単語"` はそのまま書く文字です。
この「種類」を構文の型と呼びます。

| 構文の型 | 受け取るもの |
|---|---|
| `Expr[T]` | 型 `T` の式。1 回だけ評価する |
| `Literal[T]` | 型 `T` のリテラル |
| `Name` | 新しい名前。`with` でブロックに渡す |
| `Block[T]` | 値の型が `T` の `{ ... }` |
| `Loop[T]` | 雛形がループの中で実行する `{ ... }`。`break` と `continue` はそのループに効く |
| 構文の名前 | その形だけ。`limit:seconds` は `1s` を受け取り、変数は受け取らない |

使い方の形は 2 つあります。

- **式と単語**: `1s` や `500ms` です。普通の式で、`+` より強く結び付きます。同じ行に書きます。
- **`名前!( ... )`**: パターンにブロックがあれば、その後ろにブロックを書きます。

## ブロック

ブロックの中の `return`、`break`、`continue` は、雛形ではなく**自分のコード**に効きます。

```onion
import syntax { timing.retry }

def load(path: String): String {
  retry!(3 times) { return Files::readText(path) }
  return ""
}
```

`with` は、使う人が選んだ名前の変数をブロックに渡します。

```onion
syntax(eachLine) eachLine!(line:Name "in" text:Expr[String]) body:Loop[void] with line:String : void = {
  foreach line in text.split("\n") { body }
}
```

```onion
eachLine!(row in "a\nb") { println(row) }
```

雛形の中の名前と、使う側の名前は、同じでもぶつかりません。

## エラー

間違った使い方は、展開する前に、書いた場所でエラーになります。

| 書いたもの | エラー |
|---|---|
| `"3"s` | E0123: Expr[int] の場所に Literal[String] がある |
| `retry!(3 time) { }` | E0123: "times" の場所に `time` がある |
| import なしの `println(1s)` | E0124。足す行も表示する |

定義には独自のメッセージを足せます。同じ名前の定義は、上から順に試します。

```onion
syntax(within)[T] within!(limit:Literal[Int]) body:Block[T] : T = error("単位が要ります。3s や 500ms のように書きます。")
syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = body
```

`within!(3) { ... }` と書くと、このメッセージが出ます（E0127）。

## import

- `import syntax { timing.seconds }` は 1 つだけ、`timing.*` はすべての構文を持ち込みます。
- この行は `import { ... }` の後ろに書きます。
- 定義したファイルの中では、その構文を使えません。
- 2 つのモジュールが同じ形を持つときは、使った場所でエラーです（E0125）。名前を挙げた import は `.*` より優先されます。

## 定義の規則

コンパイラは、誰も使っていない定義も検査します（E0126、または通常の型エラー）。

- 式の後ろの単語は識別子 1 つです。数値の接尾辞は使えません。`3d` は Double です。
- 2 つの変数の間には、単語か記号を置きます。
- 雛形では `return`、`this`、`super`、ループのラベルを使えません。
- 雛形にブロックの名前を書けるのは 1 回です。繰り返すにはループに入れます。
- 雛形が使えるのは public なメンバーだけです。`internal` なクラスも使えません。雛形はほかのモジュールの中で動くためです。

## プレビューの制限

- `onion main.on` は 1 ファイルだけをコンパイルするので、`timing.on` が見えません。`onionc` かプロジェクトを使ってください。
- jar はまだ構文の定義を運びません。
- 雛形は、渡されたコードの中身を調べられません。
