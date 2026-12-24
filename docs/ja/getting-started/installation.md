# インストール

このガイドでは、Onionプログラミング言語をシステムにインストールしてセットアップする方法を説明します。

## インストール

コマンドは一つです。Java も管理者権限も要りません。何も入っていないマシンで動きます。

**Linux と macOS**

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh
```

**Windows**（PowerShell）

```powershell
irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex
```

新しいターミナルを開いて試します。

```bash
onion repl          # Onion を打ち込むと、すぐ結果が出る
onion new hello     # プロジェクトを始める
```

インストーラーがすることは次のとおりです。

- **Onion:** 最新のリリースをダウンロードし、チェックサムと照合します。`onion`、`onionc`、
  `onion-repl` と、エディタが使う `onion-lsp` が入ります。
- **Java:** JDK 17 以降があれば、それを使います。無いときは、Onion だけが使う JDK
  （[Eclipse Temurin](https://adoptium.net/)）をダウンロードします。元からある Java には触れません。
- **PATH:** コマンドの場所を `PATH` に加えます。書き込む先は、シェルの設定ファイルか、Windows の
  ユーザー設定です。

| | Linux と macOS | Windows |
|---|---|---|
| 入る場所 | `~/.local` | `%LOCALAPPDATA%\Onion` |
| 更新 | 同じコマンドをもう一度 | 同じコマンドをもう一度 |
| 別の場所に入れる | `ONION_INSTALL_DIR` | `ONION_INSTALL_DIR` |
| 特定のリリース | `--version=0.170.0` | `-Version 0.170.0` |
| JDK をダウンロードしない | `--no-jdk` | `-NoJdk` |
| VS Code の拡張機能も入れる | `--vscode` | `-VSCode` |
| `PATH` を変えない | `--no-modify-path` | `-NoModifyPath` |
| 削除 | `--uninstall` | `-Uninstall` |

オプションは最後に付けます。

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --uninstall
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -Uninstall
```

## ほかの入れ方

### ZIP をダウンロードする

JDK 17 以降が必要です。

1. [リリースページ](https://github.com/onion-lang/onion/releases)から `onion-dist-<version>.zip` をダウンロードします。
2. 展開します。
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   chmod +x onion-dist/bin/*    # Linux and macOS
   ```
3. その中の `bin` ディレクトリを `PATH` に加えます。

### ソースからビルドする

JDK 17 以降が必要です。ほかに必要なものはありません。

1. リポジトリをクローン：
   ```bash
   git clone https://github.com/onion-lang/onion.git
   cd onion
   ```

2. 配布用 ZIP を作成します。初回は依存ライブラリを取得します。
   ```bash
   ./build.on dist
   ```

   Windows では代わりに `java -jar bootstrap/seed/onion-seed.jar build.on dist` を実行します。

   出力先は `target/standalone/onion-dist.zip` です。展開済みの
   `target/standalone/dist/bin` を直接 PATH に追加することもできます。

3. コンパイラと依存ライブラリを単体の JAR にまとめるには、次のコマンドを実行します。
   ```bash
   ./build.on assembly
   java -jar target/standalone/onion-assembly.jar --help
   ```

4. `~/.local/bin` にコマンドを入れたい場合はローカル installer を実行：
   ```bash
   ./install.sh --from-source
   ```

## インストールの確認

Onionが正しくインストールされたことを確認：

```bash
# 配布版を使用する場合
onionc --help
onion repl
onion-repl

# JARを直接使用する場合
java -jar onion.jar --help
```

## 起動時間と JVM フラグ

Onion は実行のたびに JVM を起動し、時間の多くをコンパイラの読み込みに使います。
Onion はそのクラスを起動用アーカイブ
（[クラスデータ共有](https://docs.oracle.com/en/java/javase/21/vm/class-data-sharing.html)）に
保存しておきます。これにより `run/Hello.on` の実行は約 0.32 秒から 0.15 秒になります（JDK 21）。

利用者がすることはありません。

- 初回の実行が、裏側でアーカイブを作ります。約 2 秒かかります。
- Onion や JDK を更新すると、次の実行が作り直します。
- 場所は `onion.jar` の隣の `lib/onion.jsa`（約 20 MB）です。そこに書き込めないときは、Onion の
  キャッシュディレクトリ（`$ONION_CACHE_DIR`、Linux では `~/.cache/onion`）に置きます。

`ONION_CDS_ARCHIVE=<パス>` で別の場所に置けます。`ONION_CDS_ARCHIVE=off` で使わなくなります。

追加の JVM フラグは `ONION_JAVA_OPTS` で渡します。

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

`ONION_DEBUG_STARTUP=1` を設定すると、ランチャが抑止している JVM のクラス共有メッセージが
表示されます。アーカイブが使われない理由はこれで分かります。

### コンソールの文字コード（Windows）

Windows では、`onion`・`onionc`・`onion repl`・プロジェクトコマンドは、出力先が Windows の
コンソールでないとき（パイプ、ファイル、Git Bash の mintty のような端末）に、出力と診断を
UTF-8 で書き出します。本物のコンソール（cmd.exe、PowerShell、Windows Terminal、VS Code の
ターミナル）では、そのコンソール自身のコードページのままにします。コンソールはそれを正しく
表示できるからです。stdout と stderr は別々に判定するので、`onion script.on > out.txt` では
ファイルには UTF-8 が書かれ、コンソールに出る診断も読めるままです。他のプラットフォームで
変わるのは、ロケールがないときだけです。コンテナや cron の中では、Java が出力、引数、ファイル名の `é` を
すべて `?` に変えてしまいます。そこで Onion は UTF-8 を使います。ソースファイルは `-encoding` を指定しない限り UTF-8 として読みます。

標準入力も同じ規則に従います。`IO::readLine` などの `IO` の読み込み関数は、パイプやファイルを
UTF-8 として（`echo 日本語 | onion script.on`）、Windows のコンソールはそのコードページとして
デコードします。JDK 17 でも JDK 18 以降でも同じです。他のプラットフォームでは、JDK 18 以降が
すでにそうだったように標準入力を UTF-8 として読みます。`onion.Files` と `file"…"` は、
プラットフォームの文字コードにかかわらず、テキストを常に UTF-8 で読み書きします。それ以外の
文字コードには `Files::readText`/`writeText` に `java.nio.charset.Charset` を渡します。

`ONION_CONSOLE_ENCODING` でこの選択を上書きできます。

```bash
ONION_CONSOLE_ENCODING=utf-8 onion script.on   # コンソールも含め常に UTF-8（全 OS）
ONION_CONSOLE_ENCODING=native onion script.on  # 従来どおり JVM に任せる
```

未設定または `auto` のときは上に書いた動作です。それ以外の文字コードに固定したいときは、
`native` と JVM 自身のフラグを `ONION_JAVA_OPTS` で組み合わせます。JDK 19 以降は
`-Dstdout.encoding=...` と `-Dstderr.encoding=...`、JDK 17・18 は `-Dsun.stdout.encoding=...` と
`-Dsun.stderr.encoding=...` です。標準入力は `-Donion.stdin.encoding=...` で固定でき、
ランチャは指定された値をそのまま使います。`native` のときの標準入力は、従来どおり JVM の
既定の文字コードでデコードします。

### コンパイルデーモン

`onionc` は毎回 JVM を起動し、コンパイラを読み込み、JIT で温めてからようやくファイルを
コンパイルします。`ONION_DAEMON=1` を設定すると、`onionc` はコマンドラインを常駐の
コンパイラプロセス（初回に自動起動、ユーザー・JDK・Onion のインストールごとに 1 つ）へ
渡し、その出力と終了コードを中継します。デーモンは温まったコンパイラを実行間で保持する
ので、典型的な 1 ファイルのコンパイルはずっと短い時間で終わります。

```bash
export ONION_DAEMON=1
onionc Hello.on            # 初回はデーモンを起動し、以後はそれを再利用する
```

デーモンは 30 分仕事が無ければ自分で終了します。手動では `java -cp onion.jar
onion.tools.daemon.DaemonClient stop`（または `status`）で操作できます。待ち受けは自分
だけが読めるディレクトリ（`$XDG_RUNTIME_DIR` または一時ディレクトリ。
`ONION_DAEMON_SOCKET` で上書き可）の Unix ドメインソケットで、Java 16 以降が必要です。
デーモンに到達・起動できないときは、`onionc` はこれまでどおりプロセス内でコンパイル
します。`ONION_DAEMON_JAVA_OPTS` はデーモン自身の JVM フラグです。`onion script.on` も
デーモンを使います。コンパイルはデーモンが行ってクラスを返し、プログラム自体はこれまで
どおり自分のプロセスで動きます。

## IDEセットアップ

### Visual Studio Code

拡張機能の画面で「Onion Language」を検索するか、
[Marketplace のページ](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang)を開きます。
VSCodium、Cursor、Windsurf では、[Open VSX](https://open-vsx.org/extension/onion-lang/onion-lang) から入ります。
入れたあとで `.on` ファイルを開くと、Onion 本体をインストールするか聞きます。

ターミナルから入れるときは、インストーラーに `--vscode` を付けます。どのエディタでも、拡張機能が
一緒に入ります。

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --vscode
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -VSCode
```

`.on` ファイルを開き、行番号の左をクリックしてブレークポイントを置き、F5 を押します。エラー、補完、
参照、デバッガーが使えます（[言語サーバー](../tools/language-server.md)）。

- **Onion が別の場所にあるとき**は、`bin` のあるディレクトリを `ONION_HOME` に設定します。
  VS Code の設定 `onion.serverPath` に `onion-lsp` のパスを書いても構いません。
- **手で入れるとき**は、配布物の中の `editors/onion-lang.vsix` を使います。
  コマンドは `code --install-extension onion-lang.vsix` です。0.171.0 から入っています。

### その他のエディタ

Language Server Protocol に対応したエディタなら、`onion-lsp` を起動できます。標準入出力で通信します。
[言語サーバー](../tools/language-server.md)を参照してください。

### IntelliJ IDEA

Onionコンパイラ自体を開発する場合：

リポジトリのルートを開き、JDK を設定します。ターミナルで `./build.on test` を
実行すると依存ライブラリの取得からビルド、テストまで進みます。

## 次のステップ

- [Hello Worldチュートリアル](hello-world.md) - 最初のOnionプログラムを書く
- [クイックスタートガイド](quick-start.md) - 基本機能を学ぶ
- [Java](../guide/from-java.md)、[Kotlin](../guide/from-kotlin.md)、[Python](../guide/from-python.md) 経験者のための案内
