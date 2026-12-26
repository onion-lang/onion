# Running in Production

A service written in Onion is one jar that needs only Java. This page takes it from there to a container
with settings, logs, metrics and a clean stop.

## The service

Everything below uses this `src/main.on`:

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

`Server::start(port)` listens on every address, which a container needs. `Server::start("localhost", port)`
can only be reached from the same machine.

## Package it

```console
$ onion package
Packaged /home/me/svc/target/svc-0.1.0.jar
$ java -jar target/svc-0.1.0.jar --port 8080
```

The jar holds your classes, the libraries and Onion's runtime. Files outside `src/`, such as the page in
`web/`, are not in it. Ship them next to it.

## Settings

| Kind | Where |
|---|---|
| What an operator chooses at the start, such as a port | A parameter of `main`. It has a type, a default and a line in `--help` |
| What differs between environments, such as an address | An environment variable: `Config::getEnv("DB_URL", "...")` |
| A secret | An environment variable without a usable default. Never the source, a jar or a flag |
| Many settings that belong together | A file, read into a record. See [Shapes](shapes.md) |

Read them all at the start of `main`, into a record. A missing setting then stops the program at once, not at the first
request that needs it:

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

- `svcDbUrl` reads `SVC_DB_URL`. A field with a default, or a `T?`, may be left out.
- An empty variable counts as not set.
- In a test, pass a map: `Config::env(Settings::doc(), ["SVC_DB_URL": "jdbc:h2:mem:"])`.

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

- **The second image has no compiler**, only a Java runtime and your jar.
- **`MaxRAMPercentage`** gives the heap three quarters of the container's memory. Java takes a quarter
  unless told otherwise.
- **Keep the brackets of `ENTRYPOINT`.** Without them a shell stands in between, and the program may never
  hear that it should stop.
- For a web app, add `COPY web web` to the second image.

## Logs

`Log` writes to standard error, where Docker, systemd and Kubernetes collect it:

| Variable | Set it to |
|---|---|
| `ONION_LOG_FORMAT` | `json`: one object a line, for a log collector |
| `ONION_LOG` | `info` as a rule, `debug` while you look for something, `warn` for problems only |

```text
{"time":"2026-12-22T23:45:23.119+00:00","level":"info","message":"request","id":"e93a92977821b81a","method":"GET","path":"/health","status":200,"ms":31,"bytes":2,"client":"127.0.0.1"}
```

- `server.accessLog()` writes that line for every request. An exception has a line with the same `id`.
- Put the `id` on your own lines too: `Log::info("paid", ["id": req.id(), "order": order])`.
- Log fields, not sentences, so that you can search for them. Never log a password or a token.

## Metrics

`server.metrics()` is the text Prometheus reads: requests by route and status, how long they took, open
connections and memory. The service above gives it a port of its own, so that you can keep it from the
outside.

Three alerts to begin with:

| Watch | Because |
|---|---|
| The share of `http_requests_total` with a `status` of 500 or more | something is broken |
| The 95th percentile of `http_request_duration_seconds` | something is slow |
| `http_requests_waiting` above 0 for minutes | all handlers are busy |

## Health checks

| Route | Asks | When it fails |
|---|---|---|
| `/health` | Is the process alive? It must not ask the database | restart it |
| `/ready` | Can it do its work now? | send it no requests |

If `/health` asked the database, one database problem would restart every copy of your service.

In Kubernetes:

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

## Stopping and deploying

On SIGTERM or Ctrl-C, a server in `await()` takes no new connections, finishes the requests it has, and
ends. A deployment cuts nobody off.

- It waits 5 seconds. `server.graceSeconds(20)` allows more. Stay below the limit of the system, which is 10
  seconds in Docker and 30 in Kubernetes.
- `server.onStop { db.close() }` closes what the requests used, after the last one. Do not use a shutdown
  hook of your own for that: it runs while requests are still being answered.
- Exit code 143 is the normal end after SIGTERM.

## Work in the background

`Concurrent::every` repeats work inside the service, such as deleting what is out of date:

<!-- onion-example: run -->
```onion
val runs = Concurrent::counter()
val cleanup = Concurrent::every(20L) { runs.increment() }

Timing::sleep(500L)     // the service does its work
cleanup.close()
println(runs.get() > 1L)
```
<!-- onion-output: stdout -->
```text
true
```

- It runs at once, and again when the pause has passed since the last run ended. Runs never overlap.
- A run that throws is logged as an error, and the work goes on.
- `close()` waits for the run in progress. In a server, stop the work before the database:
  `server.onStop { cleanup.close() }`, then `server.onStop { db.close() }`.
- For given times, write them as in a crontab: `Cron::run("30 3 * * *") { backup() }`. It is closed the same way.
- With several copies of the service, each one runs it. Let the database decide who does the work, with
  `select ... for update` in a transaction.

## Without a container

A systemd unit does the same on a plain machine:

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

## Before the first user

- [ ] **HTTPS:** a certificate in the server itself, with `Server::startHttps`, or a proxy in front and
  `server.behindProxy(true)`. See [HTTPS](../reference/stdlib.md#https).
- [ ] **Limits:** `server.limitRequests(600, 60L)` for each client, and `RateLimit` for logins.
- [ ] **Time limits** on every call to another service: `Http::request("GET", url).timeoutSeconds(5)`.
- [ ] **A pool** for the database, sized as [Databases](database.md) describes.
- [ ] **`onion.lock`** is committed, and [CI](../tools/github-actions.md) builds what you deploy.
- [ ] **A test of the stop:** send SIGTERM during a slow request, and see the request finish.

## Next Steps

- [Web Apps](web-apps.md) and [Server](../reference/stdlib.md#server) in the standard library
- [Debugging](debugging.md) - A program that hangs, or fails only in production
