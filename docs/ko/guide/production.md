<!-- en: 8c14eb61ff -->
# 운영 환경

Onion으로 만든 서비스는 Java만 있으면 되는 jar 하나입니다. 이 페이지에서는 거기서 출발해 설정, 로그, 메트릭을 갖추고 깔끔하게 멈추는 컨테이너까지 만듭니다.

<!-- en: 759397c2d2 -->
## 서비스

아래 내용은 모두 이 `src/main.on`을 사용합니다.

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

`Server::start(port)`는 모든 주소에서 연결을 받습니다. 컨테이너에는 이것이 필요합니다. `Server::start("localhost", port)`는 같은 컴퓨터에서만 접근할 수 있습니다.

<!-- en: b1f2833847 -->
## 패키지 만들기

```console
$ onion package
Packaged /home/me/svc/target/svc-0.1.0.jar
$ java -jar target/svc-0.1.0.jar --port 8080
```

jar에는 여러분의 클래스, 라이브러리, Onion 런타임이 들어 있습니다. `web/`의 페이지처럼 `src/` 밖에 있는 파일은 들어 있지 않습니다. jar 옆에 함께 두고 배포하세요.

<!-- en: bf530949aa -->
## 설정

| 종류 | 두는 곳 |
|---|---|
| 포트처럼 운영자가 시작할 때 고르는 것 | `main`의 매개변수. 타입과 기본값이 있고 `--help`에 한 줄로 나옵니다 |
| 주소처럼 환경마다 다른 것 | 환경 변수: `Config::getEnv("DB_URL", "...")` |
| 비밀 값 | 쓸 만한 기본값이 없는 환경 변수. 소스, jar, 명령줄 플래그에는 절대 두지 않습니다 |
| 함께 묶이는 여러 설정 | 레코드로 읽는 파일. [Shape](shapes.md)를 참고하세요 |

`main`의 시작 부분에서 모두 레코드 하나로 읽으세요. 그러면 설정이 빠졌을 때, 그 설정이 필요한 첫 요청이 올 때가 아니라 바로 프로그램이 멈춥니다.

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

- `svcDbUrl`은 `SVC_DB_URL`을 읽습니다. 기본값이 있는 필드나 `T?`는 생략할 수 있습니다.
- 빈 변수는 설정되지 않은 것으로 봅니다.
- 테스트에서는 맵을 넘기세요: `Config::env(Settings::doc(), ["SVC_DB_URL": "jdbc:h2:mem:"])`.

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

- **두 번째 이미지에는 컴파일러가 없습니다.** Java 런타임과 jar만 있습니다.
- **`MaxRAMPercentage`** 는 컨테이너 메모리의 4분의 3을 힙에 줍니다. 지정하지 않으면 Java는 4분의 1만 씁니다.
- **`ENTRYPOINT`의 대괄호를 그대로 두세요.** 없으면 중간에 셸이 끼어들어, 프로그램이 멈추라는 신호를 받지 못할 수 있습니다.
- 웹 앱이라면 두 번째 이미지에 `COPY web web`을 추가하세요.

<!-- en: b6075cc531 -->
## 로그

`Log`는 표준 오류에 씁니다. Docker, systemd, Kubernetes가 그곳에서 로그를 모읍니다.

| 변수 | 설정할 값 |
|---|---|
| `ONION_LOG_FORMAT` | `json`: 한 줄에 객체 하나. 로그 수집기용입니다 |
| `ONION_LOG` | 보통은 `info`, 무언가를 찾을 때는 `debug`, 문제만 볼 때는 `warn` |

```text
{"time":"2026-12-22T23:45:23.119+00:00","level":"info","message":"request","id":"e93a92977821b81a","method":"GET","path":"/health","status":200,"ms":31,"bytes":2,"client":"127.0.0.1"}
```

- `server.accessLog()`는 모든 요청에 대해 이런 줄을 씁니다. 예외의 줄에도 같은 `id`가 있습니다.
- 직접 쓰는 로그에도 `id`를 넣으세요: `Log::info("paid", ["id": req.id(), "order": order])`.
- 검색할 수 있도록 문장이 아니라 필드를 기록하세요. 비밀번호나 토큰은 절대 기록하지 마세요.

<!-- en: aac4dc5980 -->
## 메트릭

`server.metrics()`는 Prometheus가 읽는 텍스트입니다. 라우트와 상태별 요청 수, 걸린 시간, 열린 연결, 메모리가 들어 있습니다. 위의 서비스는 여기에 별도의 포트를 쓰므로 외부에서 접근하지 못하게 막을 수 있습니다.

먼저 이 세 가지 알림부터 시작하세요.

| 지켜볼 것 | 이유 |
|---|---|
| `http_requests_total` 중 `status`가 500 이상인 비율 | 무언가 고장 났습니다 |
| `http_request_duration_seconds`의 95번째 백분위수 | 무언가 느립니다 |
| 몇 분 동안 0보다 큰 `http_requests_waiting` | 모든 처리기가 바쁩니다 |

<!-- en: 1e05161ac7 -->
## 상태 확인

| 라우트 | 묻는 것 | 실패하면 |
|---|---|---|
| `/health` | 프로세스가 살아 있는가? 데이터베이스에 물어보면 안 됩니다 | 다시 시작합니다 |
| `/ready` | 지금 일을 할 수 있는가? | 요청을 보내지 않습니다 |

`/health`가 데이터베이스에 물어본다면, 데이터베이스 문제 하나로 서비스의 모든 복제본이 다시 시작됩니다.

Kubernetes에서는 다음과 같습니다.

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
## 중지와 배포

SIGTERM이나 Ctrl-C를 받으면, `await()` 중인 서버는 새 연결을 받지 않고 처리 중인 요청을 끝낸 뒤 종료합니다. 배포 때문에 끊기는 사용자는 없습니다.

- 5초 동안 기다립니다. `server.graceSeconds(20)`으로 늘릴 수 있습니다. 시스템의 제한보다 짧게 두세요. Docker는 10초, Kubernetes는 30초입니다.
- `server.onStop { db.close() }`는 마지막 요청이 끝난 뒤, 요청이 쓰던 것을 닫습니다. 이 일에 직접 만든 종료 훅(shutdown hook)을 쓰지 마세요. 아직 요청에 응답하는 중에 실행됩니다.
- 종료 코드 143은 SIGTERM을 받은 뒤의 정상 종료입니다.

<!-- en: 8d3a7d3701 -->
## 백그라운드 작업

`Concurrent::every`는 오래된 데이터 삭제 같은 일을 서비스 안에서 반복합니다.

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

- 바로 한 번 실행하고, 이전 실행이 끝난 뒤 정해진 간격이 지나면 다시 실행합니다. 실행이 겹치는 일은 없습니다.
- 실행 중에 예외가 나면 오류로 기록하고, 작업은 계속됩니다.
- `close()`는 진행 중인 실행을 기다립니다. 서버에서는 데이터베이스보다 작업을 먼저 멈추세요: `server.onStop { cleanup.close() }` 다음에 `server.onStop { db.close() }`.
- 서비스의 복제본이 여러 개면 각각 실행합니다. 트랜잭션 안에서 `select ... for update`를 써서 누가 일할지 데이터베이스가 정하게 하세요.

<!-- en: 400a6d5db9 -->
## 컨테이너 없이

일반 컴퓨터에서는 systemd 유닛이 같은 일을 합니다.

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
## 첫 사용자를 맞이하기 전에

- [ ] **HTTPS:** `Server::startHttps`로 서버 자체에 인증서를 두거나, 앞에 프록시를 두고 `server.behindProxy(true)`를 씁니다. [HTTPS](../reference/stdlib.md#https)를 참고하세요.
- [ ] **요청 제한:** 클라이언트마다 `server.limitRequests(600, 60L)`, 로그인에는 `RateLimit`을 씁니다.
- [ ] **시간 제한:** 다른 서비스를 호출할 때마다 둡니다: `Http::request("GET", url).timeoutSeconds(5)`.
- [ ] 데이터베이스용 **풀**. 크기는 [데이터베이스](database.md)의 설명을 따릅니다.
- [ ] **`onion.lock`** 을 커밋했고, 배포할 것을 [CI](../tools/github-actions.md)가 빌드합니다.
- [ ] **중지 테스트:** 느린 요청이 처리되는 동안 SIGTERM을 보내고, 그 요청이 끝나는지 확인합니다.

<!-- en: 0625fb2774 -->
## 다음 단계

- [웹 앱](web-apps.md)과 표준 라이브러리의 [Server](../reference/stdlib.md#server)
- [디버깅](debugging.md) - 멈춰 있거나 운영 환경에서만 실패하는 프로그램
