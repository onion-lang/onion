<!-- en: 8c14eb61ff -->
# 在正式環境執行

以 Onion 撰寫的服務是一個只需要 Java 的 jar。本頁從這裡開始，說明如何做成具備設定、日誌、指標與乾淨停止的容器。

<!-- en: 759397c2d2 -->
## 服務

以下全部使用這個 `src/main.on`：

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

`Server::start(port)` 會在所有位址上接聽，這是容器所需要的。`Server::start("localhost", port)` 只能從同一台機器連線。

<!-- en: b1f2833847 -->
## 打包

```console
$ onion package
Packaged /home/me/svc/target/svc-0.1.0.jar
$ java -jar target/svc-0.1.0.jar --port 8080
```

jar 包含您的類別、函式庫與 Onion 的執行時期。`src/` 以外的檔案（例如 `web/` 中的頁面）不在其中，請與 jar 一併發布。

<!-- en: bf530949aa -->
## 設定

| 種類 | 位置 |
|---|---|
| 操作人員在啟動時選擇的項目，例如連接埠 | `main` 的參數。它有型別、預設值，並在 `--help` 中占一行 |
| 各環境之間不同的項目，例如位址 | 環境變數：`Config::getEnv("DB_URL", "...")` |
| 機密 | 沒有可用預設值的環境變數。絕不放在原始碼、jar 或旗標中 |
| 許多彼此相關的設定 | 檔案，讀入記錄中。請參閱 [Shape](shapes.md) |

在 `main` 的開頭把它們全部讀入一個記錄。這樣缺少設定時程式會立即停止，而不是等到第一個需要它的請求：

```onion
record Settings(svcDbUrl: String, svcApiKey: String, svcWorkers: Int = 4) { shape doc = json }

try {
  val settings = Config::env(Settings::doc())     // SVC_DB_URL, SVC_API_KEY, SVC_WORKERS
  println(settings.svcWorkers())
} catch e: IllegalStateException { println(e.getMessage()) }
```
```text
the environment lacks settings, or has wrong ones:
  SVC_DB_URL: not set (String)
  SVC_API_KEY: not set (String)
```

- `svcDbUrl` 讀取 `SVC_DB_URL`。有預設值的欄位或 `T?` 可以省略。
- 空的變數視為未設定。
- 在測試中請傳入 map：`Config::env(Settings::doc(), ["SVC_DB_URL": "jdbc:h2:mem:"])`。

<!-- en: 665ab77684 -->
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

- **第二個映像沒有編譯器**，只有 Java 執行時期與您的 jar。
- **`MaxRAMPercentage`** 將容器記憶體的四分之三給堆積使用。若不指定，Java 只取四分之一。
- **請保留 `ENTRYPOINT` 的方括號。**沒有它，中間會隔著一個 shell，程式可能永遠收不到停止的通知。
- 若是網頁應用程式，請在第二個映像加入 `COPY web web`。

<!-- en: b6075cc531 -->
## 日誌

`Log` 寫到標準錯誤，由 Docker、systemd 與 Kubernetes 收集：

| 變數 | 設定值 |
|---|---|
| `ONION_LOG_FORMAT` | `json`：每行一個物件，供日誌收集器使用 |
| `ONION_LOG` | 平時用 `info`，查找問題時用 `debug`，只看問題時用 `warn` |

```text
{"time":"2026-12-22T23:45:23.119+00:00","level":"info","message":"request","id":"e93a92977821b81a","method":"GET","path":"/health","status":200,"ms":31,"bytes":2,"client":"127.0.0.1"}
```

- `server.accessLog()` 會為每個請求寫出那一行。例外會有一行帶有相同的 `id`。
- 也請在您自己的日誌中加上 `id`：`Log::info("paid", ["id": req.id(), "order": order])`。
- 請記錄欄位而不是句子，這樣才能搜尋。絕不要記錄密碼或權杖。

<!-- en: aac4dc5980 -->
## 指標

`server.metrics()` 是 Prometheus 讀取的文字：依路由與狀態分類的請求、所花時間、開啟的連線與記憶體。上面的服務給了它自己的連接埠，因此可以不對外公開。

可以從三個警示開始：

| 監看 | 原因 |
|---|---|
| `http_requests_total` 中 `status` 為 500 以上的比例 | 有東西壞了 |
| `http_request_duration_seconds` 的第 95 百分位數 | 有東西變慢了 |
| `http_requests_waiting` 持續數分鐘大於 0 | 所有處理程序都在忙碌 |

<!-- en: 1e05161ac7 -->
## 健康檢查

| 路由 | 詢問 | 失敗時 |
|---|---|---|
| `/health` | 行程是否存活？不可詢問資料庫 | 重新啟動 |
| `/ready` | 現在能否工作？ | 不再傳送請求給它 |

如果 `/health` 會詢問資料庫，一次資料庫問題就會讓服務的所有副本重新啟動。

在 Kubernetes 中：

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

<!-- en: 7afc01d2d7 -->
## 停止與部署

收到 SIGTERM 或 Ctrl-C 時，處於 `await()` 的伺服器不再接受新連線，完成手上的請求後結束。部署不會中斷任何人。

- 它會等待 5 秒。`server.graceSeconds(20)` 可以延長。請低於系統的限制：Docker 是 10 秒，Kubernetes 是 30 秒。
- `server.onStop { db.close() }` 會在最後一個請求之後關閉請求所使用的資源。請不要用自己的 shutdown hook 來做，因為它會在請求仍在處理時執行。
- 結束代碼 143 是 SIGTERM 之後的正常結束。

<!-- en: 8d3a7d3701 -->
## 背景工作

`Concurrent::every` 會在服務內重複執行工作，例如刪除過期的資料：

```onion
val runs = Concurrent::counter()
val cleanup = Concurrent::every(20L) { runs.increment() }

Timing::sleep(500L)     // the service does its work
cleanup.close()
println(runs.get() > 1L)
```
```text
true
```

- 它會立即執行，並在上一次執行結束後經過間隔時間再次執行。執行絕不會重疊。
- 擲出例外的執行會記錄為錯誤，工作則繼續進行。
- `close()` 會等待進行中的執行。在伺服器中，請先停止工作再關閉資料庫：先 `server.onStop { cleanup.close() }`，再 `server.onStop { db.close() }`。
- 若服務有多個副本，每個副本都會執行它。請在交易中使用 `select ... for update`，由資料庫決定誰來做。

<!-- en: 400a6d5db9 -->
## 不使用容器

在一般機器上，systemd unit 可以做到同樣的事：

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

<!-- en: 5fc4b7475f -->
## 迎接第一位使用者之前

- [ ] **HTTPS：**以 `Server::startHttps` 在伺服器本身使用憑證，或在前面放置代理並使用 `server.behindProxy(true)`。請參閱 [HTTPS](../reference/stdlib.md#https)。
- [ ] **限制：**對每個用戶端使用 `server.limitRequests(600, 60L)`，登入則使用 `RateLimit`。
- [ ] 對其他服務的每次呼叫都設定**時間限制**：`Http::request("GET", url).timeoutSeconds(5)`。
- [ ] 資料庫使用**連線池**，大小依[資料庫](database.md)的說明設定。
- [ ] 已提交 **`onion.lock`**，並由 [CI](../tools/github-actions.md) 建置您部署的內容。
- [ ] **測試停止：**在緩慢的請求進行時傳送 SIGTERM，確認請求能夠完成。

<!-- en: 0625fb2774 -->
## 下一步

- 標準函式庫中的[網頁應用程式](web-apps.md)與 [Server](../reference/stdlib.md#server)
- [除錯](debugging.md) - 停住不動或只在正式環境失敗的程式
