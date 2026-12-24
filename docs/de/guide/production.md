<!-- en: 8c14eb61ff -->
# Im Produktivbetrieb

Ein in Onion geschriebener Dienst ist ein einziges Jar, das nur Java braucht. Diese Seite führt von dort zu einem Container mit Einstellungen, Logs, Metriken und sauberem Stopp.

<!-- en: 759397c2d2 -->
## Der Dienst

Alles Weitere verwendet dieses `src/main.on`:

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

`Server::start(port)` lauscht auf allen Adressen, und das braucht ein Container. `Server::start("localhost", port)` ist nur vom selben Rechner aus erreichbar.

<!-- en: b1f2833847 -->
## Verpacken

```console
$ onion package
Packaged /home/me/svc/target/svc-0.1.0.jar
$ java -jar target/svc-0.1.0.jar --port 8080
```

Das Jar enthält Ihre Klassen, die Bibliotheken und die Laufzeitumgebung von Onion. Dateien außerhalb von `src/`, etwa die Seite in `web/`, sind nicht darin. Liefern Sie sie daneben aus.

<!-- en: bf530949aa -->
## Einstellungen

| Art | Ort |
|---|---|
| Was der Betreiber beim Start wählt, etwa ein Port | Ein Parameter von `main`. Er hat einen Typ, einen Standardwert und eine Zeile in `--help` |
| Was sich je nach Umgebung unterscheidet, etwa eine Adresse | Eine Umgebungsvariable: `Config::getEnv("DB_URL", "...")` |
| Ein Geheimnis | Eine Umgebungsvariable ohne brauchbaren Standardwert. Nie der Quelltext, ein Jar oder eine Kommandozeilenoption |
| Viele Einstellungen, die zusammengehören | Eine Datei, in ein Record eingelesen. Siehe [Shapes](shapes.md) |

Lesen Sie alle am Anfang von `main` in ein Record ein. Fehlt eine Einstellung, hält das Programm dann sofort an und nicht erst bei der ersten Anfrage, die sie braucht:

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

- `svcDbUrl` liest `SVC_DB_URL`. Ein Feld mit Standardwert oder ein `T?` darf fehlen.
- Eine leere Variable gilt als nicht gesetzt.
- Übergeben Sie in einem Test eine Map: `Config::env(Settings::doc(), ["SVC_DB_URL": "jdbc:h2:mem:"])`.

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

- **Das zweite Image hat keinen Compiler,** nur eine Java-Laufzeitumgebung und Ihr Jar.
- **`MaxRAMPercentage`** gibt dem Heap drei Viertel des Container-Speichers. Ohne Angabe nimmt Java ein Viertel.
- **Behalten Sie die Klammern von `ENTRYPOINT` bei.** Ohne sie steht eine Shell dazwischen, und das Programm erfährt womöglich nie, dass es anhalten soll.
- Ergänzen Sie für eine Webanwendung `COPY web web` im zweiten Image.

<!-- en: b6075cc531 -->
## Logs

`Log` schreibt auf die Standardfehlerausgabe, wo Docker, systemd und Kubernetes es einsammeln:

| Variable | Setzen Sie sie auf |
|---|---|
| `ONION_LOG_FORMAT` | `json`: ein Objekt pro Zeile, für einen Log-Sammler |
| `ONION_LOG` | `info` in der Regel, `debug` während einer Fehlersuche, `warn` nur für Probleme |

```text
{"time":"2026-12-22T23:45:23.119+00:00","level":"info","message":"request","id":"e93a92977821b81a","method":"GET","path":"/health","status":200,"ms":31,"bytes":2,"client":"127.0.0.1"}
```

- `server.accessLog()` schreibt diese Zeile für jede Anfrage. Eine Exception hat eine Zeile mit derselben `id`.
- Nehmen Sie die `id` auch in Ihre eigenen Zeilen auf: `Log::info("paid", ["id": req.id(), "order": order])`.
- Protokollieren Sie Felder, keine Sätze, damit Sie danach suchen können. Protokollieren Sie nie ein Passwort oder ein Token.

<!-- en: aac4dc5980 -->
## Metriken

`server.metrics()` ist der Text, den Prometheus liest: Anfragen nach Route und Status, ihre Dauer, offene Verbindungen und Speicher. Der Dienst oben gibt ihm einen eigenen Port, damit Sie ihn nach außen verbergen können.

Drei Alarme für den Anfang:

| Beobachten Sie | Denn |
|---|---|
| Den Anteil von `http_requests_total` mit einem `status` von 500 oder mehr | etwas ist kaputt |
| Das 95. Perzentil von `http_request_duration_seconds` | etwas ist langsam |
| `http_requests_waiting` minutenlang über 0 | alle Handler sind beschäftigt |

<!-- en: 1e05161ac7 -->
## Health-Checks

| Route | Fragt | Bei Fehlschlag |
|---|---|---|
| `/health` | Lebt der Prozess? Sie darf die Datenbank nicht fragen | neu starten |
| `/ready` | Kann er jetzt arbeiten? | keine Anfragen mehr schicken |

Würde `/health` die Datenbank fragen, so würde ein einziges Datenbankproblem jede Kopie Ihres Dienstes neu starten.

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

<!-- en: 7afc01d2d7 -->
## Anhalten und ausliefern

Bei SIGTERM oder Strg-C nimmt ein Server in `await()` keine neuen Verbindungen an, beendet die laufenden Anfragen und hört auf. Ein Deployment bricht bei niemandem ab.

- Er wartet 5 Sekunden. `server.graceSeconds(20)` erlaubt mehr. Bleiben Sie unter der Grenze des Systems: 10 Sekunden in Docker, 30 in Kubernetes.
- `server.onStop { db.close() }` schließt nach der letzten Anfrage, was die Anfragen benutzt haben. Verwenden Sie dafür keinen eigenen Shutdown-Hook: Er läuft, während noch Anfragen beantwortet werden.
- Der Exit-Code 143 ist nach SIGTERM das normale Ende.

<!-- en: 8d3a7d3701 -->
## Arbeit im Hintergrund

`Concurrent::every` wiederholt eine Arbeit im Dienst, etwa das Löschen veralteter Daten:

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

- Sie läuft sofort und dann wieder, wenn seit dem Ende des letzten Laufs die Pause vergangen ist. Läufe überschneiden sich nie.
- Ein Lauf, der eine Exception wirft, wird als Fehler protokolliert, und die Arbeit geht weiter.
- `close()` wartet auf den laufenden Durchgang. Halten Sie in einem Server die Arbeit vor der Datenbank an: `server.onStop { cleanup.close() }`, dann `server.onStop { db.close() }`.
- Bei mehreren Kopien des Dienstes führt jede sie aus. Lassen Sie die Datenbank entscheiden, wer die Arbeit macht, mit `select ... for update` in einer Transaktion.

<!-- en: 400a6d5db9 -->
## Ohne Container

Eine systemd-Unit leistet auf einem gewöhnlichen Rechner dasselbe:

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
## Vor dem ersten Benutzer

- [ ] **HTTPS:** ein Zertifikat im Server selbst, mit `Server::startHttps`, oder ein Proxy davor und `server.behindProxy(true)`. Siehe [HTTPS](../reference/stdlib.md#https).
- [ ] **Begrenzungen:** `server.limitRequests(600, 60L)` für jeden Client und `RateLimit` für Anmeldungen.
- [ ] **Zeitlimits** bei jedem Aufruf eines anderen Dienstes: `Http::request("GET", url).timeoutSeconds(5)`.
- [ ] **Ein Pool** für die Datenbank, bemessen wie unter [Datenbanken](database.md) beschrieben.
- [ ] **`onion.lock`** ist eingecheckt, und die [CI](../tools/github-actions.md) baut, was Sie ausliefern.
- [ ] **Ein Test des Stopps:** Senden Sie während einer langsamen Anfrage SIGTERM und prüfen Sie, dass die Anfrage zu Ende geführt wird.

<!-- en: 0625fb2774 -->
## Nächste Schritte

- [Webanwendungen](web-apps.md) und [Server](../reference/stdlib.md#server) in der Standardbibliothek
- [Debuggen](debugging.md) - Ein Programm, das hängt oder nur im Produktivbetrieb scheitert
