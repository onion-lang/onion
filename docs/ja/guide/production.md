# 本番運用

Onion で書いたサービスは一つの jar になり、動かすには Java だけあれば足ります。この頁では、それをコンテナに
入れ、設定、ログ、メトリクス、安全な停止までを整えます。

## サービス

以下では、次の `src/main.on` を使います。

<!-- onion-example: compile -->
```onion
import {
  onion.Db
  onion.Server
}

def main(port: Int = 8080, metricsPort: Int = 9100): void {
  val db = Db::pool(Config::getEnv("DB_URL", "jdbc:h2:mem:app"), Config::getEnv("DB_USER", ""),
    Config::getEnv("DB_PASSWORD", ""))

  val server = Server::start(port)
  server.accessLog()
  server.onStop { db.close() }
  server.get("/health") { req -> Server::text("ok") }
  server.get("/ready") { req ->
    db.queryValue("select 1")
    Server::text("ok")
  }

  Server::start(metricsPort).get("/metrics") { req -> Server::text(server.metrics()) }
  Log::info("listening", ["port": server.port()])
  server.await()
}
```

`Server::start(port)` は、すべてのアドレスで待ち受けます。コンテナではこれが必要です。
`Server::start("localhost", port)` には、同じマシンからしか届きません。

## パッケージにする

```console
$ onion package
Packaged /home/me/svc/target/svc-0.1.0.jar
$ java -jar target/svc-0.1.0.jar --port 8080
```

jar には、自分のクラス、ライブラリ、Onion のランタイムが入ります。`web/` のページなど、`src/` の外の
ファイルは入りません。jar の隣に置いて配ってください。

## 設定

| 種類 | 置き場所 |
|---|---|
| ポートなど、起動する人が選ぶもの | `main` の引数。型と既定値があり、`--help` にも出ます |
| アドレスなど、環境ごとに違うもの | 環境変数: `Config::getEnv("DB_URL", "...")` |
| 秘密の値 | 使える既定値を持たない環境変数。ソース、jar、フラグには書きません |
| まとまった多くの設定 | ファイル。レコードに読み込みます。[Shape](shapes.md)を参照 |

すべて `main` の最初に、レコードへ読み込みます。設定が足りなければ、それを使う最初のリクエストではなく、起動したときに
止まります。

<!-- onion-example: run -->
```onion
record Settings(svcDbUrl: String, svcApiKey: String, svcWorkers: Int = 4) { shape doc = json }

try {
  val settings = Config::env(Settings::doc())     // SVC_DB_URL, SVC_API_KEY, SVC_WORKERS
  println(settings.svcWorkers())
} catch e: IllegalStateException { println(e.getMessage()) }
```
<!-- onion-output: stdout -->
```text
the environment lacks settings, or has wrong ones:
  SVC_DB_URL: not set (String)
  SVC_API_KEY: not set (String)
```

- `svcDbUrl` は `SVC_DB_URL` を読みます。既定値のある項目と `T?` の項目は省略できます。
- 空の環境変数は、設定されていないものとして扱います。
- テストでは、`Config::env(Settings::doc(), ["SVC_DB_URL": "jdbc:h2:mem:"])` のようにマップを渡します。

## Docker

**`Dockerfile`**

```dockerfile
FROM eclipse-temurin:21-jdk AS build
RUN curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --version=v0.171.0
ENV PATH="/root/.local/bin:$PATH"
WORKDIR /app
COPY onion.toml onion.lock* ./
COPY src src
COPY tests tests
RUN onion test && onion package -o app.jar

FROM eclipse-temurin:21-jre
RUN useradd --system app
USER app
WORKDIR /app
COPY --from=build /app/app.jar .
ENV ONION_LOG_FORMAT=json
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
```

**`.dockerignore`**

```text
target
.git
```

```bash
docker build -t svc .
docker run -p 8080:8080 -m 512m -e DB_URL=jdbc:postgresql://db/app svc --port 8080
```

- **二つ目のイメージにコンパイラは入りません。** Java のランタイムと jar だけです。
- **`MaxRAMPercentage`** は、コンテナのメモリの四分の三をヒープに割り当てます。指定しなければ、Java が
  使うのは四分の一です。
- **`ENTRYPOINT` の角括弧は残してください。** 無いと間にシェルが入り、停止の合図がプログラムに届かない
  ことがあります。
- Web アプリでは、二つ目のイメージに `COPY web web` を加えます。

## ログ

`Log` は標準エラー出力に書きます。Docker、systemd、Kubernetes はそこから集めます。

| 変数 | 値 |
|---|---|
| `ONION_LOG_FORMAT` | `json`。一行が一つのオブジェクトになり、ログ収集に向きます |
| `ONION_LOG` | ふだんは `info`、調べ物の間は `debug`、問題だけ見るなら `warn` |

```text
{"time":"2026-12-22T23:45:23.119+00:00","level":"info","message":"request","id":"e93a92977821b81a","method":"GET","path":"/health","status":200,"ms":31,"bytes":2,"client":"127.0.0.1"}
```

- `server.accessLog()` は、リクエストごとにこの行を書きます。例外の行にも同じ `id` が付きます。
- 自分のログにも `id` を付けます: `Log::info("paid", ["id": req.id(), "order": order])`。
- 文章ではなく項目で書くと、あとで探せます。パスワードやトークンは決して書かないでください。

## メトリクス

`server.metrics()` は、Prometheus が読む形のテキストを返します。ルートと状態ごとのリクエスト数、かかった
時間、開いている接続、メモリが入っています。上のサービスでは別のポートで出しているので、外から見えないように
できます。

まず、次の三つに警報を付けます。

| 見るもの | 分かること |
|---|---|
| `http_requests_total` のうち、`status` が 500 以上の割合 | 何かが壊れている |
| `http_request_duration_seconds` の 95 パーセンタイル | 何かが遅い |
| 数分にわたって 0 を超える `http_requests_waiting` | すべてのハンドラがふさがっている |

## 死活監視

| ルート | 尋ねること | 失敗したら |
|---|---|---|
| `/health` | プロセスは生きているか。データベースには尋ねません | 再起動する |
| `/ready` | いま仕事ができるか | リクエストを送らない |

`/health` でデータベースに尋ねると、データベースの不調一つで、サービス全体が再起動を繰り返します。

Kubernetes では次のように書きます。

```yaml
containers:
  - name: svc
    image: svc
    ports:
      - containerPort: 8080
    envFrom:
      - secretRef:
          name: svc
    resources:
      limits:
        memory: 512Mi
    livenessProbe:
      httpGet: { path: /health, port: 8080 }
      periodSeconds: 10
    readinessProbe:
      httpGet: { path: /ready, port: 8080 }
      periodSeconds: 5
```

## 停止とデプロイ

SIGTERM か Ctrl-C を受けると、`await()` 中のサーバーは新しい接続を断ち、受けたリクエストを終えてから
終了します。デプロイの途中で切られる利用者はいません。

- 待つのは 5 秒までです。`server.graceSeconds(20)` で延ばせます。システムの上限より短くしてください。
  Docker は 10 秒、Kubernetes は 30 秒です。
- `server.onStop { db.close() }` は、最後のリクエストが終わった後に実行されます。自前のシャットダウンフックは
  使わないでください。リクエストの処理中に動いてしまいます。
- 終了コード 143 は、SIGTERM による正常な終了です。

## 裏で動く処理

`Concurrent::every` は、サービスの中で処理を繰り返します。古くなったデータの削除などに使います。

<!-- onion-example: run -->
```onion
val runs = Concurrent::counter()
val cleanup = Concurrent::every(20L) { runs.increment() }

Timing::sleep(500L)     // サービスが動いている間
cleanup.close()
println(runs.get() > 1L)
```
<!-- onion-output: stdout -->
```text
true
```

- すぐに1回実行します。その後は、前の回が終わってから指定の時間がたつたびに実行します。同時に2回は動きません。
- 例外が出た回はエラーとしてログに残り、処理は続きます。
- `close()` は、実行中の回が終わるのを待ちます。サーバーでは、データベースより先に止めます。
  `server.onStop { cleanup.close() }`、`server.onStop { db.close() }` の順に書いてください。
- 時刻を決めるときは、crontabと同じ書き方で `Cron::run("30 3 * * *") { backup() }` と書きます。止め方は同じです。
- サービスを複数動かすと、それぞれが実行します。どれが担当するかは、トランザクションの中の
  `select ... for update` でデータベースに決めさせてください。

## コンテナを使わないとき

ふつうのマシンでは、systemd のユニットが同じ役目をします。

```ini
[Service]
User=svc
WorkingDirectory=/opt/svc
Environment=ONION_LOG_FORMAT=json
EnvironmentFile=/etc/svc.env
ExecStart=/usr/bin/java -Xmx512m -jar app.jar --port 8080
SuccessExitStatus=143
Restart=on-failure

[Install]
WantedBy=multi-user.target
```

## 公開する前に

- [ ] **HTTPS:** `Server::startHttps` でサーバー自身に証明書を持たせるか、前にプロキシを置いて
  `server.behindProxy(true)` とします。[標準ライブラリ](../reference/stdlib.md)の Server を参照。
- [ ] **制限:** クライアントごとに `server.limitRequests(600, 60L)`、ログインには `RateLimit`。
- [ ] **時間の上限:** ほかのサービスへの呼び出しすべてに
  `Http::request("GET", url).timeoutSeconds(5)`。
- [ ] **プール:** 大きさは[データベース](database.md)のとおりに決めます。
- [ ] **`onion.lock`** をコミットし、デプロイするものは [CI](../tools/github-actions.md) で作ります。
- [ ] **停止の試験:** 遅いリクエストの途中で SIGTERM を送り、最後まで終わることを確かめます。

## 次のステップ

- [Webアプリ](web-apps.md)と、[標準ライブラリ](../reference/stdlib.md)の Server
- [デバッグ](debugging.md) - 止まったままのプログラム、本番でだけ起きる失敗
