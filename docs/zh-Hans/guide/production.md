<!-- en: 8c14eb61ff -->
# 生产环境运行

用 Onion 编写的服务就是一个 jar，只需要 Java 就能运行。本页从这里讲起，一直到带有设置、日志、指标并能干净停止的容器。

<!-- en: 759397c2d2 -->
## 服务

下面的内容都使用这个 `src/main.on`：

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

`Server::start(port)` 监听所有地址，这正是容器所需要的。`Server::start("localhost", port)` 只能从同一台机器访问。

<!-- en: b1f2833847 -->
## 打包

```console
$ onion package
Packaged /home/me/svc/target/svc-0.1.0.jar
$ java -jar target/svc-0.1.0.jar --port 8080
```

这个 jar 包含你的类、所用的库和 Onion 的运行时。`src/` 以外的文件不在其中，例如 `web/` 中的页面。请把它们放在 jar 旁边一起发布。

<!-- en: bf530949aa -->
## 设置

| 种类 | 写在哪里 |
|---|---|
| 运维人员在启动时选择的内容，例如端口 | `main` 的参数。它有类型、默认值，并在 `--help` 中占一行 |
| 随环境而不同的内容，例如地址 | 环境变量：`Config::getEnv("DB_URL", "...")` |
| 机密 | 没有可用默认值的环境变量。绝不要写在源代码、jar 或命令行标志中 |
| 许多属于一组的设置 | 一个文件，读成记录。参见 [Shape](shapes.md) |

在 `main` 的开头把它们全部读入一个记录。这样，缺少设置时程序会立刻停止，而不是等到第一个需要它的请求：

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

- `svcDbUrl` 读取 `SVC_DB_URL`。带默认值的字段或 `T?` 可以省略。
- 空的变量视为未设置。
- 在测试中传入映射：`Config::env(Settings::doc(), ["SVC_DB_URL": "jdbc:h2:mem:"])`。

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

- **第二个镜像中没有编译器**，只有 Java 运行时和你的 jar。
- **`MaxRAMPercentage`** 把容器内存的四分之三分给堆。不指定的话，Java 只使用四分之一。
- **请保留 `ENTRYPOINT` 的方括号。**没有它们，中间会隔着一个 shell，程序可能永远收不到停止的通知。
- 对于 Web 应用，请在第二个镜像中加上 `COPY web web`。

<!-- en: b6075cc531 -->
## 日志

`Log` 写到标准错误，Docker、systemd 和 Kubernetes 会从那里收集：

| 变量 | 设置为 |
|---|---|
| `ONION_LOG_FORMAT` | `json`：每行一个对象，供日志收集器使用 |
| `ONION_LOG` | 平时用 `info`，查找问题时用 `debug`，只看问题时用 `warn` |

```text
{"time":"2026-12-22T23:45:23.119+00:00","level":"info","message":"request","id":"e93a92977821b81a","method":"GET","path":"/health","status":200,"ms":31,"bytes":2,"client":"127.0.0.1"}
```

- `server.accessLog()` 为每个请求写出这样一行。异常的那一行带有相同的 `id`。
- 在你自己的日志行中也加上 `id`：`Log::info("paid", ["id": req.id(), "order": order])`。
- 记录字段，而不是句子，这样才便于搜索。绝不要记录密码或令牌。

<!-- en: aac4dc5980 -->
## 指标

`server.metrics()` 是 Prometheus 读取的文本：按路由和状态统计的请求数、耗时、打开的连接数和内存。上面的服务为它使用单独的端口，这样你就可以不让外部访问。

可以先从这三个告警开始：

| 监视 | 原因 |
|---|---|
| `http_requests_total` 中 `status` 为 500 或以上的比例 | 有东西坏了 |
| `http_request_duration_seconds` 的第 95 百分位数 | 有东西很慢 |
| `http_requests_waiting` 连续几分钟大于 0 | 所有处理线程都在忙 |

<!-- en: 1e05161ac7 -->
## 健康检查

| 路由 | 询问的内容 | 失败时 |
|---|---|---|
| `/health` | 进程还活着吗？它不能去查询数据库 | 重启它 |
| `/ready` | 它现在能工作吗？ | 不向它发送请求 |

如果 `/health` 去查询数据库，那么数据库一出问题，你的服务的所有副本都会被重启。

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
## 停止与部署

收到 SIGTERM 或按下 Ctrl-C 时，处于 `await()` 中的服务器不再接受新连接，处理完手头的请求后结束。部署不会中断任何人。

- 它会等待 5 秒。`server.graceSeconds(20)` 可以延长。请低于系统的上限：Docker 是 10 秒，Kubernetes 是 30 秒。
- `server.onStop { db.close() }` 会在最后一个请求之后关闭请求所用的资源。不要为此使用你自己的关闭钩子（shutdown hook）：它运行时，请求还在处理中。
- 退出代码 143 是收到 SIGTERM 后的正常结束。

<!-- en: 8d3a7d3701 -->
## 后台的工作

`Concurrent::every` 在服务内重复执行工作，例如删除过期的数据：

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

- 它会立刻执行一次，之后每次在上一次执行结束并经过间隔时间后再执行。各次执行绝不会重叠。
- 某次执行抛出异常时，会作为错误记入日志，工作继续进行。
- `close()` 会等待正在进行的那次执行。在服务器中，请先停止后台工作，再关闭数据库：先 `server.onStop { cleanup.close() }`，然后 `server.onStop { db.close() }`。
- 服务有多个副本时，每个副本都会执行。请让数据库决定由谁来做，在事务中使用 `select ... for update`。

<!-- en: 400a6d5db9 -->
## 不使用容器

在普通机器上，systemd 单元可以做到同样的事：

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
## 迎接第一个用户之前

- [ ] **HTTPS：**用 `Server::startHttps` 在服务器自身配置证书，或者在前面放置代理并使用 `server.behindProxy(true)`。参见 [HTTPS](../reference/stdlib.md#https)。
- [ ] **限流：**对每个客户端使用 `server.limitRequests(600, 60L)`，对登录使用 `RateLimit`。
- [ ] **时限：**对其他服务的每次调用都要设置：`Http::request("GET", url).timeoutSeconds(5)`。
- [ ] 数据库使用**连接池**，大小按[数据库](database.md)中的说明确定。
- [ ] **`onion.lock`** 已提交，并且由 [CI](../tools/github-actions.md) 构建你所部署的内容。
- [ ] **测试停止过程：**在一个慢请求期间发送 SIGTERM，确认该请求能够完成。

<!-- en: 0625fb2774 -->
## 下一步

- [Web 应用](web-apps.md)，以及标准库中的 [Server](../reference/stdlib.md#server)
- [调试](debugging.md) - 程序卡住，或只在生产环境失败
