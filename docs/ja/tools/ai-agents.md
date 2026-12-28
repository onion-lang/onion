# AIエージェントとOnion

Claude Code や Codex のような AI エージェントは、Java・Scala・Kotlin から類推して Onion を書き、
よく間違えます。`onion mcp` を使うと、類推の代わりに問い合わせができます。コードの検査、メソッドの
検索、インストール済みのバージョンのドキュメントの閲覧ができます。

## 設定

まず 0.170.0 より新しい Onion をインストールし、次にエージェント用のプラグインを入れます。

| エージェント | すること |
|---|---|
| Claude Code | `claude plugin marketplace add onion-lang/onion`、続けて `claude plugin install onion@onion-lang` |
| Codex | `codex plugin marketplace add onion-lang/onion`、続けて `codex plugin add onion@onion-lang` |
| Antigravity | `git clone --depth 1 https://github.com/onion-lang/onion`、続けて `agy plugin install ./onion/plugins/onion` |
| そのほか | 標準入出力で話すサーバーとして、`onion` を引数 `mcp` で起動する |

プラグインには次のものが入っています。

| 部品 | すること | 使えるエージェント |
|---|---|---|
| スキル | 言語を 1 ページで教えます。読み込むのは Onion を書くときだけです | 3 つすべて |
| スキル `audit` | 別の会社のモデルに[契約の穴を探させます](../guide/contracts.md#別のaiに仕様の穴を探させる) | 3 つすべて |
| MCP サーバー | 下の表のツール | 3 つすべて |
| 編集のたびの検査 | プロジェクトに `onion check` をかけ、エラーをエージェントに渡します。エージェントは聞き返さずに直せます | Claude Code、Codex |
| 言語サーバー | 定義への移動、参照の検索 | Claude Code |

- **Codex は、検査を信頼するかを一度だけ確認します。** 内容は `/hooks` で見られます。
- **エラーがなければ、検査は何も言いません。** `.on` 以外のファイルでは何も起動しません。
- **プラグインを使わない場合は、** `claude mcp add onion -- onion mcp` か `codex mcp add onion -- onion mcp` で
  ツールだけを追加できます。

ツールをプロジェクトの全員で使うには、最上位に `.mcp.json` を置いてコミットします。

```json
{
  "mcpServers": {
    "onion": { "command": "onion", "args": ["mcp"] }
  }
}
```

`onion` に `PATH` が通っている必要があります。通っていなければ、フルパスで書いてください。

## エージェントが使えるもの

| ツール | すること |
|---|---|
| `check` | 断片・ファイル・プロジェクト全体のエラーと警告。何も実行しません |
| `run` | 断片・スクリプト・プロジェクトを実行し、終了コードと出力を返します |
| `test` | プロジェクトのテストを、すべてまたは名前を指定して実行します |
| `debug` | 実行して変数を見せます。例外の時点、指定した行、または関数の各行のものです |
| `members` | `List[Int]` などの型のメソッドを、シグネチャ付きで返します |
| `docs` | このドキュメントを検索し、答えになる部分を返します。ページや、その中の 1 節も返します |
| `explain` | エラーコードの意味 |

- **相対パス**は、サーバーを起動したディレクトリから始まります。
- **`run`、`test`、`debug` は、あなたの権限でコードを実行します。** ふつうエージェントは呼ぶ前に確認します。
  `onion mcp --read-only` なら、この 3 つを外せます。
- **自動で止まります。** 既定は 60 秒で、エージェントが 10 分まで指定できます。出力は、標準出力と
  標準エラー出力のそれぞれで 30,000 バイトまでです。
- **`check` はダウンロードすることがあります。** プロジェクトや `//> using dep` の行が指定する
  ライブラリが対象です。

## プロジェクトに書く指示

エージェントは `AGENTS.md` や `CLAUDE.md` を最初に読みます。数行で足ります。

```markdown
This project is written in Onion. Before writing it, load the onion skill, or read
the page tools/ai-agents, section "The language on one page", with the `docs` tool of the onion MCP server.
After each edit run `onion check`. Before you finish run `onion test`.
When a result is wrong, look at the variables with `onion debug` instead of adding println.
```

## プログラムの中を見る

エージェントは、デバッガをクリックして進めません。`debug` は、代わりに 1 回の呼び出しで答えます。プログラムを
実行し、指定された場所で変数を書き留めて、そのまま先へ進めます。

| 知りたいこと | 引数 |
|---|---|
| なぜ例外が出るのか | `{"path": "cart.on"}` |
| ここで値はどうなっているか | `{"path": "cart.on", "at": ["7 if sum > 100"]}` |
| どの行で結果がおかしくなるか | `{"path": "cart.on", "trace": ["total"]}` |
| なぜこのテストは失敗するのか | `{"tests": ["empty cart"], "at": ["cart.on:7"]}` |
| どこで固まるのか | `{"path": "cart.on", "timeoutSeconds": 5}` |

コマンドラインでは [`onion debug`](../guide/debugging.md#ステップ実行せずに変数を見る) が同じことをします。

## 1 ページで見る言語

このプログラムはそのまま動きます。Java・Scala・Kotlin と特に違うところを集めました。

```onion
import {
  java.time.LocalDate
  java.util.concurrent.ConcurrentHashMap as Table
}

// 値。型は推論される。`var` は変更できる。
val name: String = "Onion"
var count = 0
val big = 42L
val maybe: String? = System::getenv("HOME")       // `?`: null かもしれない
val home = maybe ?: "/tmp"                        // null の代わりの値
val length = maybe?.length()                      // maybe が null なら null
println("#{name} has #{count + 1} user in #{home}, #{length}")

// 制御構文。条件に括弧は付けない。`if` と `match` は式にもなる。
val size = if big > 10L { "large" } else if big > 5L { "medium" } else { "small" }
foreach i in 1..3 { count += i }
for var i: Int = 0; i < 3; i++ { if i == 1 { continue } }
while count > 0 { count -= 1 }

// コレクション。List も Map も [] で読み書きする。
val xs = [3, 1, 2]
val ages = ["ann": 31, "bob": 25]
val none: Map[String, Int] = [:]
println(xs[0] + xs.size)
println(xs.map { x -> x * 2 }.filter { x -> x > 2 }.sorted())
foreach (person, age) in ages { println(person + " " + age) }
val table = new Table[String, Int]()

// 関数。本体の最後の式が戻り値になる。途中で返すには return を書く。
def add(a: Int, b: Int = 1): Int = a + b
def sign(n: Int): String {
  if n < 0 { return "-" }
  "+"
}
val twice: Int -> Int = x -> x * 2
println(add(b = 5, a = twice(2)) + sign(-1))

// 型。メンバーは `public:` や `private:` で区切る。その前のメンバーは private。
interface Greeter { def greet(who: String): String }
class Polite(val prefix: String) conforms Greeter {
  var used: Int = 0
public:
  def greet(who: String): String {
    used += 1
    return prefix + ", " + who
  }
  static def standard(): Polite = new Polite("Hello")
}
println(Polite::standard().greet("Ann"))

// レコードの成分はメソッドで読む。`case` のある enum は、閉じたレコードの集まり。
record Point(x: Int, y: Int)
println(new Point(1, 2).copy(y = 9).y())
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
}
def area(s: Shape): Double = s match {
  case Circle(r) => 3.14 * r * r
  case q: Square => q.side() * q.side()
}
def word(n: Int): String = n match {
  case 1 | 2 => "few"
  case _ => "many"
}
def kind(v: Object?): String = v match {
  case s: String if s.isEmpty() => "empty"
  case s: String => s
  case _ => "other"
}
println(area(new Circle(1.0)) + kind("text") + word(2))

// エラー。
try {
  println(Integer::parseInt("x"))
} catch e: NumberFormatException {
  println("not a number: " + e.getMessage())
} finally { println(LocalDate::of(2026, 1, 2)) }

// JSON を型のある値として読む。
record User(name: String, tags: List[String]) { shape doc = json }
User::doc().parse("{\"name\": \"ann\", \"tags\": [\"a\"]}") match {
  case ok: Outcome.Ok => println(ok.value().name())
  case bad: Outcome.Bad => println(bad.defects())
}

// ファイル。ほかのモジュールは reference/stdlib にある。
if Files::exists("data.csv") { println(file"data.csv".csvRows()) }
```

### 契約: コンパイラに証明させる

正しさが大事な処理は、条件を書いて `onionc --contracts verify file.on` でコンパイルします。
節はすべて自分で書きます。足りない節や、節を破る値は、メッセージが示します。

```onion
@Verified                                   // each public method must settle its outcome
class Account {
  var held: Int = 0
  invariant held >= 0
public:
  def balance(): Int ensures result == held = held
  def add(n: Int): void
    requires 0 < n && n <= 1000000 - balance()
    ensures balance() == old(balance()) + n
  { held += n }
}
def root(n: Int): Int
  requires 0 <= n && n <= 1000000
  ensures 0 <= result && result <= 1000
  ensures result * result <= n && n < (result + 1) * (result + 1)
{
  var r = 0
  while (r + 1) * (r + 1) <= n
    invariant 0 <= r && r <= 1000 && r * r <= n
  { r++ }
  return r
}
def fill(xs: Int[], v: Int): void
  ensures (0..<xs.length).all { i -> xs[i] == v }
{
  for var i: Int = 0; i < xs.length; i++
    invariant (0..<i).all { j -> xs[j] == v }
  { xs[i] = v }
}
```

- 配列を並べ替えるメソッドには、何もなくさない約束も書きます: `ensures xs.toList.sorted() == old(xs.toList.sorted())`
- 呼ぶ側から見えることを、公開メソッドの言葉で書きます。本体を節に写しません。
- `Int` の桁あふれも数に入ります。入力の範囲は `requires` に書き、必要以上に狭くしません。
- エラーを消すためだけに、節を弱めたり、`@Loose` や `@Trusted` を付けたりしません。利用者に伝えます。

### よくある間違い

| 誤り | Onion |
|---|---|
| `if (x > 0) { }`、`switch`、`x ? a : b` | `if x > 0 { }`、`x match { case ... => ... }`、`if x { a } else { b }` |
| `List<String>`、`int`、`String \| null` | `List[String]`、`Int`、`String?` |
| `Files.readText(p)`、`System.out` | `Files::readText(p)`、`System::out` |
| `(String) x`、`x as String.length()` | `(x as String).length()` |
| ラムダの `x => x * 2` | `x -> x * 2`。`=>` は `case` のもの |
| `list.stream().map(f).collect(...)` | `list.map(f)` |
| `"$name"`、`"${name}"` | `"#{name}"` |
| `class A : B`、`implements I` | `class A extends B conforms I` |
| コンストラクタの `A(int x) { }` | `def this(x: Int) { }` |
| レコードの `point.x` | `point.x()` |
| `x ?? y` | `x ?: y` |
| `import java.util.*;` | `import { java.util.* }` |

## ほかのエージェントから検査する

`onion check --hook` は、エージェントが今したことを標準入力から JSON で読み、そこに書かれた `.on`
ファイルを検査します。エラーがあれば標準エラー出力に表示し、終了コード `2` で終わります。

| エージェント | 読み取るイベント |
|---|---|
| Claude Code | `{"tool_input": {"file_path": "/work/cart.on"}}` |
| Codex | `{"cwd": "/work", "tool_input": {"command": "*** Update File: cart.on ..."}}` |

## MCP を使わないとき

同じ答えはコマンドラインからも得られます。[`onion check`](project-cli.md#onion-check) の
`--format json` 、[`onion explain`](project-cli.md#onion-explain)、
[`onion debug`](../guide/debugging.md#ステップ実行せずに変数を見る) です。
