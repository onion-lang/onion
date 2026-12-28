# CLAUDE.md (日本語版)

このファイルは、Claude Code (claude.ai/code) がこのリポジトリで作業する際のガイダンスを提供します。

## プロジェクト概要

Onionは、JVMバイトコードにコンパイルされる静的型付けのオブジェクト指向プログラミング言語です。コンパイラ、ランタイムライブラリ、CLI、ビルド、テストは Onion 自身で書いています。

**構成:**
- Java: JDK 17 以降。ほかに必要なものはありません。クラスファイルは 17 向けです
- ビルド: `build.on`。リポジトリに含まれるシードコンパイラ（`bootstrap/seed/onion-seed.jar`）で動く Onion スクリプトです
- 依存関係: `project/dependencies.lock` でチェックサムごと固定しています（バイトコード用の ASM 9.8、JLine、LSP4J、tomlj、Ivy）

## ビルドコマンド

チェックアウトのルートで実行します。Windows では
`java -jar bootstrap/seed/onion-seed.jar build.on <task>` と書きます。

| コマンド | 内容 |
|---|---|
| `./build.on build` | コンパイラとツールを `target/standalone/dist` に作ります（約 15 秒） |
| `./build.on dist` | 上に加えて ZIP `target/standalone/onion-dist.zip` を作ります |
| `./build.on assembly` | 依存関係を含む実行可能 jar `target/standalone/onion-assembly.jar` を作ります |
| `./build.on test` | すべてのテスト: スクリプト、コアスイート、LLM battery（4 コアで約 8 分） |
| `./build.on test-onion` | コアスイートだけ。ブートストラップの検査を含みます |
| `./build.on test-bootstrap` | 両方の Onion ソースを再コンパイルし、クラスファイルをバイト単位で比べます |
| `./build.on test-llm` | battery `onion-llm` をビルドしてテストします。`onion.jar` に battery は入りません |
| `./build.on test-scripts` | 進化ゲート、changelog、audit、ドキュメントサイトのスクリプト |
| `./build.on maven` | 署名前の Maven Central 用成果物を `target/standalone/maven` に作ります |
| `./build.on release` | 全テストを実行し、実行可能 jar と ZIP を作ります |
| `./build.on update-seed` | ブートストラップの検査後、シードをこのチェックアウトのコンパイラに置き換えます |

- `--language en|ja` はテストを実行するロケールを指定します。`--offline` はダウンロードを禁止します。
  `test --with-maven` は Maven 用の成果物も作ります。
- 差分ビルドはありません。どのタスクも全体をコンパイルするので、古い結果は残りません。
- 1 つのチェックアウトで 2 つのタスクを同時に実行しないでください。どちらも `target/standalone/dist` を置き換えます。

**ビルドした Onion の実行:** `target/standalone/dist/bin` を PATH に加えます。

- スクリプトの実行: `onion path/to/script.on [args]`
- REPL の起動: `onion repl`
- クラスファイルへのコンパイル: `onionc -d out path/to/file.on`

**シードはステージ 0（最初に使うコンパイラ）です。** まず `src/main/onion` をコンパイルし、その結果を使って Java をビルドします。
次にシードがこれらのクラスを参照して `src/main/onion-late` をコンパイルします。
新しいコンパイラは両方のソースを再コンパイルします。両方のソースはシードで扱える構文で記述してください。
[ビルドの順序](https://github.com/onion-lang/onion/blob/main/src/main/onion/README.md)も参照してください。

シードは `build.on`、`project/release.on`、`.github/scripts/evolution/`、
`scripts/changelog/`、`scripts/maintainability/`、`tools/site/` も実行します。これらにも同じ制限があります。
新しい機能が必要になったら、先にシードを更新します（[手順](https://github.com/onion-lang/onion/blob/main/bootstrap/seed/README.md)）。

### コンパイラオプション (onionc/onion用)

- `-classpath <path>` - コンパイル用のクラスパスを設定
- `-super <class>` - トップレベルスクリプトが合成するクラスの親クラスを設定 (`onion`/`onionc`)
- `-encoding <encoding>` - ソースファイルのエンコーディングを設定
- `-d <dir>` - クラスファイルの出力ディレクトリを設定 (`onionc`)
- `-g:none` - デバッグ情報（LocalVariableTable）を省略する。javacの`-g:none`と同名・同義 (`onionc`)
- `-maxErrorReport <n>` - 報告するエラーの数を制限
- `--verbose` - コンパイル中に詳細な診断出力を表示
- `--dump-ast` - パースされたASTを標準エラー出力に表示
- `--dump-typed-ast` - 型付けされたASTの概要を標準エラー出力に表示
- `--profile-compile` - フェーズ別のコンパイル時間プロファイルを記録
- `--profile-format <text|json>` - プロファイルの出力形式を設定
- `--profile-output <target>` - プロファイルの出力先を設定
- `--warn <off|on|error>` - 警告レベルを設定
- `--Wno <codes>` - 特定の警告を抑制 (例: W0001,unused-parameter)
- `--contract-seed <n>` / `--contract-samples <n>` - 引数を持つ述語のサンプリングを制御。偽になったサンプルは、それを作った設定を報告する
- `--contracts <off|check|runtime|verify>` - 契約の節（メソッドの `requires`/`ensures`、クラスの `invariant`/`history`、ループの `invariant`）を静的に証明する。プレビュー機能（RFC #2557）。`check`（既定）は反例（`W0028`）か足りないもの（`W0048`）を警告する。`verify` はどちらもエラー（E0136、E0137）にし、クラスやメソッドの `@Verified` も同じ。`runtime` は実行時にも節を守る（`onion.ContractViolation`）。`off` では節がエラーになる。ガイド: `docs/ja/guide/contracts.md`
- `--print-classpath` - `onionc` のみ: 出力を実行するための classpath（`-d` のディレクトリまたは `.`、`-classpath`、ファイルの `//> using dep` ディレクティブが解決する jar の順）をプラットフォームの区切り文字で標準出力に表示し、コンパイルせずに終了する
- `--stacktrace` - 未捕捉の実行時エラーで生のJVMスタックトレースを表示する（既定ではスクリプト自身のフレームのみを含む診断形式のレポートになる）
- `ONION_DAEMON=1` (環境変数) - `onionc` と `onion script.on` は常駐デーモン（`onion.tools.daemon`）経由でコンパイルする。デーモンは初回利用時に起動し、スクリプトのクラスは呼び出し元プロセスに戻って実行される。デーモンに接続できない場合はプロセス内コンパイルにフォールバックする。`java -cp onion.jar onion.tools.daemon.DaemonClient stop|status` で制御できる
- `ONION_CONSOLE_ENCODING=auto|native|utf-8` (環境変数) - ランチャの stdout/stderr の文字コード（`onion.tools.ConsoleEncoding`）。`auto`（既定）: Windows ではコンソールでないストリーム（パイプ、ファイル、mintty）を UTF-8 で書き、コンソールはそのコードページのまま。他の OS は変更なし。標準入力も同様: `onion.IO` はパイプ・ファイルを UTF-8、Windows のコンソールをそのコードページでデコード（ランチャが `onion.stdin.encoding` を設定。ランチャなしでは UTF-8）。`onion.Files`/`file"…"` のテキストは常に UTF-8。ソースファイルの既定は UTF-8（`-encoding` で上書き）

## 高レベルアーキテクチャ

Onionコンパイラは、古典的なコンパイラアーキテクチャに従った**マルチフェーズパイプラインコンパイラ**です。

### コンパイルパイプライン

```
ソースファイル (.on)
    ↓
[1] パース (再帰下降パーサー) → 型なしAST
    ↓
[2] 書き換え → 正規化された型なしAST
    ↓
[3] 型チェック → 型付きAST
    ↓
[4] 末尾呼び出し最適化 → 最適化された型付きAST
    ↓
[5] 相互再帰最適化 → 最適化された型付きAST
    ↓
[6] コード生成 (ASM) → JVMバイトコード
    ↓
[7] 契約の検査 → クラスのロードと実行
```

### コアコンパイラフェーズ

`pipeline/PipelineRunner.on` が各フェーズを順番に実行します。診断と計測結果は `PhaseContext` が保持します。

1. **パース** (`src/main/onion-late/onion/compiler/Parsing.on`)
   - `OnionSourceParsing.on` が手書きの `parser/OnionFastParser.on` を呼び出し、失敗時は同じパーサーをエラー回復モードで実行します。
   - 両パーサーは `OnionScanner.on` を共有し、`AST.on` で定義した型なし AST を生成します。

2. **書き換え** (`src/main/onion-late/onion/compiler/rewrite/OnionRewriting.on`)
   - どのファイルが何を変換するかは、冒頭のコメントにあります（`RecordRewriting.on`、`DoRewriting.on` など）。
   - `rewrite/RewritingPhase.on` から呼び出し、構文を簡略化して型なし AST を正規化します。

3. **型チェック** (`src/main/onion-late/onion/compiler/Typing.on`)
   - `typing/TypingRun.on` が `OnionHeaderPass`、`OnionOutlinePass`、`TypingBodyPass`、`OnionDuplicationPass` を順に実行し、効果と契約を検査します。
   - `typing/session/TypingSession.on` でコンパイル全体の状態とファイルごとの状態を管理します。
   - `ClassTable.on`、`LocalContext.on`、`OnionSemanticLog.on` がクラス検索、ローカル変数、エラー収集を担当します。
   - 出力は `TypedAST.on` で定義した型付き AST です。

4. **末尾呼び出し最適化** (`src/main/onion-late/onion/compiler/optimization/OnionTailCallOptimization.on`、Onion で記述)
   - 末尾再帰メソッド（return位置での自己呼び出し）を検出
   - スタックオーバーフローを防ぐため、末尾再帰をループに変換
   - 戦略:
     1. メソッド開始時にパラメータをループ変数にコピー
     2. すべてのパラメータ参照をループ変数を使用するように書き換え
     3. メソッド本体を `while(true)` ループでラップ
     4. 末尾呼び出しを変数更新 + continueに置き換え
   - 深い再帰（例: 10000回以上の呼び出し）でのStackOverflowErrorを防止
   - 出力: 最適化された型付きAST

5. **相互再帰最適化** (`src/main/onion-late/onion/compiler/optimization/OnionMutualRecursionOptimization.on`、Onion で記述)
   - 末尾呼び出し最適化の後に実行される、独立したフェーズ
   - オプトイン: 互いに呼び出し合う `@TailRecursive` 付きメソッドのグループ（強連結成分として検出される相互再帰）を、
     単一のステートマシンメソッドに変換し、そのグループでスタックが伸び続けないようにする
   - グループが注釈付きでも要件を満たせない場合は `W0016` で警告
   - 出力: 最適化された型付きAST

6. **コード生成** (`src/main/onion-late/onion/compiler/backend/BytecodeGenerationPhase.on`)
   - `asm/OnionCodeGeneration.on` が ASM で各クラスとそのクロージャを生成します。
   - `asm/OnionCodeVisitor.on` が型付け済みのノードごとに生成処理を呼び出します。
   - `asm/MethodEmitter.on`、`asm/OnionLocalSlots.on`、`asm/AsmUtil.on` がメソッド、ローカル変数のスロット、JVM の型を扱います。
   - 出力は `CompiledClass` オブジェクトの列です。

7. **契約の検査** (`src/main/onion-late/onion/compiler/verification/OnionContractChecks.on`)
   - 生成したクラスを使い、履歴の反例の再現や述語の検査を行います。

### 主要なアーキテクチャコンポーネント

**オーケストレーション:**
- `OnionCompiler.on` - メインコンパイラ facade
- 実フェーズ実行は `src/main/onion-late/onion/compiler/pipeline/PipelineRunner.on`
- `compileDetailed` で diagnostics / timings / debug artifacts を返せる

**エントリーポイント:**
- `onion.tools.CompilerFrontend` - `onionc` コマンドのCLI（.classファイルにコンパイル）
- `onion.tools.OnionCli` - `onion` コマンドの入口。スクリプトは `ScriptRunner` に渡す
- `onion.tools.Repl` - 対話型REPLシェル

**型システム:**
- `BasicType` - プリミティブ (int, long, double, boolean, byte, short, char, float)
- `typing/session/TypingSession.on` - unit-local / global typing state
- `typing/OnionNameResolution.on` - 型名解決の本体
- `ClassType` - 参照型
- `ArrayType` - コンポーネント追跡付きの配列型
- `NullType` - nullリテラル型
- `toolbox/OnionTypeConversions.on` - 型変換ロジック

**シンボルテーブルと環境:**
- `ClassTables.on` - シンボルストレージ
- `LocalBinding.on` - 変数束縛
- `LocalFrame.on`, `LocalScope.on` - スコープ管理
- `environment/ClassFileTable.on` - ロードされたクラスメタデータのキャッシュ

**エラー処理:**
- `DiagnosticValues.on`, `SemanticError.on` - エラー型
- `OnionSemanticLog.on` - エラー収集と報告
- `CompilationReporter.on`（late source）- ユーザー向けエラーフォーマット

**ランタイムサポート:**
- `onion/Function0.on` から `Function10.on` まで - クロージャ用の関数インターフェース
- `onion/IO.on` - Onionプログラム用のI/Oユーティリティ
- `OnionClassLoader.on` - コンパイルされたクラス用のカスタムクラスローダー

**標準ライブラリ** (`src/main/onion/onion/*.on`、`module onion`):
- `IO` - コンソールI/O (println, readLine)
- `Terminal` - `Terminal::ask("Port?") { s -> s.toIntOrNull() }`、`confirm(q, false)`、`choose(q, xs)`、`password(q)`、色（`Terminal::green("ok")`。パイプと `NO_COLOR` では付かない）、`Terminal::progress("Copying", files) { f -> ... }`
- `Strings` - 文字列ユーティリティ
- `Rand` - 乱数生成 (int, long, double, boolean, nextInt, shuffle)
- `Assert` - テストアサーション (assertTrue, assertEquals, assertNotNull, fail)
- `Timing` - 時間計測 (nanos, millis, measure, time, sleep)
- `Bench` - `new Bench().measure("split") { line.split(",") }`：十分に動かした後の、1回の時間とメモリ。`compare()` で速い順に並べます
- `Log` - 時刻とレベルつきのログ（標準エラー）。`ONION_LOG` と `ONION_LOG_FORMAT=json` で設定
- `Files` - ファイル操作（`eachLine` は大きなファイルを1行ずつ読む。`withLines(p) { lines -> }` は `Lazy` を渡す。`watch(dir) { changes -> }` はファイルが変わると動く）
- `DateTime` - 日付/時刻ユーティリティ
- `Json` - JSONパース/シリアライズ
- `Http` - HTTPクライアント。`Http::webSocket(url)` は WebSocket を開く（`send`、`receive`、`eachText`）
- `Regex` - 正規表現
- `Option`, `Result`, `Future` - 関数型
- `Db` - JDBCアクセス (connect, query, update, トランザクション)
- `Archive` - Zip・tar・gzipの作成と展開
- `Retry` - `new Retry(3).run { download(url) }`。待ち時間を延ばしながらやり直します。`onlyIf { e -> }`、`runUntil(() -> call()) { r -> r.isOk() }`
- `Cache` - `new Cache[Long, User](1000, 60000L)`。`get(key) { load }` は、複数のスレッドからでも1つのキーを1度だけ読み込みます。`find`、`put`、`remove`
- `Concurrent` - スレッドプール、カウンタ、ロック、チャネル。`xs.parallelMap(16) { x -> }` は複数の要素を同時に処理します
- `Cron` - `Cron::run("30 3 * * *") { backup() }`: crontabと同じ書き方の時刻に実行します。`Cron::of(line).next(time)`
- `Mail` - `Mail::server(host, 587).login(user, password).send(Mail::message(from, to, subject, text).attach(path))`。暗号化できなければ送りません
- `Net` - TCPソケット (connect, listen)
- `Server` - HTTPサーバー (ルーティング、リクエスト/レスポンス、`webSocket(path) { socket -> }`、`req.params(shape)`でクエリをrecordとして読む)
- `WebApi` - SPA向けの型付きJSON API（recordからTypeScriptクライアントを生成）
- `Sessions` - Cookieによるログイン状態の管理
- `RateLimit` - キーごとの試行回数の制限
- `Proc` - サブプロセス実行 (run, capture。`Proc::command(..).eachLine { l -> }` は出力が届くたび、`.start()` は動かし続けるコマンド)
- `Args` - コマンドライン引数のパース
- `Cli` - auto-CLI を支える低レベルランタイム（spec文字列のパース、型変換、usage テキスト生成）
- `Colls` - コレクションのファクトリとパイプライン (map/filter/fold、chunked/windowed、sumBy/maxBy)
- `Format`、`Stats`、`Hash`、`Text`、`Assert`、`OnionMath`、`Codec`、`Scalars`、`Strings`、`Rand`、`Timing`、`Resources`、`Csv`、`Regex`、`Archive`、`HttpResource`、`ContractViolation`、`Residue` も Onion で書かれています（`src/main/onion/onion/*.on`、`module onion`）。
- `Iterable`、`Map`、`Set` のメソッドと、`List` の `sort`/`groupBy`/`countBy` は Onion で書かれています: `src/main/onion/onion/prelude/Prelude.on`（`Iterables`、`Maps`、`Sets` の代わりです）
- `Text` - コンソール向けテキストレイアウト (wrap、indent、テーブル整形。`Text::tableOf(people)` はレコードや `db.query` の行の表)。`Text::diff(before, after)` は `diff -u` と同じ形の差分。`Text::closest(word, words)` は打ち間違いの候補、`Text::slug(title)`
- `OnionMath` - 双曲線三角関数、安全な丸め/クランプ、範囲付き乱数整数
- `Stats` - 数値集計 (sum、average、median、percentile、mode、stddev、correlation)
- `Format` - ロケール非依存のフォーマット (桁区切り、バイトサイズ、時間長、`parseDuration("1h30m")`)
- `Yaml`, `Toml`, `Csv` - YAML 1.2（入れ子、アンカー、`parseAll`）、TOML 1.0およびRFC 4180 CSVのパース/シリアライズ
- `Xml` - `Xml::parse(text)` が `Xml.Element`（`child`、`children`、`all`、`attribute`、`text`、`textOf`）を返す。`stringify`、`pretty`。テキストが指すファイルやアドレスは開かない
- `Config` - パース済みJSONに対するドット記法での設定アクセス
- `SemVer` - バージョン番号: `SemVer::of("1.10.0") > SemVer::of("1.9.2")`、`v.satisfies("^1.2")`、`nextMinor()`。`SemVer::parse` は不正なら null
- `Url` - Webのアドレスを部品で扱う: `Url::of(base).child(name).withQuery("page", 2)`、`query(name)`、`resolve(link)`。`Url::parse` は不正なら null
- `Codec` - Base64/hex/URLエンコード・デコード
- `Hash` - 暗号学的/チェックサムダイジェスト (md5, sha256, ...)、`hmacSha256(key, text)`、時間が一定の比較 `same(a, b)`
- `Crypt` - 共有の鍵による暗号化（`newKey`、`encrypt`、`decrypt`。鍵やテキストが違えば null）
- `Jwt` - 署名付きトークン（JWT）。`Jwt::secret(key).sign(["sub": "42"], 3600L)`、`verify(text)` は `Result` を返す。`keyPair`、`publicKey`、`keySet`（JWKS）、`.issuer`、`.audience`
- `Outcome`, `Defect` - 外部データの読み取り結果: 値、またはそれが読めなかったすべての理由
- `Pair` - 型を持つ2つの値。`record Pair[A, B](first: A, second: B)`。`xs.zip(ys)` が返す
- `Origin` - 値がどこから来たか（読み取り元のテキスト上の位置）
- `Shape`, `Shapes` - 外部テキストと型付きの値との双方向対応
- `Scalars` - 境界導出のための厳密なスカラー値パース
- `Range` - `a..b`/`a..<b` 範囲リテラルの実体型、`Iterable[Int]`
- `Lazy` - `xs.lazy.map { slow(x) }.find { ... }` は値を1つずつ計算する。`Lazy::iterate(1) { n -> n * 2 }`、`Lazy::generate { nextOrNull() }`
- `Interval` - ほかの値の `a..b`: `foreach day in from..to`（LocalDate）、`1L..n`、`'a'..'z'`。`x in 0.0..<1.0` や任意の `Comparable` も
- `FileResource`, `HttpResource` - `file"…"`/`http"…"` リテラルの実体: パス/URLと読み書き・リクエスト操作を束ねる
- `Resources` - `file"…"`/`http"…"`/`re"…"`/`duration"1h30m"` リテラルを支えるデフォルトインポート済みのファクトリ関数（`file`, `http`, `re`, `duration`）。リテラルと素の関数呼び出しは完全に等価
- `Lossless`, `Residue` - ロスレスなshapeパース (`parseLossless`/`printLossless`) のための往復変換レンズ

**Batteries** (`batteries/<name>/`、例: `batteries/llm/`): `onion.jar` の中ではなく隣に、
独立した Maven アーティファクトとして公開されるオプションライブラリ。スクリプトからは
`//> using dep "org.onion-lang:onion-<name>:<version>"`、プロジェクトからは
`[dependencies]` で取り込む。`./build.on test-llm` でテストする。
`docs/batteries/`（英語）・`docs/ja/batteries/`（日本語）に個別にドキュメントがある。
最初の battery である `onion-llm`（`batteries/llm/src/main/onion/onion/llm/Llm.on`）は、
Anthropic Messages API 経由で Claude を呼び出し、応答を `Shape` 型付きのレコードとして返す。

## テスト

**フレームワーク:** `onion.test.FunSuite`（`onion.jar` に含まれます）

**テストの場所:** スイートは `src/test/onion/tests/*_test.on`、共通のヘルパーは `src/test/onion/src/` です

**基底クラス:**
- `ShellSuite` はプログラムを実行します: `assertSuccess(expected, runScript(source, "None"))`
- `CompilerSuite` はソースをコンパイルして診断を調べます: `errorCodes(source, "Test.on", 10)`

**JVM は 1 つ（重要）:** すべてのスイートが同じ JVM で動きます。システムプロパティ、
`System.err`、`System.out`、既定の `Locale` を変えるテストは、`finally` で元に戻してください。

**ロケール非依存性（重要）:** エラーメッセージは日英バイリンガル（`errorMessage.properties` / `errorMessage_ja.properties`）で、JVM のデフォルトロケールから解決されます。CI は両方で実行します。ジョブ `test` が英語、`test-ja` が日本語です。ローカル開発環境はしばしば `ja_JP` です。エラー**コード**（`E0002`、`E0069` など）、`assertFailure(-1, result)`、またはロケールに依存しない部分文字列でアサートしてください — `"重複"` のようなローカライズされたメッセージ本文だけでアサートしないこと。さもないと片方のロケールでは通り、もう片方で失敗します。

**スイートの実行方法:**

```bash
./build.on test --language en    # 続けて ja でも実行する
```

**1 つのスイートだけの実行**は、ビルド済みのコンパイラを使えば 2 秒ほどで終わります:

```bash
./build.on build                                      # コンパイラを変更するたびに実行
export PATH="$PWD/target/standalone/dist/bin:$PATH"
cd src/test/onion                                     # スイートはここからリポジトリを探す
onionc --warn off -d /tmp/suites src/*.on             # ヘルパー。ビルドごとに 1 回
CLASSPATH=/tmp/suites onion tests/HelloWorld_test.on  # 失敗したテストがあれば終了コード 1
```

- 日本語ロケールで実行するには `ONION_JAVA_OPTS="-Xss16m -Duser.language=ja"` を設定します。
- `Db_test.on` には `CLASSPATH` に `target/standalone/dependencies/h2-2.3.232.jar` も必要です。
- `MutationFuzz_test.on` は失敗した入力を `target/onion-fuzz/` に残します。

**最初に見るとよいスイート**（`src/test/onion/tests/`）:
- `HelloWorld_test.on` - 基本出力
- `Factorial_test.on` - 再帰
- `StringInterpolation_test.on` - 文字列機能
- `BreakContinue_test.on` - 制御フロー
- `Import_test.on` - モジュールシステム
- `Bean_test.on` - OOP機能
- `Foreach_test.on` - イテレーション
- `CompilationFailure_test.on` - エラー処理

**テストリソース:** `src/test/run/` にはテストで使用されるOnionプログラムの例が含まれています

## コミットメッセージとプルリクエスト

`git log` や PR 一覧を流し読みする人間に向けて書く。まず**何が**変わったかと**なぜ**かを書き、
**どうやって**は差分に任せる。英語で書く。

**コミットメッセージ**

```
type(scope): what changed, imperative, <= 72 chars

What:
- one bullet per user-visible change (before -> after)

Why: the problem or motivation, in one or two sentences.

Co-Authored-By: ...
```

- `type` は履歴で使われている接頭辞（`feat`、`fix`、`docs`、`test`、`build`、`refactor`、`samples`）を使う。
- 本文は 72 文字で折り返す。
- 実装の手順の説明、ファイルごとの変更一覧、リリースノートの読者が知らない内部のクラス名や
  メソッド名、テスト件数、作業の経緯（「〜を実行した」「最初は〜を試した」）は書かない。
- 設計上の判断は、利用者やレビュアーが気づくもの（既定値、互換性の破壊、新しいエラーコード）だけ書く。

悪い例: `Pass DependencyLock coordinates to Coursier forceVersion in ProjectBuilder and add DependencyClasspathRecord`
良い例: `fix(project): onion.lock pins versions, so run no longer rejects the lock build just wrote`

**プルリクエストの説明**

```markdown
## What
- one bullet per user-visible change (before -> after, or a short example)

## Why
1-3 sentences: the problem and who it affects; link the issue or friction ID.

## Notes for reviewers        (optional)
- breaking changes, defaults chosen, follow-ups deliberately left out

## Verification
- one line per check: "targeted specs pass in en/ja", "CI green", "tried X end to end"
```

- レビュアーが 1 分以内（目安 25 行）で読める長さにする。**What** には、段落より短いコード例や出力例を置く。
- 互換性を壊す変更は **Breaking:** と明記する。
- 実装の手順の説明、テストログの貼り付け、ファイルごとの変更一覧は書かない。見るべき場所を
  伝えたいときは「Notes for reviewers」に 1 行あれば足りる。
- PR のタイトルはコミットの件名と同じ形式にする。

## サンプルプログラム

`run/` ディレクトリにあります：
- `Hello.on` - 最もシンプルなプログラム: `IO::println("Hello")`
- `FizzBuzz.on` - 定番のFizzBuzz問題
- `Fibonacci.on` - 再帰版vs反復版の速度比較
- `GuessNumber.on` - 数当てゲーム（CLI対話型）
- `TodoApp.on` - Todoリスト管理アプリ
- `Calculator.on`, `Array.on`, `Bean.on`, `List.on` など

## 構文の変更

1. `src/main/onion-late/onion/compiler/parser/` のうち、その規則があるファイルを編集します。`TypeParser.on`、`LiteralParser.on`、`ExpressionParser.on`、`StatementParser.on`、`DeclarationParser.on` があり、ファイル全体の規則は `OnionFastParser.on` です。新しいトークンには `src/main/onion/onion/compiler/parser/TokenKinds.on` に種別と綴りも必要です。
2. `docs/grammar.txt` を更新します。キーワードを足したらハイライタも更新します（`docs/ja/contributing/syntax-highlighting.md`）。

## 重要なコードの場所

- **メインコンパイラロジック**: `src/main/onion/onion/compiler/`, `src/main/onion-late/onion/compiler/`
- **最適化**: `src/main/onion-late/onion/compiler/optimization/`
  - `OnionTailCallOptimization.on` - 末尾再帰 → ループ変換
  - `OnionMutualRecursionOptimization.on` - `@TailRecursive` 相互再帰グループ → ステートマシン
- **パーサー**: `src/main/onion-late/onion/compiler/parser/`（どの規則がどこにあるかは `OnionFastParser.on` の冒頭にあります）
- **ランタイムライブラリ**: `src/main/onion/onion/`
- **Batteries（オプションライブラリ）**: `batteries/` (例: `batteries/llm/`)
- **ツール (CLI)**: `src/main/onion/onion/tools/`, `src/main/onion-late/onion/tools/`
- **テスト**: `src/test/onion/tests/`、ヘルパーは `src/test/onion/src/`
- **テストプログラム**: `src/test/run/` (Onionプログラムの例)
- **ビルド**: `build.on`、`project/`（リリーススクリプト、固定した依存関係）、`bootstrap/seed/`

## 言語構文

### 基本構文

```onion
// 継承とインターフェース実装を伴うクラス定義
class MyClass extends ParentClass conforms Interface1, Interface2 {
  val immutableField: String      // 不変フィールド
  var mutableField: Int           // 可変フィールド
public:
  def method(arg: Type): ReturnType { ... }
  static def staticMethod(): void { ... }
  def this { /* コンストラクタ */ }
}

// エイリアス付きimport構文
import {
  java.util.*
  java.lang.Long as JLong;
}

// 型キャスト（メソッドチェーンには括弧が必要）
val btn: JButton = (event.source as JButton)
val text: String = (obj as JButton).getText()

// 静的メソッド呼び出し
IO::println("Hello")
Long::toString(42L)

// インスタンスメソッド呼び出し
obj.method()
obj?.safeMethod()  // 安全呼び出し演算子（objがnullの場合nullを返す）
```

### 制御フロー

```onion
// if/else
if condition { ... } else { ... }

// whileループ
while condition { ... }

// forループ
for var i: Int = 0; i < 10; i++ { ... }

// foreach
foreach item: Type in collection { ... }

// match（値に対するパターンマッチング）
value match {
case 1 | 2 | 3 => ...
case 4 => ...
case _ => ...
}

// breakとcontinue
while true {
  if done { break }
  if skip { continue }
}
```

### 関数とラムダ

```onion
// ラムダ式
val f: Function1[Int, Int] = (x: Int) -> x * 2
val g: (Int, Int) -> Int = (x, y) -> x + y   // 型なし引数には期待される関数型が必要（無ければE0052）

// 末尾ラムダ構文
list.map { x -> x * 2 }
list.filter { x -> x > 0 }

// メソッド参照（静的）
Type::methodName
```

### 高度な機能

**モナド合成のためのdo記法:**
```onion
do[Future] { x <- asyncOp(); yield x + 1 }
do[Option] { a <- getA(); b <- getB(); yield a + b }
```

**シェイプファーストスクリプティング（スキームリテラル、正規表現パターン、パイプライン、auto-CLI）:**
```onion
// スキームプレフィックス付きの RAW 文字列リテラル（\\ エスケープ不要。re()/file()/http() の糖衣構文）:
val p    = re"\d+-\d+"                        // コンパイル済みの java.util.regex.Pattern
val rows = file"data.csv".csvRows()           // 読み込み + RFC4180 パース、ヘッダー名でマッピング
val body = http"https://api.example.com/x".get()
// re/file/http に限らず、任意の識別子プレフィックスが使える: `prefix"raw"` は
// `prefix("raw")` に展開されるので、その名前の関数を定義するだけで自作できる（sql"..."、
// money"... など）。キーワードセーフ: `return"x"`（スペースなし）は `return "x"` のままで、
// 呼び出しにはならない。
// `sql"""..."""` は複数行にわたって書け、引用符もそのまま含められる。
// スペースは不可: 識別子と文字列は1つのトークンとして結合するため、
// `sql "SELECT 1"`（スペースあり）は `sql("SELECT 1")` にはならず構文エラーになる —
// `{` の前の空白を許容する末尾ラムダとは異なる。
def sql(q: String): String = "[SQL] " + q.trim()
val query = sql"SELECT * FROM t"             // -> sql("SELECT * FROM t")

// 正規表現リテラルは match のパターンとしても第一級（ANCHORED マッチ。コンパイル時に
// チェックされる: 不正なパターンは E0059、グループ数と束縛数の不一致は E0060）:
request match {
  case re"GET (\S+) HTTP/(\S+)" (path, ver) => handleGet(path, ver)
  case re"PING" => pong()
  case _ => bad()
}

// パターン付きレコード: `from re"..."` はシェイプから型付きパーサーを導出する。
// `from` はソフトキーワード（正規表現リテラルの直前でのみ特別な意味を持つ）。
// 成分ごとに1グループ対応。対応する成分型は String/Int/Long/Double/Float/Boolean/Short/Byte、
// enum、java.time の値、BigDecimal、BigInteger、UUID、URI と、それらの T?
// （グループ数の不一致は E0060、不正な正規表現は E0059、非対応の成分型は E0061）。
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"
val a: Access? = Access::parse("127.0.0.1 GET /index 200")  // ANCHORED；マッチ失敗・変換失敗時は null
val rows: List[Access] = Access::parseAll(logText)           // 1行ずつパースし、null は除外される

// |> パイプライン: e |> f は f(e)、e |> f(a) は f(e, a)。改行してから |> を書いても継続扱い
xs.map { x -> x * 2 } |> println

// auto-CLI: トップレベルの main のシグネチャから引数パースを自動導出
def main(name: String, count: Int = 3, loud: Boolean = false): void { ... }
// $ onion script.on world --count 5 --loud   （エラー時は usage を自動生成）
```

**非同期プログラミング:**
```onion
val future: Future[String] = Future::async { longOperation() }
future.map((s) -> s.toUpperCase())
future.onSuccess((s) -> IO::println(s))
future.onFailure((e) -> IO::println("Error: " + e.message()))
```

**Try-Catch:**
```onion
try {
  riskyOperation()
} catch e: Exception {
  IO::println("Error: " + e.message())
}
```

## よくある構文ミス（重要）

他の言語と混同しやすい構文です。**必ず確認してください：**

### 型システムと演算子

| 誤り（Java/Scala風） | 正しい（Onion） |
|---------------------|----------------|
| `expr$Type` | `expr as Type` - `as`キーワードを使用 |
| `(expr as Type).method()` はメソッドチェインに括弧が必要 | ✓ 正しい |
| `Box<T>` | `Box[T]` - ジェネリクスは角括弧 |
| `new Box<String>()` | `new Box[String]()` - 角括弧 |
| `new Box("hi")` は型引数なしだと拒否される？ | ✓ 正しい - 型引数はコンストラクタ引数（または期待される型）から推論される。何にも束縛されない裸のジェネリック（`new Empty()`）だけがE0066になる |
| `String \| null` | `String?` - nullable型の構文 |
| `Box[String?]` は拒否される？ | ✓ 正しい - 裸の`[T]`はnullableな型引数を受け付ける（Kotlin方式） |
| 裸の`T`値に対する`t.method()` | E0057 - `t?.method()`、`t ?: default`、`if t != null`、または`[T extends B]`を使う |
| `[T extends Object]`は`[T]`と同じ？ | いいえ - `extends`はTを非nullにする。`[T extends B?]`でnullableに戻せる |
| `==` で参照等価 | `===` が参照等価、`==` は値等価 |

### 制御フロー

| 誤り（Java/Scala風） | 正しい（Onion） |
|---------------------|----------------|
| `if (condition) { }` | `if condition { }` - 条件を括弧で囲まない |
| `while (condition) { }` | `while condition { }` - 括弧なし |
| `else if condition { }` | ✓ 正しい - `else if`チェーンはサポートされている（式としても使える） |
| `switch value { case 1: }` | `value match { case 1 => }` - `switch`ではなく`match` |
| `select value { case 1, 2: ... else: ... }`（廃止されたOnionの構文） | `value match { case 1 \| 2 => ... case _ => ... }` - 値が先、`match`が後。`onion migrate`が書き換える |
| `match value { ... }` | `value match { ... }` - Scalaと同じく`match`は中置。キーワードになるのはこの位置だけ |
| `case s is String =>` / `case String s ->`（Java） | `case s: String =>` - Scalaと同じ。`_: String`は何も束縛しない。sealedの網羅性チェック（E0042）が適用される |
| `case x when x > 0` | `case x if x > 0 =>` - ガードは`if` |
| 変数と比べるつもりの `case limit =>` | `` case `limit` => `` - 小文字で始まる名前は束縛になる。大文字で始まる名前とバッククォート付きの名前は比較になる（enum定数の名前は常にその定数） |
| `case [x, ...rest]`（JS）/ `case [x, *rest]`（Python） | `case [x, rest...] =>` - `List` や配列を要素に分ける。`[]`、`[a, b]`、`[_..., last]` も書け、網羅性は長さも数える |
| `case Paint(RED, n) =>` の `RED` は束縛？ | いいえ - レコードやリストのパターンの中でも、大文字で始まる名前はその名前の定数、値、フィールドのないケースとの比較になる（`case Ok(None) =>`）。どこにもない名前だけが束縛になる |
| `case o: Result.Ok =>`（ネストしたJava型）は未対応？ | ✓ 正しい - 型パターンにはネストしたJavaクラスをドット区切りで書ける（`Result.Ok`、`onion.Outcome.Bad`、`Map.Entry`、さらに深い`a.B.C.D`）。束縛はスクルーティニーの型引数を復元し、Javaの`sealed ... permits`なスクルーティニーにもE0042の網羅性チェックが効く。クラスファイルのレコードも、ドット区切りの名前で分解できる（`case Result.Ok(v)`） |
| `case Add(l, n: Num) =>` のようなネストした型パターン？ | ✓ 正しい - 型パターンはデストラクチャリングの中にネストでき、束縛された値は絞り込まれた型として使える。レコードでない要素にも使える（`case Wrap(s: String)`） |
| `case Circle(r) =>` は非サポート？ | ✓ 正しい - レコードのデストラクチャリングパターンは動作する。`case x if guard =>` も使え、1つの場所に複数の値も書ける（`case Bin("+" \| "-", l, r) =>`）。同じ名前を束縛するパターンは丸ごと `\|` で並べられる（`case Add(l, r) \| Sub(l, r) =>`） |
| 値の全体に名前を付ける `case Add(l, r) as v`（Python） | `case v @ Add(l, r) =>` - 名前、`@` と空白、パターンの順。選択肢はかっこで囲む: `op @ ("+" \| "-")` |
| `for (int i = 0; ...)` | `for var i: Int = 0; ...` - 括弧なし |
| `for i in 0..10`（他言語） | `foreach i: Int in 0..10` - 範囲: `a..b`は両端含む、`a..<b`は上端を含まない |
| `i += 1`, `i -= 1`, `i++` | ✓ 正しい - 複合代入と`++`/`--`は文として使える |
| `while (x = read()) != null` | ✓ 正しい - 括弧付きで代入を条件に使用可 |

### メソッドとクラス

| 誤り（Java/Scala風） | 正しい（Onion） |
|---------------------|----------------|
| `public ClassName() { }` | `def this { }` - コンストラクタは`def this` |
| `class Point(val x: Int, val y: Int)` | ✓ 正しい - プライマリコンストラクタ。`val`/`var`引数は公開フィールドになり、素の引数は`extends Super(args)`とフィールド初期化子（`var n: Int = start`）から読める。メソッドからは読めない（E0002） |
| `ClassName(x: Int) throws IOException { }` | `def this(x: Int) throws IOException { }` - メソッドと同じく本体の前に`throws` |
| `public ClassName(x: Int) { }` | `def this(x: Int) { }` - 引数付き |
| `catch (e: Exception) { }` | `catch e: Exception { }` - 括弧なし |
| `public void method()` | `public: def method(): void` - セクションベースのアクセス |
| `String name;`（フィールド/ローカル） | `var name: String`（または`val`）- 型は名前の後、`val`/`var`を介して書く |
| `def method(): T { }` | `def method: T { }` - 引数なしなら括弧省略可 |
| `@Override void method()` | `override def method(): void` - アノテーションではなくキーワード |
| 型のない `override def area() = w * h` はエラー？ | ✓ 正しい - ほかのメソッドを上書きまたは実装するメソッドは、戻り値の型をそこから受け取る。それ以外は型が必要（E0051） |
| `fun String.twice()` (Kotlin風) | `extension String { def twice() { } }` - extensionブロック |
| `extension List[T] { ... }` (Tを新しい型パラメータとして使うつもり) | 非サポート - `extension`は`class Box[T]`と違い独自の`[T]`パラメータリストを持たない。`T`は通常の型参照として解決されるので、これは「新しい型パラメータ」ではなくE0003「型が見つからない」になる。`List`のすべてのインスタンス化を拡張するには`extension List { ... }`、1つの具体的な型だけなら`extension List[Int] { ... }`と書く（`extension List[String]`を並べて書いても問題ない - 異なるインスタンス化同士は衝突しない） |
| `extension List[Int] { ... }`を2回、または`extension List { ... }`を2つのブロックに分けて書く | E0102 - 1ファイルにつき、同じ受け取り型に対する`extension`ブロックは1つまで。メソッドは最初のブロックにまとめること |
| Java のパッケージプライベート（修飾子なし）のメンバー | `internal def helper(): Int` / `internal var n: Int` / `internal class Impl` - セクションに関係なく、同じモジュールの中でだけ見える。JVM 上ではパッケージプライベートなので、同じパッケージの Java からも見える。別のモジュールからは E0013（メンバー）か E0015（クラス）。アクセス修飾子のない Java のメンバーやクラスは、パッケージと同じ名前のモジュールから使える |
| `this.field = value` コンストラクタ内 | ✓ 正しい - `this.`は使える。今は省略も可能（裸の`field`は暗黙アクセスでフィールドに解決される） |
| `Long.toString(0)` | `Long::toString(0L)` - 静的メソッドは`::`、longは`L`サフィックス |
| `System.out` | `System::out` - 静的フィールドも`::` |
| `String.class` / `classOf[String]` | `String::class` - 型は `Class[String]`。`Int::class` は `java.lang.Integer`（`int.class` には `JInteger::TYPE`） |
| `C::field = v` は非サポート？ | ✓ 正しい - 静的フィールドへの代入は動作する（公開フィールド） |

### インポートと型

| 誤り（Java/Scala風） | 正しい（Onion） |
|---------------------|----------------|
| `import java.util.*;` | `import { java.util.* }` - 波括弧が必要 |
| `import { Foo = pkg.Class; }` | `import { pkg.Class as Foo; }` - エイリアスに`as` |
| `import { onion.Result$Ok }` | `import { onion.Result.Ok }`（または`... as ROk`） - ネストしたクラスはドット区切りでインポートし、JVMの`$`名は書かない。`a.b.C`はJavaと同じく、トップレベルクラスを指す最長の接頭辞を優先し、残りをメンバークラスとして解決する |
| `new int[10]` | `new Int[10]` - プリミティブ型名は大文字 |
| `int`, `long`, `boolean` | `Int`, `Long`, `Boolean` - 大文字 |

### コレクション

| 誤り（Java/Scala風） | 正しい（Onion） |
|---------------------|----------------|
| `new String[] {"a", "b"}` | `["a", "b"]`は`List`を作成、配列は`new String[n]` |
| `Map.of("a", 1)` | `["a": 1, "b": 2]`は`Map`（LinkedHashMap）を作成。空マップは`[:]` |
| `list.get(i)` | `list[i]` - 配列もリストも`[]`でアクセス |
| `list.set(i, v)` | `list[i] = v` - 代入も`[]`を使用 |
| `arr.length()` | `arr.length` - 配列の長さはプロパティ、メソッドではない |
| `list.size()` | `list.size` - これもプロパティ |
| 標準ライブラリが配列を返す？ | いいえ - 標準ライブラリは常に`List`を受け取り、返す。配列は返さない（`Strings::split`、`Regex::findAll`、`Files::readLines`、`Rand::shuffle`、`Http`のヘッダー/パラメータ、`Future::all`）。配列が現れるのはJavaとの境界だけ：`main(args: String[])`、`byte[]`によるバイナリI/O、varargs。境界を越えるには`args.toList`を使う |
| `foreach (x : list)` | `foreach x: Type in list { }` - 構文が異なる |
| `for (k, v) in map` | `foreach (k, v) in map { }` - マップのエントリをデストラクチャリング |
| `val (a, b) = pair` は非サポート？ | ✓ 正しい - レコード（と`Map.Entry`）を位置ベースでデストラクチャリングする。リストの残りは`val (first, rest...) = xs`。可変にするには`var (x, y) = ...` |

### リテラル

| 誤り | 正しい（Onion） |
|-----|----------------|
| `0` でlong | `0L` - Long型には明示的な`L`サフィックスが必要 |
| `0.0` でfloat | `0.0f` / `0.0F` - Float型には`f`/`F`サフィックス、Double型には`d`/`D`サフィックス（大文字小文字どちらも可） |
| `new Double(1.5)` / `new Integer(3)` | `Double`/`Int`はプリミティブ型 - そのまま`1.5`と書けばよい。Object/Numberスロットへのボクシングは自動。ラッパークラスは`JDouble`/`JInteger`/... |
| `"str" + 123` | ✓ 正しい - 自動文字列変換 |

### 継承とインターフェース

| 誤り | 正しい（Onion） |
|------|----------------|
| `class A : B`（この変更以前のOnion） | `class A extends B` - 親クラスは `extends` |
| `class A <: I`（この変更以前のOnion） | `class A conforms I` - インターフェースは `conforms` |
| `class A implements I`（Java） | `class A conforms I` |
| `class A extends B implements I`（Java） | `class A extends B conforms I` - 両方を組み合わせ |
| `class A conforms I, J` | ✓ 正しい - カンマ区切り |
| `new Counter() { public void add(int n) { } }`（Java） | `new Counter { var sum: Int = 0; def add(n: Int): void { sum += n } }` - インターフェースの実装やクラスの継承をその場で書く。本体は `def`、`override def`、`val`、`var` で、どれも公開。`this` は新しいオブジェクト。条件の中では括弧で囲む |
| `def conforms(..)` はキーワードだから書けない？ | ✓ 書ける - `conforms` は**ソフトキーワード**で、スーパータイプ位置でのみ特別扱いされる |

### レコード

| 誤り（Java風） | 正しい（Onion） |
|---------------|----------------|
| `record Point { int x; int y; }` | `record Point(x: Int, y: Int)` - コンストラクタ形式 |
| `data class Point(val x: Int, val y: Int)`（Kotlin風） | `record Point(x: Int, y: Int)` - コンポーネントリストに`val`/`var`は書かない |
| `case class Point(x: Int, y: Int)`（Scala風） | `record Point(x: Int, y: Int)` - 同じ考え方で、コンポーネントリストに`val`/`var`は書かない |
| `point.x` でレコードフィールド | `point.x()` - レコードフィールドはメソッド（括弧必要） |
| `point.copy(y=9)` は未サポート？ | ✓ 正しい - 名前付き部分コピー、`copy()`によるクローン、位置引数のコピーいずれも動作する |
| 補助的な型を別のトップレベルクラスにする（または Java の `static class Inner`） | `class Parser { public: record Result(n: Int); enum Mode { STRICT, LOOSE } }` - クラス・レコード・enum・インターフェースの本体の中で `class`/`record`/`interface`/`enum` を宣言できます（インターフェースの中では public です: `sealed interface Res { record Ok(v: Int) conforms Res }`）。ホストの中では `Result`、外では `Parser.Result`（JVM 上は `Parser$Result`）。常に static で、外側のインスタンスもホストの型パラメータも持ちません。`private:` セクション（または最初のセクションより前）の型は、最も外側の型の中でだけ名前を書けます（E0015） |
| メソッドを持つレコード？ | `record Fraction(num: Int, den: Int) { public: def plus(o: Fraction): Fraction = ...; static def of(...) ... }` - レコードは `{ access-section* }` 本体（インスタンス/静的/演算子メソッド、privateヘルパー）を持てる。メソッドからは生成されたアクセサが見える。ジェネリックなインターフェースを実装するジェネリックレコードでも動作する（`record Foo[T](v: T) conforms Bar[T]`） |
| `enum Planet(mass: Double) { MERCURY(3.3) }` | ✓ 正しい - データを持つenum。`mass()` アクセサ、`values()`/`valueOf()` が使える |
| ADT（直和型）のenum？ | `enum Shape { case Circle(radius: Double); case Square(side: Double); case Origin; public: def area(): Double = this match { case c: Circle => ...; case o: Origin => 0.0 } }` - `case` キーワードで宣言する各ケースがそれぞれのフィールドを持つ。sealedインターフェース＋ケースごとのrecordに脱糖され、`match` の網羅性チェック（E0042）が適用される。フィールドが無いケース（シングルトン）は `new Origin()` で作るゼロフィールドrecordになる。`case`-enumは `java.lang.Enum` ではなくsealed階層（`values()`/`ordinal()` は無い）。共有パラメータと `case` ケースの混在はエラー |
| ジェネリックなADT enum？ | `enum Opt[T] { case Some(value: T); case Nothing }` - 型パラメータは生成されるsealedインターフェースと各ケースのrecordに伝播する。型パターンはスクルーティニーの型引数を復元するので、`Opt[String]` から `Some` をマッチさせると `Some[String]` が束縛され、`s.value()` は `String` になる。*homogeneous*（データを持たない）enumは型パラメータを取れない（`java.lang.Enum`になるため） |
| `case Ping(id: Int) derive!(Json)` / `case Leaf { def f() ... }` / `case X(...) from re"..."` | `case` には本体も節も付けられない（ヒント付きの構文エラー）。そのケースは enum の外で record として宣言する: `record Ping(id: Int) [from re"..."] [derive!(Json)] conforms Msg { public: def ... }`（メソッドは `public:` の下）。ジェネリックな enum では型パラメータを両側に書く: `record Some[T](value: T) conforms Opt[T]`。sealed集合に加わるので `match` には引き続き列挙が必要（E0042） |
| レコードの成分を検査する（Javaのコンパクトコンストラクタ） | `record Interval(lo: Int, hi: Int) { public: def this { if lo > hi { throw ... } } }` - パラメータも`return`もない`def this`を1つ書ける。成分が格納される前に実行され、成分に代入すると格納される値が変わる。それ以外の`def this`はE0089 |
| `onion.Result`/`Option`/`Outcome`をケースでマッチ？ | `r match { case o: Result.Ok => o.value(); case e: Result.Err => e.error() }`（`Option.Some`/`Option.None`、`Outcome.Ok`/`Outcome.Bad`も同様） - sealedなインターフェースにネストしたレコード。型でマッチするか分解でき（`case Result.Ok(v) => v`、単に`case Ok(v) =>`や`case None =>`でもよい）、スクルーティニーの型引数で束縛され、全ケースをそろえれば網羅的 |
| レコードから手でパーサーを書く | `record R(...) from re"..."` - `R::parse(s): R?`（アンカー一致、非マッチ/変換失敗はnull）と `R::parseAll(text): List` を合成する |
| `null` ではなく失敗理由すべてが欲しい、あるいはレコード1つに複数の境界を名付けたい？ | `record R(...) { shape name = re"..." }` - `R::name(): onion.Shape[R]` を合成する。`.parse(s)` は `Outcome[R]`（値、またはそれが得られなかった全理由を `Defect` として保持する）を返し、可逆な場合は `.print(v)` で書き戻せる。`shape` 節はレコード1つに複数付けられる（正規表現以外に `shape name = json`/`config` という書式指定も可）。`from re"..."` と共存できる |
| `shape doc = json` のレコードにリストや入れ子のオブジェクトを持たせたい？ / LLM の構造化出力用の JSON Schema が欲しい？ | `record S(tags: List[String], owner: Action, acts: List[Action], note: String?) { shape doc = json }` - json か yaml か toml の shape （正規表現/config は読めず、句を名指しする E0061）は、自身もそのような shape を宣言したレコード `R`（その最初の json shape で読む）、`List[T]`、`Set[T]`、`Map[String, T]`、`T?`（キーの欠落または null）も読む。欠陥は `acts[2].owner` のようなパスを持つ。`S::doc().jsonSchema()` は JSON Schema のテキストを返し（閉じたオブジェクト、`required` は null 非許容の成分）、`hasJsonSchema()` が true になるのは json shape だけ |
| いくつかのうちの1つであるJSON（タグ付きunion）？ | `enum Event { shape doc = json; case Renamed(title: String); case Closed }` - `{"type":"Renamed","title":"..."}`。句は最初の`case`の前に書く。`json`だけ（それ以外はE0122）で、ジェネリックなenumや`case`のないenumには書けない。レコードのjson shapeの成分にもなる。`api.typescript()`はunion、`jsonSchema()`は`anyOf`を出す |
| レコードを手でシリアライズ（JSON/YAML） | `record R(...) derive!(Json, Yaml)` - 共通の `toMap`/`fromMap` を介して `R::fromJson`/`toJson`/`fromYaml`/`toYaml` をマクロ生成する。`r.toJson()` は `R::toJson(r)` を呼ぶ（`toYaml` と `toMap` も同じ）。成分はスカラー、enum、`java.time` の値、`BigDecimal`、`UUID` などとその `T?`（それ以外はE0062）、未知のマーカーはE0063。`from re"..."` と共存できる |
| 別スイートでレコードをテストする / `law` や `example` の節（廃止） | レコードのメソッドと並べて契約の述語を書く: `static def roundtrip(p: Pt): Boolean ensures result = Pt::parse(Pt::format(p)) == p` - ビルド時に実行される。パラメータがあれば標本の値で試し、なければ1つの主張として調べる。偽ならE0113（反例付き）。ブロックの本体は`return`か最後の式で終える |

### ラムダと関数

| 誤り | 正しい（Onion） |
|-----|----------------|
| `x -> x * 2` | ✓ 正しい（期待される関数型がある場合: `val h: Int -> Int = x -> x * 2`、呼び出しの引数など）。無ければ型なし引数はE0052。式本体も使える |
| `(x) -> expr` | ✓ 正しい - 引数の型は期待される関数型から推論される |
| `lambda x: x * 2`（Python風） | `(x) -> x * 2` - `lambda`キーワードはなく、アロー式ラムダを使う |
| `def f(): Int { 5 + 10 }` は `return` がないとエラー？ | ✓ 正しい - メソッド本体の最後の式が値になる（`if`/`else`、`match`、`try` の中も同じ）。途中で返すには `return`。値がないまま終わるパスは E0067 |
| `func(arg)` でラムダ呼び出し | ✓ 正しい - 関数値は直接呼び出せる |
| `Runnable`/`Comparator`としてのラムダ | ✓ 正しい - JavaのSAM（関数型インターフェース）への変換が効く |
| `Int -> Int` | ✓ 正しい - 単一引数の関数型 |
| `(Int, Int) -> Int` | ✓ 正しい - 複数引数の関数型 |
| `f as (Int -> Int)` | ✓ 正しい - 関数型は括弧で囲める |
| `pairs.map { (a, b) -> a + b }` は書けない？ | ✓ 正しい - `(a, b)` は**1つ**の値（レコード、`Pair`、`Map.Entry`、リスト、配列）を分解する。`_` は使わない部分。`fold(0) { acc, (a, b) -> ... }` も可。マップ自身のメソッドのように値を2つ渡すものには `{ k, v -> ... }`。取り違えるとヒント付きの E0101 |
| `list.map { x => x * 2 }` | `list.map { x -> x * 2 }` - トレイリングラムダの矢印も`->`。`=>`は言語には存在しない（関数型、`(x) -> e`、`{ x -> e }`のすべてで矢印は`->`の一種類だけ） |
| `Future::async(() -> { return compute(); })` | `Future::async { compute() }` - トレイリングラムダは static 呼び出しにも直接付けられる（間に空の`()`は不要）。引数なしなら矢印も不要（`{ -> 本体 }`も可）で、ブロック最後の式が値になる。条件位置（`if c {`・`while c {`・`foreach x in xs {`・`match v {`・`for`ヘッダ）では裸の`{`は従来どおり文ブロックなので、そこでラムダを渡すなら呼び出しを括弧で囲む（`if (f { 1 }) == 1 {`） |
| `stream().map().collect()` | `list.map { ... }.filter { ... }` - List/Iterable/配列に組み込みのextensionパイプラインがある |

### メソッド呼び出し

| 誤り | 正しい（Onion） |
|-----|----------------|
| `obj.method()` を常に | `obj.method` - 引数なしメソッドは括弧省略可 |
| `str.equals(other)` | `str == other` - 文字列に`==`が使える（値等価） |
| `str1 == str2` で参照チェック | `str1 === str2` - 参照には`===` |

### 例外

| 誤り（Java風） | 正しい（Onion） |
|---------------|----------------|
| `throw new Exception();` | `throw new Exception("msg")` - 同じ構文 |
| `try { } catch { } finally { }` | ✓ 正しい - finallyサポートあり |
| `using r = expr { }` | `try (val r = expr) { }` - try-with-resources。複数のリソースは`;`で区切り、逆順にクローズされる |
| `with expr as r { }`（Python風） | `try (val r = expr) { }` - 上と同じtry-with-resources |
| `catch (Type e)` | `catch e: Type` - 括弧なし、コロンの後に型 |

### ツール、capability、と効果 (v0.10)

| 誤り | 正しい（Onion） |
|-----|----------------|
| 裸の`readText(p)` / `get(url)` / `now()` / `exit(1)` | **もう解決しない** — デフォルトの静的インポートが純粋なクラスに限定された。`Files::readText`のように修飾するか、明示的にインポートする: `import { onion.Files::*; java.lang.System::exit }`。裸の`println`だけは引き続き使用可能（`onion.IO`が唯一の例外） |
| 手書きの引数解析を行うCLI関数 | `tool name(args) [: T] [requires { caps }] { body }` — トップレベルのtool宣言。トップレベルでtoolを宣言し（`main`を持たない）スクリプトはCLIそのものになる: `--help`、`--contract`（機械可読なJSON）、`--plan`（バインドされた効果を表示するだけで何も実行しないドライラン）はすべて宣言から自動導出される。プロジェクトではtoolだけのソースが `onion run` のエントリーポイントになる（`onion run -- --plan ...`） |
| スクリプトにMavenライブラリを渡すための `-classpath` | スクリプト先頭のコメントブロック（コードより前）に `//> using dep "g:a:v"`（必要なら `//> using repository "url"` も）を書く — プロジェクトの `[dependencies]` と同じく解決され、ディレクティブの組ごとにキャッシュされる。バージョンは厳密指定のみ。ロックファイルはない（推移的依存を再現可能にするにはプロジェクトを使う） |
| tool内の未宣言の副作用 | 呼び出し箇所でE0077 — 本体の効果は推移的に推論され、`requires { read(src), write(dst), console, unknown }`と照合される。過剰申告はE0078、不正なcapabilityはE0079。リストにないJava呼び出しは`unknown`として明示的に許可する必要がある |
| コメントを保持したい場合の`shape doc = json` | `shape doc = config` — コメント付きの`key = value`形式ファイル向けのLOSSLESSなshape。`parseLossless`は`Residue`（コメント、空白、キー順序、未知キー、値の表記）を保持し、`r.edit { v -> v.copy(port = 9090) }.render()`は該当する値のスロットだけを書き換える |
| その場しのぎのカスタムフォーマット実装 | `class MyShape conforms Shape[T]` — ユーザー定義のshapeはコンビネータとOutcome/Defectを無償で得られる。ビルドが`parse(print(v)) == v`を標本の値で確かめ、元に戻らない値があればE0114（書ける値の範囲は`printable`をオーバーライドして示す） |
| ループやメソッドが正しいことを祈る | `def root(n: Int): Int requires n >= 0 ensures result * result <= n { ... while c invariant r * r <= n { ... } }` - すべての入力について証明される。クラスの `@Verified` は仕様の抜けを拒む（メソッドの `@Loose` は許す） |
| recordの中でしかチェックできない主張 | トップレベルに`def addsUp(): Boolean ensures result = f(2) == 4` — レコードの中と同じくビルド時に実行される契約の述語。偽ならE0113 |
| 未知の`--effects` | `onionc --effects` / `onion --effects file.on`は各メソッドの推論された効果集合を表示する（`read write net exec env clock rand console unknown`。空なら`pure`） |

### その他

| 誤り | 正しい（Onion） |
|-----|----------------|
| `null`チェックに`== null` | ✓ 正しい - 期待通りに動作 |
| `null`かもしれない`a`（`T?`、`m[key]`、Javaの戻り値）に対する`a == b` | ✓ 正しい - null安全な値等価（`java.util.Objects.equals`）：両方nullなら等しい、片方だけnullなら等しくない、それ以外は`equals()`。事前のnullチェックは不要 |
| `&&`, `\|\|` 演算子 | ✓ 正しい - Javaと同じ |
| `!condition` | ✓ 正しい - Javaと同じ |
| `a ? b : c` 三項演算子 | 非サポート - `if/else`式を使用 |
| `a ?? b`（JS風のnull合体演算子） | `a ?: b` - 代わりにElvis演算子を使う |
| `typeof x`（JS/Python風） | `x is Type` - 型チェックには`is`演算子を使う |
| `operator fun plus`（Kotlin風） | `def plus(o: T): T` - 左オペランドの`+ - * / %`はそれぞれplus/minus/times/div/remにマップされる |
| 文字列テンプレート `$var` や `${expr}` | `"text #{expr}"` - `#{}` 構文を使用 |
| `self.x`（Python/Swift/Rust） | `this.x` - `self` は廃止（E0117）。`onion migrate` が書き換える |
| 予約語を識別子に | `` `class` `` - バッククォートでキーワードをエスケープ。宣言が続かない `type`、`record`、`instance`、`forward` と、`.`、`::`、`def` の後（`p.or(q)`）では不要 |
| `println("Hi")` | ✓ 正しい - トップレベル関数、または`IO::println` |
| `Pattern.compile("\\d+")` | `re"\d+"` - 生の正規表現リテラル（二重エスケープ不要） |
| `new File(p).read...` | `file"path".text()` / `.lines()` / `.csv()` / `.json()` - リソースリテラル（動的には`file(p)`） |
| `x not in xs`（Python） | `x in xs`、`x !in xs` - `contains` と同じ意味。Mapではキーを調べ、範囲や文字列にも使えます |
| `x.let { f(it) }`（Kotlin風） | `x \|> f` - パイプラインが`x`を`f`の第一引数として渡す。`x \|> { v -> v + 1 }` はラムダを`x`で呼ぶ。`T?` には `x?.let(f)` や `x?.let { v -> ... }` を使う（値があるときだけ呼ぶ） |
| `when (s) { matches(...) }` | `case re"(\d+)" (n) =>` - 正規表現のmatchパターン。コンパイル時にチェックされる |
| main内での手動`args`解析 | `def main(name: String, n: Int = 1)` - シグネチャからauto-CLIがフラグ/usageを導出する。`files: List[String]` は残りの引数を、`tags: List[String] = []` は繰り返し指定できるフラグを受け取る（`tool` も同じ） |

## 既知の制限

- コンパイラは、変異ファザー・クラッシュ再現コーパス・コード生成正当性テストによって「クラッシュしない／誤コンパイルしない」基準を維持しています。もしクラッシュや誤コンパイルに遭遇したら、最小の再現例を報告してください（`run/` の例は動作確認済み）
- ジェネリクスは型消去ベース（具象化された型情報なし。型引数は不変。ただし `Option`、`Result`、`Outcome`、`Future`、`Pair` と関数型は、取り出す値の派生関係に従う）；型パラメータの null 性はコンパイル時に追跡される（裸の `[T]` は nullable、`[T extends B]` は非 null、Java の型変数は platform）
- 診断機能は改善中；一部のエラーは理想よりパイプラインの後半で報告される場合があります
- 末尾呼び出し最適化は直接の自己再帰と相互自己再帰をカバー（一般的な継続渡しスタイルは非対応）
- 型推論は1つの呼び出しの中で完結する（大域的な単一化は行わない）。呼び出しの引数がまとめて型引数を決め、ラムダはほかの引数を待つ。後の文で型を決めたい場合は、対象に型注釈を付ける

## 実行のエントリーポイント

`onion` コマンドを使用する場合、エントリーポイントは以下の順で決定されます：
1. 明示的なクラス定義があり、そのクラスがmainメソッドを持つ場合はそのmainメソッド
2. 最上位のクラスのmainメソッド
3. それ以外の場合、最上位の最初の文
