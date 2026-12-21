# ソースからビルド

Onionコンパイラをソースからビルドする完全ガイドです。

## 前提条件

### 必要なソフトウェア

1. **Java Development Kit (JDK) 17 以降**

   バージョン確認:
   ```bash
   java -version
   javac -version
   ```

   インストール:
   - **macOS**: `brew install openjdk@17`
   - **Ubuntu/Debian**: `sudo apt install openjdk-17-jdk`
   - **Windows**: [Adoptium](https://adoptium.net/) からダウンロード

2. **SBT（Scala Build Tool）**

   バージョン確認:
   ```bash
   sbt version
   ```

   インストール:
   - **macOS**: `brew install sbt`
   - **Ubuntu/Debian**: [公式ガイド](https://www.scala-sbt.org/download.html) に従う
   - **Windows**: MSIインストーラをダウンロード

3. **Git**

   ```bash
   git --version
   ```

## リポジトリのクローン

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

## ビルド

### 基本的なコンパイル

プロジェクト全体をコンパイルします。

```bash
sbt package
```

1. シード（`bootstrap/seed/onion-seed.jar`）が `src/main/onion` をコンパイルします。
2. JavaCC が生成するパーサーと Java ランタイムをビルドします。
3. シードがこれらのクラスを参照して `src/main/onion-late` をコンパイルします。
4. 新しいコンパイラが `src/main/onion` を再コンパイルします。

`sbt compile` だけでは後半のソースを検証できません。
両方のツリーを再コンパイルし、出力がバイト単位で一致することを確認するには
`sbt 'testOnly *BootstrapFixpointSpec'` を実行してください。

### クリーンビルド

生成されたファイルをすべて削除してから再ビルドします。

```bash
sbt clean package
```

### インクリメンタルコンパイル

早い段階の Onion ソースとシードに変更がなければ、sbt はステージ 0 の結果を再利用します。

```bash
# ファイルを編集
vim src/main/onion-late/onion/compiler/Typing.on

# 高速な再コンパイル
sbt package
```

## テスト

### すべてのテストを実行

```bash
sbt testFull
```

### 特定のテストスイートを実行

```bash
sbt 'testOnly *HelloWorldSpec'
sbt 'testOnly *FactorialSpec'
```

### パターンに一致するテストを実行

```bash
sbt 'testOnly *String*'
```

## ディストリビューションの作成

### スタンドアロンJAR

すべての依存関係を含むfat JARを作成します。

```bash
sbt assembly
```

出力: `target/out/jvm/scala-3.3.7/onion/onion-<version>.jar`

`java -jar` は `onionc` としてソースをコンパイルします。
スクリプトを実行するには `onion.tools.OnionCli` を指定します。

```bash
jar=$(ls -t target/out/jvm/scala-*/onion/onion-[0-9]*.jar | head -n 1)
java -jar "$jar" run/Hello.on
java -cp "$jar" onion.tools.OnionCli run/Hello.on
```

### ディストリビューションパッケージ

完全なZIPディストリビューションを作成します。

```bash
sbt dist
```

出力: `target/out/jvm/scala-3.3.7/onion/onion-dist-<version>.zip`

内容:
```
onion-dist/
├── onion.jar          # メインコンパイラJAR
├── lib/               # 依存関係
│   ├── asm-9.8.jar
│   ├── jline-3.25.1.jar
│   └── ...
├── bin/               # 実行ファイル
│   ├── onionc
│   ├── onion
│   └── onion-repl
├── run/               # サンプルプログラム
│   ├── Hello.on
│   ├── Array.on
│   └── ...
└── README.md
```

展開して使う:
```bash
archive=$(ls -t target/out/jvm/scala-*/onion/onion-dist-*.zip | head -n 1)
unzip "$archive" -d onion-dist
cd onion-dist
export PATH=$PATH:$PWD/bin
onionc run/Hello.on
```

## 開発ビルド

### 継続的コンパイル

変更を検知して自動的に再コンパイルします。

```bash
sbt ~package
```

### SBTから実行

JARを作成せずに実行します。

```bash
sbt 'run Hello.on'
```

スクリプトランナーを実行:

```bash
sbt 'runScript run/Hello.on'
```

推奨REPLを実行:

```bash
sbt repl
```

readiness ベンチマークスイートを実行します:

```bash
sbt benchmark
```

デフォルトスイートは、次の6つの明示的なプロトコルを報告します:

- `run/Hello.on`、`run/TodoManager.on`、`run/StatsApp.on` に対する
  steady-state fresh compiler 計測
- 子 JVM の起動と終了を含む process-cold の
  `onion run/Hello.on` 計測
- 1つの永続的かつ状態が増加する Onion REPL セッションへの連続入力
- `benchmarks/fixtures/automation-project/` にある決定的な20ファイル
  automation fixture の一括コンパイル

process-cold のデフォルト warmup は3回、その他は8回です。全プロトコルを
25回計測し、1 iteration の timeout は30秒です。`--warmups N` は各
scenario のデフォルトを上書きします。schema-v3 JSON は有効な設定を
scenario ごとに保存するため、異なる lifecycle を同一条件の計測として
扱いません。また、生のナノ秒計測値、中央値、p95、取得可能なフェーズ別
時間、ソース規模、JVM/OS メタデータ、割り当てメモリ、型付けされた
絶対性能 policy 判定も保持します。

最初の実用化マイルストーンでは、次の上限値を境界値を含めて適用します:

| プロトコル | 中央値 | p95 |
|---|---:|---:|
| 新規プロセスでの `onion Hello.on` | 1.5 s | 2.5 s |
| `Hello.on` の steady-state compile | 150 ms | 300 ms |
| `StatsApp.on` の steady-state compile | 750 ms | 1.2 s |
| 2回目以降の REPL snippet | 100 ms | 250 ms |
| 20ファイル・約2,000行のプロジェクト | 2.0 s | 3.0 s |

絶対性能 policy は、取得した環境が reference lane（Ubuntu 24.04
x86-64、Eclipse Adoptium Temurin JDK 21、割り当て processor 2個、
割り当てメモリ 4 GiB、最大 heap 2 GiB、G1）と完全に一致する場合だけ
強制されます。この lane で上限を超えると benchmark task は失敗します。
それ以外の環境では各判定は `not-applicable`、全体 status は
`informational` です。この計測は profile には利用できますが、
release evidence にはなりません。

機械可読レポートは `target/readiness/benchmark-v3.json` に書き出されます。
プロトコルだけを短時間で確認するには次を実行します:

```bash
sbt 'benchmark --warmups 0 --iterations 1'
```

`sbt bench` は互換エイリアスとして残り、同じオプションを受け付けます。

コンパイルプロファイルを出力:

```bash
sbt 'runMain onion.tools.CompilerFrontend --profile-compile run/Hello.on'
```

### 対話型SBT

SBTシェルを起動:

```bash
sbt
```

その後、コマンドを実行:
```
> package
> test
> run Hello.on
> ~package
> exit
```

## パーサー開発

### 文法の修正

1. JavaCC 文法と手書きパーサーを編集します。
   ```bash
   vim grammar/JJOnionParser.jj src/main/onion-late/onion/compiler/parser/OnionFastParser.on
   ```

2. パーサーを再生成:
   ```bash
   sbt clean package
   ```

パーサーは以下の場合に自動的に再生成されます。
- 文法ファイルが生成済みパーサーより新しい場合
- `sbt clean` を実行した場合

### パーサーの場所

生成されたパーサー:
```
target/out/jvm/scala-3.3.7/onion/src_managed/main/java/onion/compiler/parser/
├── JJOnionParser.java
├── Token.java
├── TokenManager.java
└── ...
```

## IDE設定

### IntelliJ IDEA

1. Scalaプラグインをインストール
2. プロジェクトを開く: `File > Open > build.sbt を選択`
3. インデックス作成が完了するまで待つ
4. ビルド: `Build > Build Project`

実行設定:
- メインクラス: `onion.tools.CompilerFrontend`
- プログラム引数: `path/to/source.on`
- 作業ディレクトリ: `$PROJECT_DIR$`

### Visual Studio Code

1. Metals拡張機能をインストール
2. プロジェクトフォルダを開く
3. インポートが完了するまで待つ
4. コマンドパレットからビルド: `Metals: Compile workspace`

## トラブルシューティング

### パーサー生成に失敗する

```bash
# クリーンして再ビルド
sbt clean
rm -rf target
sbt package
```

### メモリ不足

`.jvmopts` はすでにプロジェクト既定を `-Xmx10g` に設定しています。それでも
`OutOfMemoryError`（多くは `compile` ではなくフルテストスイート実行時）が起きる場合は、
さらに引き上げてください。`SBT_OPTS` を 10g 未満に設定しないでください——`.jvmopts` を
上書きしてしまい、かえって悪化します:

```bash
export SBT_OPTS="-Xmx12G"
sbt test
```

### 依存関係の問題

Ivyキャッシュをクリア:
```bash
rm -rf ~/.ivy2/cache
sbt update
sbt compile
```

### コンパイルエラー

ScalaとJavaのバージョンを確認:
```bash
sbt scalaVersion
java -version
```

要件を満たしていることを確認:
- Scala 3.3.7（テスト用）
- Java 17+

## ビルド設定

### build.sbt

主な設定:

```scala
// バージョンは sbt-dynver によって git タグから導出される
scalaVersion := "3.3.7"
autoScalaLibrary := false
name := "onion"
organization := "org.onion-lang"   // Maven の groupId。パッケージ名は onion.* のまま

// 依存関係
libraryDependencies ++= Seq(
  "org.ow2.asm" % "asm" % "9.8",
  "net.java.dev.javacc" % "javacc" % "5.0",
  "org.scala-lang" % "scala3-library_3" % scalaVersion.value % Test,
  "org.scalatest" %% "scalatest" % "3.2.19" % Test
)

// メインクラス
mainClass := Some("onion.tools.CompilerFrontend")
```

### コンパイラオプション

テスト用の Scala コンパイラオプション:
```scala
scalacOptions ++= Seq(
  "-encoding", "utf8",
  "-unchecked",
  "-deprecation",
  "-feature"
)
```

Javaコンパイラオプション:
```scala
javacOptions ++= Seq(
  "-source", "17",
  "-Xlint:unchecked"
)
```

## パフォーマンスのヒント

### より速いビルド

1. インクリメンタルコンパイルを活用（デフォルト）
2. 必要な場合以外は clean を避ける
3. JVMメモリを増やす
4. 複数のコマンドはSBTシェル内で実行

### 並列コンパイル

SBTはデフォルトで並列コンパイルを行います。スレッド数を調整する場合:

```scala
Global / concurrentRestrictions := Seq(
  Tags.limitAll(4)
)
```

## プラットフォーム固有の注意

### macOS

`JAVA_HOME` の設定が必要な場合があります。
```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
```

### Linux

十分なメモリがあることを確認:
```bash
free -h
# 必要に応じてスワップを増やす
```

### Windows

PowerShellまたはGit Bashを使用します。パスはバックスラッシュを使います。
```powershell
sbt assembly
$jar = Get-ChildItem target/out/jvm/scala-*/onion/onion-[0-9]*.jar |
    Sort-Object LastWriteTime -Descending | Select-Object -First 1
java -jar $jar.FullName run/Hello.on
java -cp $jar.FullName onion.tools.OnionCli run/Hello.on
```

## 次のステップ

- [開発ガイド](development.md) - Onionへの貢献
- [コンパイラアーキテクチャ](../../reference/compiler-architecture.md) - 内部構造
- [テストの実行](development.md#testing-strategy) - テストガイド
