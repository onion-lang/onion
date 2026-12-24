<!-- en: 8c14eb61ff -->
# Menjalankan di Produksi

Layanan yang ditulis dalam Onion adalah satu jar yang hanya memerlukan Java. Halaman ini dimulai dari sana hingga menjadi kontainer dengan pengaturan, log, metrik, dan penghentian yang bersih.

<!-- en: 759397c2d2 -->
## Layanannya

Semua yang di bawah ini menggunakan `src/main.on` berikut:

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

`Server::start(port)` mendengarkan di semua alamat, seperti yang diperlukan kontainer. `Server::start("localhost", port)` hanya dapat dijangkau dari mesin yang sama.

<!-- en: b1f2833847 -->
## Mengemas

```console
$ onion package
Packaged /home/me/svc/target/svc-0.1.0.jar
$ java -jar target/svc-0.1.0.jar --port 8080
```

Jar memuat kelas Anda, pustaka, dan runtime Onion. Berkas di luar `src/`, seperti halaman di `web/`, tidak ada di dalamnya. Sertakan berkas itu di samping jar.

<!-- en: bf530949aa -->
## Pengaturan

| Jenis | Tempat |
|---|---|
| Yang dipilih operator saat memulai, seperti port | Parameter `main`. Ia memiliki tipe, nilai bawaan, dan satu baris di `--help` |
| Yang berbeda antar lingkungan, seperti alamat | Variabel lingkungan: `Config::getEnv("DB_URL", "...")` |
| Rahasia | Variabel lingkungan tanpa nilai bawaan yang dapat dipakai. Jangan pernah di kode sumber, jar, atau flag |
| Banyak pengaturan yang saling berkaitan | Sebuah berkas, dibaca menjadi record. Lihat [Shape](shapes.md) |

Baca semuanya di awal `main`, ke dalam satu record. Dengan begitu, pengaturan yang hilang langsung menghentikan program, bukan pada permintaan pertama yang memerlukannya:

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

- `svcDbUrl` membaca `SVC_DB_URL`. Field dengan nilai bawaan, atau `T?`, boleh tidak disertakan.
- Variabel kosong dianggap tidak diatur.
- Dalam pengujian, berikan sebuah map: `Config::env(Settings::doc(), ["SVC_DB_URL": "jdbc:h2:mem:"])`.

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

- **Image kedua tidak memiliki kompilator**, hanya runtime Java dan jar Anda.
- **`MaxRAMPercentage`** memberi heap tiga perempat memori kontainer. Tanpa itu, Java hanya mengambil seperempat.
- **Pertahankan tanda kurung siku pada `ENTRYPOINT`.** Tanpanya, ada shell di antaranya, dan program mungkin tidak pernah tahu bahwa ia harus berhenti.
- Untuk aplikasi web, tambahkan `COPY web web` ke image kedua.

<!-- en: b6075cc531 -->
## Log

`Log` menulis ke standard error, tempat Docker, systemd, dan Kubernetes mengumpulkannya:

| Variabel | Atur ke |
|---|---|
| `ONION_LOG_FORMAT` | `json`: satu objek per baris, untuk pengumpul log |
| `ONION_LOG` | biasanya `info`, `debug` saat Anda mencari sesuatu, `warn` untuk masalah saja |

```text
{"time":"2026-12-22T23:45:23.119+00:00","level":"info","message":"request","id":"e93a92977821b81a","method":"GET","path":"/health","status":200,"ms":31,"bytes":2,"client":"127.0.0.1"}
```

- `server.accessLog()` menulis baris itu untuk setiap permintaan. Exception mendapat baris dengan `id` yang sama.
- Sertakan `id` di baris Anda sendiri juga: `Log::info("paid", ["id": req.id(), "order": order])`.
- Catat field, bukan kalimat, agar Anda dapat mencarinya. Jangan pernah mencatat kata sandi atau token.

<!-- en: aac4dc5980 -->
## Metrik

`server.metrics()` adalah teks yang dibaca Prometheus: permintaan menurut rute dan status, lamanya, koneksi yang terbuka, dan memori. Layanan di atas memberinya port tersendiri, sehingga Anda dapat menutupnya dari luar.

Tiga peringatan untuk memulai:

| Pantau | Karena |
|---|---|
| Porsi `http_requests_total` dengan `status` 500 ke atas | ada yang rusak |
| Persentil ke-95 dari `http_request_duration_seconds` | ada yang lambat |
| `http_requests_waiting` di atas 0 selama beberapa menit | semua handler sedang sibuk |

<!-- en: 1e05161ac7 -->
## Pemeriksaan kesehatan

| Rute | Pertanyaannya | Saat gagal |
|---|---|---|
| `/health` | Apakah prosesnya hidup? Tidak boleh bertanya ke basis data | mulai ulang |
| `/ready` | Dapatkah ia bekerja sekarang? | jangan kirim permintaan kepadanya |

Jika `/health` bertanya ke basis data, satu masalah basis data akan memulai ulang setiap salinan layanan Anda.

Di Kubernetes:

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
## Penghentian dan deploy

Saat menerima SIGTERM atau Ctrl-C, server yang berada di `await()` tidak menerima koneksi baru, menyelesaikan permintaan yang ada, lalu berakhir. Deploy tidak memutus siapa pun.

- Server menunggu 5 detik. `server.graceSeconds(20)` memberi waktu lebih. Tetaplah di bawah batas sistem, yaitu 10 detik di Docker dan 30 detik di Kubernetes.
- `server.onStop { db.close() }` menutup apa yang digunakan permintaan, setelah permintaan terakhir. Jangan gunakan shutdown hook sendiri untuk ini: hook itu berjalan selagi permintaan masih dijawab.
- Kode keluar 143 adalah akhir yang normal setelah SIGTERM.

<!-- en: 8d3a7d3701 -->
## Pekerjaan di latar belakang

`Concurrent::every` mengulang pekerjaan di dalam layanan, seperti menghapus yang sudah kedaluwarsa:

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

- Pekerjaan langsung berjalan, dan berjalan lagi setelah jeda berlalu sejak akhir eksekusi terakhir. Eksekusinya tidak pernah tumpang tindih.
- Eksekusi yang melempar exception dicatat sebagai kesalahan, dan pekerjaannya tetap berlanjut.
- `close()` menunggu eksekusi yang sedang berjalan. Di dalam server, hentikan pekerjaan sebelum basis data: `server.onStop { cleanup.close() }`, lalu `server.onStop { db.close() }`.
- Jika layanan memiliki beberapa salinan, masing-masing menjalankannya. Biarkan basis data memutuskan siapa yang mengerjakannya, dengan `select ... for update` di dalam transaksi.

<!-- en: 400a6d5db9 -->
## Tanpa kontainer

Di mesin biasa, unit systemd melakukan hal yang sama:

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
## Sebelum pengguna pertama

- [ ] **HTTPS:** sertifikat di server itu sendiri, dengan `Server::startHttps`, atau proxy di depannya dan `server.behindProxy(true)`. Lihat [HTTPS](../reference/stdlib.md#https).
- [ ] **Batas:** `server.limitRequests(600, 60L)` untuk setiap klien, dan `RateLimit` untuk login.
- [ ] **Batas waktu** pada setiap pemanggilan ke layanan lain: `Http::request("GET", url).timeoutSeconds(5)`.
- [ ] **Pool** untuk basis data, dengan ukuran seperti dijelaskan di [Basis Data](database.md).
- [ ] **`onion.lock`** sudah di-commit, dan [CI](../tools/github-actions.md) membangun apa yang Anda deploy.
- [ ] **Uji penghentian:** kirim SIGTERM saat ada permintaan yang lambat, dan pastikan permintaan itu selesai.

<!-- en: 0625fb2774 -->
## Langkah Berikutnya

- [Aplikasi Web](web-apps.md) dan [Server](../reference/stdlib.md#server) di pustaka standar
- [Debugging](debugging.md) - Program yang macet, atau hanya gagal di produksi
