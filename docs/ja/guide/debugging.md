# デバッグ

まずエラーの報告を読みます。次に値を表示します。デバッガで止めるのは、その後です。

## 報告を読む

スクリプトは、失敗した行の番号と中身、そこまでの呼び出し元を表示します。`onion run` も同じです。

```console
$ onion cart.on
cart.on:6: error: IllegalArgumentException: negative count: ink
  6 |     if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
  called from cart.on:11
  (run with --stacktrace for the full JVM trace)
```

| 実行したもの | スタックトレース全体を見るには |
|---|---|
| `onion script.on` | `onion --stacktrace script.on` |
| `onion run` | `onion run --verbose` |
| `onion test` | 失敗した行は報告に出ます。`--verbose` は、テストが表示したものも見せます |
| `java -jar app.jar` | いつも表示されます |

トレースでは、自分のファイルを探します。

```text
	at cartMain.total(cart.on:6)
	at mainMain.main(main.on:3)
```

`cart.on` の関数は、`cartMain` というクラスに入っています。ラムダのコードは、`cartMain$Closure1` のような
別のクラスに入ります。

## 表示とログ

- **`println(x)`** が手軽です。レコード、リスト、マップは中身が出ます。
- **`Log::debug("cache", ["size": n])`** は、プログラムに残しておけます。`ONION_LOG=debug` のときだけ
  表示されます。

## 型を尋ねる

型についてコンパイラと意見が合わないときは、尋ねてください。REPL の `:type` は、コードを実行しません。

```text
$ onion repl
onion> val x = [1, 2]
onion> :type x.map { y -> y * 2.0 }
x.map { y -> y * 2.0 }: List[Double]
```

[言語サーバー](../tools/language-server.md)につないだエディタなら、名前にカーソルを合わせると型が出ます。

## ステップ実行せずに変数を見る

`onion debug` は、プログラムを一度だけ実行して報告を書きます。デバッガの前に人が座る必要がないので、
AI エージェントにも、ログに残すときにも、急ぐときにも向いています。例外には、すべての呼び出し元の変数が付きます。

```console
$ onion debug cart.on
[1] exception java.lang.IllegalArgumentException: negative count: ink  (not caught)
  at cart.on:6 in cartMain.total
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    sum: Int = 240
    i: Item = Item(name=ink, price=80, count=-1)
  at cart.on:11 in cartMain.start
    11 | println(total([new Item("pen", 120, 2), new Item("ink", 80, -1)]))
    args: String[] = []
exit code: 1
```

値がどうやってできたかを見るには、関数を追跡します。各行に、その行が変えたものが付きます。

```console
$ onion debug --trace total cart.on
[1] trace of cartMain.total, called from cart.on:11
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    4 | var sum = 0    # sum = 0
    5 | foreach i in items {    # i = Item(name=pen, price=120, count=2)
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    7 | sum += i.price() * i.count()    # sum: 0 -> 240
    5 | foreach i in items {    # i = Item(name=ink, price=80, count=-1)
```

| 見たいもの | オプション |
|---|---|
| ある行や関数での変数 | `--at 7`、`--at cart.on:7`、`--at total`、`--at Cart.total` |
| 気になる回だけ | `--at "7 if sum > 100"` |
| すべての変数の代わりに、いくつかの式 | `--at 7 --show "i.name()" --show "sum / 2"` |
| 関数のすべての行 | `--trace total` |
| プログラムが捕まえた例外も | `--caught` |
| 1 か所につき、最初の 5 回より多く | `--hits 50` |
| 60 秒待たずに答えを | `--timeout 5` |

- **使える対象**は、スクリプトとプロジェクトです。プロジェクトは `onion debug run -- <引数>`、テストは
  `onion debug test <名前>` とします。オプションは、これらの語より前に書きます。
- **終わらないプログラム**は、制限時間で止めます。そのとき各スレッドがどこにいるかを、変数と一緒に報告します。
  デッドロックなら、だれがロックを持っているかも出ます。
- **プログラムが表示したもの**は、`out|` か `err|` に続けて、停止と停止のあいだの実際の位置に出ます。長い出力は、
  最初と最後の行だけを残します。
- **値の表示**には、その値の `toString()` を実行します。`--show` や `if` も、プログラムのメソッドを呼べます。
- **終了コード**は、プログラムを実行できれば `0` です。プログラム自身の終了コードは、最後の行に出ます。

## 行で止める

VS Code に [Onion の拡張](../tools/language-server.md#vscode-連携)を入れているなら、行の左の余白をクリックして
F5 キーを押します。プログラムがそこで止まり、変数が見えます。

Debug Adapter Protocol に対応したほかのエディタ（Neovim や Emacs など）でも、同じことができます。
`onion-lsp --debug-adapter` を[設定してください](../tools/language-server.md#デバッグ)。

### jdb

JVM のデバッガなら、どれでも Onion のプログラムを止めて変数を見られます。デバッガを待つように起動します。

```bash
export ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005"
onion run                 # または onion script.on
```

別のターミナルから接続します。`jdb` は JDK に付いています。

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at cartMain:7
main[1] run
Breakpoint hit: "thread=main", cartMain.total(), line=7 bci=83
main[1] locals
Method arguments:
items = instance of java.util.ArrayList(id=1237)
Local variables:
sum = 0
i = instance of Item(id=1238)
main[1] print i
 i = "Item(name=pen, price=120, count=2)"
main[1] where
  [1] cartMain.total (cart.on:7)
  [2] mainMain.main (main.on:3)
```

| コマンド | 働き |
|---|---|
| `stop at cartMain:7`、`stop in Item.name` | 行またはメソッドにブレークポイントを置く |
| `locals`、`print i` | 変数をすべて、または一つだけ表示する |
| `next`、`step`、`cont` | 次の行へ、呼び出しの中へ、または先へ進む |
| `catch java.lang.IllegalArgumentException` | その例外が投げられた所で止まる |

- jar では、同じオプションを Java に渡します: `java -agentlib:jdwp=... -jar app.jar`。
- 終わったら `unset ONION_JAVA_OPTS` を実行します。忘れると、どの `onion` コマンドもデバッガを待ちます。
- **アドレスは `127.0.0.1` のままにしてください。** このポートに届く人は、あなたの権限でコードを
  動かせます。

## 止まったままのプログラム、遅いプログラム

JDK の道具は、動いている Onion のプログラムにも使えます。

```bash
jps -l                                   # プロセス番号
jcmd <pid> Thread.print                  # 各スレッドがいましていること
jcmd <pid> GC.class_histogram            # メモリを占めているオブジェクト
```

`Thread.print` には、トレースと同じように関数名と行番号が出ます。数秒おいて二度取ってください。両方に
出る行が、プログラムの待っている所です。

どこに時間がかかっているかは、Flight Recorder で記録します。できたファイルは
[JDK Mission Control](https://jdk.java.net/jmc/) で開きます。

```bash
ONION_JAVA_OPTS="-XX:StartFlightRecording=filename=run.jfr" onion report.on
jfr summary run.jfr
```

一部分の時間だけを計るには、`Timing::measure("load") { load() }` を使います。

## 本番でだけ起きるとき

- あとで探せるように、項目を付けてログを書きます: `Log::error("could not save", ["id": id], e)`。
- `server.accessLog()` は、リクエストごとに `id` を付けます。例外の行にも同じ `id` が出ます。
- ログ、メトリクス、死活監視は[本番運用](production.md)にあります。

## コンパイラがおかしいとき

コンパイラが異常終了したり、プログラムがソースと違う動きをしたりするのは、Onion のバグです。プログラムを
できるだけ短くして、[報告してください](https://github.com/onion-lang/onion/issues/new?template=friction.md)。

## 次のステップ

- [スクリプトランナー](../tools/script-runner.md) - `onion` のすべてのオプション
- [エラーコード](../reference/error-codes.md) - コンパイルエラーの意味
