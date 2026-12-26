# Shape

**shape** は、テキストと型付き値の対応を記述します。一度宣言すれば、パース・書き戻し・
失敗の伝え方が、そのひとつの記述から出てきます。

## `from re"…"` と `shape` のどちらを使うか {#from-re-or-shape}

どちらも正規表現からレコードのパーサを導出します。違いは、失敗したときに何が返るかです。

| 必要なもの | 書き方 |
|---|---|
| 値か `null`。不正な行は読み飛ばす | `record R(...) from re"…"` → `R::parse`、`R::parseAll` |
| 行が失敗した理由、または `print` で書き戻す | `record R(...) { shape name = re"…" }` → `R::name()` |
| 1つのレコードに複数のフォーマット | `shape` 節を複数書く（`from` と並べても構いません） |

一言でいえば、一致した行だけが要るなら `from`、それ以外も気にするなら `shape` です。

## `derive!(Json, Yaml)` と `shape doc = json` {#derive-or-json-shape}

どちらもレコードを JSON に変換し、元に戻します。違いは、扱える範囲と、失敗したときに返るものです。

| | `derive!(Json, Yaml)` | `shape doc = json` |
|---|---|---|
| 成分 | スカラー、日付、enum、`T?` | スカラー、日付、enum、`T?`、`List`、`Map`、入れ子のレコード |
| 失敗 | `null` | すべての欠陥とそのパスを持つ `Outcome` |
| 形式 | JSON と YAML | JSON。`= yaml` と `= toml` も使えます |
| 呼び出し | `u.toJson()`、`User::fromJson(s)` | `Doc::doc().print(d)`、`Doc::doc().parse(s)` |
| 付随機能 | `toMap` / `fromMap` | `jsonSchema()`、法則（law） |

- **`derive!(Json, Yaml)`:** 平らなレコードで、1 行で呼びたいとき、または YAML が必要なときです。
- **`shape doc = json`:** リストや入れ子のレコードがあるとき、入力が失敗した理由を示したいとき、JSON Schema が必要なときです。

## 何を解決するのか

ログ行をレコードに読むこと自体は前からできました。

```onion
record Access(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val rows = Access::parseAll(logText)
```

1000行のうち5行が壊れている状態でこれを走らせると、995行が返ってきます。残り5行は
**消えます**——数えられず、報告されず、「最初から995行しかなかったファイル」と区別が
つきません。壊れた行に `Access::parse` を呼ぶと `null` が返りますが、これはそもそも
アクセスログでない行に対する戻り値と同じです。

## shape を宣言する

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}
```

`shape name = ...` は境界に名前を与えるので、1つのレコードが必要なだけ持てます。

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
  shape tabbed = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
  shape doc    = json
}
```

`shape` はソフトキーワードなので、通常の識別子としても使えます。

## 読む

`parse` は `Outcome` を返します。値か、値でない理由**すべて**です。

```onion
val o = Access::common().parse(line)
if o.isOk() { println(o.get().path()) }
else        { println(o.describe()) }
```

defect は「どこから来たか」と「何を期待したか」を知っています。

```onion
Access::common().parse("10.0.0.1 GET")
// 行全体が一致しない:
//   expected "match of /(\S+) (\w+) (\S+) (\d+)/", found "10.0.0.1 GET"

Access::common().parse("10.0.0.1 GET /x 99999999999")
//   status: expected Int, found 99999999999      <- 不一致ではなく、壊れたフィールド
```

この区別こそ `from re"..."` が表現できないものです。どちらにも `null` を返します。

## 複数行を読む

```onion
val each = Access::common().eachLine(logText)

val rows    = Outcome::values(each)     // 読めた995行
val defects = Outcome::defects(each)    // 読めなかった5行、行番号つき

foreach d: Defect in defects {
  println("line " + d.origin().line() + ": " + d.expected())
}
```

部分的な結果に意味がない場合は `lines()` を使ってください。all-or-nothing で、壊れた行の
defect をすべてまとめて報告します。

## 書き戻す

shape はパースと書き戻しの両方をこなし、両者は一致します。

```onion
val s = Access::common()
s.parse(s.print(row)).get() == row     // true
```

ただし、すべてのパターンが書き戻せるわけではありません。`\s+` を区切りに使うと一意な
書き戻し方がない（空白は何個？）ので、その shape は read-only になり、そう答えます。

```onion
record Pt(x: Int, y: Int) {
  shape loose = re"(-?\d+)\s+(-?\d+)"
}

Pt::loose().canPrint()     // false
```

「メソッドが黙って存在しない」ではなく、**問い合わせられる**という点が違います。

書き戻しができる shape でも、往復性を壊す値は拒否することがあります。`lines()` と
`sepBy(separator)` は各要素の書き戻し結果を区切り文字（改行、または区切り文字列）で
つなぎますが、これは読み戻すときに「本物の境界」と「要素自身の内容」を区別するための
ものです。要素の書き戻し結果がすでにその区切り文字を含んでいると、つなぐ際に黙って
偽の要素へ分裂してしまいます。両者とも誤った結果を返す代わりに、問題の要素の
インデックスを添えて `IllegalArgumentException` を投げます。

```onion
val intList: Shape[List[Int]] = intShape.sepBy(",")
intList.print(evilInts)   // throws: element at index 1 contains the separator, ...
```

`shape name = config` も一段下で同じ保護を持ちます。`key = value` は行末までが値なので、
改行を含む値も同様に表現できません —— `print` と `printLossless` は、偽のエントリを
挿入する代わりに、問題のフィールド名を添えて例外を投げます。

## 文書を読む

パターンの代わりにフォーマット名を書くと、成分名をキーとして構造化文書を読みます。

```onion
record Person(name: String, age: Int) {
  shape doc = json
}

Person::doc().parse("{\"age\": 30}")
//   name: expected String, found absent
```

サポートしているのは `json`、`yaml`、`toml`、`config` です。未知の名前はコンパイルエラー（E0076）です。

### リスト・入れ子のレコード・欠けてよいキー

`json`、`yaml`、`toml` の shape はスカラーだけでなく構造も読みます。スカラーの成分型に加えて、
成分には次の型が使えます。

- スカラー `S` の `List[S]` — そのスカラーの JSON 配列
- 自身も json か yaml か toml の shape を宣言したレコード `R` — 入れ子のオブジェクト
- そのようなレコードの `List[R]` — オブジェクトの配列
- json shape を宣言した `case` つきの enum — [いくつかのうちの 1 つのオブジェクト](#one-of-several)
- `case` のない enum — 定数の名前
- `java.time` の値、`BigDecimal`、`BigInteger`、`UUID`、`URI` — [下の節を参照](#dates-money-and-enums)
- これらすべての `Map[String, T]` — どんなキーでもよいオブジェクト
- これらすべての `T?` — キーが欠けていても `null` でもよく、そのとき成分は `null`

```onion
record Action(owner: String, task: String) {
  shape doc = json
}

record Summary(title: String, decisions: List[String], actions: List[Action], lead: Action?) {
  shape doc = json
public:
  static def nested(): Boolean
    ensures result
  {
    val v = new Summary("sync", ["ship"], [new Action("sato", "review")], null)
    return Summary::doc().parse(Summary::doc().print(v)).get() == v
  }
}
```

入れ子のレコードは、宣言順で**最初の** json shape を通して読まれます。json shape がなければ、最初の yaml か toml の shape を使います。json shape を複数
持つレコードは、入れ子で使わせたいものを先頭に書きます。レコードの宣言位置は問わず、
自分自身を含むこともできます（`record Node(name: String, kids: List[Node])`）。

失敗は引き続き蓄積され、それぞれが発生箇所までのパス全体を示します。不正な要素が
隣の要素を隠すことはありません。

```onion
Summary::doc().parse("{\"title\": \"t\", \"decisions\": [\"a\", 3], \"actions\": [{\"owner\": \"o\"}, 5]}")
//   decisions[1]: expected String, found 3
//   actions[0].task: expected String, found absent
//   actions[1]: expected object, found 5
```

`yaml` の shape はワークフローや compose ファイルを、`toml` の shape は `Cargo.toml` を、同じように読みます。欠陥は行番号を示します。

```onion
record Step(name: String?, uses: String?, run: String?) { shape doc = yaml }
record Job(steps: List[Step]) { shape doc = yaml }

val job = Job::doc().parse(Files::readText("job.yaml"))
job.defects().forEach { d -> println(d) }
// <input>:4: steps[1].run: expected String, found 5
```

### 日付・金額・enum {#dates-money-and-enums}

次の型は、shape を宣言しなくても成分に使えます。

```onion
import {
  java.math.BigDecimal
  java.time.LocalDate
}

enum State { DRAFT, SENT, PAID }

record Invoice(number: String, due: LocalDate, state: State, amounts: Map[String, BigDecimal]) {
  shape doc = json
}

val text = """{"number": "A-1", "due": "2026-01-31", "state": "SENT", "amounts": {"JPY": 1200, "USD": 19.99}}"""
val invoice = Invoice::doc().parse(text).get()
println(invoice.due().plusDays(30L))       // 2026-03-02
println(invoice.amounts()["USD"])          // 19.99

Invoice::doc().parse(text.replace("SENT", "sent")).defects().forEach { d -> println(d) }
// <input>:1: state: expected "DRAFT" or "SENT" or "PAID", found "sent"
```

| 成分 | 文書での書き方 |
|---|---|
| `LocalDate`、`LocalTime`、`LocalDateTime`、`OffsetDateTime`、`Instant` | ISO 8601 の文字列。TOML では TOML の日付 |
| `Duration` | `1h30m`、`2d 4h`、`1.5s`、`250ms`、または `PT1H30M` のような ISO 8601 の文字列。書き出しは ISO 8601 |
| `BigDecimal`、`BigInteger` | 数値。すべての桁を保って読みます。数値を書いた文字列も読みます |
| enum | 定数の名前（大文字と小文字も区別します） |
| `UUID`、`URI` | 文字列 |

### 既定値

`json`・`yaml`・`toml`・`config` の文書では、キーがないときに成分の既定値を使います。

```onion
record Service(host: String, port: Int = 8080, note: String? = "none") {
  shape doc = json
}

println(Service::doc().parse("{\"host\": \"a\"}").get())
println(Service::doc().parse("{\"host\": \"a\", \"note\": null}").get())
// Service(host=a, port=8080, note=none)
// Service(host=a, port=8080, note=null)
```

- キーがあれば、これまでどおりに読みます。値が不正なら欠陥になり、既定値では補いません。
- 明示的な `null` は、`T?` ならそのまま `null` です。それ以外の成分では欠陥になります。
- 既定値から前の成分を参照できます。例: `record Span(from: Int, to: Int = from + 1)`
- `print` はすべての成分を書き出します。`config` の shape の `parseLossless` と `printLossless` は、使った
  既定値の行を追加しません。既定値のある成分の `null` は `config` では書けず、`IllegalArgumentException` になります。
- 正規表現の shape と `derive!` は、既定値を使いません。

### フォーマットごとの違い

リスト、マップ、入れ子のレコードを読めるのは `json` と `yaml` と `toml` だけです。正規表現・`config` の shape は、
成分ごとに1つの値を読みます。スカラー、日付、enum、`BigDecimal`、`UUID` などです。

```onion
import { java.time.Instant }

enum Level { INFO, WARN, ERROR }
record Line(at: Instant, level: Level, text: String) from re"(\S+) (\w+) (.*)"

val line = Line::parse("2026-12-24T10:00:00Z WARN disk is full")
println(line?.level())                                        // WARN
println(Line::parse("2026-12-24T10:00:00Z LOUD disk"))        // null: その Level はない
```

レコードの shape はすべて同じ成分を読むので、それらを混在させたレコードも
同様です —— E0061 は成分を読めない句を名指しします。

正規表現・`config` の shape も、ほかと同様に `T?` を受け付けます
—— キーが欠けている、またはマッチに参加しなかったキャプチャグループは、非 null の成分が
欠けたときの代替値（`String` なら `""`）ではなく `null` になります。`derive!(Json, Yaml)`
も `T?` を受け付けます —— キーが欠けている、または JSON/YAML の `null` は `null` として
読まれ、`null` の成分はキーを省略せず実際の JSON/YAML `null` として書き戻されます。
キーが存在していても型が違う場合は、どちらにせよレコード全体が失敗します。

### いくつかのうちの 1 つ {#one-of-several}

`case` つきの enum は、いくつかの種類のうちの 1 つであるオブジェクトを読みます。どれなのかはキー `type` が示します。

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Left(number: Int)
  case Closed
}

Event::doc().parse(text) match {
  case Outcome.Ok(Renamed(title)) => println("now " + title)
  case Outcome.Ok(event) => println("something else: " + event)
  case Outcome.Bad(defects) => foreach d in defects { println(d) }
}
```

| 値 | テキスト |
|---|---|
| `new Renamed("Plan")` | `{"type":"Renamed","title":"Plan"}` |
| `new Closed()` | `{"type":"Closed"}` |

- 句は最初の `case` の前に書きます。
- `type` が未知のとき、またはないときは、`type` の位置の欠陥になり、ケースの一覧が示されます。
- JSON Schema は `anyOf` に、TypeScript の型は union になります。

### 構造化出力のための JSON Schema

json shape は、自分が読む文書を JSON Schema として記述できます。LLM の構造化出力モードが
受け取る形式です。レコードと、それに合わせて保守し続けねばならない手書きのスキーマの
二つではなく、レコードだけが回答の唯一の記述になります。

```onion
Summary::doc().jsonSchema()
// {"type":"object",
//  "properties":{"title":{"type":"string"},
//                "decisions":{"type":"array","items":{"type":"string"}},
//                "actions":{"type":"array","items":{"type":"object", ... }},
//                "lead":{"anyOf":[{"type":"object", ... },{"type":"null"}]}},
//  "required":["title","decisions","actions"],
//  "additionalProperties":false}
```

どのオブジェクトも閉じており（`additionalProperties: false`）、既定値のない null 非許容の
成分をすべて `required` に挙げます。null 許容の成分は `null` を許します。
整数型は `integer`、`Double`/`Float` は `number` になります。スキーマは JSON テキストで、
リクエスト本文に埋め込むには `Json::parse` でマップにします。

`hasJsonSchema()` はその shape がこれをできるかに答えます。できるのは json shape だけで、
ほかの shape の `jsonSchema()` は、読まない文書を記述する代わりに例外を投げます。

`describe(component, text)` は成分 1 つに `"description"` を付けます。手書きのスキーマが
持っている項目ごとの説明で、構造化出力の質はそれに左右されます。言語を変える必要は
ありません。

```onion
val schema = Summary::doc()
  .describe("title", "a one-line summary of the decision")
  .describe("risk", "1 (low) to 5 (high)")
  .jsonSchema()
```

新しい shape を返すだけで、読み書きは変わりません。呼び出しは連鎖できます。
`jsonSchema()` が投げる場合と同じく `UnsupportedOperationException` を、その shape に無い
成分名を渡すと `IllegalArgumentException` を投げます。

## ファイルと URL

```onion
val one  = file"person.json".read(Person::doc())
val many = file"access.log".eachLine(Access::common())
val api  = http"https://example.com/p".read(Person::doc())
val rows = file"people.csv".csv(Person::doc())      // List[Person]。1 行につき 1 つ
```

CSV は、成分がどれも単独の値である `json` の shape で読みます。詳しくは
[Csv モジュール](../reference/stdlib.md#csv-モジュール)を見てください。

すべての defect がパスまたは URL を持つので、失敗が*どの*リソースのものか分かります。
読めないファイルも例外ではなく defect です。存在しないかもしれないものを読むのは、
境界では普通のことだからです。

メソッド名が `as` ではなく `read` なのは、`as` がキャスト用のキーワードだからです。

## lossless な shape：L1 と L2

印字できる shape はすべて **L1**（round-trip 則）を保証します：`parse(print(v)) == Ok(v)`。
逆向きの **L2** —— `print(parse(t)) == t` —— は一般には成り立ちません。理由はありふれて
います。`"007"` は立派な `Int` ですが印字すると `"7"` になり、空白だけが違う2つの文書は
同じ値に解析されます。L2 まで満たす shape が **lossless** であり、「編集して書き戻す」は
その上に築かれます。

`shape name = config` が最初の lossless な shape です：コメント付き `key = value` 文書。
`parseLossless` は値と一緒に `Residue` を返します —— shape が値に消費しなかったすべて：
コメント、空行、キーの順序、スペーシング、未知のキー、そして各値の元の綴り。
`printLossless` が2つを再組立てします：

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
public:
  static def l2(): Boolean
    ensures result
  {
    val t = "# prod\nhost = h\nport = 007\ndebug = true\n"
    val r = Server::cfg().parseLossless(t).get()
    return Server::cfg().printLossless(r.value(), r.residue()) == t
  }
}
```

この `ensures result` の述語こそが要点です：L2 はコメントではなく、ビルド時に機械検査され、
満たさなくなった shape はコンパイルが通らなくなります。編集も同じ対を通ります ——
1つのコンポーネントを変えるとその値スロットだけが再描画され、*変えていない*
コンポーネントは元の綴りを保ちます。プログラムが実際に port を変えない限り、`007` は
`007` のままです。

losslessness は既定ではなく主張です：`isLossless()` は正直に答え、lossy な shape は
空の residue でごまかす代わりに `parseLossless` を拒否し、residue はそれを生んだ shape
だけが受け取ります。

config ファイルの `String` の値には、規則が一つだけあります。
二重引用符の中の文字列はそのまま読み、それ以外は前後の空白を取り除きます(trim)。
`print` は必要なとき(前後に空白がある、`"` で始まる、または ` #` を含む)だけ値を引用符で囲みます。
そのため、L1 の往復で空白が失われることはありません。

| ファイルの記述 | 読んだ値 |
|---|---|
| `name = "Alice"` | `Alice` |
| `name =   Alice  ` | `Alice` |
| `name = "  Alice  "` | `  Alice  ` |
| `name = Alice   # admin` | `Alice` |
| `name = "A #1"  # admin` | `A #1` |
| `name = a#b` | `a#b` |

空白に続く `#` は行末コメントになります(どの成分でも同じです)。` #` を含む値は引用符で囲みます。
`printLossless` で編集しても、その行のコメントは残ります。

引用符の中では、`\"` が引用符、`\\` がバックスラッシュです。それ以外のバックスラッシュはそのまま残ります。
閉じる `"` のない値や、中に裸の `"` がある値は、その行の `Defect` になります。

### レンズでファイルを編集する

`Lossless` はレンズです。`edit` が値への更新を焦点に当て、`render` が residue を通して
テキストを再組立てします。`file"..."` がバイト忠実な読み込みを提供するので、「設定の
キーを1つ変える、ファイルを壊さずに」—— あらゆる即席設定エディタが失敗する仕事 ——
は3行になり、`tool` の中に置けば書き戻しは宣言・検査された効果になります：

```onion
val lens = file(path).readLossless(Server::cfg()).get()
val out  = lens.edit { v -> v.copy(port = 9090) }.render()
Files::writeText(path, out)
```

実行後の `diff` は変更行をちょうど1行だけ示します。デモ（`run/ConfigEditDemo.on`）は
これを tool として実行するので、何かが起きる前に `--plan` が読み書きを見せてくれます。

## ビルド時に shape を検査する

`Boolean` を返して `ensures result` と述べる `static def` は、コンパイル時に実行されます。往復の性質を機械検査できます。引数があるときはサンプリングで実行されます。

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

引数の型からサンプルを生成できない述語はエラー（E0113）になります。読み飛ばしません。
実行されない検査が「通った検査」に見えてはいけないからです。

## 自分の shape を書く

同梱の導出（`re""`、`json`、`yaml`、`toml`、`config`）は意図的に閉じた集合です —— 法則が
導出と一緒に付いてくるからです。コンパイラが知らないフォーマット —— 固定幅レコード、
バイナリフレーミング、独自ワイヤプロトコル —— には `onion.Shape[T]` を直接実装します：

```onion
class FixedWidth conforms Shape[Person] {
public:
  def this {}
  def parse(text: String, origin: Origin): Outcome[Person] { ... }
  def canPrint(): Boolean = true
  def print(v: Person): String { ... }
  def describe(): String = "fixed-width Person"
}

def fixedWidthL1(): Boolean
  ensures result
{
  val s = new FixedWidth()
  val v = new Person("KOTA", 42)
  return s.parse(s.print(v)).get() == v
}
```

コンビネータ —— `eachLine`、`sepBy`、`xmap`、`orElse` —— は無償で付いてきて、失敗は
同梱 shape と同じ `Outcome`/`Defect` の語彙で語られます。

自分で書いた shape の round-trip は、何も書かなくてもビルドが検査します。値のサンプルを生成し、
`parse(print(v))` が `v` に戻ることを確かめます：

- 戻らない値があればコンパイルエラー（**E0114**）です。その値もメッセージに出ます。
- 一部の値しか書き出せない shape では、`printable(v)` をオーバーライドします。
- サンプルを生成できない型は警告 W0022、入出力をする shape は警告 W0023 になります。
- parse 専用の shape は `canPrint(): false` でそう言います。検査はされません。

`fixedWidthL1` のような述語は、自分で選んだ値の検査を加えます。偽なら E0113 です。

## `Shapes` を直接使うとき

`onion.Shapes` は `shape name = ...` が導出するのと同じ4つの構築を、通常の API として
公開しています。自分で宣言していない型に対する shape はこちらで書けます:

- `Shapes::regex` — `re"..."` 形式
- `Shapes::json` — `json` 形式。5 引数のオーバーロードは拡張された成分タグ
  （`List[Int]`、`Nested`、末尾の `?`）と、成分ごとの入れ子 shape のサンクを受け取る
- `Shapes::yaml` — `yaml` 形式
- `Shapes::toml` — `toml` 形式
- `Shapes::config` — `config` 形式。`shape name = config` と同様に lossless
  （`parseLossless`/`printLossless`）

## 関連項目

- [スクリプティング](scripting.md) — scheme リテラル、`|>`、auto-CLI
- [言語仕様](../reference/specification.md#records)
- `run/BrokenLogDemo.on` — 全体を1つのプログラムにしたもの
