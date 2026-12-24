# プロジェクトCLI（onion new/init/build/run/test/check/explain/search/add/remove/outdated/update/package/publish/clean）

`onion` コマンドは、設定より規約（convention over configuration）に基づく
軽量なプロジェクトワークフローも備えています。これはスクリプトランナーや
REPLと共存します。`new`・`init`・`build`・`run`・`test`・`check`・`explain`・`mcp`・`search`・`add`・`remove`・`outdated`・`update`・`generate`・`db:` のコマンド・`package`・`publish`・`clean` は、それが
最初の引数と完全に一致する場合にのみ予約語として扱われるため、既存の
`onion [オプション] file.on [引数...]` や `onion repl` の挙動はそのまま変わりません。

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
onion test [--verbose] [--coverage] [--report-xml <パス>] [<名前>...]
onion check [--format text|json|github] [--deny-warnings] [<パス>...]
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

実行結果を JUnit XML で書き出します。CI がこれを読むことで、「何かが失敗した」だけでなく
「どのテストが失敗したか」をビルドに注釈できます。

```bash
onion test --report-xml target/test-reports/junit.xml
```

サマリ行と終了コードは変わりません。レポートを書けなかった場合はそれ自体をエラーとして扱います。
失敗した実行を黙って成功に変えることも、本物のテスト失敗を I/O エラーで覆い隠すこともありません。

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

空白を整えます。プロジェクト内で引数なしに実行すると、`src/` と `tests/` 配下をすべて
対象にします。

```bash
onion fmt
```

パスにはファイルもディレクトリも渡せます。ディレクトリを渡すと `.on` ファイルを再帰的に
辿るので、プロジェクトの外でも使えます。

```bash
onion fmt scripts/
```

`--check` は書き込みを一切せず、変更されるファイルを列挙して、1 つでもあれば `1` で
終了します。CI に組み込むための形です。

```bash
onion fmt --check
```

**変更する範囲は意図的に狭くしてあります。** そして境界はすべて実測で決めました。
隣接するものに結合する句読点だけを詰め（`f(a , b)` → `f(a, b)`、`"=" .rep(60)` →
`"=".rep(60)`、`f(- 1)` → `f(-1)`）、末尾に改行が無いファイルには改行を足します。
それ以外はタブも含めてバイト単位でそのまま再現します。

インデントの再計算は**しません**。Onion の継続行は括弧で囲まれていません——`=` の次の行に
置いた式本体、`.filter` から始まるメソッドチェーン、行末の `+` で続く式、record に付く
`from re"…"` 節。これらを「インデントを間違えた行」と区別する手がかりが字句の上に無いため、
波括弧の深さからインデントを計算する実装は**正しく書かれたコードをデデントします**。
サンプルプログラムで実測したところ、その設計は全体の 36% の行を書き換え、
そのほとんどが誤りでした。

改行の移動も**しません**。Onion では改行が文の終わりになりうるので、改行を動かすのは
見た目の変更ではなく意味の変更です。

括弧にも、内側・外側どちらからも**触れません**。理由はサンプルプログラムにあります。
`f( a )` を `f(a)` に詰めるのは改善に見えますが、`new Employee( 1, …)` が
`new Employee(10, …)` の上にある箇所では、その空白は ID 桁の右揃えです。`f (1)` を詰めるのも
改善に見えますが、enum の各 case を引数リストが揃うようにパディングしている箇所では、
ある行が空白5個、次の行が空白1個です。つまり「空白1個だけ詰める」という規則でも
打ち間違いと意図を区別できません。182 本のサンプルプログラムに対してこの2つの規則は
何十回も発火し、そのすべてが破壊でした。

結果として小さいツールになりました。サンプル全体にかけて変わるのは 4 行です。これが、
トークン列だけを見るフォーマッタに見える問題の正直な大きさです。残りはパーサが要ります。

ファイルを書き込む前に、整形後のテキストを再度字句解析して、コメントを含むトークン列が
元と一致するかを検査します。一致しない場合はそのファイルを書き換えず、フォーマッタ側の
バグとして報告します。

### `onion migrate`

1.0 までの互換性を壊す変更の前に書かれたコードを、今のバージョンでコンパイルできるように
書き換えます。ファイルをその場で書き換え、変更を 1 件ずつ表示します。

```bash
onion migrate scripts/
```

```text
scripts/old.on:5:3: ret -> yield
Migrated 1 of 4 file(s)
```

- **パスは必須です。** ファイルかディレクトリを渡します。ディレクトリは `.on` ファイルを再帰的に辿ります。
- **`--check`** は何も書き込まず、変わる箇所を表示し、1 つでもあれば `1` で終了します。
- **変えるのはコードだけです。** 文字列・コメント・空白はバイト単位でそのまま残ります。文字列の `#{...}` の中はコードなので、ここも書き換えます。
- **判断はコンパイラがします。** そのままでコンパイルできるファイルは変更しません。コンパイルできないファイルは、エラーがすべて書き換え対象の `ret` の位置にあり、書き換えた結果がコンパイルできる場合だけ書き換えます。
- **推測はしません。** どちらもコンパイルできなければ、各箇所を行番号付きで表示し、ファイルは書き換えずに残します。最後の集計にも数えます（`1 file(s) need a manual change`）。終了コードは `1` です。コンパイラの最初のエラーも表示します。そのエラーを直すか、その行を手で直してください。
- **互いに使い合うファイルも扱えます。** 各ファイルは、指定したすべてのファイルと一緒にコンパイルしても確かめます。そのままで一緒にコンパイルできるなら（たとえば別のファイルが `extension` で `ret` を宣言している）、ファイルは変更しません。一つのプログラムを作るファイルを指定してください（`onion migrate src/ tests/`）。
  指定したどのファイルでも、`ret` の位置にないエラーは判断の根拠になりません。無関係な 2 つのスクリプトがどちらも `class Helper` を宣言すると、片方に `E0008` が出ます。そのときはどのファイルも書き換えず、各 `ret` を報告します。こうしたスクリプトは 1 つずつ移行してください（`for f in scripts/*.on; do onion migrate "$f"; done`）。
  構文エラーがあると、その一括コンパイルは何も確かめないまま止まります。
  そのとき判断が必要な `ret` を含むファイルは「手作業での修正が必要」に数えられ、構文エラーが表示されます。
  例外は古い `ret [a, b]` です。今の文法では解析できないので、そのファイルは `yield` にした形で読みます。
  読めないファイルは報告します（onion migrate が読むのは UTF-8 だけです）。
  そのファイルが `ret` を宣言しているかもしれないので、読めないファイルが 1 つでもあれば、どのファイルも書き換えず、各 `ret` を報告します。
  2 通りの書き方で指定したファイル（`src` と `./src/Main.on`）は 1 回だけ読みます。
- **`-classpath <パス>`** は、指定したファイル以外から来るクラス（ライブラリの jar など）の置き場所です。

現在のルール:

| ルール | 変更前 | 変更後 |
|---|---|---|
| `do` ブロックの最終値 | `ret a + b` | `yield a + b` |
| レコードの `law`（0.151.0 で削除） | `law rt(p: Pt) { e }` | `public: static def rt(p: Pt): Boolean ensures result = e` |
| レコード内またはトップレベルの `example` | `example { e }` | `static def example1(): Boolean ensures result = e`（トップレベルは `def`） |

`do` ブロックの最後の節（clause、`do` ブロック内の一つの式や束縛）の先頭にある `ret` は、古いキーワードかもしれません。別の場所で宣言された `ret` という名前（継承したメソッドやフィールド）と、それに続く別の節かもしれません。区別できるのはコンパイラだけです。

| ファイル | `migrate` の動作 |
|---|---|
| 単独でも、指定した他のファイルと一緒でも、そのままでコンパイルできる | `note:` を表示し、そのまま残します。ここでの `ret` は名前です |
| コンパイルできず、指定したファイルのエラーがすべて `ret` の位置にあり、`yield` にするとコンパイルできる | `yield` に書き換えます |
| 他のエラーがある、または `yield` にしてもコンパイルできない | そのエラーとともに報告し、終了コード 1 で終わります |

後ろに別の節が続く `ret`（`ret(a); yield a`）は、常に `note:` を表示してそのまま残します。古いキーワードは最後の節にしか書けなかったので、これは呼び出しです。

`law` と `example` も同じ条件で書き換えます。そのままではコンパイルできず、書き換えるとコンパイルできるときだけです。
トップレベルの `example { e }` は、今の文法では関数 `example` の呼び出しとしても読めます。その呼び出しがコンパイルできるファイルは変更しません。
`::*` のインポートがあるファイルのトップレベルの `example` も変更しません。そのインポートが関数 `example` を持ち込むかもしれないからです。`note:` でそう表示します。
偽の述語は書き換えても偽のままです。書き換え後は E0113 になるので、そのファイルは書き換えずに、その節の行を示して報告します。

変更ごとの説明は [1.0 への移行](../migration/pre-1.0.md) を参照してください。

### `onion doc`

API ドキュメントを HTML で生成します。プロジェクト内で引数なしに実行すると、`src/` 配下の
production ソースを対象に `target/doc` へ出力します。

```bash
onion doc
```

`-d <ディレクトリ>` で出力先を変えられます。ソースファイルを明示すれば、プロジェクトの外でも
使えます。

```bash
onion doc -d api src/main.on src/util.on
```

クラス・インターフェース・record・enum・メソッドに付けたドキュメントコメント（`/** … */`）は
シグネチャだけでなく本文も引き継がれます。

`build`・`run`・`test`・`add`・`remove`・`outdated`・`update`・`generate`・`db:` のコマンド・`package`・`publish`・`doc`・`fmt`・`clean` はカレントディレクトリから開始して
`onion.toml` が見つかるまで親方向に探索するため、`src/` や `tests/` など
プロジェクト配下のネストしたディレクトリからでも実行できます。
プロジェクトルートに戻る必要はありません。

終了コードはすべてのプロジェクトコマンドで共通です。

- `0` — コマンドが正常に完了した。
- `1` — プロジェクト・マニフェスト・ビルド・テスト・実行時のいずれかの失敗。
- `2` — コマンドライン引数の指定が不正。

## マニフェスト

マニフェストには `[package]` テーブルが必須で、必須の文字列キーは
`name`（`[A-Za-z][A-Za-z0-9_-]*` に一致すること）と
`version`（有効な [SemVer 2.0](https://semver.org/lang/ja/spec/v2.0.0.html) の
バージョン）の2つです。未知のキー・未知のテーブル・重複キー・
不正なTOML・無効な名前やバージョンはすべてエラーとなり、TOMLパーサーが
位置情報を提供できる場合は行・列も報告されます。ソースルートやエントリーポイントの
上書き、コンパイラフラグ、スクリプトは受け付けません。

### `[dependencies]`

Maven の座標を `"group:artifact" = "version"` の形で1行ずつ書きます。

```toml
[package]
name = "report"
version = "0.1.0"

[dependencies]
"org.postgresql:postgresql" = "42.7.3"
"com.fasterxml.jackson.core:jackson-databind" = "2.17.0"
```

Maven の座標はコロンを含むため、キーは必ずクォートします。バージョンは厳密指定で、
範囲指定や `latest` は使えません。Maven の範囲指定（`[1.0,2.0)`・`(,1.0]` など、`[`・`]`・
`(`・`)`・`,` を含むもの）、`+` で終わる動的リビジョン（`1.+`）、動くエイリアス
（`LATEST`・`RELEASE`・`latest.release` や `latest.integration` などの `latest.*`）は、
マニフェストが依存の名前と行を示してエラーにします。SemVer のビルドメタデータ中の `+`
（`1.0.0+build.5`）と `-SNAPSHOT` は受け付けます。スクリプトの `//> using dep` も
同じ規則です。推移的依存も解決され、`build`・`run`・`test` の
いずれでも classpath に載ります。コンパイル時に使えるライブラリは実行時にも存在します。

ビルドのフィンガープリントに入るのはマニフェストの本文だけでなく、**解決後**の集合
（推移的依存を含む）です。推移的依存が動けばキャッシュは無効化されて再コンパイルされ、
古い classpath でコンパイルされたクラスが現行のものとして使われることはありません。

解決できない座標があるとビルドは失敗し、Ivy のメッセージがどの座標を見つけられ
なかったかを示します。

単一ファイルのスクリプトでは、同じことを先頭の `//> using dep "group:artifact:version"`
行で宣言します（[スクリプトランナー](script-runner.md) を参照）。スクリプトには
`onion.lock` がないため推移的依存のバージョンは固定されません。それが問題になるなら
プロジェクトにしてください。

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

追加の Maven リポジトリを、書いた順に、**Maven Central より先に**探索します。

```toml
[[repositories]]
url = "https://nexus.example.com/repository/maven-public"
```

Maven Central は置き換えではなく併用されるので、そのまま使えます。受け付けるのは絶対
URL の `http`・`https`・`file` のみです。相対パスやスペルミスはここで弾かれ、後段で
「依存が解決できない」という別の原因に見えるエラーにはなりません。

これが単なる `repositories = [...]` 配列ではなく配列テーブルなのは意図的です。素の
キー＝値のペアは直前のテーブルヘッダに属するため、`[package]` の後ろに書くと黙って
`package.repositories` になってしまいます。テーブルヘッダならファイル中のどこに書いても
同じ意味になります。

### ライブラリの保存場所

記録したクラスパスを再利用できない場合、Onion は Apache Ivy で依存を解決します。
リポジトリを宣言順に調べ、最後に Maven Central を検索します。ダウンロードしたファイルは
Onion のキャッシュディレクトリ（`-Donion.cache.dir` または `ONION_CACHE_DIR` で指定可能）の
`ivy/` 配下に、リポジトリの並びごとに分けて保存します。ローカルのファイルリポジトリでは
元の jar をそのまま参照します。

### `onion.lock`

ビルドは `onion.toml` の隣に `onion.lock` を書き、以降のビルドはそこから解決します。
**コミットしてください。**

`[dependencies]` が書き留めるのは直接依存のバージョンだけで、それではビルドは再現しません。
推移的依存のバージョンは解決時に決まるため、`onion.toml` が1バイトも変わっていなくても、
推移的依存が新しい版を publish した瞬間に別の jar でコンパイルされます。この種の失敗は
「片方のマシンでだけ起き、もう片方では再現せず、プロジェクトは何も変わっていない」という
一番厄介な形で出ます。

ロックは推移的依存を含む座標集合全体を記録し、以降のビルドは `[dependencies]` を
**その**バージョンすべてを強制（force）したうえで解決します。バージョンを導き直すことは
しません。強制はマニフェスト自身の依存グラフにかけるもので、座標を平らなルートの並びとして
解決するのではありません。平らにすると、推移的依存がそのバージョンを管理している POM
（`<dependencyManagement>` や親 BOM）の下から外れ、別のバージョンが選ばれることがあるからです。
さらに各成果物の SHA-256 を記録し、コンパイル前に照合します。既に publish された版の
バイト列が変わっていたらビルドを止めます。

```text
error: Resolved dependencies do not match onion.lock:
different bytes for the same file:
  postgresql-42.7.3.jar
    locked 8f3a...
    found  1c90...
A published version's bytes should never change. Check the repository, or delete onion.lock
to accept what it is serving now.
```

成果物の**集合**が違うのはバイト列の変化ではなく解決結果の違いなので、エラーもそう述べ、
リポジトリのせいにする代わりに動いたバージョンを列挙します。

```text
error: Resolved dependencies do not match onion.lock:
not in the lock: lib-2.0.0.jar
missing: lib-1.0.0.jar
resolved versions differ from the lock:
  com.example:lib  locked 1.0.0  resolved 2.0.0
The artifacts resolved differently from the ones the lock records; no file's bytes changed.
Delete onion.lock to resolve again and record the new answer.
```

ロックを解決して照合し終えたビルドは、得られたクラスパスをロックの内容をキーにして
`target/.onion/dependency-classpath.json` に記録します。同じロックでの次の
`build`/`run`/`test` は、記録された jar がすべて存在し、その SHA-256 がロックと一致する限り
（サイズか更新時刻が変わった jar は再ハッシュします）、Ivy に一切問い合わせずにその
クラスパスを使います。それ以外——ロックが違う、jar が無い・変わった、記録が無い——は解決に
戻ります。記録はこのマシンのキャッシュへの絶対パスを持つので `target/` の下に置き、
コミットしません。`onion clean` で消えます。言語サーバーも同じ記録を読み取り専用で使います。

`onion.toml` のバージョンを変えたりリポジトリを足したりすると、ロックはもう「今きいている
問い」を説明していないので、その問いに対して強制するのではなく破棄して書き直します。
`[dependencies]` の並べ替えは変更に当たらず、ロックは維持されます。`onion clean` はロックを
消しません。これは今回のビルドの出力ではなく、次のビルドの入力だからです。

[git の依存](#gitのプロジェクトを使う)については、タグが指していたコミットを記録します。

ロックはバージョンを固定し、jar の内容を検証します。記録したクラスパスを再利用できない
ときは、依存解決でネットワークにアクセスする場合があります。

## ソースレイアウト

プロダクションソースは `src/` 以下のすべての `.on` ファイルと、データベース用の
`db/migrate/`・`db/schema.on`・`db/seeds.on` です。テストは
`tests/` 以下のすべての `_test.on` ファイルです。どちらも再帰的に探索され、
プロジェクト相対パスでソートされ、シンボリックリンクはたどりません。
プロダクションソースが空の場合はビルドエラーになりますが、`tests/` が
存在しない・空の場合はテスト0件の成功として扱われます。

## ビルドキャッシュ

`build` は一度だけコンパイルし、結果を `target/` 以下にキャッシュします。
コンパイラの識別子・Javaのバージョン・マニフェストの正確なバイト列・
すべてのソースパスとその内容から計算したSHA-256フィンガープリントが
一致する限り、2回目以降の `build`（および `run`・`test` が最初に行う
ビルド）はそのキャッシュを再利用します。

```text
$ onion build
Built hello (1 classes)
$ onion build
Built hello (cached)
```

ソースの追加・削除・リネーム・内容の変更はいずれもキャッシュを無効化し、
フルリビルドを引き起こします。

コンパイラの識別子は、バージョンに加えて、コンパイラを読み込んだ jar（またはクラス
ディレクトリ）のダイジェストを含みます。そのため、アップグレードやローカルで作り直した
`onion.jar`、エフェクトテーブルのようなコンパイラのリソースの変更など、バージョンが
同じでもコンパイラが変われば、次の `build` でプロジェクトが再ビルドされます。新しい
診断やエフェクト検査が `onion clean` なしで走ります。jar のハッシュ計算はビルドの
たびには行いません。ダイジェストはユーザーキャッシュディレクトリ
（`-Donion.cache.dir`・`$ONION_CACHE_DIR`・プラットフォームの既定）に、jar の
パス・サイズ・更新時刻をキーとしてキャッシュされます。

リビルドに失敗しても、直前の成功した
`target/classes` やビルド状態ファイルが壊れることはありません —
新しい出力は一時領域にステージングされ、すべての成果物が正しく
書き込まれた後にのみ昇格されます。

## エントリーポイントの規約

コンパイラはすべてのトップレベルソースに対してJVMの `main` を生成する
ため、クラスファイルだけでは本物のエントリーポイントとヘルパー用の
ソースを区別できません。そこでプロジェクトのビルドは、構文解析結果を
直接見て次のように判定します。

1. `src/main.on` は、トップレベルの文（裸の式や変数宣言を含む）を
   1つ以上持つ場合に候補となります。
2. トップレベルに `main` という名前の関数を宣言しているプロダクション
   ソースは、それだけで候補となります。
3. トップレベルに `tool` を宣言し、`main` もトップレベルの文も持たない
   プロダクションソースは候補となります。これはちょうどコンパイラが
   そのソースにツールCLI用の `main`（スクリプトが得るものと同じ）を
   合成する条件なので、`run` はそれを通じて実行され、`--help`・
   `--contract`・`--plan` がすべて使えます。
4. それ以外のコンパイラ生成の `main` はすべて無視されます。

`run` は候補がちょうど1つであることを要求します。候補が0件の場合は
`src/main.on` に実行可能なコードを追加するか、トップレベルの `main` を
定義するか、トップレベルの `tool` を宣言するようヒントとともに失敗し、
候補が2件以上の場合はすべての候補のソースと位置を列挙して失敗するため、
あいまいさを解消できます。

`--` より後ろの引数はプログラムに渡されるので、ツールのプロジェクトは
スクリプトの場合と同じように操作できます。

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

使い方の行には、スクリプトならファイル名が入るところにプロジェクトの
パッケージ名（`[package].name`）が入ります。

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
- `intercept(例外型::class) { ... }` は該当する例外を返します。別の例外が出た場合や例外が出なかった場合は失敗します。
- 全体の前後処理は `beforeAll()` と `afterAll()`、各テストの前後処理は `beforeEach()` と `afterEach()` をオーバーライドします。失敗時も後処理を実行します。
- `evaluate()` は表示せずに各テストの結果を返します。通常の実行には `run()` を使います。
- `onion tests/math_test.on` で単独実行すると、全件を実行した後に最初の失敗を再送出します。
- 失敗したテストは、メッセージとソースの行を表示します。JVM のトレース全体を見るには `onion` に `--stacktrace` を渡します。

### ファイル単位のテスト

`test` はまずプロダクションソースを一度だけビルドし、その後、発見した
各テストファイルをソート順に1つずつ、順番にコンパイル・実行します。

```text
$ onion test
test tests/main_test.on / MainSuite / addition ... ok

1 tests, 1 passed, 0 failed
```

テストからは、プロジェクトのクラスとトップレベル関数を名前で呼べます。

```onion
// src/main.on
def twice(n: Int): Int = n * 2

// tests/main_test.on
Assert::equals(42, twice(21))
```

- テストファイル自身が宣言した関数は、プロジェクトの関数より優先されます。
- 呼び出しに合う関数を2つのプロジェクトファイルが宣言していると、E0005 になります。
- プロジェクトのトップレベル文は、テストでは実行されません。そのため、呼び出した関数が読む
  トップレベルの `var` は `0`、`false`、`null` のままです。`val` も同じですが、`val limit = 10` のような定数は読めます。
- ほかのテストファイルの関数は見えません。

各テストの `stdout`/`stderr` は、`--verbose` を指定しない限り失敗した
場合にのみ表示されます。あるテストのコンパイル失敗・アサーション失敗・
実行時例外・0以外の数値結果は、そのテスト単体の失敗として報告され、
残りのテストはすべて実行され続けます。テストが1つも無いプロジェクトは
`0 tests, 0 passed, 0 failed` というサマリーとともに成功します。

アサーション失敗や実行時例外は、それを起こした行 —— `Assert::` の呼び出しなら、
テスト内であれ、テストから到達したプロジェクトのソース内であれ、その呼び出しの行 ——
で報告され、続けてその行が表示されます：

```text
$ onion test
test tests/summary_test.on ... FAILED

1 tests, 0 passed, 1 failed
error: tests/summary_test.on:4: AssertionError: Expected true but was false
  4 | Assert::isTrue(words.size == 4)
```

`onion script.on` でも、失敗したアサーションは同じように報告されます。

## クリーン

`clean` はプロジェクトの正規の `target/` ディレクトリだけを削除します。

```text
$ onion clean
Cleaned target
```

実行には有効な、発見済みのプロジェクトであることが前提となり、
`target/` が存在するかどうかにかかわらず同じメッセージで成功します。
また `target` 自体がシンボリックリンクである場合は、それをたどって
削除するのではなく拒否します。

## スクリプト・REPLとの互換性

`new`・`init`・`build`・`run`・`test`・`search`・`add`・`remove`・`outdated`・`update`・`generate`・`db:` のコマンド・`package`・`publish`・`clean` は、最初の引数と完全に一致する
場合にのみ予約されます。それ以外——たとえば `build.on` という名前の
ファイルや `--` から始まるオプションなど——は既存のスクリプトランナーに
そのまま渡され、`onion repl [オプション...]` も従来どおり対話シェルを
起動します。

## 対象外の機能

このバージョンでは、実際の利用実績に基づく判断より先に `onion.toml` が
巨大なビルド言語になってしまうのを避けるため、次の機能を意図的に
対象外としています: オフライン解決、複数モジュール・
ワークスペース、ソース・テスト・出力・エントリーポイントの
パス変更、ファイル単位の差分コンパイルや並列コンパイル、
プロジェクトのウォッチモード、テスト用アノテーションや新しい
テストフレームワーク、リンター連携、
ライフサイクルフックやマニフェストスクリプト、
ターミナルの色付け。

## 次のステップ

- [スクリプトランナー（onion）](script-runner.md) - Onionファイルを1つ直接実行
- [コンパイラ（onionc）](compiler.md) - クラスファイルへコンパイル
- [REPLシェル](repl.md) - 対話的なプログラミング
