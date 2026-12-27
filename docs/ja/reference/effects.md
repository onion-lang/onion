# 効果（Effects）

効果とは、ファイルを読む、ネットワークを使うなど、呼び出しがプログラムの外の世界に対して
できることです。コンパイラはすべてのメソッドの効果を調べます。`--effects` を付けると表示されます：

```bash
$ onionc --effects Report.on
Report#main(java.lang.String[]): console,read
Report#readCfg(java.lang.String): read
Report#<init>(): pure
```

`onionc --effects` は、コンパイルして表示します。`onion --effects` は、表示したあとスクリプトを
実行します。

このページでは、効果の一覧、効果の情報の出どころ、解析が約束することとしないことを説明します。
`tool` は、自分がしてよいことを効果で宣言します。[tools ガイド](../guide/tools.md)を見てください。

## 語彙

メソッドは効果の集合を持ちます。空の集合は `pure` と表示されます。

| 効果 | 呼び出しができること |
|---|---|
| `read` | ファイルシステムを読む |
| `write` | ファイルシステムに書く。`Files::copy` は `read` と `write` の両方を持つ |
| `net` | ネットワークを使う（送信も受信も） |
| `exec` | プロセスを起動、置換、終了する。`Proc::run` のほか、`System::exit` も含む |
| `env` | プロセスの環境を読む。環境変数、システムプロパティ、作業ディレクトリ、JVM の統計 |
| `clock` | 時計を読む、または時間を待つ。`DateTime::now`、`Timing::sleep` |
| `rand` | 乱数を引く |
| `console` | 標準入力、標準出力、標準エラー出力を使う |
| `unknown` | 何でもありうる。コンパイラはこの呼び出しの情報を持っていない |

誰も分類していない Java のメソッドは、`pure` ではなく `unknown` です。それを呼ぶ `tool` は、
`unknown` を明示的に許可する必要があります。

もう一つ、内部だけで使う効果 `mutate` があります。呼び出しが終わったあとも残るメモリに書き込む、
という意味です。フィールド、配列の要素、コレクション、`StringBuilder` などが当たります。
これはプログラム自身の状態の話なので、`tool` は宣言しません（`requires { mutate }` は E0079 です）。
[契約](specification.md)の式は、この効果を持てません。

```
$ onionc --effects Counter.on
Counter#set(int): mutate
Counter#get(): pure
Counter#<init>(int): pure
```

コンストラクタが自分の `this` に値を入れても、`mutate` にはなりません。まだ誰もそのオブジェクトを
持っていないからです。そのため `new Counter(1)` は `pure` です。

## 事実の出どころ

コンパイラには `onion/effect-table.txt` という表が入っています。1行が1つのメソッドを分類します。
`*` を使うと、クラス全体を分類します。メソッドの行は、クラスの行より優先されます：

```
onion.DateTime#*=pure
onion.DateTime#now=clock
onion.Files#copy=read,write
onion.Cli#parse=console,exec
```

表には次のものが入っています。

- **標準ライブラリのすべて。** 効果を持つクラスは `Files`、`FileWatcher`、`FileResource`、`Csv`、`Proc`、`Http`、
  `HttpResource`、`Config`、`IO`、`Terminal`、`Cli`、`DateTime`、`Timing`、`Bench`、`Rand`、`OnionMath`、`Archive`、
  `Db`、`Migration`、`Migrations`、`Schema`、`Seeds`、`Net`、`Server`、`WebApi`、`Sessions`、
  `RateLimit`、`Hash`、`Crypt`、`Jwt`、`Retry`、`Cache`、`Future`、`Concurrent`、`Cron`、`Mail`、`Log`、`ToolCli` です。
  組み込みの拡張メソッドでは、`Map` の `getOrPut`
  （`onion.prelude.Extension$Map_K_V`）が `mutate` です。
- **よく使う JDK の値とコレクション**、そして `java.time`。`java.time` の `now` は `clock` です。
- **JDK のファイル操作。** `java.io` のファイルストリームと `File`、`java.nio.file.Files` です。
  `BufferedReader` などのラッパーは `unknown` のままです。ソケットや `System.in` を包むことがあるからです。
- **効果を持つことで知られる JDK の呼び出し。** `System::getenv`、`System::exit`、`Runtime::exec`、
  `Thread::sleep`、そして `System::out` の型である `PrintStream` です。

`List`、`Map`、`Set`、`StringBuilder`、`Iterator`、`Matcher`、`StringJoiner` など、変わる状態を持つ
クラスでは、`mutate` が既定です。オブジェクトを変えないと分かっているメソッドとコンストラクタだけが、
`pure` として載っています。そのため、後の JDK で増えたメソッドが誤って `pure` になることはありません。

表が見分けるのは型であり、個々のオブジェクトではありません。`PrintStream` は、ファイルに書く場合でも
`console` です。この違いが重要なときは、`Files` と `IO` を使ってください。

## ライブラリは自分の呼び出しを分類できる

ライブラリの jar は、同じ形式の表を次の場所に入れておけます：

```text
META-INF/onion/effect-table.txt
```

コンパイラは、コンパイル時のクラスパスにあるすべての jar からこの表を読みます。`-classpath`、
スクリプトの `//> using dep` の行、プロジェクトの `[dependencies]` が対象です。そのライブラリを呼ぶ
`tool` は、`unknown` の代わりに、`requires { net, env }` のような本当の効果を宣言できます。

効果には、固定のオペランド（対象）を `effect:operand` の形で付けられます：

```text
# Class#method=effect[:operand][,effect[:operand]...]   or   Class#method=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#claude=pure
```

- オペランドは、最初の `:` から次の `,` までです。前後の空白は除きます。
- 空にはできません。`pure` と `unknown` には付けられません。
- そのメソッドのすべての呼び出しで、`--plan` に表示され、`--contract` の `staticOperands` に載ります。
  呼び出しそのものから読み取ったオペランドに追加されます（[ソースに書かれたオペランド](../guide/tools.md#ソースに書かれたオペランド)を参照）。

ライブラリの表には、次の規則があります。

- **自分のクラスだけ。** 行が有効なのは、そのクラスのファイルが同じ jar にあるときだけです。
  ほかの行は無視され、jar ごとに1つの警告 **W0018** が出ます。
- **`onion.*` と `java.*` では、組み込みの表が優先される。** 組み込みの表にない `onion.*` のクラス
  （`onion.llm.Llm` など）は、ライブラリが分類できます。
- **クラスパスで先にある jar が優先される。** 2つの jar が同じクラスを分類しているときは、先の jar の
  行だけが使われます。
- **壊れた表は、全体が無視される。** 警告 **W0017** が jar と行を示します。その jar への呼び出しは
  `unknown` に戻るので、それを使う `tool` は E0077 で失敗します。

コンパイラがこれらの表を読むのは、プログラムが `tool` を宣言しているときか、`--effects` を付けたとき
だけです。クラスパス上のディレクトリは見ません。どちらの警告も `--Wno W0017,W0018` で消せます。

## メソッドの集合はどう計算されるか

コンパイラは、本体にあるすべての呼び出しを見て、その効果を合わせます。

- ライブラリの呼び出しは、表にある効果を持ちます。
- 自分のプログラムのメソッドやコンストラクタの呼び出しは、その呼び出し先について計算した効果を持ちます。
  何段階の呼び出しでも、再帰があっても同じです。
- どちらでも分からない呼び出しは `unknown` です。

意外に思えるかもしれない点が2つあります。

- **ラムダ**の効果は、呼び出すメソッドではなく、作るメソッドに数えられます。
- **デフォルト引数**の効果は、引数を省略した呼び出し側に数えられます。
  `def f(n: Long = System::currentTimeMillis())` なら、`f` は `pure` で、`f()` を呼ぶ側が `clock` を持ちます。

結果が示すのは、メソッドが*できる*ことであり、ある実行で*する*ことではありません。実行されない分岐も
数えられます。答えたい問いは「これを実行するとき、何を許すのか」です。効果が余分にあっても害は
ありませんが、足りないと困ります。

## 約束しないこと

- **サンドボックスではありません。** プログラムの実行を止めるものではありません。効果は、実行してよいかを
  あなたや `tool` が判断するための情報です。
- **リフレクション、クラスローダー、ネイティブコードの先は追いません。** それらに届く呼び出しは `unknown` です。
- **表が説明するのは、配布されている標準ライブラリです。** `onion.Files` という名前のクラスを自分で
  用意しても、表の内容が使われます。
- **オペランドは完全ではありません。** `--plan` は、ソースから読み取れるオペランドも表示します。リテラルの
  URL のホスト、`Proc` のコマンド、`System::getenv` に渡した名前、リテラルのパスです。リテラルでない
  オペランドは `(operand not statically known)` と表示され、推測はされません。
