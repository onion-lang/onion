<!-- en: 8c14eb61ff -->
# Esecuzione in produzione

Un servizio scritto in Onion è un solo jar che richiede solo Java. Questa pagina parte da lì e arriva a un container con impostazioni, log, metriche e un arresto pulito.

<!-- en: 759397c2d2 -->
## Il servizio

Tutto ciò che segue usa questo `src/main.on`:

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

`Server::start(port)` ascolta su tutti gli indirizzi, come serve a un container. `Server::start("localhost", port)` è raggiungibile solo dalla stessa macchina.

<!-- en: b1f2833847 -->
## Creare il pacchetto

```console
$ onion package
Packaged /home/me/svc/target/svc-0.1.0.jar
$ java -jar target/svc-0.1.0.jar --port 8080
```

Il jar contiene le tue classi, le librerie e il runtime di Onion. I file fuori da `src/`, come la pagina in `web/`, non ci sono. Distribuiscili accanto al jar.

<!-- en: bf530949aa -->
## Impostazioni

| Genere | Dove |
|---|---|
| Ciò che un operatore sceglie all'avvio, come una porta | Un parametro di `main`. Ha un tipo, un valore predefinito e una riga in `--help` |
| Ciò che cambia tra gli ambienti, come un indirizzo | Una variabile d'ambiente: `Config::getEnv("DB_URL", "...")` |
| Un dato segreto | Una variabile d'ambiente senza un valore predefinito utilizzabile. Mai nel sorgente, in un jar o in un flag |
| Molte impostazioni che vanno insieme | Un file, letto in un record. Vedi [Shape](shapes.md) |

Leggile tutte all'inizio di `main`, in un record. Se ne manca una, il programma si ferma subito, non alla prima richiesta che ne ha bisogno:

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

- `svcDbUrl` legge `SVC_DB_URL`. Un campo con un valore predefinito, o un `T?`, si può omettere.
- Una variabile vuota conta come non impostata.
- In un test, passa una map: `Config::env(Settings::doc(), ["SVC_DB_URL": "jdbc:h2:mem:"])`.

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

- **La seconda immagine non ha il compilatore**, solo un runtime Java e il tuo jar.
- **`MaxRAMPercentage`** dà allo heap tre quarti della memoria del container. Altrimenti Java ne prende un quarto.
- **Mantieni le parentesi quadre di `ENTRYPOINT`.** Senza, in mezzo c'è una shell, e il programma potrebbe non sapere mai che deve fermarsi.
- Per un'applicazione web, aggiungi `COPY web web` alla seconda immagine.

<!-- en: b6075cc531 -->
## Log

`Log` scrive sullo standard error, dove Docker, systemd e Kubernetes lo raccolgono:

| Variabile | Impostala a |
|---|---|
| `ONION_LOG_FORMAT` | `json`: un oggetto per riga, per un raccoglitore di log |
| `ONION_LOG` | `info` di norma, `debug` mentre cerchi qualcosa, `warn` solo per i problemi |

```text
{"time":"2026-12-22T23:45:23.119+00:00","level":"info","message":"request","id":"e93a92977821b81a","method":"GET","path":"/health","status":200,"ms":31,"bytes":2,"client":"127.0.0.1"}
```

- `server.accessLog()` scrive quella riga per ogni richiesta. Un'eccezione ha una riga con lo stesso `id`.
- Metti l'`id` anche nelle tue righe: `Log::info("paid", ["id": req.id(), "order": order])`.
- Registra campi, non frasi, così puoi cercarli. Non registrare mai una password o un token.

<!-- en: aac4dc5980 -->
## Metriche

`server.metrics()` è il testo che legge Prometheus: richieste per route e stato, la loro durata, connessioni aperte e memoria. Il servizio qui sopra gli dà una porta propria, così puoi tenerlo nascosto dall'esterno.

Tre allarmi per cominciare:

| Osserva | Perché |
|---|---|
| La quota di `http_requests_total` con `status` da 500 in su | qualcosa è rotto |
| Il 95º percentile di `http_request_duration_seconds` | qualcosa è lento |
| `http_requests_waiting` sopra 0 per minuti | tutti gli handler sono occupati |

<!-- en: 1e05161ac7 -->
## Controlli di salute

| Route | Domanda | Quando fallisce |
|---|---|---|
| `/health` | Il processo è vivo? Non deve interrogare il database | riavviarlo |
| `/ready` | Può lavorare adesso? | non inviargli richieste |

Se `/health` interrogasse il database, un solo problema del database riavvierebbe ogni copia del servizio.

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
## Arresto e deploy

Con SIGTERM o Ctrl-C, un server in `await()` non accetta nuove connessioni, finisce le richieste in corso e termina. Un deploy non interrompe nessuno.

- Attende 5 secondi. `server.graceSeconds(20)` ne concede di più. Resta sotto il limite del sistema, che è di 10 secondi in Docker e 30 in Kubernetes.
- `server.onStop { db.close() }` chiude ciò che le richieste usavano, dopo l'ultima. Non usare un tuo shutdown hook per questo: viene eseguito mentre si risponde ancora alle richieste.
- Il codice di uscita 143 è la fine normale dopo SIGTERM.

<!-- en: 8d3a7d3701 -->
## Lavoro in background

`Concurrent::every` ripete un lavoro dentro il servizio, come eliminare ciò che è scaduto:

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

- Parte subito, e di nuovo quando è trascorsa la pausa dalla fine dell'ultima esecuzione. Le esecuzioni non si sovrappongono mai.
- Un'esecuzione che lancia un'eccezione viene registrata come errore, e il lavoro continua.
- `close()` attende l'esecuzione in corso. In un server, ferma il lavoro prima del database: `server.onStop { cleanup.close() }`, poi `server.onStop { db.close() }`.
- Con più copie del servizio, ognuna lo esegue. Lascia decidere al database chi fa il lavoro, con `select ... for update` in una transazione.

<!-- en: 400a6d5db9 -->
## Senza container

Una unit di systemd fa lo stesso su una macchina normale:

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
## Prima del primo utente

- [ ] **HTTPS:** un certificato nel server stesso, con `Server::startHttps`, oppure un proxy davanti e `server.behindProxy(true)`. Vedi [HTTPS](../reference/stdlib.md#https).
- [ ] **Limiti:** `server.limitRequests(600, 60L)` per ogni client, e `RateLimit` per gli accessi.
- [ ] **Limiti di tempo** per ogni chiamata a un altro servizio: `Http::request("GET", url).timeoutSeconds(5)`.
- [ ] **Un pool** per il database, dimensionato come descritto in [Database](database.md).
- [ ] **`onion.lock`** è nel repository, e la [CI](../tools/github-actions.md) costruisce ciò che distribuisci.
- [ ] **Una prova dell'arresto:** invia SIGTERM durante una richiesta lenta e verifica che la richiesta finisca.

<!-- en: 0625fb2774 -->
## Prossimi passi

- [Applicazioni web](web-apps.md) e [Server](../reference/stdlib.md#server) nella libreria standard
- [Debug](debugging.md) - Un programma che si blocca, o che fallisce solo in produzione
