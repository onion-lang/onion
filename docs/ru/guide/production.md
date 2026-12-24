<!-- en: 8c14eb61ff -->
# Работа в продакшене

Сервис на Onion — это один jar, которому нужна только Java. Эта страница ведёт от него к контейнеру с настройками, журналами, метриками и аккуратной остановкой.

<!-- en: 759397c2d2 -->
## Сервис

Всё дальнейшее использует этот `src/main.on`:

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

`Server::start(port)` слушает на всех адресах, что и нужно контейнеру. `Server::start("localhost", port)` доступен только с той же машины.

<!-- en: b1f2833847 -->
## Упаковка

```console
$ onion package
Packaged /home/me/svc/target/svc-0.1.0.jar
$ java -jar target/svc-0.1.0.jar --port 8080
```

В jar входят ваши классы, библиотеки и среда выполнения Onion. Файлов вне `src/`, например страницы из `web/`, в нём нет. Поставляйте их рядом с ним.

<!-- en: bf530949aa -->
## Настройки

| Вид | Где |
|---|---|
| То, что оператор выбирает при запуске, например порт | Параметр `main`. У него есть тип, значение по умолчанию и строка в `--help` |
| То, что различается между окружениями, например адрес | Переменная окружения: `Config::getEnv("DB_URL", "...")` |
| Секрет | Переменная окружения без пригодного значения по умолчанию. Ни в коем случае не исходный код, не jar и не параметр командной строки |
| Много связанных между собой настроек | Файл, прочитанный в запись. См. [Shape](shapes.md) |

Прочитайте их все в начале `main` в одну запись. Тогда при нехватке настройки программа остановится сразу, а не на первом запросе, которому она нужна:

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

- `svcDbUrl` читает `SVC_DB_URL`. Поле со значением по умолчанию или `T?` можно не задавать.
- Пустая переменная считается незаданной.
- В тесте передайте словарь: `Config::env(Settings::doc(), ["SVC_DB_URL": "jdbc:h2:mem:"])`.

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

- **Во втором образе нет компилятора** — только среда выполнения Java и ваш jar.
- **`MaxRAMPercentage`** отдаёт куче три четверти памяти контейнера. Без этого указания Java берёт четверть.
- **Сохраните квадратные скобки в `ENTRYPOINT`.** Без них между Docker и программой встаёт оболочка, и программа может так и не узнать, что ей пора остановиться.
- Для веб-приложения добавьте во второй образ `COPY web web`.

<!-- en: b6075cc531 -->
## Журналы

`Log` пишет в стандартный поток ошибок, откуда журналы собирают Docker, systemd и Kubernetes:

| Переменная | Какое значение задать |
|---|---|
| `ONION_LOG_FORMAT` | `json`: один объект на строку, для сборщика журналов |
| `ONION_LOG` | обычно `info`, во время поиска причины `debug`, только для проблем `warn` |

```text
{"time":"2026-12-22T23:45:23.119+00:00","level":"info","message":"request","id":"e93a92977821b81a","method":"GET","path":"/health","status":200,"ms":31,"bytes":2,"client":"127.0.0.1"}
```

- `server.accessLog()` пишет такую строку для каждого запроса. У исключения есть строка с тем же `id`.
- Добавляйте `id` и в собственные строки: `Log::info("paid", ["id": req.id(), "order": order])`.
- Записывайте поля, а не фразы, чтобы по ним можно было искать. Никогда не записывайте пароли и токены.

<!-- en: aac4dc5980 -->
## Метрики

`server.metrics()` — это текст, который читает Prometheus: запросы по маршрутам и статусам, их длительность, открытые соединения и память. Сервис выше выделяет для него отдельный порт, чтобы его можно было закрыть от внешнего мира.

Три оповещения для начала:

| За чем следить | Почему |
|---|---|
| Доля `http_requests_total` со `status` 500 и выше | что-то сломалось |
| 95-й перцентиль `http_request_duration_seconds` | что-то работает медленно |
| `http_requests_waiting` больше 0 в течение нескольких минут | все обработчики заняты |

<!-- en: 1e05161ac7 -->
## Проверки состояния

| Маршрут | Что спрашивает | При неудаче |
|---|---|---|
| `/health` | Жив ли процесс? Обращаться к базе данных здесь нельзя | перезапустить |
| `/ready` | Может ли он работать сейчас? | не направлять ему запросы |

Если бы `/health` обращался к базе данных, одна её неполадка перезапустила бы все копии вашего сервиса.

В Kubernetes:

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
## Остановка и развёртывание

По SIGTERM или Ctrl-C сервер, находящийся в `await()`, не принимает новых соединений, завершает текущие запросы и останавливается. Развёртывание никого не обрывает.

- Он ждёт 5 секунд. `server.graceSeconds(20)` даёт больше времени. Не превышайте предел системы: 10 секунд в Docker и 30 в Kubernetes.
- `server.onStop { db.close() }` закрывает то, чем пользовались запросы, после последнего из них. Не используйте для этого собственный shutdown hook: он выполняется, пока сервер ещё отвечает на запросы.
- Код завершения 143 — нормальное окончание после SIGTERM.

<!-- en: 8d3a7d3701 -->
## Работа в фоне

`Concurrent::every` повторяет работу внутри сервиса, например удаление устаревших данных:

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

- Она выполняется сразу, а затем снова, когда после окончания предыдущего запуска прошла пауза. Запуски никогда не перекрываются.
- Если запуск выбросил исключение, оно записывается в журнал как ошибка, и работа продолжается.
- `close()` ждёт текущего запуска. В сервере останавливайте работу раньше базы данных: `server.onStop { cleanup.close() }`, затем `server.onStop { db.close() }`.
- Если копий сервиса несколько, работу выполняет каждая. Пусть база данных решает, кто её сделает, с помощью `select ... for update` в транзакции.

<!-- en: 400a6d5db9 -->
## Без контейнера

На обычной машине то же самое делает юнит systemd:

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
## Перед первым пользователем

- [ ] **HTTPS:** сертификат в самом сервере через `Server::startHttps` или прокси перед ним и `server.behindProxy(true)`. См. [HTTPS](../reference/stdlib.md#https).
- [ ] **Ограничения:** `server.limitRequests(600, 60L)` для каждого клиента и `RateLimit` для входа в систему.
- [ ] **Лимиты времени** для каждого обращения к другому сервису: `Http::request("GET", url).timeoutSeconds(5)`.
- [ ] **Пул** для базы данных; размер выбран так, как описано в разделе [Базы данных](database.md).
- [ ] **`onion.lock`** добавлен в репозиторий, а то, что вы развёртываете, собирает [CI](../tools/github-actions.md).
- [ ] **Проверка остановки:** отправьте SIGTERM во время медленного запроса и убедитесь, что запрос завершился.

<!-- en: 0625fb2774 -->
## Что дальше

- [Веб-приложения](web-apps.md) и [Server](../reference/stdlib.md#server) в стандартной библиотеке
- [Отладка](debugging.md) - программа зависла или даёт сбой только в продакшене
