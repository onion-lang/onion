# コーディング規約

ほかの人がすぐに読める Onion の書き方です。字下げと空白は `onion fmt` が整えます。それ以外の決まりを、ここに
まとめます。

## 名前

| 対象 | 書き方 | 例 |
|---|---|---|
| クラス、レコード、インタフェース、enum、trait | `UpperCamelCase` の名詞 | `OrderStore` |
| 関数、メソッド、変数、引数 | `lowerCamelCase` | `findOrder`、`lineCount` |
| 定数（`static val`）、enum の定数 | `UPPER_CASE` | `MAX_RETRIES` |
| 型引数 | 大文字一つ | `T`、`K`、`V` |
| モジュール | 小文字を点でつなぐ | `shop.orders` |
| ファイル | 小文字。中身を表す名前にし、クラスごとには分けない | `orders.on` |
| テストのファイル | 同じ名前に `_test` を付ける | `orders_test.on` |

- はい・いいえを返す関数は、`isEmpty`、`hasNext` のように、問いとして読める名前にします。
- パターンの中では、小文字で始まる名前は新しい変数になり、大文字で始まる名前は値の比較になります。上の
  決まりを守らないと、`case limit =>` は見かけと違う動きをします。

## 見た目

- 字下げは空白 2 個、1 行は 120 文字までです。
- セミコロンは書きません。
- `public:` と `private:` は、クラスと同じ深さに置きます。最初の区画より前のメンバは非公開です。
- `=` の後ろには短い式を一つだけ書きます。それより長いものには波括弧を使います。

<!-- onion-example: compile -->
```onion
module shop.orders

record Line(product: String, price: Int, count: Int) {
public:
  def total(): Int = price * count
}

/** The orders of one day. */
class Orders {
  val lines: List[Line] = []

public:
  def add(line: Line): void { lines << line }

  /** The sum over all lines, before tax. */
  def total(): Int = lines.map { l -> l.total() }.fold(0) { sum, n -> sum + n }

  def largest(): Line? {
    var best: Line? = null
    foreach line in lines {
      if best == null || line.total() > best.total() { best = line }
    }
    return best
  }
}
```

## 簡単な形を選ぶ

| 場面 | 書き方 |
|---|---|
| 変わらない値 | `val`。代入し直すときだけ `var` を使います |
| 右側を見れば型が分かる | 型を書かずに `val name = "ann"` |
| 公開する関数 | 引数と戻り値の型を必ず書きます |
| データ | フィールドを持つクラスではなく `record` |
| 何種類かのうちの一つ | `sealed interface` か、`case` を持つ `enum` と、`match` |
| リストから別のリストを作る | `map`、`filter`、`fold` |
| 要素ごとに何かをする | `foreach` |
| 状態の要らない補助関数 | `static` メソッドだけのクラスではなく、トップレベルの関数 |
| 値を埋め込んだ文字列 | `+` ではなく `"#{name}: #{count}"` |

## 無い値とエラー

| 場面 | 書き方 |
|---|---|
| 値が無いことがあり、理由は呼び出し側に分かる | `T?` を返す |
| 何が悪かったかを呼び出し側に伝える | `Result[T, E]` を返す |
| 外から来たものを読む | shape。すべての理由を持つ `Outcome` を返します |
| プログラム自体の誤り、続けられない状態 | `throw` |

- `!!` は、値がある理由を言えるところでだけ使います。たいていは `?:`、`?.`、`if x != null` が向いて
  います。
- 対処できる例外だけを捕まえます。`catch e: Exception` を書くのは、ログに残す、プログラムの一番外側
  だけです。
- `catch` を空にしないでください。

<!-- onion-example: run -->
```onion
def parsePort(text: String): Result[Int, String] {
  val port = text.toIntOrNull()
  if port == null { return Result::err("not a number: " + text) }
  if port < 1 || port > 65535 { return Result::err("out of range: " + port) }
  return Result::ok(port)
}

foreach text in ["8080", "http", "99999"] {
  parsePort(text) match {
    case Result.Ok(port) => println("port " + port)
    case Result.Err(why) => println(why)
  }
}
```
<!-- onion-output: stdout -->
```text
port 8080
not a number: http
out of range: 99999
```

## プロジェクト

- ファイルが増えてきたら、**どのファイルも `module` で始めます。** 同じ名前のクラスがあっても、ぶつかり
  ません。
- **内容で分けます。** `shop.orders` や `shop.billing` とし、`models` や `utils` のような種類では
  分けません。
- データベースや時計など、**クラスが必要とするものはコンストラクタに渡します。** テストで
  [差し替えられます](testing.md)。
- **`src/main.on` は短く保ちます。** 設定を読み、部品を組み立てて動かすだけにします。
- **`internal`** は、メンバやクラスをほかのモジュールから隠します。

## コメント

- 何をしているかではなく、なぜそうするかを書きます。何をしているかは、コードが語ります。
- 公開するクラスや関数の前の `/** ... */` は、そのまま文書になります。`onion doc` とエディタが表示
  します。最初の一文だけで意味が通るようにしてください。

## 道具に検査させる

```bash
onion fmt                         # src/ と tests/ の字下げと空白を整える
onion fmt --check                 # CI で使う。整っていなければ失敗する
onion check --deny-warnings       # 警告をすべてエラーにする
```

警告は、隠さずに直します。警告のほうが間違っているときは、`--Wno` にコードを書いて、その種類だけを
止めます。

## 次のステップ

- [テスト](testing.md)
- [Null安全](null-safety.md)
- [クラスとオブジェクト](classes-and-objects.md)
