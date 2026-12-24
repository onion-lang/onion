<!-- en: 8c14eb61ff -->
# En production

Un service écrit en Onion est un seul jar qui n'a besoin que de Java. Cette page le mène de là jusqu'à un conteneur avec réglages, journaux, métriques et un arrêt propre.

<!-- en: 759397c2d2 -->
## Le service

Tout ce qui suit utilise ce `src/main.on` :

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

`Server::start(port)` écoute sur toutes les adresses, ce dont un conteneur a besoin. `Server::start("localhost", port)` n'est accessible que depuis la même machine.

<!-- en: b1f2833847 -->
## L'empaqueter

```console
$ onion package
Packaged /home/me/svc/target/svc-0.1.0.jar
$ java -jar target/svc-0.1.0.jar --port 8080
```

Le jar contient vos classes, les bibliothèques et le runtime d'Onion. Les fichiers hors de `src/`, comme la page de `web/`, n'y sont pas. Livrez-les à côté.

<!-- en: bf530949aa -->
## Réglages

| Nature | Où |
|---|---|
| Ce que l'exploitant choisit au démarrage, comme un port | Un paramètre de `main`. Il a un type, une valeur par défaut et une ligne dans `--help` |
| Ce qui diffère d'un environnement à l'autre, comme une adresse | Une variable d'environnement : `Config::getEnv("DB_URL", "...")` |
| Un secret | Une variable d'environnement sans valeur par défaut utilisable. Jamais le code source, un jar ou une option de ligne de commande |
| De nombreux réglages qui vont ensemble | Un fichier lu dans un enregistrement. Voir [Shapes](shapes.md) |

Lisez-les tous au début de `main`, dans un enregistrement. Un réglage manquant arrête alors le programme tout de suite, et non à la première requête qui en a besoin :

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

- `svcDbUrl` lit `SVC_DB_URL`. Un champ avec valeur par défaut, ou un `T?`, peut être omis.
- Une variable vide compte comme non définie.
- Dans un test, passez une map : `Config::env(Settings::doc(), ["SVC_DB_URL": "jdbc:h2:mem:"])`.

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

- **La seconde image n'a pas de compilateur**, seulement un environnement d'exécution Java et votre jar.
- **`MaxRAMPercentage`** donne au tas les trois quarts de la mémoire du conteneur. Sans indication, Java en prend un quart.
- **Gardez les crochets d'`ENTRYPOINT`.** Sans eux, un shell s'intercale, et le programme risque de ne jamais apprendre qu'il doit s'arrêter.
- Pour une application web, ajoutez `COPY web web` à la seconde image.

<!-- en: b6075cc531 -->
## Journaux

`Log` écrit sur la sortie d'erreur standard, où Docker, systemd et Kubernetes le recueillent :

| Variable | Valeur à donner |
|---|---|
| `ONION_LOG_FORMAT` | `json` : un objet par ligne, pour un collecteur de journaux |
| `ONION_LOG` | `info` en règle générale, `debug` quand vous cherchez quelque chose, `warn` pour ne voir que les problèmes |

```text
{"time":"2026-12-22T23:45:23.119+00:00","level":"info","message":"request","id":"e93a92977821b81a","method":"GET","path":"/health","status":200,"ms":31,"bytes":2,"client":"127.0.0.1"}
```

- `server.accessLog()` écrit cette ligne pour chaque requête. Une exception a une ligne avec le même `id`.
- Mettez aussi l'`id` sur vos propres lignes : `Log::info("paid", ["id": req.id(), "order": order])`.
- Journalisez des champs, pas des phrases, pour pouvoir les rechercher. Ne journalisez jamais un mot de passe ni un jeton.

<!-- en: aac4dc5980 -->
## Métriques

`server.metrics()` est le texte que lit Prometheus : requêtes par route et par statut, leur durée, connexions ouvertes et mémoire. Le service ci-dessus lui donne un port à part, pour que vous puissiez le cacher de l'extérieur.

Trois alertes pour commencer :

| Surveillez | Parce que |
|---|---|
| La part de `http_requests_total` dont le `status` est 500 ou plus | quelque chose est cassé |
| Le 95e centile de `http_request_duration_seconds` | quelque chose est lent |
| `http_requests_waiting` au-dessus de 0 pendant plusieurs minutes | tous les gestionnaires sont occupés |

<!-- en: 1e05161ac7 -->
## Contrôles de santé

| Route | Demande | En cas d'échec |
|---|---|---|
| `/health` | Le processus est-il vivant ? Elle ne doit pas interroger la base de données | le redémarrer |
| `/ready` | Peut-il travailler maintenant ? | ne lui envoyer aucune requête |

Si `/health` interrogeait la base de données, un seul problème de celle-ci redémarrerait toutes les copies de votre service.

Dans Kubernetes :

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
## Arrêter et déployer

Sur SIGTERM ou Ctrl-C, un serveur en `await()` n'accepte plus de connexions, termine les requêtes en cours et s'arrête. Un déploiement ne coupe personne.

- Il attend 5 secondes. `server.graceSeconds(20)` en accorde davantage. Restez sous la limite du système, qui est de 10 secondes dans Docker et de 30 dans Kubernetes.
- `server.onStop { db.close() }` ferme ce que les requêtes utilisaient, après la dernière. N'employez pas pour cela votre propre shutdown hook : il s'exécute alors que des requêtes sont encore en cours de traitement.
- Le code de sortie 143 est la fin normale après SIGTERM.

<!-- en: 8d3a7d3701 -->
## Travail en arrière-plan

`Concurrent::every` répète un travail dans le service, comme supprimer ce qui est périmé :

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

- Il s'exécute tout de suite, puis de nouveau quand la pause s'est écoulée depuis la fin de la dernière exécution. Les exécutions ne se chevauchent jamais.
- Une exécution qui lève une exception est journalisée comme une erreur, et le travail continue.
- `close()` attend l'exécution en cours. Dans un serveur, arrêtez le travail avant la base de données : `server.onStop { cleanup.close() }`, puis `server.onStop { db.close() }`.
- S'il y a plusieurs copies du service, chacune l'exécute. Laissez la base de données décider qui fait le travail, avec `select ... for update` dans une transaction.

<!-- en: 400a6d5db9 -->
## Sans conteneur

Une unité systemd fait la même chose sur une machine ordinaire :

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
## Avant le premier utilisateur

- [ ] **HTTPS :** un certificat dans le serveur lui-même, avec `Server::startHttps`, ou un proxy devant et `server.behindProxy(true)`. Voir [HTTPS](../reference/stdlib.md#https).
- [ ] **Limites :** `server.limitRequests(600, 60L)` pour chaque client, et `RateLimit` pour les connexions des utilisateurs.
- [ ] **Limites de temps** sur chaque appel à un autre service : `Http::request("GET", url).timeoutSeconds(5)`.
- [ ] **Un pool** pour la base de données, dimensionné comme l'explique [Bases de données](database.md).
- [ ] **`onion.lock`** est dans le dépôt, et la [CI](../tools/github-actions.md) construit ce que vous déployez.
- [ ] **Un test de l'arrêt :** envoyez SIGTERM pendant une requête lente, et vérifiez que la requête se termine.

<!-- en: 0625fb2774 -->
## Étapes suivantes

- [Applications web](web-apps.md) et [Server](../reference/stdlib.md#server) dans la bibliothèque standard
- [Débogage](debugging.md) - Un programme bloqué, ou qui n'échoue qu'en production
