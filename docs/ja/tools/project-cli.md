# プロジェクトCLI

`onion` コマンドで、プロジェクトの作成・ビルド・実行・テスト・公開ができます。プロジェクトとは、
`onion.toml` があり、ソースを `src/`、テストを `tests/` に置いたディレクトリです。ほかの設定は要りません。

ファイル1つなら、プロジェクトは不要です。`onion file.on` で[実行できます](script-runner.md)。

## クイックスタート

```bash
onion new hello
cd hello
onion run
onion test
```

`onion new hello` は次の構成を作成します。

```text
hello/
├── onion.toml
├── src/
│   └── main.on
└── tests/
    └── main_test.on
```

生成物は `hello/target/` 以下に置かれ、`onion clean` で削除できます。
Gitリポジトリの初期化は行われず、既存のパスを上書きすることもありません。

生成されるマニフェスト:

```toml
[package]
name = "hello"
version = "0.1.0"
```

生成されるプログラム:

```onion
def main(): void {
  println("Hello, hello!")
}
```

生成されるテスト:

```onion
import { onion.test.FunSuite }

class MainSuite extends FunSuite {
public:
  def this {
    test("addition") {
      assertEquals(2 + 2, 4)
    }
  }
}

new MainSuite().run()
```

## コマンド

```text
onion help [<command>]
onion new [--web] <name>
onion init [--web] [<名前>]
onion build [--verbose]
onion run [--verbose] [-- <引数...>]
onion test [--verbose] [--coverage] [--update-snapshots] [--report-xml <パス>] [<名前>...]
onion check [--format text|json|github] [--deny-warnings] [<パス>...]
onion audit [--with <エージェント>] [--model <名前>] [--author <エージェント>] [--rounds <n>] [--answer <ファイル>] <source.on>
onion debug [--at <場所>] [--trace <関数>] [...] <source.on> | run | test
onion explain <コード>
onion mcp [--read-only]
onion search [<単語>...]
onion add [--test] <group:artifact[:version]>
onion add --path <ディレクトリ>
onion add --git <URL> [--tag <タグ> | --rev <コミット>]
onion remove <名前>...
onion outdated
onion update [--major] [<名前>...]
onion generate migration <名前> [<列>:<型>...]
onion generate seeds
onion db:migrate [--to <バージョン>] [--no-dump] [--database <URL>]
onion db:rollback [--steps <数>] [--no-dump] [--database <URL>]
onion db:migrate:redo [--steps <数>] [--no-dump] [--database <URL>]
onion db:migrate:status [--database <URL>]
onion db:schema:load [--database <URL>]
onion db:schema:dump [--database <URL>]
onion db:seed [--database <URL>]
onion db:setup [--database <URL>]
onion package [--native] [-o <ファイル>]
onion publish [--dry-run | --release]
onion clean
onion doc [-d <ディレクトリ>] [<source.on>...]
onion fmt [--check] [<パス>...]
onion migrate [--check] [-classpath <パス>] <パス>...
```

### `onion help`

`onion help` は、すべてのコマンドを1行ずつの説明とともに一覧します。`onion help <command>` か
`onion <command> --help` で、書き方とオプションの意味を見られます。

```text
$ onion help package
Write one jar that runs with java -jar, or one native program.

Usage:
  onion package [--native] [-o <file>]

Options:
  --native             Write a program that needs no Java and starts in milliseconds (needs GraalVM)
  -o <file>            Where to write it
```

コマンドを打ち間違えると、近い名前を示し、`2` で終了します。

```text
$ onion buidl
エラー: `buidl` という onion のコマンドもファイルもありません。
もしかして: `onion build`
コマンドの一覧は `onion help` で見られます。
```

`--` の後ろはプログラムに渡します。`onion run -- --help` は、プログラム自身のヘルプを表示します。

### `onion init`

カレントディレクトリをプロジェクトにします。

```text
$ cd notes
$ onion init
Created /home/me/notes/src/main.on
Created /home/me/notes/tests/main_test.on
Created /home/me/notes/onion.toml
```

- **プロジェクト名**はディレクトリ名です。使えない文字は `-` に変えます。
  `onion init <名前>` で指定できます。
- **すでにあるファイルは変更しません。** `src/main.on` を書くのは `src/` に `.on` ファイルが
  ないときだけです。`tests/main_test.on` を書くのは `tests/` にテストがないときだけです。
- **`src/` の外にある `.on` ファイル**は、移動せずに一覧で示します。プロジェクトに入れる
  ものは自分で移してください。

### `onion new --web`

代わりにWebアプリを作ります。型付きの JSON API、それを使う画面、テストが入ります。
[Webアプリ](../guide/web-apps.md) を参照してください。

- `onion init --web` は、今のディレクトリに作ります。
- `src/`・`tests/`・`web/` のどれかがあれば、何も書かずに中止します。

### `onion run` が失敗したとき

捕まえなかった例外は、ファイル名、行番号、そこまでの呼び出しと一緒に表示します。終了コードは
`1` です。

```text
$ onion run
src/ink.on:2: error: IllegalArgumentException: negative count: ink
  2 |   if n < 0 { throw new IllegalArgumentException("negative count: " + name) }
  呼び出し元 src/main.on:2 (main)
  (完全な JVM スタックトレースは onion run --verbose で確認できます)
```

`--verbose` を付けると、Java のスタックトレースも表示します。

### `onion test <名前>...`

名前に指定した文字列を含むテストだけを実行します。

```text
$ onion test "adds two"
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
```

- **探す対象**は、`onion test` が表示する名前（`<ファイル> / <スイート> / <テスト>`）です。
  大文字と小文字は区別します。
- **ファイルのパス**を指定すると、そのファイル全体を実行します（`onion test math_test`）。
- **スイートのないファイル**は、パスが一致したときだけ実行します。
- **1件も一致しないとエラー**になり、終了コードは `1` です。名前の打ち間違いが成功に
  見えることはありません。
- テストファイルのコンパイルは全部行います。コンパイルできないファイルは、パスが一致しない
  限り `note:` で知らせるだけです。
- スイートを宣言したファイルは、テストを探すために起動します。そのため、そのファイルの
  トップレベルのコードは動きます。

### `onion test --report-xml`

結果を JUnit XML で書き出します。CI は、どのテストが失敗したかをこれで表示できます。

```bash
onion test --report-xml target/test-reports/junit.xml
```

集計の行と終了コードは変わりません。レポートを書けないときは、それ自体がエラーになります。

### `onion test --coverage`

テストが `src/` のどの行を実行したかを示します。

```text
$ onion test --coverage
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
Line coverage: 83.3% (35 of 42 lines)
Wrote /home/me/calc/target/coverage/index.html and /home/me/calc/target/coverage/cobertura.xml
```

| ファイル | 用途 |
|---|---|
| `target/coverage/index.html` | 人が読むもの。ファイルごとの割合と、実行された行・されなかった行に色を付けたソース |
| `target/coverage/cobertura.xml` | CI が読むもの。GitLab、Jenkins、Azure DevOps、Codecov が対応する Cobertura 形式 |

- **数えるのはコードのある行だけです。** 空行、コメント、閉じ括弧だけの行は数えません。
- **行のコードが一部でも動けば、実行済みと数えます。** 1 行に書いた `if a { b() } else { c() }` では、
  どちらの分岐が動いたかは分かりません。
- **テストの名前を指定すると**、そのテストだけの結果になります。レポートは実行のたびに置き換わります。
- **測定しないもの:** テスト自身、依存ライブラリ、フィールドの初期化式、テストが別プロセスとして起動したプログラム。
- 終了コードが示すのは、これまでどおりテストの成否だけです。

### `onion check`

何も実行せずに、エラーと警告を探します。

```text
$ onion check
src/main.on:3:14: [E0000] 型 Int が期待されている箇所に、型 String を使用しました。
  ヒント: 文字列から数値を読むには `.toInt()` を使ってください。数値でないこともあるなら `.toIntOrNull()` を使います。
  3 | val x: Int = "s"
    |              ~~~
Checked 12 file(s): 1 error(s), 0 warning(s)
```

- **プロジェクトの中では、** `src/` と `tests/` のすべてのファイルを検査します。`onion build` は
  テストをコンパイルしません。
- **パスを渡すと、** そのスクリプトやディレクトリを検査します。プロジェクトのファイルは
  プロジェクト全体と一緒に、スクリプトは単独で検査します。
- **あなたのコードは動きません。** プロジェクトの中に何も書き込みません。ビルドが評価する契約の
  述語も評価しないので、`onion build` があとから `E0113` を報告することはあります。ただし、パスや
  git で依存しているほかの Onion プロジェクトは、ビルドのときと同じく先にビルドします。
- **終了コード**は、エラーがあれば `1` です。`--deny-warnings` を付けると、警告でも `1` になります。
- **`--hook`** は、エージェントが編集の直後に使うものです。[AIエージェントとOnion](ai-agents.md#ほかのエージェントから検査する)を見てください。

| `--format` | 用途 |
|---|---|
| `text` | 人が読む形式。既定です |
| `json` | プログラム向け。`diagnostics` に、ファイル・位置・重大度・コード・メッセージが入ります |
| `github` | GitHub Actions 向け。プルリクエストの該当行にメッセージが出ます |

### `onion audit`

ファイルの契約を別のAIモデルに見せ、契約が許してしまう誤った実装を探させます。
[別のAIに仕様の穴を探させる](../guide/contracts.md#別のaiに仕様の穴を探させる)を参照してください。

### `onion debug`

プロジェクト（`onion debug run`）、そのテスト（`onion debug test <名前>`）、またはスクリプトを実行し、
例外・行・関数での変数を報告します。
[デバッグ](../guide/debugging.md#ステップ実行せずに変数を見る)を参照してください。

### `onion explain`

エラーや警告のコードの意味を、インストール済みのバージョンのドキュメントから表示します。

```text
$ onion explain E0066
`E0066` — raw なジェネリック型は使用できない

ジェネリック型が型引数なしで使われました。...
```

ネットワークは要りません。ロケールが日本語なら日本語で表示します。

### `onion mcp`

Model Context Protocol（AI エージェントが外の道具を使うための規格）のサーバーを起動します。AI エージェントが Onion のコードを検査・実行し、
ドキュメントを調べられるようになります。[AIエージェントとOnion](ai-agents.md)を参照してください。

### `onion search`

公開の一覧から Onion のライブラリを探し、追加するためのコマンドを表示します。

```text
$ onion search claude
onion-llm - Calls Claude and reads the answer back as a typed record
  https://github.com/onion-lang/onion
  onion add org.onion-lang:onion-llm
```

- **すべての単語**が、名前・説明・アドレスのどれかに含まれるものを表示します。大文字と小文字は
  区別しません。単語を省くと一覧をすべて表示します。
- **載っているのは Onion のライブラリだけ**です。Java のライブラリは
  [central.sonatype.com](https://central.sonatype.com) で探せます。
- **自分のライブラリを載せるには**、
  [libraries.toml](https://github.com/onion-lang/onion/blob/main/libraries.toml) に数行を足す
  プルリクエストを送ります。Maven Central にあるか、git リポジトリにバージョンのタグが
  付いていることが条件です。載っていることは、コードを審査したという意味ではありません。

### `onion add`

`onion.toml` に依存を1つ追加します。

```text
$ onion add com.google.code.gson:gson
Resolving com.google.code.gson:gson:2.15.0
Added "com.google.code.gson:gson" = "2.15.0"
$ onion add --path ../greeter
Added greeter = { path = "../greeter" }
```

- **バージョンを省くと**、プレリリースを除いた最新版を使います。探す順番は、プロジェクトの
  リポジトリ、Maven Central です。`group:artifact:version` と書けば指定できます。
- **先に確かめます。** 解決できないライブラリなら、何も変更しません。
- **すでにあるライブラリ**は、その行のバージョンだけを書き換えます。
- **`--test`** を付けると、[テストだけで使う依存](#test-dependencies)として追加します。
- **`--path <ディレクトリ>`** は[別の Onion プロジェクト](#パスで別のプロジェクトを使う)を、
  そのプロジェクトの名前で追加します。
- **`--git <URL>`** は [git リポジトリにある Onion プロジェクト](#gitのプロジェクトを使う)を、
  そのプロジェクトの名前で追加します。`v1.2.0` のようなバージョンのタグのうち最新のものを使います。
  `--tag` か `--rev` で指定もできます。
- **ファイルのほかの部分はそのまま**です。コメントも残ります。

`onion.lock` は、次の `build`・`run`・`test` のときに更新されます。

### `onion outdated`、`onion update`

`outdated` は、新しいバージョンがある依存を一覧にします。`update` は、そのうち今のコードを
壊さないはずのものに上げます。

```text
$ onion outdated
Library                    Now       Compatible  Newest
com.google.code.gson:gson  2.10.1    2.15.0      2.15.0
com.google.guava:guava     31.1-jre  -           33.8.0-jre
$ onion update
Changed com.google.code.gson:gson from 2.10.1 to 2.15.0
com.google.guava:guava 33.8.0-jre may break your code. To take it: onion update --major com.google.guava:guava
```

- **Compatible（互換）** は、先頭の数字が同じという意味です。2.10 から 2.15 などです。1.0 より前は
  先頭の2つが同じものです。0.4.1 から 0.4.9 などです。これは慣習で、守らないライブラリもあります。
  上げたあとはテストを実行してください。
- **`--major`** を付けると、番号に関係なく最新版にします。
- **名前**を書くと、その依存だけを上げます。`onion update gson` のように書きます。短い名前が
  2つのライブラリで重なるときは `group:artifact` と書きます。
- **全部か、なしか**です。新しいバージョンの組を解決できなければ、`onion.toml` は元のままです。
- **git の依存**は、新しいバージョンのタグに移ります。`rev` や `path` の依存は変えません。
- **プレリリースは飛ばします。** 今プレリリースを使っているときは対象にします。`-jre` が
  `-android` に変わるようなことはありません。

### `onion remove`

`onion.toml` から依存を外します。

```text
$ onion remove gson
Removed "com.google.code.gson:gson" = "2.15.0"
```

### `onion generate migration`、`onion db:`

データベースのテーブルを少しずつ変えていきます。使い方は
[データベースのガイド](../guide/database.md#テーブルの構造を変える)に、マイグレーションに書けることは
[リファレンス](../reference/stdlib.md#スキーマのマイグレーション)にあります。

```text
$ onion generate migration AddEmailToUsers email:string:uniq
Created db/migrate/20261223093000_add_email_to_users.on
$ onion db:migrate --database jdbc:sqlite:app.db
```

- **名前で書く内容が決まります。** `Create<テーブル>`、`Add<内容>To<テーブル>`、`Remove<内容>From<テーブル>` は、
  渡した列を使います。それ以外の名前では、空の `change` ができます。
- **列**は `<名前>:<型>` です。型の後の `!` は NULL を禁止します。最後の `:index` か `:uniq` はインデックスを
  加えます。型は `string`、`text`、`integer`、`bigint`、`float`、`decimal`、`boolean`、`date`、`time`、
  `datetime`、`binary`、`json`、`uuid`、`references` です。
- **ファイル名**は、UTC の時刻とクラスの名前です。クラスの名前が違うと、ビルドは失敗します。
- **データベース**は `--database <URL>` で、省くと `DATABASE_URL` で指定します。どちらにも、JDBC のアドレス、
  `postgres://user:password@host/name`、`mysql://...`、`mariadb://...`、`sqlite:<ファイル>` を書けます。
  ドライバは `[dependencies]` に必要です。
- `db:migrate --to <バージョン>` は、そのバージョンまで進めるか戻します。`--to 0` はすべて元に戻します。
- `db:rollback` と `db:migrate:redo` には `--steps <数>` を付けられます。
- **`db/schema.on`** は、この3つのコマンドの後、テーブルが変わっていれば書き出します。`--no-dump` を付けると
  書き出しません。ソースのないサーバーで使います。`db:schema:dump` は、いつでも書き出します。
- `db:schema:load` は、空のデータベースに `db/schema.on` のテーブルを作ります。`db:seed` は `db/seeds.on` を
  実行します。このファイルは `onion generate seeds` で作れます。`db:setup` は両方を行います。
- `--verbose` を付けると、エラーに Java のスタックトレースが加わります。

### `onion package`

プロジェクトを1つの jar に書き出します。この jar は Java 17 以降だけで動きます。
動かす側に Onion のインストールは要りません。

```text
$ onion package
Packaged /home/me/hello/target/hello-0.1.0.jar
$ java -jar target/hello-0.1.0.jar
Hello, hello!
```

- **出力先**は `target/<name>-<version>.jar` です。`-o <ファイル.jar>` で変更できます。
  相対パスはカレントディレクトリから数えます。
- **jar の中身**は、プロジェクトのクラス、解決済みの依存、Onion のランタイムライブラリです。
  コンパイラは入りません。
- **起動するものは `onion run` と同じ**です。そのため
  [エントリーポイント](#エントリーポイントの規約)がちょうど1つ必要です。
  引数はそのままプログラムに渡ります（`java -jar app.jar --help`）。
- **終了コード**は、`main` が0以外の数を返すか例外を投げると `1` です。
  捕捉されなかった例外は Java のスタックトレースで表示します。
- **同じ入力からは同じバイト列**ができます。エントリの時刻と順序は固定です。

依存の jar は1つの jar にまとめます。

| 複数の jar にあるもの | 扱い |
|---|---|
| `META-INF/services/*` | プロバイダの一覧をつなげます |
| そのほかのファイル | クラスパスの順で最初のものを使います |
| jar の署名、マニフェスト、`module-info.class` | 入れません |

#### ネイティブの実行ファイル

`onion package --native` は、実行ファイルを1つ書き出します。Java は要らず、数ミリ秒で起動します。

```text
$ onion package --native
Building hello with native-image. This takes a minute or two.
Packaged /home/me/hello/target/hello
$ ./target/hello
Hello, hello!
```

JDK 21 以降向けの [GraalVM](https://www.graalvm.org/downloads/) に入っている `native-image` が必要です。
Onion は `GRAALVM_HOME`、`JAVA_HOME`、`PATH` の順に探します。

| | `onion package` | `onion package --native` |
|---|---|---|
| 動く場所 | Java 17 のあるすべてのシステム | ビルドしたのと同じ OS とプロセッサ |
| 起動 | 約 0.1 秒以上 | 数ミリ秒 |
| 長い計算 | 速い（JVM が実行しながら最適化します） | 遅くなることが多い |
| 向くもの | サーバー、データ処理 | コマンドラインツール、小さいコンテナ |

**クラスを名前で探すライブラリは、実行時に失敗することがあります。** `native-image` に必要な一覧を
同梱するライブラリも多くあります。ない場合は
[GraalVM の説明](https://www.graalvm.org/latest/reference-manual/native-image/metadata/)を見てください。
Onion の標準ライブラリ、レコード、JSON には何も要りません。

### `onion publish`

ライブラリを Maven Central に公開します。公開すると、だれでも `onion add group:name` で
使えます。アカウントなしで共有するだけなら、[git リポジトリ](#gitのプロジェクトを使う)で
十分です。

**最初に1回だけ:**

1. [central.sonatype.com](https://central.sonatype.com) にサインインして、名前空間の確認を
   受けます。GitHub でサインインすると `io.github.<ユーザー名>` が使えます。
2. [central.sonatype.com/usertoken](https://central.sonatype.com/usertoken) でユーザートークンを
   作ります。2つの値を `CENTRAL_USERNAME` と `CENTRAL_PASSWORD` に設定します。
3. `gpg --gen-key` で GPG 鍵を作り、公開鍵を鍵サーバーに送ります
   （`gpg --keyserver keyserver.ubuntu.com --send-keys <鍵ID>`）。パスフレーズは `gpg` が
   尋ねます。CI のように尋ねられない環境では `PGP_PASSPHRASE` を設定します。
4. ライブラリの説明を `onion.toml` に書きます。どのキーも必須です。

```toml
[publish]
group = "io.github.someone"
description = "Greets people"
license = "MIT"                      # SPDX の名前。選べる場合は "MIT OR Apache-2.0"
repository = "https://github.com/someone/greeter"
developer = "Some One"
```

**バージョンごとに:**

```text
$ onion publish --dry-run
Checked io.github.someone:greeter:1.0.0. Nothing was signed or uploaded:
  target/publish/io/github/someone/greeter/1.0.0/greeter-1.0.0.jar
  ...
$ onion publish
Uploaded io.github.someone:greeter:1.0.0 as deployment 2f6c...
Maven Central accepted io.github.someone:greeter:1.0.0. Press Publish to release it, for good: https://central.sonatype.com/publishing/deployments
```

- **公開は取り消せません。** あとから変更も削除もできません。そのため `onion publish` は最後の
  一歩の手前で止まり、公開のボタン（Publish）は自分で押します。`--release` を付けると、
  そこまで自動で進みます。
- **`--dry-run`** にはアカウントも鍵も要りません。できた `target/publish` は Maven リポジトリの
  形をしています。別のプロジェクトの [`[[repositories]]`](#repositories) にその `file:` URL を
  書くと、公開前に試せます。
- **公開するもの**は、クラス、依存を書いた POM、ソース、`onion doc` が作るページです。使う側は
  ライブラリのトップレベル関数を名前で呼べます。
- **どのファイルにも `module` が必要です。** ないと、ほかのライブラリのクラスと重なるおそれが
  あります。
- **プロジェクト自身のプログラムは入りません。** `onion run` が起動するファイルのことです。
  ライブラリからそのファイルの中身を使うことはできません。
- **依存も公開済みのものに限ります。** `path` と `git` の依存、スナップショットは使えません。

### `onion fmt`

字下げと空白を整えます。プロジェクトの中では、`src/` と `tests/` のすべてが対象です。

```bash
onion fmt
```

パスを渡すと、そのファイルやディレクトリを整えます。プロジェクトの外でも使えます。

```bash
onion fmt scripts/
```

`--check` は何も書き込みません。変わるファイルを一覧にし、1つでもあれば終了コード `1` で終わります。CI で使います。

```bash
onion fmt --check
```

```onion
def main(args: String[]): void {
val total=args.length+1
    if total>1 {
  println("many")
      } else { println("one") }
}
```

これは、次のようになります。

```onion
def main(args: String[]): void {
  val total = args.length + 1
  if total > 1 {
    println("many")
  } else { println("one") }
}
```

整え方の決まりです。

| 対象 | 整え方 |
|---|---|
| ブロックの中 | ブロックが始まる行より、空白2つ分だけ深くします |
| `public:`、`private:` | `class` と同じ深さにします |
| `case` | `match` より空白2つ分だけ深くします。`case` の中身は、さらに2つ深くします |
| `else`、`catch`、`finally` | 対応する `if` や `try` に揃えます |
| 前の行の続き（`.map`、引数、`=` の後の値） | 前の行との間隔を保ちます |
| 1行だけのコメント | 下のコードに揃えます |
| 行頭のタブ | 空白になります |
| 演算子、カンマ、波括弧 | `a+b` は `a + b`、`f(a ,b)` は `f(a, b)`、`{x}` は `{ x }` になります |
| マイナス記号 | `f(- 1)` は `f(-1)` になります |
| ファイル末尾の改行がないとき | 足します |

次のものは変えません。

- **改行:** 改行は文の終わりになることがあります。動かすと、プログラムの意味が変わるおそれがあります。
- **連続した空白と、`( )` の内側の空白:** 桁を揃えるために入れてあることが多いためです。
- **構文エラーがあるファイルの字下げ:** 先にエラーを直してください。`onion check` で確かめられます。

書き込む前に、新しいテキストのトークンとコメントが元と同じことを確かめます。違うときはファイルを
変えず、バグとして報告します。

### `onion migrate`

以前の Onion の書き方のコードを、今のバージョンでコンパイルできるように書き換えます。ファイルを
その場で書き換え、変更を1件ずつ表示します。

```bash
onion migrate scripts/
```

```text
scripts/old.on:5:3: ret -> yield
Migrated 1 of 4 file(s)
```

| 対象 | 変更前 | 変更後 |
|---|---|---|
| パターンマッチ | `select n { case 1, 2: a() else: b() }` | `n match { case 1 \| 2 => a() case _ => b() }` |
| 自分自身のオブジェクト | `self` | `this` |
| 関数型 | `Function1[Int, Int]` | `Int -> Int` |
| `do` ブロックの最後の値 | `ret a + b` | `yield a + b` |
| 整数の乱数 | `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)` |
| レコードの `law` | `law rt(p: Pt) { e }` | `public: static def rt(p: Pt): Boolean ensures result = e` |
| `example` | `example { e }` | `static def example1(): Boolean ensures result = e` |

- **1つのプログラムのファイルは、まとめて指定します。** `onion migrate src/ tests/` のように書きます。
  関係のないスクリプトは、1つずつ移行してください。ディレクトリを渡すと、中の `.on` ファイルを探します。
- **`--check`** は何も書き込みません。変わる箇所を表示し、1つでもあれば終了コード `1` で終わります。
- **変えるのはコードだけです。** 文字列・コメント・空白はそのまま残ります。文字列の `#{...}` の中のコードは
  書き換えます。
- **判断はコンパイラがします。** `ret` や `self` などの古い語は、あなたが付けた名前かもしれません。
  そのときは、そのままではコンパイルできず、書き換えるとコンパイルできる場合だけ変更します。
- **推測はしません。** 判断できない箇所は、行とコンパイラのエラーを表示し、ファイルは変えません。
  終了コードは `1` です。そのエラーを直すか、その行を手で直してください。
- **`-classpath <パス>`** には、ライブラリの jar など、ほかの場所にあるクラスを指定します。

すべての変更の説明は [1.0 への移行](../migration/pre-1.0.md) にあります。自動で書き換えられないものも載っています。

### `onion doc`

API ドキュメントを HTML で書き出します。プロジェクトの中では、`src/` のドキュメントを `target/doc` に作ります。

```bash
onion doc
```

`-d <ディレクトリ>` で出力先を変えられます。ソースファイルを渡すと、プロジェクトの外でも使えます。

```bash
onion doc -d api src/main.on src/util.on
```

ページには、クラス・インターフェース・レコード・enum・メソッドに付けたコメント `/** … */` が載ります。

### コマンドを使える場所と終了コード

プロジェクトのコマンドは、`onion.toml` を今のディレクトリから上へ順に探します。そのため、`src/` など
プロジェクトの中のどのディレクトリでも使えます。

| 終了コード | 意味 |
|---|---|
| `0` | 成功しました |
| `1` | プロジェクト・マニフェスト・ビルド・テスト・プログラムのどれかが失敗しました |
| `2` | コマンドの書き方が違います |

## マニフェスト

`onion.toml` には `[package]` が必要です。キーは2つです。

- `name`: 英字で始まり、英数字・`_`・`-` が続く名前です。
- `version`: `0.1.0` のような [SemVer 2.0](https://semver.org/spec/v2.0.0.html) のバージョンです。

Onion が知らないキーや表はエラーになります。書き間違いに気づけるようにするためです。

### `[dependencies]`

Maven のライブラリを、1行に1つ、`"group:artifact" = "version"` の形で書きます。

```toml
[package]
name = "report"
version = "0.1.0"

[dependencies]
"org.postgresql:postgresql" = "42.7.3"
"com.fasterxml.jackson.core:jackson-databind" = "2.17.0"
```

- **名前は引用符で囲みます。** コロンを含むためです。
- **バージョンは1つに決めて書きます。** 範囲（`[1.0,2.0)`）、`1.+`、`LATEST`、`RELEASE`、`latest.*` はエラーです。
  `-SNAPSHOT` のバージョンは使えます。
- **ライブラリが必要とするライブラリ**も、コンパイル時と実行時の両方で使えるようになります。
- **見つからないライブラリ**があるとビルドは失敗し、その名前を表示します。

スクリプト1つなら、代わりに `//> using dep "group:artifact:version"` を先頭に書きます。
[スクリプトランナー](script-runner.md)を参照してください。

### `[test-dependencies]`

テストだけで使うライブラリを、`[dependencies]` と同じ形で書きます。

```toml
[test-dependencies]
"com.h2database:h2" = "2.3.232"
```

`onion add --test com.h2database:h2` で追加できます。

- **`onion test` と `onion check`** が、`tests/` のファイルに使います。エディタも同じです。
- **`build`・`run`・`package`・`publish`** は使いません。ダウンロードせず、パッケージした jar に
  入れず、ライブラリの利用者にも求めません。
- **プログラムのバージョンが優先です。** 両方が同じライブラリを必要とするとき、テストは
  プログラムと同じバージョンで動きます。書いたバージョンと違うときは、最初の実行で知らせます。
- **`onion.lock` が固定します。** 専用の `[test]` の部分に記録します。`[dependencies]` を変えると
  この部分は消えるので、コミットの前に `onion test` を実行してください。
- 両方の表に同じライブラリを書くとエラーです。パスや git のプロジェクトもエラーになります。
  それらは `[dependencies]` に書いてください。

### パスで別のプロジェクトを使う

`[dependencies]` には、別の Onion プロジェクトをディレクトリで書くこともできます。

```toml
[dependencies]
greeter = { path = "../greeter" }
```

キーは、そのプロジェクトの `onion.toml` にある `name` です。パスは、このプロジェクトの
`onion.toml` からの相対パスです。

```onion
// greeter/src/greet.on
def shout(s: String): String = s.toUpperCase()

// app/src/main.on
println(shout("hello"))
```

- **使えるもの:** そのプロジェクトのクラスと、トップレベル関数です。関数は名前だけで
  呼べます。そのプロジェクト自身のプログラム（`onion run` が起動するファイル）の関数は
  除きます。
- **ビルドの順番:** `build`・`run`・`test`・`package` は、先にそちらをビルドします。
  そのディレクトリで `onion build` をするのと同じです。そちらが変わると、このプロジェクトも
  ビルドし直します。
- **依存の依存も付いてきます。** パスと Maven 座標の両方です。Maven の分は、この
  プロジェクトの `onion.lock` に記録します。2つのプロジェクトが同じライブラリの違う
  バージョンを求めると、新しいほうを使います。
- **クラス名は重ねられません。** 両方のプロジェクトにあるクラスは、その名前を示すエラーに
  なります。ファイルのトップレベルのコードもクラスとして数えます。たとえば両方に `util.on` が
  あると `utilMain` が重なります。片方の名前を変えるか、先頭に `module <name>` を書いてください。
  両方に `src/main.on` のプログラムがあるのは問題ありません。ただし、ライブラリ側の
  `src/main.on` をほかのコードが使っていない場合に限ります。
- 互いに依存し合うプロジェクトはエラーになります。

### gitのプロジェクトを使う

git リポジトリにある Onion プロジェクトも依存にできます。どこかに公開の登録をする必要は
ありません。

```toml
[dependencies]
greeter = { git = "https://github.com/someone/greeter", tag = "v1.0.0" }
```

```text
$ onion run
Fetching https://github.com/someone/greeter v1.0.0
Hello, app
```

使い方は[パスで指定したプロジェクト](#パスで別のプロジェクトを使う)と同じです。自分の
ライブラリを共有するには、`onion.toml` をリポジトリの一番上に置いて push し、コミットに
タグを付けます。

- **`tag` か `rev`** のどちらか1つを書きます。`rev` はコミットの完全な名前（16進数40桁）です。
  ブランチは中身が動くので指定できません。
- **URL** は `https://`、`ssh://`、`git@host:path`、`file://` です。非公開のリポジトリは、
  自分の ssh 鍵や git の credential helper で使えます。URL にパスワードは書けません。
- **`onion.lock` にタグのコミットを記録します。** あとからタグが動いても、`onion.lock` を消す
  までは何も変わりません。
- **`git` コマンドが必要です。** 呼び出すのは、手元にまだないコミットを取るときだけです。
  取ったファイルは Onion のキャッシュに残るので、`onion clean` のあとも取り直しません。
- **2つのライブラリが同じライブラリの別のバージョンを求める**とエラーです。使うほうを自分の
  `[dependencies]` に書くと、それが優先されます。手元の変更を試すときは `path` でも書けます。
- ライブラリがパスで指定できるのは、自分のリポジトリの中のプロジェクトだけです。git の
  サブモジュールは取得しません。シンボリックリンクはたどりません。

### `[[repositories]]`

Maven のリポジトリを追加します。書いた順に、**Maven Central より先に**探します。

```toml
[[repositories]]
url = "https://nexus.example.com/repository/maven-public"
```

URL は `http`・`https`・`file` で始まる絶対 URL です。リポジトリごとに `[[repositories]]` を1つ書きます。

### ライブラリの保存場所

ダウンロードしたライブラリは、Onion のキャッシュディレクトリの `ivy/` に置き、すべてのプロジェクトで使います。
場所は `ONION_CACHE_DIR` で変えられます。`file` のリポジトリのライブラリは、元の場所のまま使います。

### `onion.lock`

ビルドすると、`onion.toml` の隣に `onion.lock` ができます。**コミットしてください。** 全員が同じライブラリで
ビルドできます。

- **記録するもの:** すべてのライブラリのバージョンと SHA-256 です。ライブラリが必要とするライブラリも含みます。
- **書き直すとき:** `[dependencies]` のバージョンやリポジトリを変えたときです。行の並べ替えは変更に数えません。
- **[git の依存](#gitのプロジェクトを使う)** では、タグが指していたコミットを記録します。
- **`onion clean` では消えません。**
- **ネットワークは、** 一度ライブラリがそろえば要りません。ロックが変わったとき、ライブラリのファイルがないとき、
  `onion clean` のあとは、使うことがあります。

ファイルの中身がロックと違うと、ビルドは止まります。

```text
error: Resolved dependencies do not match onion.lock:
different bytes for the same file:
  postgresql-42.7.3.jar
    locked 8f3a...
    found  1c90...
A published version's bytes should never change. Check the repository, or delete onion.lock
to accept what it is serving now.
```

バージョンが違うときも止まります。

```text
error: Resolved dependencies do not match onion.lock:
not in the lock: lib-2.0.0.jar
missing: lib-1.0.0.jar
resolved versions differ from the lock:
  com.example:lib  locked 1.0.0  resolved 2.0.0
The artifacts resolved differently from the ones the lock records; no file's bytes changed.
Delete onion.lock to resolve again and record the new answer.
```

## ソースレイアウト

| ファイル | 役割 |
|---|---|
| `src/**/*.on` | プログラムです。1つは必要です |
| `db/migrate/`、`db/schema.on`、`db/seeds.on` | [データベース](../guide/database.md)用です。プログラムに含まれます |
| `tests/**/*_test.on` | テストです。なくてもかまいません |

シンボリックリンクはたどりません。

## ビルドキャッシュ

`onion build` は一度コンパイルした結果を `target/` に残します。`run` と `test` もこれを使います。

```text
$ onion build
Built hello (1 classes)
$ onion build
Built hello (cached)
```

- **すべてをコンパイルし直すのは、** ソース・`onion.toml`・ライブラリ・Java のバージョン・Onion 自身の
  どれかが変わったときです。そのために `onion clean` をする必要はありません。
- **ビルドに失敗しても、** 最後に成功したときのクラスは残ります。

## エントリーポイントの規約

`onion run` は、`src/` の中でプログラムになっているファイルを1つ起動します。

1. `src/main.on`。`println("hi")` や `val n = 1` のような文がトップレベルにある場合です。
2. トップレベルの関数 `main` を宣言しているファイル。
3. トップレベルの `tool` を宣言していて、`main` もトップレベルの文もないファイル。

そのようなファイルがないときや2つ以上あるときは、見つかったものを表示して止まります。

`--` の後の引数はプログラムに渡ります。[ツール](../guide/tools.md)は、スクリプトのときと同じように答えます。

```text
$ onion run -- --help
usage: meeting-summary <notes> <out>
  ...
$ onion run -- samples/notes.md out.json --plan
plan: `summarize` would
  read    derived from notes = samples/notes.md
  write   derived from out = out.json
  ...
```

使い方の行には、プロジェクトの名前が出ます。

## テスト

### Onion で名前付きテストを書く

次のコードを `tests/math_test.on` に保存し、`onion test` を実行します。
標準ライブラリの `onion.test.FunSuite` だけでテストを書けます。

```onion
import { onion.test.FunSuite }

class MathSuite extends FunSuite {
public:
  def this {
    test("adds two integers") {
      assertEquals(2 + 3, 5)
    }

    test("rejects invalid input") {
      val error = intercept(IllegalArgumentException::class) {
        throw new IllegalArgumentException("negative size")
      }
      assertEquals(error.getMessage(), "negative size")
    }
  }
}

new MathSuite().run()
```

コンストラクタでテストを登録し、`run()` で登録順に実行します。
途中で失敗しても次のテストに進み、端末と `--report-xml` に各テストの結果を記録します。
標準出力と標準エラーはファイル単位でまとめ、失敗時または `--verbose` の指定時に一度だけ表示します。

- `assert(条件)` には第2引数でメッセージを渡せます。`fail(メッセージ)` で明示的に失敗させられます。
- `assertEquals(実際の値, 期待値)` と `assertNotEquals(実際の値, 期待値)` は配列の中身も比較します。
- `skip("理由")` は、失敗にせずにテストを終えます。まとめの行と `--report-xml` では、スキップとして数えます。
- `assertSnapshot("名前", 文字列)` は、テストのファイルの隣にある `snapshots/名前.txt` と比べます。`--update-snapshots` がそのファイルを書きます。
- `assertClose(実際の値, 期待値, 許す差)` は数を、`timeout(ミリ秒) { ... }` は止まるかもしれない処理を調べます。
- `intercept(例外型::class) { ... }` は該当する例外を返します。別の例外が出た場合や例外が出なかった場合は失敗します。
- 全体の前後処理は `beforeAll()` と `afterAll()`、各テストの前後処理は `beforeEach()` と `afterEach()` をオーバーライドします。失敗時も後処理を実行します。
- `evaluate()` は表示せずに各テストの結果を返します。通常の実行には `run()` を使います。
- `onion tests/math_test.on` で単独実行すると、全件を実行した後に最初の失敗を再送出します。
- 失敗したテストは、メッセージとソースの行を表示します。JVM のトレース全体を見るには `onion` に `--stacktrace` を渡します。

### ファイル単位のテスト

テストファイルには、スイートがなくてもかまいません。最後まで実行できれば成功です。

```onion
// src/main.on
def twice(n: Int): Int = n * 2

// tests/main_test.on
Assert::equals(42, twice(21))
```

テストからは、プロジェクトのクラスとトップレベル関数を名前で呼べます。

- テストファイル自身が宣言した関数は、プロジェクトの関数より優先されます。
- 呼び出しに合う関数を2つのプロジェクトファイルが宣言していると、E0005 になります。
- プロジェクトのトップレベル文は、テストでは実行されません。そのため、呼び出した関数が読む
  トップレベルの `var` は `0`、`false`、`null` のままです。`val` も同じですが、`val limit = 10` のような定数は読めます。
- ほかのテストファイルの関数は見えません。

ファイルは名前の順に1つずつ実行します。失敗しても、残りのテストは続けます。テストの出力は、失敗したときか
`--verbose` を付けたときに表示します。失敗すると、その行を示します。

```text
$ onion test
test tests/summary_test.on ... FAILED

1 tests, 0 passed, 1 failed
error: tests/summary_test.on:4: AssertionError: Expected true but was false
  4 | Assert::isTrue(words.size == 4)
```

## クリーン

`onion clean` は、プロジェクトの `target/` ディレクトリだけを削除します。

```text
$ onion clean
Cleaned target
```

`target` がシンボリックリンクのときは、削除しません。

## スクリプト・REPLとの互換性

コマンド名として扱うのは、最初の引数がその名前とまったく同じときだけです。`onion build.on` は
スクリプト `build.on` を実行し、`onion repl` は [REPL](repl.md) を起動します。

## 対象外の機能

プロジェクトでは、次のことはまだできません。

- 1つのプロジェクトに複数のモジュールやワークスペースを置くこと。代わりに[パス](#パスで別のプロジェクトを使う)を使います
- `src/` と `tests/` 以外のディレクトリを使うこと
- 変わったファイルだけをコンパイルすること
- ファイルが変わるたびに実行し直すこと。スクリプトなら `onion --watch` でできます
- `onion.toml` にスクリプトやフックを書くこと

## 次のステップ

- [スクリプトランナー（onion）](script-runner.md) - Onionファイルを1つ直接実行
- [コンパイラ（onionc）](compiler.md) - クラスファイルへコンパイル
- [REPLシェル](repl.md) - 対話的なプログラミング
