# 契約

契約は、メソッドが何を必要とし、何を返すかを書いたものです。コンパイラは、プログラムを
動かす前に、**すべての**入力について契約を証明します。破れるときは、その値を示します。

```onion
def middle(lo: Int, hi: Int): Int
  requires 0 <= lo && lo <= hi
  ensures lo <= result && result <= hi
  = (lo + hi) / 2
```

```text
warning W0028: 'middle' can break its ensures: for example when lo = 536870914,
hi = 1619001342, result = -1069547520.
```

`lo + hi` は `Int` の最大値を超えることがあります。`lo + (hi - lo) / 2` と書けば通ります。

節はふつうの `Boolean` の式です。契約のための別の言語を覚える必要はありません。

## 節の種類

| 節 | 書く場所 | 意味 |
|---|---|---|
| `requires e` | シグネチャの後 | 呼び出すときに成り立つべきこと |
| `ensures e` | シグネチャの後 | 戻るときに成り立つこと。`result` が戻り値 |
| `old(e)` | `ensures` の中 | 呼び出されたときの `e` の値 |
| `invariant e` | クラスの中 | どのオブジェクトでも、呼び出しの合間に成り立つこと |
| `invariant e` | ループの条件の後 | 各周の前と後に成り立つこと |

節からは、何も変更しないメソッドを呼べます。表示、ファイルの読み込み、フィールドへの書き込みはできません。

## 呼び出す側も検査される

メソッドを呼ぶ側は、その `requires` を満たす必要があります。

```onion
def half(n: Int): Int
  requires n >= 0
  ensures result * 2 <= n
  = n / 2

def careful(k: Int): Int {
  if k < 1 { return 0 }
  return half(k - 1)      // 問題なし: ここでは k は1以上
}
```

`if` がないと、`half` が負の数で呼ばれうると報告され、例として `k = 0` が示されます。
呼ぶ側が頼りにするのは、呼ばれる側の `ensures` です。本体ではありません。

## ループ

ループは何周するかわかりません。`invariant` は、どの周でも変わらず成り立つことを書きます。

```onion
def root(n: Int): Int
  requires 0 <= n && n <= 1000000
  ensures 0 <= result && result <= 1000
  ensures result * result <= n && n < (result + 1) * (result + 1)
{
  var r = 0
  while (r + 1) * (r + 1) <= n
    invariant 0 <= r && r <= 1000 && r * r <= n
  {
    r++
  }
  return r
}
```

- `result <= 1000` は必要です。これがないと、`n = 0` のとき524288も答えとして通ります。2乗が桁あふれで0になるためです。
- `for` と `foreach` でも、同じ場所に `invariant` を書けます。1つのループに複数書けます。
- 書かないと、メッセージがループの行を示して、書くように求めます（`W0048`）。
- 1ずつ増減するカウンタの範囲には、`invariant` が要らないことがよくあります。

## すべての要素

`all`、`any`、`none` で、要素のひとつひとつについての約束を書けます。ふつうのコードと同じ書き方です。

```onion
def fill(xs: Int[], v: Int): void
  ensures (0..<xs.length).all { i -> xs[i] == v }
{
  for var i: Int = 0; i < xs.length; i++
    invariant (0..<i).all { j -> xs[j] == v }
  {
    xs[i] = v
  }
}
```

- `invariant` には、ループが済ませた部分について同じことを書きます。これが基本の形です。
- `xs.toList.all { x -> x > 0 }` は、位置を使わずに配列の要素について述べます。
- `List` なら `xs.all { x -> x > 0 }` と書けます。
- 整列済みの配列は、すべての組を比べて表します。
  `(0..<n).all { i -> (i..<n).all { j -> xs[i] <= xs[j] } }`

間違いがあると、それが起きる配列を示します。`xs[0]` をそのまま返す `max` の例です。

```text
warning W0028: 'max' can break its ensures: for example when xs = [2, 3, 0].
```

`old(xs[i])` は、メソッドが呼ばれた時点での要素の値です。これで「ほかの要素は元のまま」と書けます。

```onion
def swap(xs: Int[], a: Int, b: Int): void
  requires 0 <= a && a < xs.length && 0 <= b && b < xs.length
  ensures xs[a] == old(xs[b]) && xs[b] == old(xs[a])
  ensures (0..<xs.length).all { i -> i == a || i == b || xs[i] == old(xs[i]) }
{
  val t = xs[a]
  xs[a] = xs[b]
  xs[b] = t
}
```

整列は、数を並べ替えてもよいですが、なくしてはいけません。前と後の、整列したリストを比べます。

```onion
def sort(xs: Int[]): void
  ensures (0..<xs.length).all { i -> (i..<xs.length).all { j -> xs[i] <= xs[j] } }
  ensures xs.toList.sorted() == old(xs.toList.sorted())
{ ... }
```

- 要素を動かすループには、2つ目の節を `invariant` としても書きます。
- 証明できるのは、整数と `Char` の配列で、要素を入れ替えるコードです。1つの数を別に取っておいて
  ほかをずらすコードでは、途中でこの節が成り立ちません。

`--contracts runtime` を付けても、波かっこの中に `old(...)` がある節は、実行中には検査されません（`W0026`）。

[`run/VerifiedSearch.on`](https://github.com/onion-lang/onion/blob/main/run/VerifiedSearch.on)
に、整列と二分探索の例があります。どちらも、あらゆる長さの配列について証明されます。

## 文字列と `Double`

文字列の長さ、文字、何で始まり、何で終わり、何を含むかを約束できます。

```onion
def path(dir: String, name: String): String
  ensures result.startsWith(dir) && result.endsWith(name) && result.contains("/")
  = if dir.endsWith("/") { dir + name } else { dir + "/" + name }

def twoDigits(n: Int): String
  requires 0 <= n && n < 100
  ensures result.length() == 2
  = if n < 10 { "0#{n}" } else { "#{n}" }
```

- `+`、`"#{n}"`、`s[1..3]`、`substring`、`charAt`、`indexOf`、`repeat`、`trim` を追います。
- `trim` でわかるのは、文字列が長くならないことだけです。`split`、`replace`、`toUpperCase`、`format` の
  結果はわかりません。

`Double` と `Float` は、丸めや無限大、`NaN` も含めて実際のとおりに扱います。そのため、次のコードには
間違いが見つかります。

```onion
def discounted(price: Double, rate: Double): Double
  requires price >= 0.0 && 0.0 <= rate && rate <= 1.0
  ensures 0.0 <= result && result <= price
  = price * (1.0 - rate)
```

```text
warning W0028: 'discounted' can break its ensures: for example when price = Infinity, rate = 1.0, result = NaN.
```

- `requires` に `price <= 1.0e9` のような上限を足すと、証明できます。
- 符号、大小の比較、範囲は証明できます。`a + 0.1 - 0.1 == a` のようにぴったり等しいという約束は、
  成り立たないことがよくあります。そのときは、成り立たない数を示します。

## `@Verified`: 抜けのない仕様

`ensures true` のような空の約束は、簡単に守れてしまいます。クラスに `@Verified` を付けると、
これがエラーになります。

```onion
@Verified
class Account {
  var held: Int = 0
  invariant held >= 0
public:
  def balance(): Int
    ensures result == held
    = held

  def withdraw(amount: Int): Boolean
    requires amount > 0
    ensures result == (amount <= old(balance()))
    ensures balance() == (if result { old(balance()) - amount } else { old(balance()) })
  {
    if amount > held { return false }
    held -= amount
    return true
  }
}
```

`@Verified` を付けると、次のどれもエラーになります。

- 破れる節（`E0136`）と、証明できない節（`E0137`）
- 何かを返すか変更するのに、`ensures` のない公開メソッド
- 2通りの結果を許す `ensures`。結果とは、戻り値と、その後に引数なしの公開メソッドが返す答えです
- どんな呼び出しでも満たせない `requires`
- 証明を省く `@Trusted`。そのメソッド自身でも、頼っている先でもエラーです

もし `withdraw` に `ensures balance() >= 0` としか書かないと、こうなります。

```text
E0137: the ensures of 'withdraw' leaves `balance()` open: more than one value is allowed.
For example when balance() = 9 or 8.
```

わざと1つに決めないメソッドには `@Loose` を書きます。後から検索で見つけられます。

`@Verified` は、メソッド1つやトップレベルの関数にも付けられます。

**コンパイラにわからないこと:** その仕様が本当に欲しかったものか、`requires` が厳しすぎないか、
節がコードを写しただけではないか。これらは自分で読んで確かめてください。別のモデルに穴を探させることもできます。

## 別のAIに仕様の穴を探させる

証明の価値は、節の中身で決まります。次の節は、配列をゼロで埋める `sort` でも守れてしまいます。

```onion
/** Puts the numbers in order, smallest first. */
def sort(xs: Int[]): void
  ensures (0..<xs.length).all { i -> (i..<xs.length).all { j -> xs[i] <= xs[j] } }
{ ... }
```

`onion audit` は、本体を抜いた仕様だけをAIモデルに見せます。モデルは「明らかにおかしいのに、証明は通る実装」を
書かなければなりません。判定するのはコンパイラです。

```text
$ onion audit --with codex sort.on
The specification has a hole: the compiler proves this implementation too.
WRONG: sort([3, 1, 2]) leaves [0, 0, 0]; anyone would expect [1, 2, 3]

def sort ... {
  for var i: Int = 0; i < xs.length; i++
    invariant (0..<i).all { a -> xs[a] == 0 }
  { xs[i] = 0 }
}

If this is not acceptable, add an `ensures` that rules it out, and audit again.

Auditor: codex (OpenAI). Author: claude.
```

あなたが決めることは1つです。この実装で困りますか？ この例では困るので、
`ensures xs.toList.sorted() == old(xs.toList.sorted())` を足して防ぎます。

| オプション | 意味 |
|---|---|
| `--with codex`、`claude`、`agy` | 監査するエージェント。インストールとサインインが必要です |
| `--with "<コマンド>"` | 課題を標準入力で受け取り、答えを出力する任意のプログラム |
| `--model <名前>` | エージェントが使うモデル。自分で指定したコマンドでは、記録されるだけです |
| `--author <エージェント>` | コードを書いたエージェント |
| `--rounds <n>` | 監査役が試せる回数。省略すると3回です |
| `--answer <ファイル>` | エージェントに頼まず、この実装を判定します |

- **コードを書いたモデルとは別の会社のモデルを選んでください。** モデルは同じ系統に甘くなりがちです。
  両方が同じ会社のものなら、結果に警告が出ます。
- **`--with` を付けなければ、何も送信しません。** 課題を表示するだけです。付けると、`ensures` のある
  メソッドの本体を除いたファイルが、そのエージェントのサービスに送られます。
- **監査役に見せるのは仕様だけです。** `codex` と `claude` は、あなたの設定・MCPサーバー・
  プラグイン・シェルなしで起動します。そのためCodexは既定のモデルを使います。変えるには `--model` を付けます。
- **`agy` と自分で指定したコマンドでは、ツールを止められません。** 手元のファイルを読んだり、接続済みの
  サービスを使ったりする可能性があります。実行時にも警告が出ます。
- **「穴が見つからない」は証明ではありません。** そのモデルには見つけられなかった、という意味です。
- **戻らない実装や、必ず例外を投げる実装も、** 証明は通ります。監査役には出さないよう伝えますが、
  コンパイラは拒否しません。
- **元の本体にない画面出力やファイルの読み書きを足した実装は、** 穴に数えません。契約は値について述べるものです。
- 終了コードは、穴がなければ0、穴があれば1、監査できなければ2です。

## 警告かエラーか

| 指定 | 破れる節や証明できない節は |
|---|---|
| 既定 | 警告 `W0028`、`W0048` |
| `@Verified` | その場所ではエラー |
| `--contracts verify` | どこでもエラー |
| `--contracts runtime` | 警告。さらに実行中にも節を検査する（ループの `invariant` を除く） |

## 証明できること、できないこと

コンパイラは次のものを追います。

- `Int`、`Long`、`Short`、`Byte`、`Char`、`Boolean`。桁あふれもJVMと同じに扱います
- `String`、`Double`、`Float`。範囲は[上で説明したとおり](#double)です
- フィールド、配列、レコード、enum、`null`
- `if`、`match`、ループ、途中の `return`、`break`、`throw`、呼び出し、再帰

`try` の後の状態、`Map` の要素、`List` に追加した後の中身、関数値の動作は追いません。
これらに左右される節は「証明できない」と報告します。証明できたことにはしません。

証明の意味は「メソッドが戻る**なら**、節が成り立つ」です。次のことは対象外です。

- 終わらないループと、投げられる例外
- 同じオブジェクトを同時に変更する別のスレッド
- フィールドに書き込む `equals`、`hashCode`、`toString`
- Javaのコードが `null` を入れた `List[Int]`

この例の全体は
[`run/VerifiedAccount.on`](https://github.com/onion-lang/onion/blob/main/run/VerifiedAccount.on)
にあります。
