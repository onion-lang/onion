<!-- en: 8c14eb61ff -->
# En producción

Un servicio escrito en Onion es un solo jar que únicamente necesita Java. Esta página lo lleva desde ahí hasta un contenedor con configuración, registros, métricas y una parada limpia.

<!-- en: 759397c2d2 -->
## El servicio

Todo lo que sigue usa este `src/main.on`:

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

`Server::start(port)` escucha en todas las direcciones, que es lo que necesita un contenedor. A `Server::start("localhost", port)` solo se puede acceder desde la misma máquina.

<!-- en: b1f2833847 -->
## Empaquetarlo

```console
$ onion package
Packaged /home/me/svc/target/svc-0.1.0.jar
$ java -jar target/svc-0.1.0.jar --port 8080
```

El jar contiene tus clases, las bibliotecas y el runtime de Onion. Los archivos fuera de `src/`, como la página de `web/`, no van dentro. Distribúyelos junto a él.

<!-- en: bf530949aa -->
## Configuración

| Tipo | Dónde |
|---|---|
| Lo que elige quien lo opera al arrancar, como un puerto | Un parámetro de `main`. Tiene un tipo, un valor por defecto y una línea en `--help` |
| Lo que cambia entre entornos, como una dirección | Una variable de entorno: `Config::getEnv("DB_URL", "...")` |
| Un secreto | Una variable de entorno sin un valor por defecto utilizable. Nunca el código fuente, un jar o una opción de línea de comandos |
| Muchos ajustes que van juntos | Un archivo leído como registro. Consulta [Shapes](shapes.md) |

Léelos todos al principio de `main`, en un registro. Así, si falta un ajuste, el programa se detiene de inmediato y no en la primera petición que lo necesite:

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

- `svcDbUrl` lee `SVC_DB_URL`. Un campo con valor por defecto, o un `T?`, se puede omitir.
- Una variable vacía cuenta como no definida.
- En una prueba, pasa un mapa: `Config::env(Settings::doc(), ["SVC_DB_URL": "jdbc:h2:mem:"])`.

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

- **La segunda imagen no tiene compilador**, solo un entorno de ejecución de Java y tu jar.
- **`MaxRAMPercentage`** da al heap tres cuartas partes de la memoria del contenedor. Java usa una cuarta parte si no se le indica otra cosa.
- **Conserva los corchetes de `ENTRYPOINT`.** Sin ellos queda un shell en medio, y puede que el programa nunca se entere de que debe parar.
- Para una aplicación web, añade `COPY web web` a la segunda imagen.

<!-- en: b6075cc531 -->
## Registros

`Log` escribe en la salida de error estándar, donde lo recogen Docker, systemd y Kubernetes:

| Variable | Ponle |
|---|---|
| `ONION_LOG_FORMAT` | `json`: un objeto por línea, para un recolector de registros |
| `ONION_LOG` | `info` como norma, `debug` mientras buscas algo, `warn` para ver solo los problemas |

```text
{"time":"2026-12-22T23:45:23.119+00:00","level":"info","message":"request","id":"e93a92977821b81a","method":"GET","path":"/health","status":200,"ms":31,"bytes":2,"client":"127.0.0.1"}
```

- `server.accessLog()` escribe esa línea para cada petición. Una excepción tiene una línea con el mismo `id`.
- Pon el `id` también en tus propias líneas: `Log::info("paid", ["id": req.id(), "order": order])`.
- Registra campos, no frases, para poder buscarlos. Nunca registres una contraseña ni un token.

<!-- en: aac4dc5980 -->
## Métricas

`server.metrics()` es el texto que lee Prometheus: peticiones por ruta y estado, cuánto tardaron, conexiones abiertas y memoria. El servicio de arriba le da un puerto propio, para que puedas ocultarlo del exterior.

Tres alertas para empezar:

| Vigila | Porque |
|---|---|
| La proporción de `http_requests_total` con un `status` de 500 o más | algo está roto |
| El percentil 95 de `http_request_duration_seconds` | algo va lento |
| `http_requests_waiting` por encima de 0 durante minutos | todos los manejadores están ocupados |

<!-- en: 1e05161ac7 -->
## Comprobaciones de estado

| Ruta | Pregunta | Cuando falla |
|---|---|---|
| `/health` | ¿Está vivo el proceso? No debe consultar la base de datos | reiniciarlo |
| `/ready` | ¿Puede hacer su trabajo ahora? | no enviarle peticiones |

Si `/health` consultara la base de datos, un solo problema de esta reiniciaría todas las copias de tu servicio.

En Kubernetes:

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
## Parar y desplegar

Con SIGTERM o Ctrl-C, un servidor en `await()` no acepta conexiones nuevas, termina las peticiones que tiene y finaliza. Un despliegue no corta a nadie.

- Espera 5 segundos. `server.graceSeconds(20)` permite más. Quédate por debajo del límite del sistema, que es de 10 segundos en Docker y de 30 en Kubernetes.
- `server.onStop { db.close() }` cierra lo que usaban las peticiones, después de la última. No uses para eso un shutdown hook propio: se ejecuta mientras aún se están respondiendo peticiones.
- El código de salida 143 es el final normal tras SIGTERM.

<!-- en: 8d3a7d3701 -->
## Trabajo en segundo plano

`Concurrent::every` repite un trabajo dentro del servicio, como borrar lo que ha caducado:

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

- Se ejecuta de inmediato, y otra vez cuando ha pasado la pausa desde el final de la última ejecución. Las ejecuciones nunca se solapan.
- Una ejecución que lanza una excepción se registra como error, y el trabajo continúa.
- `close()` espera a la ejecución en curso. En un servidor, detén el trabajo antes que la base de datos: `server.onStop { cleanup.close() }` y luego `server.onStop { db.close() }`.
- Si hay varias copias del servicio, cada una lo ejecuta. Deja que la base de datos decida quién hace el trabajo, con `select ... for update` en una transacción.

<!-- en: 400a6d5db9 -->
## Sin contenedor

Una unidad de systemd hace lo mismo en una máquina corriente:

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
## Antes del primer usuario

- [ ] **HTTPS:** un certificado en el propio servidor, con `Server::startHttps`, o un proxy delante y `server.behindProxy(true)`. Consulta [HTTPS](../reference/stdlib.md#https).
- [ ] **Límites:** `server.limitRequests(600, 60L)` para cada cliente, y `RateLimit` para los inicios de sesión.
- [ ] **Límites de tiempo** en cada llamada a otro servicio: `Http::request("GET", url).timeoutSeconds(5)`.
- [ ] **Un pool** para la base de datos, con el tamaño que describe [Bases de datos](database.md).
- [ ] **`onion.lock`** está en el repositorio, y la [CI](../tools/github-actions.md) construye lo que despliegas.
- [ ] **Una prueba de la parada:** envía SIGTERM durante una petición lenta y comprueba que la petición termina.

<!-- en: 0625fb2774 -->
## Próximos pasos

- [Aplicaciones web](web-apps.md) y [Server](../reference/stdlib.md#server) en la biblioteca estándar
- [Depuración](debugging.md) - Un programa que se cuelga, o que solo falla en producción
