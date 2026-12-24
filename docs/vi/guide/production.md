<!-- en: 8c14eb61ff -->
# Chạy trên môi trường thật

Một dịch vụ viết bằng Onion là một jar duy nhất chỉ cần Java. Trang này bắt đầu từ đó và đi đến một container có thiết lập, log, số liệu và cách dừng gọn gàng.

<!-- en: 759397c2d2 -->
## Dịch vụ

Mọi thứ bên dưới đều dùng `src/main.on` này:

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

`Server::start(port)` lắng nghe trên mọi địa chỉ, đúng như container cần. `Server::start("localhost", port)` chỉ truy cập được từ chính máy đó.

<!-- en: b1f2833847 -->
## Đóng gói

```console
$ onion package
Packaged /home/me/svc/target/svc-0.1.0.jar
$ java -jar target/svc-0.1.0.jar --port 8080
```

Jar chứa các lớp của bạn, các thư viện và runtime của Onion. Các tệp ngoài `src/`, chẳng hạn trang trong `web/`, không có trong đó. Hãy phát hành chúng cùng với jar.

<!-- en: bf530949aa -->
## Thiết lập

| Loại | Nơi đặt |
|---|---|
| Thứ người vận hành chọn khi khởi động, chẳng hạn cổng | Tham số của `main`. Nó có kiểu, giá trị mặc định và một dòng trong `--help` |
| Thứ khác nhau giữa các môi trường, chẳng hạn địa chỉ | Biến môi trường: `Config::getEnv("DB_URL", "...")` |
| Thông tin bí mật | Biến môi trường không có giá trị mặc định dùng được. Không bao giờ đặt trong mã nguồn, jar hay cờ |
| Nhiều thiết lập đi cùng nhau | Một tệp, được đọc thành record. Xem [Shape](shapes.md) |

Hãy đọc tất cả ở đầu `main` vào một record. Khi đó, thiếu một thiết lập sẽ làm chương trình dừng ngay, chứ không phải đến yêu cầu đầu tiên cần nó:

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

- `svcDbUrl` đọc `SVC_DB_URL`. Trường có giá trị mặc định, hoặc `T?`, có thể bỏ qua.
- Biến rỗng được coi là chưa đặt.
- Trong bài kiểm thử, hãy truyền một map: `Config::env(Settings::doc(), ["SVC_DB_URL": "jdbc:h2:mem:"])`.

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

- **Image thứ hai không có trình biên dịch**, chỉ có runtime Java và jar của bạn.
- **`MaxRAMPercentage`** dành cho heap ba phần tư bộ nhớ của container. Nếu không chỉ định, Java chỉ lấy một phần tư.
- **Hãy giữ dấu ngoặc vuông của `ENTRYPOINT`.** Nếu không có, một shell sẽ nằm ở giữa, và chương trình có thể không bao giờ biết rằng nó phải dừng.
- Với ứng dụng web, hãy thêm `COPY web web` vào image thứ hai.

<!-- en: b6075cc531 -->
## Log

`Log` ghi ra lỗi chuẩn, nơi Docker, systemd và Kubernetes thu thập:

| Biến | Đặt thành |
|---|---|
| `ONION_LOG_FORMAT` | `json`: mỗi dòng một đối tượng, cho bộ thu thập log |
| `ONION_LOG` | thông thường là `info`, `debug` khi bạn đang tìm điều gì đó, `warn` khi chỉ cần các vấn đề |

```text
{"time":"2026-12-22T23:45:23.119+00:00","level":"info","message":"request","id":"e93a92977821b81a","method":"GET","path":"/health","status":200,"ms":31,"bytes":2,"client":"127.0.0.1"}
```

- `server.accessLog()` ghi dòng đó cho mỗi yêu cầu. Ngoại lệ có một dòng với cùng `id`.
- Hãy đưa `id` vào cả các dòng của bạn: `Log::info("paid", ["id": req.id(), "order": order])`.
- Hãy ghi các trường, không phải câu văn, để có thể tìm kiếm. Đừng bao giờ ghi mật khẩu hay token.

<!-- en: aac4dc5980 -->
## Số liệu

`server.metrics()` là văn bản mà Prometheus đọc: yêu cầu theo route và trạng thái, thời gian xử lý, kết nối đang mở và bộ nhớ. Dịch vụ ở trên dành cho nó một cổng riêng, nên bạn có thể không để lộ ra ngoài.

Ba cảnh báo để bắt đầu:

| Theo dõi | Vì |
|---|---|
| Tỷ lệ của `http_requests_total` có `status` từ 500 trở lên | có thứ gì đó bị hỏng |
| Phân vị thứ 95 của `http_request_duration_seconds` | có thứ gì đó chậm |
| `http_requests_waiting` lớn hơn 0 trong nhiều phút | mọi handler đều đang bận |

<!-- en: 1e05161ac7 -->
## Kiểm tra tình trạng

| Route | Câu hỏi | Khi thất bại |
|---|---|---|
| `/health` | Tiến trình còn sống không? Không được hỏi cơ sở dữ liệu | khởi động lại nó |
| `/ready` | Nó có làm việc được lúc này không? | không gửi yêu cầu nào cho nó |

Nếu `/health` hỏi cơ sở dữ liệu, một sự cố cơ sở dữ liệu sẽ khởi động lại mọi bản sao của dịch vụ.

Trong Kubernetes:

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
## Dừng và triển khai

Khi nhận SIGTERM hoặc Ctrl-C, máy chủ đang ở `await()` không nhận kết nối mới, hoàn tất các yêu cầu đang có rồi kết thúc. Việc triển khai không cắt ngang ai.

- Nó chờ 5 giây. `server.graceSeconds(20)` cho phép lâu hơn. Hãy giữ dưới giới hạn của hệ thống: 10 giây trong Docker và 30 giây trong Kubernetes.
- `server.onStop { db.close() }` đóng những gì các yêu cầu đã dùng, sau yêu cầu cuối cùng. Đừng dùng shutdown hook của riêng bạn cho việc này: nó chạy khi các yêu cầu vẫn đang được trả lời.
- Mã thoát 143 là kết thúc bình thường sau SIGTERM.

<!-- en: 8d3a7d3701 -->
## Công việc chạy nền

`Concurrent::every` lặp lại một công việc bên trong dịch vụ, chẳng hạn xóa những gì đã hết hạn:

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

- Nó chạy ngay, rồi chạy lại khi khoảng nghỉ đã trôi qua kể từ lúc lần chạy trước kết thúc. Các lần chạy không bao giờ chồng lên nhau.
- Lần chạy ném ngoại lệ được ghi log là lỗi, và công việc vẫn tiếp tục.
- `close()` chờ lần chạy đang diễn ra. Trong máy chủ, hãy dừng công việc trước cơ sở dữ liệu: `server.onStop { cleanup.close() }`, rồi `server.onStop { db.close() }`.
- Khi dịch vụ có nhiều bản sao, mỗi bản sao đều chạy nó. Hãy để cơ sở dữ liệu quyết định ai làm, bằng `select ... for update` trong một giao dịch.

<!-- en: 400a6d5db9 -->
## Không dùng container

Trên máy thông thường, một unit systemd làm điều tương tự:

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
## Trước người dùng đầu tiên

- [ ] **HTTPS:** chứng chỉ ngay trong máy chủ, bằng `Server::startHttps`, hoặc một proxy ở phía trước và `server.behindProxy(true)`. Xem [HTTPS](../reference/stdlib.md#https).
- [ ] **Giới hạn:** `server.limitRequests(600, 60L)` cho mỗi client, và `RateLimit` cho việc đăng nhập.
- [ ] **Giới hạn thời gian** cho mọi lời gọi tới dịch vụ khác: `Http::request("GET", url).timeoutSeconds(5)`.
- [ ] **Một pool** cho cơ sở dữ liệu, có kích thước như trang [Cơ sở dữ liệu](database.md) mô tả.
- [ ] **`onion.lock`** đã được commit, và [CI](../tools/github-actions.md) dựng thứ bạn triển khai.
- [ ] **Thử việc dừng:** gửi SIGTERM trong lúc có yêu cầu chậm và xem yêu cầu đó hoàn tất.

<!-- en: 0625fb2774 -->
## Bước tiếp theo

- [Ứng dụng web](web-apps.md) và [Server](../reference/stdlib.md#server) trong thư viện chuẩn
- [Gỡ lỗi](debugging.md) - Chương trình bị treo, hoặc chỉ thất bại trên môi trường thật
