<!-- en: 8c14eb61ff -->
# Canlı Ortamda Çalıştırma

Onion ile yazılmış bir hizmet, yalnızca Java isteyen tek bir jar'dır. Bu sayfa oradan başlar ve ayarları, günlükleri, ölçümleri ve temiz bir duruşu olan bir konteynere ulaşır.

<!-- en: 759397c2d2 -->
## Hizmet

Aşağıdaki her şey bu `src/main.on`'u kullanır:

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

`Server::start(port)` tüm adresleri dinler; konteynere gereken budur. `Server::start("localhost", port)`'a yalnızca aynı makineden ulaşılır.

<!-- en: b1f2833847 -->
## Paketleme

```console
$ onion package
Packaged /home/me/svc/target/svc-0.1.0.jar
$ java -jar target/svc-0.1.0.jar --port 8080
```

Jar; sınıflarınızı, kütüphaneleri ve Onion'ın çalışma zamanını içerir. `web/` içindeki sayfa gibi `src/` dışındaki dosyalar içinde değildir. Onları jar'ın yanında dağıtın.

<!-- en: bf530949aa -->
## Ayarlar

| Tür | Yer |
|---|---|
| İşletenin başlangıçta seçtiği, örneğin bir port | `main`'in bir parametresi. Tipi, varsayılanı ve `--help`'te bir satırı vardır |
| Ortamlar arasında değişen, örneğin bir adres | Bir ortam değişkeni: `Config::getEnv("DB_URL", "...")` |
| Gizli bir bilgi | Kullanılabilir varsayılanı olmayan bir ortam değişkeni. Asla kaynak, jar veya bayrak değil |
| Birbirine ait çok sayıda ayar | Record'a okunan bir dosya. [Shape'ler](shapes.md) sayfasına bakın |

Hepsini `main`'in başında bir record'a okuyun. Eksik bir ayar o zaman programı, onu gerektiren ilk istekte değil, hemen durdurur:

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

- `svcDbUrl`, `SVC_DB_URL`'i okur. Varsayılanı olan bir alan veya `T?` verilmeyebilir.
- Boş bir değişken ayarlanmamış sayılır.
- Testte bir map geçirin: `Config::env(Settings::doc(), ["SVC_DB_URL": "jdbc:h2:mem:"])`.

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

- **İkinci imajda derleyici yoktur**, yalnızca Java çalışma zamanı ve jar'ınız vardır.
- **`MaxRAMPercentage`**, konteyner belleğinin dörtte üçünü heap'e verir. Aksi söylenmedikçe Java dörtte birini alır.
- **`ENTRYPOINT`'in köşeli parantezlerini koruyun.** Olmazsa araya bir kabuk girer ve program durması gerektiğini hiç duymayabilir.
- Web uygulaması için ikinci imaja `COPY web web` ekleyin.

<!-- en: b6075cc531 -->
## Günlükler

`Log`, Docker, systemd ve Kubernetes'in topladığı standart hataya yazar:

| Değişken | Vereceğiniz değer |
|---|---|
| `ONION_LOG_FORMAT` | `json`: günlük toplayıcı için satır başına bir nesne |
| `ONION_LOG` | kural olarak `info`, bir şey ararken `debug`, yalnızca sorunlar için `warn` |

```text
{"time":"2026-12-22T23:45:23.119+00:00","level":"info","message":"request","id":"e93a92977821b81a","method":"GET","path":"/health","status":200,"ms":31,"bytes":2,"client":"127.0.0.1"}
```

- `server.accessLog()` o satırı her istek için yazar. İstisnanın aynı `id`'li bir satırı olur.
- `id`'yi kendi satırlarınıza da koyun: `Log::info("paid", ["id": req.id(), "order": order])`.
- Arayabilmek için cümle değil, alan yazın. Asla parola veya token yazmayın.

<!-- en: aac4dc5980 -->
## Ölçümler

`server.metrics()`, Prometheus'un okuduğu metindir: yola ve duruma göre istekler, süreleri, açık bağlantılar ve bellek. Yukarıdaki hizmet ona ayrı bir port verir; böylece onu dışarıya kapalı tutabilirsiniz.

Başlangıç için üç uyarı:

| İzleyin | Çünkü |
|---|---|
| `http_requests_total` içinde `status`'u 500 ve üstü olanların payı | bir şey bozuk |
| `http_request_duration_seconds`'ın 95. yüzdelik değeri | bir şey yavaş |
| dakikalarca 0'ın üstünde kalan `http_requests_waiting` | tüm işleyiciler meşgul |

<!-- en: 1e05161ac7 -->
## Sağlık denetimleri

| Yol | Sorduğu | Başarısız olunca |
|---|---|---|
| `/health` | Süreç yaşıyor mu? Veritabanına sormamalıdır | yeniden başlatılır |
| `/ready` | Şu anda işini yapabilir mi? | ona istek gönderilmez |

`/health` veritabanına sorsaydı tek bir veritabanı sorunu hizmetinizin tüm kopyalarını yeniden başlatırdı.

Kubernetes'te:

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
## Durdurma ve dağıtım

SIGTERM veya Ctrl-C geldiğinde `await()` içindeki sunucu yeni bağlantı almaz, elindeki istekleri bitirir ve sona erer. Dağıtım kimsenin isteğini kesmez.

- 5 saniye bekler. `server.graceSeconds(20)` daha fazlasına izin verir. Sistemin sınırının altında kalın: Docker'da 10, Kubernetes'te 30 saniye.
- `server.onStop { db.close() }`, isteklerin kullandığını son istekten sonra kapatır. Bunun için kendi shutdown hook'unuzu kullanmayın: istekler hâlâ yanıtlanırken çalışır.
- 143 çıkış kodu, SIGTERM'den sonraki olağan bitiştir.

<!-- en: 8d3a7d3701 -->
## Arka plandaki işler

`Concurrent::every`, hizmetin içinde bir işi yineler; örneğin süresi geçmiş olanları silmeyi:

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

- Hemen çalışır ve son çalışma bittikten sonra ara süre geçince yeniden çalışır. Çalışmalar asla çakışmaz.
- İstisna fırlatan bir çalışma hata olarak günlüğe yazılır ve iş sürer.
- `close()`, süren çalışmayı bekler. Sunucuda işi veritabanından önce durdurun: önce `server.onStop { cleanup.close() }`, sonra `server.onStop { db.close() }`.
- Hizmetin birden çok kopyası varsa her biri onu çalıştırır. İşi kimin yapacağına, bir işlem içindeki `select ... for update` ile veritabanı karar versin.

<!-- en: 400a6d5db9 -->
## Konteyner olmadan

Sıradan bir makinede aynısını bir systemd birimi yapar:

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
## İlk kullanıcıdan önce

- [ ] **HTTPS:** `Server::startHttps` ile sunucunun kendisinde bir sertifika veya önde bir vekil sunucu ve `server.behindProxy(true)`. [HTTPS](../reference/stdlib.md#https) bölümüne bakın.
- [ ] **Sınırlar:** her istemci için `server.limitRequests(600, 60L)`, girişler için `RateLimit`.
- [ ] Başka bir hizmete yapılan her çağrıda **süre sınırları**: `Http::request("GET", url).timeoutSeconds(5)`.
- [ ] Veritabanı için, [Veritabanları](database.md) sayfasının anlattığı boyutta **bir havuz**.
- [ ] **`onion.lock`** commit edilmiş ve dağıttığınızı [CI](../tools/github-actions.md) derliyor.
- [ ] **Duruşun testi:** yavaş bir istek sırasında SIGTERM gönderin ve isteğin bittiğini görün.

<!-- en: 0625fb2774 -->
## Sonraki Adımlar

- Standart kütüphanede [Web Uygulamaları](web-apps.md) ve [Server](../reference/stdlib.md#server)
- [Hata Ayıklama](debugging.md) - Takılan veya yalnızca canlı ortamda başarısız olan bir program
