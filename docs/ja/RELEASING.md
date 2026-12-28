# Onion のリリース

リリースのバージョンは、作業ツリーがクリーンな状態で HEAD を指す Git タグから取得します。

## リリースチェックリスト

1. **`main` が両ロケールで green であることを確認する。**
   ```bash
   ./build.on test --language en
   ./build.on test --language ja
   ```
   診断メッセージが異なるため、両言語で全件を実行します。

2. **次のバージョンを決める。**
   Onion は [Semantic Versioning](https://semver.org/) に従い、必要に応じてマイルストーンやRCプレリリースを行います。
   - パッチリリース: `v0.2.1`
   - マイナーリリース: `v0.3.0`
   - マイルストーン: `v0.3.0-M1`
   - リリース候補: `v0.3.0-RC1`

3. **`CHANGELOG.md` を更新する。**
   各 PR は変更内容を `changelog.d/` のフラグメント（PR ごとの小さなファイル）に書きます（同ディレクトリの README を参照）。
   タグが存在した後（手順 4）に、それらを新しいバージョンの下に集め、その変更を PR として出します。

   ```bash
   ./scripts/changelog/changelog.on cut 0.2.0
   ```

   リリースページの本文は、リポジトリから作られます。手で貼る必要はありません。リリースの前に、
   特に伝えたいことを `docs/releases/0.2.0.md` に書き、通常の PR で入れます。ページには、この
   ファイル、変更履歴の項目、PR の一覧が順に載ります。ファイルがなければ、変更履歴の項目から
   始まります。本文は `./scripts/changelog/changelog.on notes 0.2.0` で確かめられます。

   公開済みのページを直すときは、`main` のファイルを変えてから、ページを書き直します。

   ```bash
   gh workflow run release-notes.yml -f version=v0.2.0 --ref main
   ```

   GitHub は、長い Markdown をただの文字として表示します。`CHANGELOG.md` が 200 KB を
   超えたとコマンドが知らせたら、古い版を `changelog/` のファイルに移します。

4. **リリースを開始する。**

   推奨: リリースワークフローの `workflow_dispatch` イベントを起動し、タグは
   ワークフロー自身に作らせる。クライアントから `v*` タグをプッシュすると、
   リポジトリのタグ保護によって HTTP 403 で拒否され、これが何ヶ月もリリースを
   止めていた原因でした（issue #334）。そのためクライアント側のプッシュに頼らず、
   ワークフロー自身が Actions トークンでタグを作成します:

   ```bash
   gh workflow run release.yml -f version=v0.2.0 --ref main
   gh run watch "$(gh run list --workflow=release.yml --limit 1 --json databaseId --jq '.[0].databaseId')"
   ```

   `gh` CLI が無い場合（GitHub API/MCP ツールしか無いセッションなど）は、同じ
   `workflow_dispatch` イベントを `POST
   /repos/{owner}/{repo}/actions/workflows/release.yml/dispatches` に
   `{"ref": "main", "inputs": {"version": "v0.2.0"}}` を渡して呼び出せます。
   GitHub MCP サーバでは通常 `workflow_id: "release.yml"`、`ref: "main"`、
   `inputs: {version: "v0.2.0"}` を取る「ワークフロー実行」アクションとして
   公開されています。

   `v*` refをプッシュできる権限を持つ認証情報であれば、タグをプッシュする方法も
   引き続き使えます:

   ```bash
   git checkout main
   git pull
   git tag -a v0.2.0 -m "Release v0.2.0"
   git push origin v0.2.0
   ```

   タグが存在する前に `## [X.Y.Z]` の CHANGELOG 見出しをコミットしては
   **いけません**。リリースが失敗した場合に見出しを元に戻す必要が生じ、これは
   まさに #334 が説明しているリリース・差し戻しループです。まずリリースを
   確定させてから、見出しを確定してください。

5. **CI に残りの作業を任せる。**
   [release workflow](https://github.com/onion-lang/onion/blob/main/.github/workflows/release.yml) は以下を実行します。
   - テストスイートの実行
   - fat jar（`./build.on assembly`）と配布用ZIP（`./build.on dist`）のビルド
   - タグがチェックアウトしたコミットを指していることの確認
   - fat jarの動作確認
   - SHA-256チェックサムの生成
   - 成果物付きGitHubリリースの作成と、ノートの書き込み（手順 3）
   - その後、別のジョブで `org.onion-lang:onion` と `org.onion-lang:onion-llm` を
     Maven Central に公開（[Maven Central への公開](#publishing-to-maven-central)を参照。
     シークレットが揃うまでは notice を残すだけ）

6. **リリースを確認する。**
   - GitHubリリースページを確認
   - `onion-<version>.jar` をダウンロードして確認:
     ```bash
     java -cp onion-<version>.jar onion.tools.ScriptRunner run/Hello.on
     ```

## ローカルでの成果物確認

リリースを作成せずに同じ成果物をローカルでビルドするには:

```bash
./build.on release
```

- `target/standalone/onion-assembly.jar`
- `target/standalone/onion-dist.zip`

## ステージ 0 のシード

ビルドは `src/main/onion` と `src/main/onion-late` を、リポジトリに含まれるコンパイラ
`bootstrap/seed/onion-seed.jar` でコンパイルします（[ブートストラップの説明（英語）](../design/self-hosting-bootstrap.md)）。
リリースではシードを変更しません。

- シードにない機能がビルド対象のソースで必要になったら、通常の PR で `./build.on update-seed` を
  実行して更新します。同じ PR で回避策も取り除きます。
- それ以外では急ぎません。ソースをコンパイルできる限り、古いシードも使えます。

## Maven Central への公開 {#publishing-to-maven-central}

リリースのたびに、2つのアーティファクトを Maven Central にも公開します:

| アーティファクト | 内容 |
|---|---|
| `org.onion-lang:onion` | コンパイラ、ランタイムライブラリ、ツールを含むライブラリ jar。POM に ASM、JLine、LSP4J、tomlj、Ivy などの依存関係を記載 |
| `org.onion-lang:onion-llm` | [LLM バッテリー](batteries/llm.md)。`com.anthropic:anthropic-java` に依存し、`org.onion-lang:onion` には `provided` で依存する |

どちらにも `-sources.jar`、`-javadoc.jar`、`.asc` 署名、`.md5`/`.sha1` チェックサムが
付きます。`org.onion-lang` なのは Maven の groupId だけで、パッケージ名は `onion.*` の
ままです。

### 仕組み

`publish-central` はタグのソースから両モジュールをビルドします。
`./project/release.on upload vX.Y.Z` はタグと HEAD の一致を検査し、
作業ツリーに変更がある場合や SNAPSHOT 版の場合は停止します。
GPG で各ファイルに署名し、署名を検証してから、`onionjar` でまとめた
`target/standalone/central-bundle.zip` を [Central Portal API](https://central.sonatype.org/publish/publish-portal-api/) に送信します。

既定は `USER_MANAGED` です。検証が終わったら [Central Portal](https://central.sonatype.com/publishing/deployments)
で **Publish** または **Drop** を選びます。公開後は差し替えられません。
リポジトリ変数 `CENTRAL_AUTO_RELEASE` が `true` のときだけ自動公開します。
4 つのシークレットがすべて未設定なら公開をスキップし、一部だけ設定されている場合は失敗します。

### 初回だけの準備

1. **Central Portal にサインインする。** <https://central.sonatype.com> を開き、GitHub
   で `kmizu` としてサインインします。新しいアカウントは不要です。（以前の Scala
   リリースで使った旧 OSSRH/Sonatype アカウントがあれば、そちらを使っても構いません。）
2. **ネームスペースを追加する。** Publishing → Namespaces → **Add Namespace** で
   `org.onion-lang` を追加します。
3. **DNS で検証する。** Portal がネームスペースの検証キーを表示します。
   `onion-lang.org`（apex、`@`）にその値の TXT レコードを追加し、
   `dig +short TXT onion-lang.org` に現れるのを待ってから **Verify Namespace** を
   押します。検証が済んだらレコードは削除して構いません。
4. **ユーザートークンを生成する。** アカウントメニュー → View Account →
   **Generate User Token**。一度だけ表示されるユーザー名とパスワードが
   `CENTRAL_USERNAME` と `CENTRAL_PASSWORD` です（ログイン情報ではありません）。
5. **GPG 鍵を用意する。** 個人の鍵で構いません。プロジェクト専用の鍵は任意です。
   作る場合は `gpg --full-generate-key`（ed25519 か RSA 4096）で作り、
   `gpg --list-secret-keys --keyid-format long` で ID を確認します。Central が署名の
   検証に使う公開鍵を公開します:
   ```bash
   gpg --keyserver hkps://keys.openpgp.org --send-keys <KEYID>
   # keys.openpgp.org から確認リンクのメールが届くので、確認して鍵のユーザー ID を載せる
   ```
   CI 用に秘密鍵を base64（1行）でエクスポートします:
   ```bash
   gpg --armor --export-secret-keys <KEYID> | base64 | tr -d '\n' > PGP_SECRET.txt
   ```
6. **4つのリポジトリシークレットを追加する**（Settings → Secrets and variables →
   Actions）。`gh` なら値を1つずつ尋ねられます:
   ```bash
   gh secret set CENTRAL_USERNAME --repo onion-lang/onion
   gh secret set CENTRAL_PASSWORD --repo onion-lang/onion
   gh secret set PGP_SECRET --repo onion-lang/onion < PGP_SECRET.txt
   gh secret set PGP_PASSPHRASE --repo onion-lang/onion
   rm PGP_SECRET.txt
   ```
7. **最初のリリースを実行する。** いつもどおり（上の手順4）、タグ `vX.Y.Z` を push
   します。クライアントからのタグ push が HTTP 403 で拒否される環境では、
   `gh workflow run release.yml -f version=vX.Y.Z --ref main` でワークフローを
   起動します。`publish-central` が成功したら
   <https://central.sonatype.com/publishing/deployments> を開き、デプロイメントに
   `onion` と `onion-llm`（jar、sources、javadoc、pom、それぞれ署名付き）があることを
   確認して **Publish** を押します。ファイルは30分ほどで `repo1.maven.org` に届きます。
   search.maven.org にはもう少しかかります。

### ローカルでのドライラン

`./build.on maven` で署名前の成果物を確認できます。署名も確認する場合は
リリースタグをチェックアウトし、GPG 鍵と `PGP_PASSPHRASE` を設定して
`./project/release.on bundle vX.Y.Z` を実行します。出力先は
`target/standalone/central-bundle.zip` です。アップロードは行いません。

### アーティファクトへの依存

`org.onion-lang:onion` には `_3` サフィックスがありません。`%%` ではなく `%` を
使います。Java や Scala から `onion-llm` を使うプログラムは `onion` も宣言します。
バッテリーはそれを `provided` で持っているからです。

```scala
// sbt
libraryDependencies ++= Seq(
  "org.onion-lang" % "onion"     % "<version>",
  "org.onion-lang" % "onion-llm" % "<version>"
)
```

```kotlin
// Gradle (Kotlin DSL)
dependencies {
    implementation("org.onion-lang:onion:<version>")
    implementation("org.onion-lang:onion-llm:<version>")
}
```

```xml
<!-- Maven -->
<dependency>
  <groupId>org.onion-lang</groupId>
  <artifactId>onion</artifactId>
  <version>X.Y.Z</version>
</dependency>
<dependency>
  <groupId>org.onion-lang</groupId>
  <artifactId>onion-llm</artifactId>
  <version>X.Y.Z</version>
</dependency>
```

Onion のスクリプトやプロジェクトはもともと Onion の上で動くので、バッテリーだけを
指定します:

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
```

```toml
# onion.toml
[dependencies]
"org.onion-lang:onion-llm" = "<version>"
```

## VS Code拡張の公開

安定版のリリースのたびに、`publish-extension.yml` が動きます。公開済みのZIPから
`editors/onion-lang.vsix` を取り出し、2つのストアに公開します。

| ストア | エディタ | 認証 |
|---|---|---|
| [Visual Studio Marketplace](https://marketplace.visualstudio.com/manage) | VS Code | Trusted Publishing（トークン不要） |
| [Open VSX](https://open-vsx.org) | VSCodium、Cursor、Windsurf | シークレット `OVSX_PAT` |

同じ版がすでにあるストアには、何もしません。変更を公開するときは、
`vscode-onion/package.json` の `version` を上げてください。

### 最初に一度だけ行う設定

1. Marketplace: 発行者 `onion-lang` を作ります。**Trusted Publishing** で、所有者を `onion-lang`、
   リポジトリを `onion`、ワークフローを `publish-extension.yml` とするポリシーを作ります。
2. Open VSX: [公式の手順](https://github.com/eclipse/openvsx/wiki/Publishing-Extensions)の1から3を
   行い、トークンをリポジトリのシークレット `OVSX_PAT` に保存します。名前空間 `onion-lang` は
   [専用の画面](https://open-vsx.org/user-settings/namespaces)で作ります。公開専用のトークンでは作れません。

手で公開するときは、リリースのタグからワークフローを動かします。

```bash
gh workflow run publish-extension.yml --ref v0.171.0
```

## ホットフィックスリリース

既にリリースされているバージョンに対するホットフィックスは、リリースタグからブランチを作成し、修正を適用してから新しいパッチタグ（例: `v0.2.1`）をプッシュします。
