<!-- en: 8c14eb61ff -->
# Em produção

Um serviço escrito em Onion é um único jar que só precisa de Java. Esta página o leva daí até um contêiner com configurações, logs, métricas e uma parada limpa.

<!-- en: 759397c2d2 -->
## O serviço

Tudo o que segue usa este `src/main.on`:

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

`Server::start(port)` escuta em todos os endereços, e é disso que um contêiner precisa. `Server::start("localhost", port)` só pode ser acessado da mesma máquina.

<!-- en: b1f2833847 -->
## Empacotar

```console
$ onion package
Packaged /home/me/svc/target/svc-0.1.0.jar
$ java -jar target/svc-0.1.0.jar --port 8080
```

O jar contém suas classes, as bibliotecas e o runtime do Onion. Arquivos fora de `src/`, como a página em `web/`, não vão dentro dele. Distribua-os ao lado do jar.

<!-- en: bf530949aa -->
## Configurações

| Tipo | Onde |
|---|---|
| O que quem opera escolhe ao iniciar, como uma porta | Um parâmetro de `main`. Ele tem um tipo, um valor padrão e uma linha em `--help` |
| O que muda entre ambientes, como um endereço | Uma variável de ambiente: `Config::getEnv("DB_URL", "...")` |
| Um segredo | Uma variável de ambiente sem valor padrão utilizável. Nunca o código-fonte, um jar ou uma opção de linha de comando |
| Muitas configurações que andam juntas | Um arquivo lido como registro. Veja [Shapes](shapes.md) |

Leia todas no início de `main`, em um registro. Assim, se faltar uma configuração, o programa para na hora, e não na primeira requisição que precisar dela:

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

- `svcDbUrl` lê `SVC_DB_URL`. Um campo com valor padrão, ou um `T?`, pode ser omitido.
- Uma variável vazia conta como não definida.
- Em um teste, passe um mapa: `Config::env(Settings::doc(), ["SVC_DB_URL": "jdbc:h2:mem:"])`.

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

- **A segunda imagem não tem compilador**, só um ambiente de execução Java e o seu jar.
- **`MaxRAMPercentage`** dá ao heap três quartos da memória do contêiner. O Java usa um quarto se não for instruído de outra forma.
- **Mantenha os colchetes de `ENTRYPOINT`.** Sem eles, um shell fica no meio, e o programa pode nunca saber que deve parar.
- Para uma aplicação web, acrescente `COPY web web` à segunda imagem.

<!-- en: b6075cc531 -->
## Logs

`Log` escreve na saída de erro padrão, onde Docker, systemd e Kubernetes o coletam:

| Variável | Defina como |
|---|---|
| `ONION_LOG_FORMAT` | `json`: um objeto por linha, para um coletor de logs |
| `ONION_LOG` | `info` como regra, `debug` enquanto você procura algo, `warn` para ver só os problemas |

```text
{"time":"2026-12-22T23:45:23.119+00:00","level":"info","message":"request","id":"e93a92977821b81a","method":"GET","path":"/health","status":200,"ms":31,"bytes":2,"client":"127.0.0.1"}
```

- `server.accessLog()` escreve essa linha para cada requisição. Uma exceção tem uma linha com o mesmo `id`.
- Ponha o `id` também nas suas próprias linhas: `Log::info("paid", ["id": req.id(), "order": order])`.
- Registre campos, não frases, para poder pesquisá-los. Nunca registre uma senha nem um token.

<!-- en: aac4dc5980 -->
## Métricas

`server.metrics()` é o texto que o Prometheus lê: requisições por rota e status, quanto demoraram, conexões abertas e memória. O serviço acima dá a ele uma porta própria, para que você possa escondê-la de fora.

Três alertas para começar:

| Observe | Porque |
|---|---|
| A proporção de `http_requests_total` com `status` 500 ou maior | algo está quebrado |
| O percentil 95 de `http_request_duration_seconds` | algo está lento |
| `http_requests_waiting` acima de 0 por minutos | todos os manipuladores estão ocupados |

<!-- en: 1e05161ac7 -->
## Verificações de saúde

| Rota | Pergunta | Quando falha |
|---|---|---|
| `/health` | O processo está vivo? Ela não deve consultar o banco de dados | reiniciá-lo |
| `/ready` | Ele consegue trabalhar agora? | não enviar requisições a ele |

Se `/health` consultasse o banco de dados, um único problema nele reiniciaria todas as cópias do seu serviço.

No Kubernetes:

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
## Parar e implantar

Com SIGTERM ou Ctrl-C, um servidor em `await()` não aceita conexões novas, termina as requisições que tem e encerra. Uma implantação não derruba ninguém.

- Ele espera 5 segundos. `server.graceSeconds(20)` permite mais. Fique abaixo do limite do sistema, que é de 10 segundos no Docker e 30 no Kubernetes.
- `server.onStop { db.close() }` fecha o que as requisições usavam, depois da última. Não use um shutdown hook próprio para isso: ele é executado enquanto requisições ainda estão sendo respondidas.
- O código de saída 143 é o fim normal após SIGTERM.

<!-- en: 8d3a7d3701 -->
## Trabalho em segundo plano

`Concurrent::every` repete um trabalho dentro do serviço, como apagar o que está vencido:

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

- Ele é executado na hora, e de novo quando passa a pausa desde o fim da última execução. As execuções nunca se sobrepõem.
- Uma execução que lança uma exceção é registrada como erro, e o trabalho continua.
- `close()` espera a execução em andamento. Em um servidor, pare o trabalho antes do banco de dados: `server.onStop { cleanup.close() }` e depois `server.onStop { db.close() }`.
- Com várias cópias do serviço, cada uma o executa. Deixe o banco de dados decidir quem faz o trabalho, com `select ... for update` em uma transação.

<!-- en: 400a6d5db9 -->
## Sem contêiner

Uma unidade do systemd faz o mesmo em uma máquina comum:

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
## Antes do primeiro usuário

- [ ] **HTTPS:** um certificado no próprio servidor, com `Server::startHttps`, ou um proxy na frente e `server.behindProxy(true)`. Veja [HTTPS](../reference/stdlib.md#https).
- [ ] **Limites:** `server.limitRequests(600, 60L)` para cada cliente, e `RateLimit` para logins.
- [ ] **Limites de tempo** em cada chamada a outro serviço: `Http::request("GET", url).timeoutSeconds(5)`.
- [ ] **Um pool** para o banco de dados, com o tamanho descrito em [Bancos de dados](database.md).
- [ ] **`onion.lock`** está no repositório, e a [CI](../tools/github-actions.md) compila o que você implanta.
- [ ] **Um teste da parada:** envie SIGTERM durante uma requisição lenta e veja a requisição terminar.

<!-- en: 0625fb2774 -->
## Próximos passos

- [Aplicações web](web-apps.md) e [Server](../reference/stdlib.md#server) na biblioteca padrão
- [Depuração](debugging.md) - Um programa que trava, ou que só falha em produção
